package com.axonivy.utils.dmn.rule.engine.mapping;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.kie.dmn.api.core.DMNType;
import org.kie.dmn.feel.lang.types.BuiltInType;
import org.kie.dmn.typesafe.DMNTypeUtils;

public sealed interface MappedType
    permits MappedType.Value, MappedType.CompositeObject, MappedType.ListOf, MappedType.Unsupported {

  String LIST_OF = "list of ";
  String CONTAINS_ITSELF = "%s contains itself";
  String UNSUPPORTED_COMPONENT = "%s (%s: %s)";

  String name();

  static MappedType of(DMNType type) {
    return of(type, Collections.newSetFromMap(new IdentityHashMap<>()));
  }

  private static MappedType of(DMNType type, Set<DMNType> parents) {
    return switch (type) {
      case DMNType any when DMNTypeUtils.isFEELAny(any) -> new Unsupported(any.getName());
      case DMNType list when list.isCollection() -> ofList(list, parents);
      case DMNType composite when composite.isComposite() -> ofCompositeObject(composite, parents);
      case DMNType alias when alias.getBaseType() != null -> of(alias.getBaseType(), parents);
      default -> ofBuiltIn(type.getName());
    };
  }

  private static MappedType ofList(DMNType list, Set<DMNType> parents) {
    var element = list.getBaseType() == null ? ofCompositeObject(list, parents) : of(list.getBaseType(), parents);
    return switch (element) {
      case Unsupported unsupported -> new Unsupported(LIST_OF + unsupported.name());
      default -> new ListOf(element);
    };
  }

  private static MappedType ofCompositeObject(DMNType type, Set<DMNType> parents) {
    if (!parents.add(type)) {
      return new Unsupported(CONTAINS_ITSELF.formatted(type.getName()));
    }
    var components = new LinkedHashMap<String, MappedType>();
    type.getFields().forEach((name, component) -> components.put(name, of(component, parents)));
    parents.remove(type);
    return components.entrySet().stream()
        .filter(component -> component.getValue() instanceof Unsupported)
        .findFirst()
        .<MappedType>map(component -> new Unsupported(
            UNSUPPORTED_COMPONENT.formatted(type.getName(), component.getKey(), component.getValue().name())))
        .orElseGet(() -> new CompositeObject(type.getName(), Collections.unmodifiableMap(components)));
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
