package com.axonivy.utils.dmn.rule.engine.demo;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.kie.dmn.backend.marshalling.v1x.DMNMarshallerFactory;
import org.kie.dmn.model.api.Decision;
import org.kie.dmn.model.api.DecisionRule;
import org.kie.dmn.model.api.DecisionTable;
import org.kie.dmn.model.api.HitPolicy;
import org.kie.dmn.model.api.InputClause;

import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;

import ch.ivyteam.ivy.application.project.Project;

public final class DiscountTable {

  private interface Errors {
    String NO_FILE = "The project has no dmn/%s.dmn.";
    String NO_TABLE = "The model %s has no decision table %s.";
  }

  public static final String MODEL = "invoice-discount";
  public static final String DECISION = "invoice_discount";

  private DiscountTable() {}

  public static RuleTable read() {
    try (var loader = new DmnFileLoader(Project.current().model())) {
      var file = loader.find(MODEL).orElseThrow(() -> new IllegalStateException(Errors.NO_FILE.formatted(MODEL)));
      return read(file.content());
    }
  }

  public static RuleTable read(String dmn) {
    var table = decisionTable(dmn);
    var shown = new RuleTable();
    shown.setDecision(DECISION);
    shown.setHitPolicy(Objects.requireNonNullElse(table.getHitPolicy(), HitPolicy.UNIQUE).value());
    shown.setInputs(list(table.getInput().stream()
        .map(input -> StringUtils.defaultIfEmpty(input.getLabel(), expression(input)))));
    shown.setInputExpressions(list(table.getInput().stream().map(DiscountTable::expression)));
    shown.setOutputs(list(table.getOutput().stream()
        .map(output -> StringUtils.defaultIfEmpty(output.getName(), output.getLabel()))));
    var rules = table.getRule();
    shown.setRules(ch.ivyteam.ivy.scripting.objects.List.create(RuleRow.class, IntStream.range(0, rules.size())
        .mapToObj(index -> row(index + 1, rules.get(index)))
        .toList()));
    return shown;
  }

  /** The engine gives the result, not the rule: with hit policy FIRST, the first rule with these outputs decided. */
  public static void markMatching(RuleTable table, Invoice invoice) {
    var outputs = table.getOutputs();
    table.getRules().stream()
        .filter(rule -> IntStream.range(0, outputs.size())
            .allMatch(column -> same(rule.getOutputs().get(column), value(invoice, outputs.get(column)))))
        .findFirst()
        .ifPresent(rule -> rule.setMatched(true));
  }

  private static DecisionTable decisionTable(String dmn) {
    return Optional.ofNullable(DMNMarshallerFactory.newDefaultMarshaller().unmarshal(dmn)).stream()
        .flatMap(definitions -> definitions.getDrgElement().stream())
        .filter(Decision.class::isInstance)
        .map(Decision.class::cast)
        .filter(decision -> DECISION.equals(decision.getName()))
        .map(Decision::getExpression)
        .filter(DecisionTable.class::isInstance)
        .map(DecisionTable.class::cast)
        .findFirst()
        .orElseThrow(() -> new IllegalStateException(Errors.NO_TABLE.formatted(MODEL, DECISION)));
  }

  private static RuleRow row(int number, DecisionRule rule) {
    var row = new RuleRow();
    row.setNumber(number);
    row.setInputs(list(rule.getInputEntry().stream().map(entry -> StringUtils.trimToEmpty(entry.getText()))));
    row.setOutputs(list(rule.getOutputEntry().stream().map(entry -> StringUtils.trimToEmpty(entry.getText()))));
    return row;
  }

  private static String expression(InputClause input) {
    return input.getInputExpression() == null ? "" : StringUtils.trimToEmpty(input.getInputExpression().getText());
  }

  private static Object value(Invoice invoice, String field) {
    try {
      return invoice.get(field);
    } catch (NoSuchFieldException ex) {
      return null;
    }
  }

  private static boolean same(String feel, Object value) {
    return switch (value) {
      case BigDecimal number -> NumberUtils.isParsable(feel) && new BigDecimal(feel).compareTo(number) == 0;
      case String text -> feel.equals("\"" + text + "\"");
      case null, default -> false;
    };
  }

  private static ch.ivyteam.ivy.scripting.objects.List<String> list(Stream<String> values) {
    return ch.ivyteam.ivy.scripting.objects.List.create(String.class, values.toList());
  }
}
