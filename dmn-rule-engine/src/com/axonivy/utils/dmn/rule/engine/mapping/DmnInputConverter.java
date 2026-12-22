package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.kie.dmn.feel.lang.types.BuiltInType;

public final class DmnInputConverter implements DmnConverter<MappedType> {

  @Override
  public Object convert(String inputName, Object value, MappedType type) {
    if (value == null && !(type instanceof MappedType.Unsupported)) {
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
    List<?> items = switch (value) {
      case List<?> values -> values;
      case Object array when array.getClass().isArray() ->
        IntStream.range(0, Array.getLength(array)).mapToObj(index -> Array.get(array, index)).toList();
      default -> throw wrongType(name, list.label(), value);
    };
    var dmnValues = new ArrayList<Object>();
    for (int index = 0; index < items.size(); index++) {
      dmnValues.add(convert(name + "[" + index + "]", items.get(index), list.element()));
    }
    return dmnValues;
  }
}
