package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.kie.dmn.feel.lang.types.BuiltInType;

public final class DmnInputConverter implements DmnConverter<MappedType> {

  @Override
  public Object convert(String inputName, Object value, MappedType type) {
    if (value == null) {
      return null;
    }
    return switch (type) {
      case MappedType.Value simple -> simpleToDmnValue(inputName, value, simple.type());
      case MappedType.ListOf list -> listToDmnValue(inputName, value, list);
      case MappedType.Unsupported unsupported -> throw unsupportedType(inputName, unsupported.name());
    };
  }

  private Object simpleToDmnValue(String name, Object value, BuiltInType type) {
    if (DmnTypeExtension.ofJava(value.getClass()).orElse(null) != type) {
      throw wrongType(name, type.getName(), value);
    }
    return DmnTypeExtension.isTemporal(type) ? value.toString() : value;
  }

  private List<Object> listToDmnValue(String name, Object value, MappedType.ListOf list) {
    List<Object> items = items(value).orElseThrow(() -> wrongType(name, list.label(), value));
    var dmnValues = new ArrayList<Object>();
    for (int index = 0; index < items.size(); index++) {
      dmnValues.add(convert(name + "[" + index + "]", items.get(index), list.element()));
    }
    return dmnValues;
  }

  private static Optional<List<Object>> items(Object value) {
    if (value.getClass().isArray()) {
      var items = new ArrayList<Object>();
      for (int index = 0; index < Array.getLength(value); index++) {
        items.add(Array.get(value, index));
      }
      return Optional.of(items);
    }
    return value instanceof Collection<?> collection ? Optional.of(new ArrayList<>(collection)) : Optional.empty();
  }
}
