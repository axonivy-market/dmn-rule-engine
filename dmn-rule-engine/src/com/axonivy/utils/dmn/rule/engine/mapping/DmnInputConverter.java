package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Array;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.kie.dmn.feel.lang.types.BuiltInType;

import ch.ivyteam.ivy.scripting.objects.CompositeObject;

public final class DmnInputConverter implements DmnConverter<MappedType> {

  @Override
  public Object convert(String inputName, Object value, MappedType type) {
    if (value == null && !(type instanceof MappedType.Unsupported)) {
      return null;
    }
    return switch (type) {
      case MappedType.Value simple -> simpleToDmnValue(inputName, value, simple.type());
      case MappedType.CompositeObject composite -> compositeObjectToDmnValue(inputName, value, composite);
      case MappedType.ListOf list -> listToDmnValue(inputName, value, list);
      case MappedType.Unsupported unsupported -> throw unsupportedType(inputName, unsupported.name());
    };
  }

  private Object simpleToDmnValue(String name, Object value, BuiltInType type) {
    if (DmnTypes.ofJava(javaType(value)).orElse(null) != type) {
      throw wrongType(name, type.getName(), value);
    }
    return DmnTypes.isTemporal(type) ? DmnTemporals.toIsoText(value) : value;
  }

  private static Class<?> javaType(Object value) {
    return value instanceof java.util.Date ? java.util.Date.class : value.getClass();
  }

  private Map<String, Object> compositeObjectToDmnValue(String name, Object value,
      MappedType.CompositeObject composite) {
    if (!(value instanceof CompositeObject data)) {
      throw wrongType(name, composite.name(), value);
    }
    var dmnValue = new HashMap<String, Object>();
    composite.components().forEach((component, type) -> dmnValue.put(component,
        convert(componentName(name, component), read(name, data, component), type)));
    return dmnValue;
  }

  private Object read(String name, CompositeObject data, String component) {
    try {
      return data.get(component);
    } catch (NoSuchFieldException ex) {
      throw noField(name, data.getClass(), component);
    }
  }

  private List<Object> listToDmnValue(String name, Object value, MappedType.ListOf list) {
    List<?> items = switch (value) {
      case List<?> values -> values;
      case Object array when array.getClass().isArray() ->
        IntStream.range(0, Array.getLength(array)).mapToObj(index -> Array.get(array, index)).toList();
      default -> throw wrongType(name, list.name(), value);
    };
    return IntStream.range(0, items.size())
        .mapToObj(index -> convert(itemName(name, index), items.get(index), list.element()))
        .toList();
  }
}
