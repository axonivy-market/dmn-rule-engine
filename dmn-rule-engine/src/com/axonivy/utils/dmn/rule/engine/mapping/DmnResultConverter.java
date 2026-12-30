package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Optional;

import org.apache.commons.lang3.reflect.TypeUtils;

import ch.ivyteam.ivy.scripting.objects.CompositeObject;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

public final class DmnResultConverter implements DmnConverter<Type> {

  private static final ObjectMapper MAPPER = JsonMapper.builder()
      .addModule(DmnTemporals.jacksonModule())
      .build();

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
    if (isList(type)) {
      boolean creatable = isIvyList(type) || rawType(type).isAssignableFrom(ArrayList.class);
      return creatable && isMapped(elementType(type));
    }
    return DmnTypes.ofJava(type).isPresent() || isDataClass(type);
  }

  private static boolean isList(Type type) {
    return TypeUtils.isAssignable(type, Collection.class);
  }

  private static boolean isIvyList(Type type) {
    return rawType(type) == ch.ivyteam.ivy.scripting.objects.List.class;
  }

  private static boolean isDataClass(Type type) {
    Class<?> dataClass = rawType(type);
    return CompositeObject.class.isAssignableFrom(dataClass) && !Modifier.isAbstract(dataClass.getModifiers());
  }

  private static Type elementType(Type list) {
    return list instanceof ParameterizedType parameterized ? parameterized.getActualTypeArguments()[0] : Object.class;
  }

  private static Class<?> rawType(Type type) {
    return Optional.<Class<?>>ofNullable(TypeUtils.getRawType(type, null)).orElse(Object.class);
  }
}
