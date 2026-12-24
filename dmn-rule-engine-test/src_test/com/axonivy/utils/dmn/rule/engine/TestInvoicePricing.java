package com.axonivy.utils.dmn.rule.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.math.BigDecimal;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.demo.Invoice;
import com.axonivy.utils.dmn.rule.engine.demo.InvoiceSamples;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException.ErrorCode;

import ch.ivyteam.ivy.bpm.engine.client.BpmClient;
import ch.ivyteam.ivy.bpm.engine.client.element.BpmElement;
import ch.ivyteam.ivy.bpm.engine.client.element.BpmProcess;
import ch.ivyteam.ivy.bpm.engine.client.sub.SubProcessCallResult;
import ch.ivyteam.ivy.bpm.exec.client.IvyProcessTest;

@IvyProcessTest
class TestInvoicePricing {

  private static final BpmElement PRICE = BpmProcess.name("InvoicePricing").elementName("price(Invoice)");

  @ParameterizedTest
  @MethodSource("invoices")
  void price_appliesTheDiscountsOfTheTable(String tier, Consumer<Invoice> change, String expected,
      BpmClient client) {
    var invoice = InvoiceSamples.standard();
    invoice.setCustomerTier(tier);
    change.accept(invoice);

    var priced = price(client, invoice).param("invoice", Invoice.class);

    assertThat(describe(priced)).isEqualTo(expected);
  }

  @Test
  void price_answersAnErrorOfTheRules(BpmClient client) {
    RuleEngine.engine(TestDmnEngines.engine(() -> {
      throw new RuleEngineException(ErrorCode.EVALUATION_FAILED, "no rule matched", null);
    }));
    try {
      var result = price(client, InvoiceSamples.standard());

      assertThat(result.param("errorCode", String.class)).isEqualTo("rule:engine:dmn:evaluation_failed");
      assertThat(result.param("errorMessage", String.class)).isEqualTo("no rule matched");
      assertThat(result.param("invoice", Invoice.class).getTotal()).isNull();
    } finally {
      RuleEngine.engine(null);
    }
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> invoices() {
    Consumer<Invoice> sample = invoice -> {};
    Consumer<Invoice> fifthLaptop = invoice -> invoice.getLines().get(0).setQuantity(5);
    Consumer<Invoice> twoAccessoryLines = invoice -> invoice.getLines().get(3).setCategory("Hardware");
    Consumer<Invoice> twoCategories = invoice -> {
      invoice.getLines().forEach(line -> line.setCategory("Hardware"));
      invoice.getLines().get(1).setCategory("Software");
    };
    Consumer<Invoice> oddPrice = invoice -> invoice.getLines().get(0).setUnitPrice(new BigDecimal("1200.25"));
    return Stream.of(
        argumentSet("the sample: a Silver customer orders a complete workplace", "Silver", sample,
            "2 Silver customer + 0.5 Complete workplace: 4 categories = 8970.00"),
        argumentSet("an order of 10,000 or more", "Platinum", fifthLaptop,
            "22 Platinum, order of 10,000 or more + 0.5 Complete workplace: 4 categories = 8060.00"),
        argumentSet("3 accessory lines", "Gold", sample,
            "5 Gold customer + 1 Gold, 3 or more accessory lines = 8648.00"),
        argumentSet("2 accessory lines: the next rule decides", "Gold", twoAccessoryLines,
            "5 Gold customer + 0.5 Complete workplace: 4 categories = 8694.00"),
        argumentSet("fewer than 4 categories: no special discount", "Silver", twoCategories,
            "2 Silver customer + 0 No special discount = 9016.00"),
        argumentSet("another tier: no discount, and half a cent is rounded up", "Standard", oddPrice,
            "0 No discount + 0.5 Complete workplace: 4 categories = 9154.99"));
  }

  private static SubProcessCallResult price(BpmClient client, Invoice invoice) {
    return client.start().subProcess(PRICE).withParam("invoice", invoice).execute().subResult();
  }

  private static String describe(Invoice invoice) {
    return "%s %s + %s %s = %s".formatted(plain(invoice.getDiscountPercent()), invoice.getDiscountReason(),
        plain(invoice.getSpecialDiscountPercent()), invoice.getSpecialDiscountReason(),
        invoice.getTotal().toPlainString());
  }

  private static String plain(BigDecimal percent) {
    return percent.stripTrailingZeros().toPlainString();
  }
}
