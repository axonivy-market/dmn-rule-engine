package com.axonivy.utils.dmn.rule.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.demo.InvoiceSamples;
import com.axonivy.utils.dmn.rule.engine.demo.RuleErrorsDemoData;

import ch.ivyteam.ivy.bpm.engine.client.BpmClient;
import ch.ivyteam.ivy.bpm.engine.client.ExecutionResult;
import ch.ivyteam.ivy.bpm.engine.client.element.BpmElement;
import ch.ivyteam.ivy.bpm.engine.client.element.BpmProcess;
import ch.ivyteam.ivy.bpm.exec.client.IvyProcessTest;

@IvyProcessTest
class TestRuleErrorsDemo {

  private static final BpmProcess DEMO = BpmProcess.name("RuleErrorsDemo");
  private static final BpmElement ENTER = DEMO.elementName("Enter the invoice");
  private static final BpmElement REVIEW = DEMO.elementName("Review the invoice");

  @Test
  void start_pricesAnInvoiceTheRulesDecide(BpmClient client) {
    var result = start(client, "Silver");

    RuleErrorsDemoData data = result.data().last();
    assertThat(data.getInvoice().getTotal()).isEqualByComparingTo("8970.00");
    assertThat(result.history().elementNames()).endsWith("priced");
  }

  @ParameterizedTest
  @MethodSource("reviews")
  void start_letsAPersonReviewAnInvoiceTheRulesCannotDecide(boolean approved, String end, BpmClient client) {
    var result = start(client, "Gold");

    RuleErrorsDemoData data = result.data().last();
    assertThat(data.getErrorCode()).isEqualTo("rule:engine:dmn:evaluation_failed");
    assertThat(data.getErrorMessage()).startsWith("Decision 'invoice_discount' of model 'invoice-discount-unique' "
        + "failed: UNIQUE hit policy decision tables can only have one matching rule");
    var task = result.workflow().activeTask().name("Review invoice INV-2026-0042: the rules could not decide");
    client.mock().uiOf(REVIEW).with((params, results) -> results.set("approved", approved));

    var reviewed = client.start().task(task).as().everybody().execute();

    assertThat(reviewed.history().elementNames()).endsWith(end);
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> reviews() {
    return Stream.of(argumentSet("approved", true, "approved"), argumentSet("rejected", false, "rejected"));
  }

  private static ExecutionResult start(BpmClient client, String tier) {
    var invoice = InvoiceSamples.standard();
    invoice.setCustomerTier(tier);
    client.mock().uiOf(ENTER).with((params, results) -> results.set("invoice", invoice));
    return client.start().process(DEMO.elementName("handleRuleError")).execute();
  }
}
