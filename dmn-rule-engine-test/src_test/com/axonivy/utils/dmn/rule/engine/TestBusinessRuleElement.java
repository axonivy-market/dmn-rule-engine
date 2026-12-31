package com.axonivy.utils.dmn.rule.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.time.LocalDate;
import java.util.function.Function;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.program.internal.RuleErrors;
import com.axonivy.utils.dmn.rule.engine.test.Customer;
import com.axonivy.utils.dmn.rule.engine.test.Recommendation;
import com.axonivy.utils.dmn.rule.engine.test.TestData;

import ch.ivyteam.ivy.bpm.engine.client.BpmClient;
import ch.ivyteam.ivy.bpm.engine.client.element.BpmProcess;
import ch.ivyteam.ivy.bpm.error.BpmError;
import ch.ivyteam.ivy.bpm.exec.client.IvyProcessTest;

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

  @SuppressWarnings("unused")
  static Stream<Arguments> answers() {
    Function<TestData, String> recommendation = data -> describe(data.getRecommendation());
    Function<TestData, String> nextStep = TestData::getNextStep;
    return Stream.of(
        argumentSet("a value fills the field named like the decision", "nextStepToField", 25, nextStep, "mail"),
        argumentSet("the input is the whole object, also when it has a field named like the input",
            "recommendationToFields", 25, recommendation, "Starter, 0.8, 2027-01-31"),
        argumentSet("no rule matched: the fields are cleared",
            "recommendationToFields", null, recommendation, "null, null, null"),
        argumentSet("a structure fills the fields of its components, also when one is named like the decision",
            "scoreToFields", 25, recommendation, "Starter, 0.8, 2020-01-01"));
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
        argumentSet("several inputs", "severalInputs", RuleErrors.MAPPING,
            "The decision must have exactly one input, a structure. Its inputs are: [country, purchaseAmount, type]."),
        argumentSet("an input that is no structure", "simpleInput", RuleErrors.MAPPING,
            "The decision must have exactly one input, a structure. Its inputs are: [customerAge]."),
        argumentSet("inputs from a value", "wrongInputType", RuleErrors.MAPPING,
            "in.customer.name: type tCustomer is expected, but the value has type java.lang.String."),
        argumentSet("no object for the results", "noResultsObject", RuleErrors.MAPPING,
            "Choose the object the results go to, e.g. in.order, in Results to."),
        argumentSet("results to a value", "resultToValue", RuleErrors.MAPPING,
            "in.nextStep has no field for the results [nextStep]: each result fills the field with its name."),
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
    data.setCustomer(customer);
    data.setRecommendation(recommendation);
    return data;
  }

  private static String describe(Recommendation recommendation) {
    return "%s, %s, %s".formatted(recommendation.getProduct(), recommendation.getScore(),
        recommendation.getValidUntil());
  }
}
