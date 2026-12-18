package com.axonivy.utils.dmn.rule.engine.engine;

import java.util.List;
import java.util.Map;

import com.axonivy.utils.dmn.rule.engine.Constants;
import com.axonivy.utils.dmn.rule.engine.engine.entity.DmnMessage;
import com.axonivy.utils.dmn.rule.engine.engine.internal.BoundedCalls;

public class RuleEngineClient {

  private interface Errors {
    String NO_ENGINE = "A client needs a DMN engine.";
    String NO_TIMEOUT = "The timeout must be more than 0 ms, not %d ms.";
  }

  private static final BoundedCalls CALLS =
      new BoundedCalls(Constants.MAX_RUNNING_CALLS, Constants.MAX_WAITING_CALLS);

  private final DmnEngine engine;
  private final long timeoutMillis;

  private RuleEngineClient(Builder builder) {
    if (builder.engine == null) {
      throw new IllegalStateException(Errors.NO_ENGINE);
    }
    this.engine = builder.engine;
    this.timeoutMillis = builder.timeoutMillis;
  }

  public static Builder builder() {
    return new Builder();
  }

  public List<DmnMessage> validate(String dmn) {
    return CALLS.call(() -> engine.validate(dmn == null ? "" : dmn), timeoutMillis);
  }

  public DmnResult evaluate(String dmn, Map<String, Object> input) {
    return CALLS.call(() -> engine.evaluate(dmn, input == null ? Map.of() : input), timeoutMillis);
  }

  public static final class Builder {

    private DmnEngine engine;
    private long timeoutMillis = Constants.TIMEOUT_MILLIS;

    private Builder() {}

    public Builder engine(DmnEngine engine) {
      this.engine = engine;
      return this;
    }

    public Builder timeoutMillis(long timeoutMillis) {
      if (timeoutMillis <= 0) {
        throw new IllegalArgumentException(Errors.NO_TIMEOUT.formatted(timeoutMillis));
      }
      this.timeoutMillis = timeoutMillis;
      return this;
    }

    public RuleEngineClient build() {
      return new RuleEngineClient(this);
    }
  }
}
