package com.axonivy.utils.dmn.rule.engine.engine;

import java.util.List;
import java.util.Optional;

import com.axonivy.utils.dmn.rule.engine.mapping.MappedType;

public record DmnModelInfo(List<Input> inputs, List<Decision> decisions) {

  public record Input(String name, MappedType type) {}

  /** @param inputs also the ones it needs through other decisions */
  public record Decision(String name, List<Input> inputs, MappedType type) {}

  public Optional<Decision> decision(String name) {
    return decisions.stream().filter(decision -> decision.name().equals(name)).findFirst();
  }
}
