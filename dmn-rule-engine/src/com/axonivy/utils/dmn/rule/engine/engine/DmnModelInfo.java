package com.axonivy.utils.dmn.rule.engine.engine;

import java.util.Map;
import java.util.Optional;

import com.axonivy.utils.dmn.rule.engine.mapping.MappedType;

public record DmnModelInfo(Map<String, MappedType> inputs, Map<String, Decision> decisions) {

  public record Decision(Map<String, MappedType> inputs, MappedType type) {}

  public Optional<Decision> decision(String name) {
    return Optional.ofNullable(decisions.get(name));
  }
}
