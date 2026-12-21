package com.axonivy.utils.dmn.rule.engine.utils;

import java.lang.reflect.Type;

public final class TypeUtils {

  private TypeUtils() {}

  /** @return e.g. List for List&lt;String&gt;; Object for a type without a class */
  public static Class<?> rawType(Type type) {
    Class<?> raw = type == null ? null : org.apache.commons.lang3.reflect.TypeUtils.getRawType(type, null);
    return raw == null ? Object.class : raw;
  }
}
