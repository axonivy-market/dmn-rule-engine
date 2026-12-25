package com.axonivy.utils.dmn.rule.engine.core.entity;

public record DmnMessage(Severity severity, String message, String type, String sourceId) {

  public enum Severity {
    ERROR,
    WARN
  }

  public boolean isError() {
    return severity == Severity.ERROR;
  }
}
