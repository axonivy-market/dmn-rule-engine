package com.axonivy.utils.dmn.rule.engine.engine.exception;

import java.util.List;

import com.axonivy.utils.dmn.rule.engine.engine.entity.DMNErrorMessage;

public class RuleEngineApiException extends RuleEngineException {

  private static final long serialVersionUID = 1L;

  public static final String INVALID_MODEL = "INVALID_MODEL";
  public static final String UNKNOWN = "UNKNOWN";

  private final String code;
  private final transient List<DMNErrorMessage> details;

  public RuleEngineApiException(String code, String message, List<DMNErrorMessage> details, Throwable cause) {
    super(message, cause);
    this.code = code == null ? UNKNOWN : code;
    this.details = details == null ? List.of() : List.copyOf(details);
  }

  public static RuleEngineApiException of(String code, String message) {
    return of(code, message, null, null);
  }

  public static RuleEngineApiException of(String code, String message, List<DMNErrorMessage> details) {
    return of(code, message, details, null);
  }

  public static RuleEngineApiException of(String code, String message, List<DMNErrorMessage> details, Throwable cause) {
    return new RuleEngineApiException(code, message, details, cause);
  }

  public String code() {
    return code;
  }

  public List<DMNErrorMessage> details() {
    return details == null ? List.of() : details;
  }
}
