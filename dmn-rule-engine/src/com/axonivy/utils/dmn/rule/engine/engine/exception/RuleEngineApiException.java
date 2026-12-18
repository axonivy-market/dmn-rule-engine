package com.axonivy.utils.dmn.rule.engine.engine.exception;

public class RuleEngineApiException extends RuleEngineException {

  private static final long serialVersionUID = 1L;

  public enum ErrorCode {
    INVALID_MODEL
  }

  private final ErrorCode code;

  public RuleEngineApiException(ErrorCode code, String message) {
    this(code, message, null);
  }

  public RuleEngineApiException(ErrorCode code, String message, Throwable cause) {
    super(message, cause);
    this.code = code;
  }

  public ErrorCode code() {
    return code;
  }
}
