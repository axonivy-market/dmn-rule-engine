package com.axonivy.utils.dmn.rule.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.program.internal.RuleErrors;
import com.axonivy.utils.dmn.rule.engine.test.Customer;
import com.axonivy.utils.dmn.rule.engine.test.Dates;
import com.axonivy.utils.dmn.rule.engine.test.Recommendation;
import com.axonivy.utils.dmn.rule.engine.test.TestData;

import ch.ivyteam.ivy.bpm.engine.client.BpmClient;
import ch.ivyteam.ivy.bpm.engine.client.element.BpmProcess;
import ch.ivyteam.ivy.bpm.error.BpmError;
import ch.ivyteam.ivy.bpm.exec.client.IvyProcessTest;
import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import ch.ivyteam.ivy.scripting.objects.Time;

@IvyProcessTest
class TestBusinessRuleElement {

  private static final BpmProcess RULE_TEST = BpmProcess.name("RuleTest");

  @ParameterizedTest
  @MethodSource("answers")
  void execute_writesTheResultToTheProcessData(String element, Integer age, Function<TestData, String> written,
      String expected, BpmClient client) {
    var result = run(client, element, data(age));

    assertThat(written.apply(result)).isEqualTo(expected);
  }

  @ParameterizedTest
  @MethodSource("refusals")
  void execute_throwsAnErrorThatTheProcessCanCatch(String element, String code, String message, BpmClient client) {
    assertThatThrownBy(() -> run(client, element, data(25)))
        .isInstanceOfSatisfying(BpmError.class, error -> assertThat(error.getErrorCode()).isEqualTo(code))
        .hasMessage(message);
  }

  @Test
  void execute_readsAndWritesTheDatesOfAxonIvyAndJava(BpmClient client) {
    var data = data(25);
    data.setDates(dates());

    var copied = run(client, "copiedDatesToField", data).getCopiedDates();

    assertThat(copied).usingRecursiveComparison().isEqualTo(dates());
    assertThat(run(client, "missingDatesToField", data).getAmount()).isEqualTo(0);
  }

  @Test
  void execute_givesTheRulesNoValueForDatesThatAreNotSet(BpmClient client) {
    var data = data(25);
    data.setDates(new Dates());

    assertThat(run(client, "missingDatesToField", data).getAmount()).isEqualTo(4);

    var copied = run(client, "copiedDatesToField", data).getCopiedDates();
    assertThat(copied.getDate()).isNull();
    assertThat(copied.getTime()).isNull();
    assertThat(copied.getDateTime()).isNull();
    assertThat(copied.getJavaDate()).isNull();
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> answers() {
    Function<TestData, String> discount = data -> String.valueOf(data.getDiscount());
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
            "in.customer has no field for the results [product, score, validUntil]: each result fills the field "
                + "with its name."));
  }

  private static TestData run(BpmClient client, String element, TestData data) {
    data.setElement(element);
    return client.start()
        .subProcess(RULE_TEST.elementName("run(TestData)"))
        .withParam("data", data)
        .execute()
        .subResult()
        .param("data", TestData.class);
  }

  private static TestData data(Integer age) {
    var customer = new Customer();
    customer.setName("Ada");
    customer.setEMail("ada@example.com");
    customer.setAge(age);
    var recommendation = new Recommendation();
    recommendation.setProduct("Old");
    recommendation.setScore(0.1);
    recommendation.setValidUntil(LocalDate.of(2020, 1, 1));
    var data = new TestData();
    data.setPurchaseAmount(1500);
    data.setType("Gold");
    data.setCountry("CH");
    data.setCustomer(customer);
    data.setRecommendation(recommendation);
    return data;
  }

  private static Dates dates() {
    var noon = new DateTime(2026, 7, 1, 12, 0, 0);
    var dates = new Dates();
    dates.setDate(new Date(2026, 1, 5));
    dates.setTime(new Time(10, 0, 0));
    dates.setDateTime(noon);
    dates.setJavaDate(noon.toJavaDate());
    dates.setDateList(ch.ivyteam.ivy.scripting.objects.List.create(Date.class,
        List.of(new Date(2026, 1, 5), new Date(2026, 12, 24))));
    return dates;
  }

  private static String describe(Recommendation recommendation) {
    return "%s, %s, %s".formatted(recommendation.getProduct(), recommendation.getScore(),
        recommendation.getValidUntil());
  }
}
