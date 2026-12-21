package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Type;

public interface DmnConverter<T> {

  String UNSUPPORTED_TYPE = "%s: type %s is unsupported.";
  String WRONG_TYPE = "%s: type %s is expected, but the value has type %s.";
  String WRONG_VALUE = "%s: value '%s' of type %s does not fit type %s.";

  Object convert(String name, Object value, T type);

  default String itemName(String name, int index) {
    return "%s[%d]".formatted(name, index);
  }

  default IllegalArgumentException unsupportedType(String name, String type) {
    return new IllegalArgumentException(UNSUPPORTED_TYPE.formatted(name, type));
  }

  default IllegalArgumentException wrongType(String name, String expected, Object value) {
    return new IllegalArgumentException(WRONG_TYPE.formatted(name, expected, value.getClass().getTypeName()));
  }

  default IllegalArgumentException wrongValue(String name, Object dmnValue, Type type, Exception cause) {
    var message = WRONG_VALUE.formatted(name, dmnValue, dmnValue.getClass().getTypeName(), type.getTypeName());
    return new IllegalArgumentException(message, cause);
  }
}
