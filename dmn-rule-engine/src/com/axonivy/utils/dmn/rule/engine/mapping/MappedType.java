package com.axonivy.utils.dmn.rule.engine.mapping;

import org.kie.dmn.api.core.DMNType;
import org.kie.dmn.typesafe.DMNTypeUtils;

public sealed interface MappedType permits MappedType.Value, MappedType.Unsupported {

  String label();

  static MappedType of(DMNType type) {
    if (type.isCollection() || type.isComposite()) {
      return new Unsupported(type.getName());
    }
    // the model can define its own type on a built-in one, e.g. tAmount on number
    if (!DMNTypeUtils.isFEELBuiltInType(type) && type.getBaseType() != null) {
      return of(type.getBaseType());
    }
    return DmnType.ofDmn(type.getName()).<MappedType>map(Value::new).orElseGet(() -> new Unsupported(type.getName()));
  }

  record Value(DmnType type) implements MappedType {

    @Override
    public String label() {
      return type.dmnName();
    }
  }

  record Unsupported(String name) implements MappedType {

    @Override
    public String label() {
      return name;
    }
  }
}
