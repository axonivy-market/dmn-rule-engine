package com.axonivy.utils.dmn.rule.engine.engine.exception;

public class RuleEngineApiException extends RuleEngineException {

  private static final long serialVersionUID = 1L;

  public enum Code {
    INVALID_MODEL
  }

  private final Code code;

  public RuleEngineApiException(Code code, String message, Throwable cause) {
    super(message, cause);
    this.code = code;
  }

  public static RuleEngineApiException of(Code code, String message) {
    return of(code, message, null);
  }

  public static RuleEngineApiException of(Code code, String message, Throwable cause) {
    return new RuleEngineApiException(code, message, cause);
  }

  public Code code() {
    return code;
  }
}
