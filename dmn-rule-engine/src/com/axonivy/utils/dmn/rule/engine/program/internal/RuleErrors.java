package com.axonivy.utils.dmn.rule.engine.program.internal;

import java.util.Locale;

import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;

import ch.ivyteam.ivy.bpm.error.BpmError;

public final class RuleErrors {

  public static final String DMN = "rule:engine:dmn";
  public static final String MAPPING = "rule:engine:mapping";

  private RuleErrors() {}

  /** The code of the exception, if any, refines the error, e.g. rule:engine:dmn:model_not_found. */
  public static BpmError dmn(RuleEngineException ex) {
    var code = ex.code() == null ? DMN : DMN + ":" + ex.code().name().toLowerCase(Locale.ROOT);
    return BpmError.create(code).withMessage(ex.getMessage()).withCause(ex).build();
  }

  public static BpmError mapping(String message) {
    return BpmError.create(MAPPING).withMessage(message).build();
  }

  public static BpmError mapping(String message, Throwable cause) {
    return BpmError.create(MAPPING).withMessage(message).withCause(cause).build();
  }
}
