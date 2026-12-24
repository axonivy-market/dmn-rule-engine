package com.axonivy.utils.dmn.rule.engine.mapping;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.kie.dmn.api.core.DMNType;
import org.kie.dmn.feel.lang.types.BuiltInType;
import org.kie.dmn.typesafe.DMNTypeUtils;

public sealed interface MappedType
    permits MappedType.Value, MappedType.CompositeObject, MappedType.ListOf, MappedType.Unsupported {

  String LIST_OF = "list of ";
  String UNSUPPORTED_COMPONENT = "%s (%s: %s)";

  String name();

  static MappedType of(DMNType type) {
    return switch (type) {
      case DMNType any when DMNTypeUtils.isFEELAny(any) -> new Unsupported(any.getName());
      case DMNType list when list.isCollection() -> ofList(list);
      // KIE copies the components of a type that a component refers to, but not whether it is a list
      case DMNType alias when alias.getBaseType() != null -> of(alias.getBaseType());
      case DMNType composite when composite.isComposite() -> ofCompositeObject(composite);
      default -> ofBuiltIn(type.getName());
    };
  }

  private static MappedType ofList(DMNType list) {
    var element = list.getBaseType() == null ? ofCompositeObject(list) : of(list.getBaseType());
    return switch (element) {
      case Unsupported unsupported -> new Unsupported(LIST_OF + unsupported.name());
      default -> new ListOf(element);
    };
  }

  private static MappedType ofCompositeObject(DMNType type) {
    var components = new LinkedHashMap<String, MappedType>();
    for (var field : type.getFields().entrySet()) {
      MappedType component = of(field.getValue());
      if (component instanceof Unsupported unsupported) {
        return new Unsupported(UNSUPPORTED_COMPONENT.formatted(type.getName(), field.getKey(), unsupported.name()));
      }
      components.put(field.getKey(), component);
    }
    return new CompositeObject(type.getName(), Collections.unmodifiableMap(components));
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

  record CompositeObject(String name, Map<String, MappedType> components) implements MappedType {}

  record ListOf(MappedType element) implements MappedType {

    @Override
    public String name() {
      return LIST_OF + element.name();
    }
  }

  record Unsupported(String name) implements MappedType {}
}
