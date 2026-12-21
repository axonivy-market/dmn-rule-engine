package com.axonivy.utils.dmn.rule.engine.mapping;

import org.kie.dmn.api.core.DMNType;
import org.kie.dmn.feel.lang.types.BuiltInType;
import org.kie.dmn.typesafe.DMNTypeUtils;

public sealed interface MappedType permits MappedType.Value, MappedType.ListOf, MappedType.Unsupported {

  String LIST_OF = "list of ";

  String label();

  static MappedType of(DMNType type) {
    // KIE marks Any as a collection
    if (DMNTypeUtils.isFEELAny(type)) {
      return new Unsupported(type.getName());
    }
    if (type.isCollection()) {
      // a list whose item definition spells out the components has no base type: they are its own
      var element = type.getBaseType() == null ? new Unsupported(type.getName()) : of(type.getBaseType());
      return element instanceof Unsupported ? new Unsupported(LIST_OF + element.label()) : new ListOf(element);
    }
    if (type.isComposite()) {
      return new Unsupported(type.getName());
    }
    // the model can define its own type on a built-in one, e.g. tAmount on number
    if (!DMNTypeUtils.isFEELBuiltInType(type) && type.getBaseType() != null) {
      return of(type.getBaseType());
    }
    return DmnTypeExtension.ofDmn(type.getName()).<MappedType>map(Value::new)
        .orElseGet(() -> new Unsupported(type.getName()));
  }

  record Value(BuiltInType type) implements MappedType {

    @Override
    public String label() {
      return type.getName();
    }
  }

  record ListOf(MappedType element) implements MappedType {

    @Override
    public String label() {
      return LIST_OF + element.label();
    }
  }

  record Unsupported(String name) implements MappedType {

    @Override
    public String label() {
      return name;
    }
  }
}
