package com.axonivy.utils.dmn.rule.engine.engine;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.axonivy.utils.dmn.rule.engine.engine.entity.DmnMessage;

public record DmnResult(Map<String, Decision> decisions, List<DmnMessage> messages) {

  public record Decision(Object result, String status, List<DmnMessage> messages) {

    public static final String SUCCEEDED = "SUCCEEDED";

    public boolean succeeded() {
      return SUCCEEDED.equals(status) && messages.stream().noneMatch(DmnMessage::isError);
    }
  }

  public Optional<Decision> decision(String name) {
    return Optional.ofNullable(decisions.get(name));
  }
}
