package com.axonivy.utils.dmn.rule.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.time.LocalDate;
import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.program.internal.RuleErrors;
import com.axonivy.utils.dmn.rule.engine.test.Customer;
import com.axonivy.utils.dmn.rule.engine.test.Purchase;
import com.axonivy.utils.dmn.rule.engine.test.Recommendation;
import com.axonivy.utils.dmn.rule.engine.test.TestData;

import ch.ivyteam.ivy.bpm.engine.client.BpmClient;
import ch.ivyteam.ivy.bpm.engine.client.element.BpmProcess;
import ch.ivyteam.ivy.bpm.exec.client.IvyProcessTest;

@IvyProcessTest
class TestBusinessRuleElement {

  private static final BpmProcess RULE_TEST = BpmProcess.name("RuleTest");

  @ParameterizedTest
  @MethodSource("answers")
  void execute_writesTheResultToTheProcessData(String element, Integer age, Function<TestData, String> written,
      String expected, BpmClient client) {
    var result = run(client, element, data(age));

    assertThat(result.getErrorMessage()).isNull();
    assertThat(written.apply(result)).isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("refusals")
  void execute_throwsAnErrorThatTheProcessCanCatch(String element, String code, String message, BpmClient client) {
    var result = run(client, element, data(25));

    assertThat(result.getErrorCode()).isEqualTo(code);
    assertThat(result.getErrorMessage()).isEqualTo(message);
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> answers() {
    Function<TestData, String> discount = data -> String.valueOf(data.getPurchase().getDiscount());
    Function<TestData, String> amount = data -> String.valueOf(data.getAmount());
    Function<TestData, String> recommendation = data -> describe(data.getRecommendation());
    Function<TestData, String> nextStep = TestData::getNextStep;
    return Stream.of(
        argumentSet("the inputs read the fields with their names, the result fills the field named like the decision",
            "discountToField", 25, discount, "15"),
        argumentSet("the only input reads the object, a structure fills the fields named like its components",
            "recommendationToComponents", 25, recommendation, "Starter, 0.8, 2027-01-31"),
        argumentSet("no rule matched: the fields are cleared",
            "recommendationToComponents", null, recommendation, "null, null, null"),
        argumentSet("a structure without a declared type fills its fields, the other fields keep their values",
            "ratingToComponents", 25, recommendation, "Starter, 0.8, 2020-01-01"),
        argumentSet("an input reads a field that its getter spells differently, as eMail and getEMail",
            "channelByEMail", 25, nextStep, "mail"),
        argumentSet("the result is the object itself", "discountToObject", 25, amount, "15"));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> refusals() {
    return Stream.of(
        argumentSet("no decision", "noDecision", RuleErrors.MAPPING,
            "No decision is chosen. Choose a decision of a .dmn file of the project."),
        argumentSet("the entry of a file that cannot be read", "unreadableModel", "rule:engine:dmn:invalid_model",
            "The DMN engine cannot read the model: Required input '_input_missing' not found for node 'answer' "
                + "from model with namespace 'https://axonivy.com/dmn/unreadable' "
                + "(The referenced node was not found)"),
        argumentSet("unknown model", "unknownModel", "rule:engine:dmn:model_not_found",
            "The project has no model 'missing'."),
        argumentSet("unknown decision", "unknownDecision", "rule:engine:dmn:decision_not_found",
            "The model has no decision 'bonus'. Its decisions are: discount"),
        argumentSet("no object for the inputs", "noInputsObject", RuleErrors.MAPPING,
            "Choose the object the inputs come from, e.g. in.order, in Inputs from."),
        argumentSet("no fields for the inputs", "missingInputFields", RuleErrors.MAPPING,
            "in.customer has no field for the inputs [country, purchaseAmount, type]: each input reads the field "
                + "with its name."),
        argumentSet("an input of another type", "wrongInputType", RuleErrors.MAPPING,
            "in.customer.name: type number is expected, but the value has type java.lang.String."),
        argumentSet("no object for the results", "noResultsObject", RuleErrors.MAPPING,
            "Choose the object the results go to, e.g. in.order, in Results to."),
        argumentSet("a result that does not fit", "resultNotFitting", RuleErrors.MAPPING,
            "in.customer: value '15' of type java.lang.Integer does not fit type "
                + Customer.class.getName() + "."),
        argumentSet("results to a calculation", "resultNotAField", RuleErrors.MAPPING,
            "in.customer.name.trim() is no field of the process data."),
        argumentSet("no fields for the components", "missingResultFields", RuleErrors.MAPPING,
            "in.purchase has no field for the results [product, score, validUntil]: each result fills the field "
                + "with its name."));
  }

  private static TestData run(BpmClient client, String element, TestData data) {
    return client.start()
        .subProcess(RULE_TEST.elementName(element + "(TestData)"))
        .withParam("data", data)
        .execute()
        .subResult()
        .param("data", TestData.class);
  }

  private static TestData data(Integer age) {
    var purchase = new Purchase();
    purchase.setPurchaseAmount(1500);
    purchase.setType("Gold");
    purchase.setCountry("CH");
    var customer = new Customer();
    customer.setName("Ada");
    customer.setEMail("ada@example.com");
    customer.setAge(age);
    var recommendation = new Recommendation();
    recommendation.setProduct("Old");
    recommendation.setScore(0.1);
    recommendation.setValidUntil(LocalDate.of(2020, 1, 1));
    var data = new TestData();
    data.setPurchase(purchase);
    data.setCustomer(customer);
    data.setRecommendation(recommendation);
    return data;
  }

  private static String describe(Recommendation recommendation) {
    return "%s, %s, %s".formatted(recommendation.getProduct(), recommendation.getScore(),
        recommendation.getValidUntil());
  }
}
