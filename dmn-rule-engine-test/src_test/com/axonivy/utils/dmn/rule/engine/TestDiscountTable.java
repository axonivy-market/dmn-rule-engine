package com.axonivy.utils.dmn.rule.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.demo.DiscountTable;
import com.axonivy.utils.dmn.rule.engine.demo.Invoice;
import com.axonivy.utils.dmn.rule.engine.demo.RuleRow;

import ch.ivyteam.ivy.environment.IvyTest;

@IvyTest
class TestDiscountTable {

  @Test
  void read_showsTheTableOfTheProjectFile() {
    var table = DiscountTable.read();

    assertThat(table.getDecision()).isEqualTo("invoice_discount");
    assertThat(table.getHitPolicy()).isEqualTo("FIRST");
    assertThat(table.getInputs())
        .containsExactly("invoice.customerTier", "invoice.orderAmount", "accessory lines", "categories");
    assertThat(table.getInputExpressions()).containsExactly("invoice.customerTier", "invoice.orderAmount",
        "count(invoice.lines[category = \"Accessories\"])", "count(distinct values(invoice.lines.category))");
    assertThat(table.getOutputs())
        .containsExactly("discountPercent", "discountReason", "specialDiscountPercent", "specialDiscountReason");
    assertThat(table.getRules()).hasSize(16);
    var silver = table.getRules().get(12);
    assertThat(silver.getNumber()).isEqualTo(13);
    assertThat(silver.getInputs()).containsExactly("\"Silver\"", "-", "-", ">= 4");
    assertThat(silver.getOutputs())
        .containsExactly("2", "\"Silver customer\"", "0.5", "\"Complete workplace: 4 categories\"");
  }

  @ParameterizedTest
  @MethodSource("results")
  void markMatching_marksTheOnlyRuleWithTheResult(String percent, String reason, List<Integer> sameAsRule2,
      List<Integer> marked) {
    var table = DiscountTable.read();
    var rules = table.getRules();
    sameAsRule2.forEach(number -> rules.get(number - 1).setOutputs(rules.get(1).getOutputs()));
    var invoice = new Invoice();
    invoice.setDiscountPercent(new BigDecimal(percent));
    invoice.setDiscountReason(reason);
    invoice.setSpecialDiscountPercent(BigDecimal.ZERO);
    invoice.setSpecialDiscountReason("No special discount");

    DiscountTable.markMatching(table, invoice);

    assertThat(table.getRules()).filteredOn(rule -> Boolean.TRUE.equals(rule.getMatched()))
        .extracting(RuleRow::getNumber)
        .containsExactlyElementsOf(marked);
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> results() {
    return Stream.of(
        argumentSet("a number of another scale is the same", "22.00", "Platinum, order of 10,000 or more", List.of(),
            List.of(2)),
        argumentSet("two rules give the result", "22", "Platinum, order of 10,000 or more", List.of(5), List.of()),
        argumentSet("no rule gives the result", "3", "Silver customer", List.of(), List.of()));
  }
}
