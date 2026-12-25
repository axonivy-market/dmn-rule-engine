package com.axonivy.utils.dmn.rule.engine.engine.exception;

import java.util.Collection;
import java.util.stream.Collectors;

public class RuleEngineException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private static final String DECISION_NOT_FOUND = "The model has no decision '%s'. Its decisions are: %s";

  public enum ErrorCode {
    INVALID_MODEL,
    MODEL_NOT_FOUND,
    DECISION_NOT_FOUND,
    EVALUATION_FAILED
  }

  private final ErrorCode code;

  public RuleEngineException(String message) {
    this(null, message, null);
  }

  public RuleEngineException(String message, Throwable cause) {
    this(null, message, cause);
  }

  public RuleEngineException(ErrorCode code, String message, Throwable cause) {
    super(message, cause);
    this.code = code;
  }

  public static RuleEngineException decisionNotFound(String decision, Collection<String> decisions) {
    var names = decisions.stream().sorted().collect(Collectors.joining(", "));
    return new RuleEngineException(ErrorCode.DECISION_NOT_FOUND, DECISION_NOT_FOUND.formatted(decision, names), null);
  }

  /** @return null for a failure without a code */
  public ErrorCode code() {
    return code;
  }
}
