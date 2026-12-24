package com.axonivy.utils.dmn.rule.engine.program.internal;

import org.apache.commons.lang3.StringUtils;

public record RuleSelection(String model, String decision) {

  private static final String SEPARATOR = "#";

  private interface Errors {
    String NO_DECISION = "No decision is chosen. Choose a decision of a .dmn file of the project.";
  }

  public static RuleSelection of(String value) {
    var model = StringUtils.substringBeforeLast(value, SEPARATOR);
    var decision = StringUtils.substringAfterLast(value, SEPARATOR);
    if (StringUtils.isBlank(model)) {
      throw RuleErrors.mapping(Errors.NO_DECISION);
    }
    return new RuleSelection(model, decision);
  }

  public String value() {
    return model + SEPARATOR + decision;
  }
}
