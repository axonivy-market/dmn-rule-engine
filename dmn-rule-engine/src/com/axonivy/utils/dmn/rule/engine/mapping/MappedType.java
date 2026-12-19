package com.axonivy.utils.dmn.rule.engine.mapping;

import org.kie.dmn.api.core.DMNType;
import org.kie.dmn.typesafe.DMNTypeUtils;

/** The type of an input or a result: a value, Any, or a type that is not supported. */
public sealed interface MappedType permits MappedType.Value, MappedType.Any, MappedType.Unsupported {

  String ANY = "Any";

  /** @return e.g. <code>date</code> */
  String label();

  /** @param type as KIE compiled it from the model */
  static MappedType of(DMNType type) {
    // KIE marks Any as a collection
    if (DMNTypeUtils.isFEELAny(type)) {
      return new Any();
    }
    if (type.isCollection() || type.isComposite()) {
      return new Unsupported(type.getName());
    }
    // a type of the model on a built-in type, e.g. tAmount on number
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

  /** No type declared. */
  record Any() implements MappedType {

    @Override
    public String label() {
      return ANY;
    }
  }

  /** @param name e.g. <code>days and time duration</code> */
  record Unsupported(String name) implements MappedType {

    @Override
    public String label() {
      return name;
    }
  }
}
