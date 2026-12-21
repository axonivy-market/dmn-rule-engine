package com.axonivy.utils.dmn.rule.engine.mapping;

public final class DmnInputConverter implements DmnConverter<MappedType> {

  @Override
  public Object convert(String inputName, Object value, MappedType type) {
    if (value == null) {
      return null;
    }
    return switch (type) {
      case MappedType.Value simple -> simpleToDmnValue(inputName, value, simple.type());
      case MappedType.Unsupported unsupported -> throw unsupportedType(inputName, unsupported.name());
    };
  }

  private Object simpleToDmnValue(String name, Object value, DmnType type) {
    if (DmnType.ofJava(value.getClass()).orElse(null) != type) {
      throw wrongType(name, type.dmnName(), value);
    }
    return type.isTemporal() ? value.toString() : value;
  }
}
