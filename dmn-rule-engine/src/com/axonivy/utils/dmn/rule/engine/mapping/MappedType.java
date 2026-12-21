package com.axonivy.utils.dmn.rule.engine.mapping;

import org.kie.dmn.api.core.DMNType;
import org.kie.dmn.feel.lang.types.BuiltInType;
import org.kie.dmn.typesafe.DMNTypeUtils;

public sealed interface MappedType permits MappedType.Value, MappedType.ListOf, MappedType.Unsupported {

  String LIST_OF = "list of ";

  String name();

  static MappedType of(DMNType type) {
    return switch (type) {
      case DMNType any when DMNTypeUtils.isFEELAny(any) -> new Unsupported(any.getName());
      case DMNType list when list.isCollection() -> ofList(list);
      case DMNType structure when structure.isComposite() -> new Unsupported(structure.getName());
      case DMNType alias when alias.getBaseType() != null -> of(alias.getBaseType());
      default -> ofBuiltIn(type.getName());
    };
  }

  private static MappedType ofList(DMNType list) {
    var element = list.getBaseType() == null ? new Unsupported(list.getName()) : of(list.getBaseType());
    return switch (element) {
      case Unsupported unsupported -> new Unsupported(LIST_OF + unsupported.name());
      default -> new ListOf(element);
    };
  }

  private static MappedType ofBuiltIn(String name) {
    return DmnTypeExtension.ofDmn(name).<MappedType>map(Value::new).orElseGet(() -> new Unsupported(name));
  }

  record Value(BuiltInType type) implements MappedType {

    @Override
    public String name() {
      return type.getName();
    }
  }

  record ListOf(MappedType element) implements MappedType {

    @Override
    public String name() {
      return LIST_OF + element.name();
    }
  }

  record Unsupported(String name) implements MappedType {}
}
