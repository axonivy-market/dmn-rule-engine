package com.axonivy.utils.dmn.rule.engine.mapping;

import org.kie.dmn.api.core.DMNType;
import org.kie.dmn.typesafe.DMNTypeUtils;

/** The type of an input or a result: a value, a list, Any, or a type that is not supported. */
public sealed interface MappedType
    permits MappedType.Value, MappedType.ListOf, MappedType.Any, MappedType.Unsupported {

  String LIST_OF = "list of ";
  String ANY = "Any";

  /** @return e.g. <code>date</code>, <code>list of number</code> */
  String label();

  /** @param type as KIE compiled it from the model */
  static MappedType of(DMNType type) {
    // KIE marks Any as a collection
    if (DMNTypeUtils.isFEELAny(type)) {
      return new Any();
    }
    if (type.isCollection()) {
      // a list whose item definition spells out the components has no base type: they are its own
      var element = type.getBaseType() == null ? new Unsupported(type.getName()) : of(type.getBaseType());
      return new ListOf(element);
    }
    if (type.isComposite()) {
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

  record ListOf(MappedType element) implements MappedType {

    @Override
    public String label() {
      return LIST_OF + element.label();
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
