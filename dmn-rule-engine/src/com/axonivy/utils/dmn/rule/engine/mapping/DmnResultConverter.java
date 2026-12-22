package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Type;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

public final class DmnResultConverter implements DmnConverter<Type> {

  private static final ObjectMapper MAPPER = JsonMapper.shared();

  @Override
  public Object convert(String fieldName, Object dmnValue, Type target) {
    if (!isMapped(target)) {
      throw unsupportedType(fieldName, target.getTypeName());
    }
    try {
      return MAPPER.convertValue(dmnValue, MAPPER.constructType(target));
    } catch (JacksonException ex) {
      throw wrongValue(fieldName, dmnValue, target, ex);
    }
  }

  private static boolean isMapped(Type type) {
    return DmnTypeExtension.ofJava(type).isPresent();
  }
}
