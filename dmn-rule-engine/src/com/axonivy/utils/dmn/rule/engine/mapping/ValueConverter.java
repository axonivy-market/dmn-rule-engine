package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.temporal.Temporal;
import java.util.Optional;

import com.axonivy.utils.dmn.rule.engine.mapping.internal.DmnDateTimeConverter;

/**
 * Between process data and the JSON values of the DMN engine. An input follows the type the model declares. A result
 * follows the type of its field.
 */
public final class ValueConverter {

  private interface Errors {
    String UNSUPPORTED_FIELD = "the field has the type %s. Supported are String, Boolean, Number (Integer, Long, "
        + "Double, BigDecimal and the like), Date, Time, DateTime, java.util.Date, LocalDate, LocalTime and "
        + "LocalDateTime.";
    String UNSUPPORTED_TYPE = "the model declares the type %s, which is not supported";
    String MISMATCH = "the value '%s' (%s) cannot be converted to %s";
    String WRONG_TYPE = "the model declares a %s, but the value has the type %s";
  }

  private ValueConverter() {}

  /**
   * @param type the type the model declares for the value
   * @return a String, a Number, a Boolean, an ISO text for a date or a time, or null
   * @throws IllegalArgumentException if the type is not supported, or the value does not fit it
   */
  public static Object toJson(Object value, MappedType type) {
    if (value == null) {
      return null;
    }
    return switch (type) {
      case MappedType.Value simple -> valueToJson(value, simple.type());
      case MappedType.Unsupported _ -> throw new IllegalArgumentException(
          Errors.UNSUPPORTED_TYPE.formatted(type.label()));
    };
  }

  private static Object valueToJson(Object value, DmnType type) {
    if (type.isTemporal()) {
      return DmnDateTimeConverter.of(value)
          .flatMap(temporal -> DmnDateTimeConverter.toJson(temporal, type))
          .orElseThrow(() -> wrongType(type, value));
    }
    if (DmnType.ofJava(value.getClass()).orElse(null) != type) {
      throw wrongType(type, value);
    }
    return value;
  }

  /**
   * @param target the type of the field that takes the value
   * @return null for no value
   * @throws IllegalArgumentException if the type of the field is not supported, or the value does not fit it
   */
  public static Object fromJson(Object json, Type target) {
    Optional<DmnType> type = DmnType.ofJava(target);
    if (type.isEmpty() || !(target instanceof Class<?> field)) {
      throw unsupportedField(target);
    }
    return valueFromJson(json, type.get(), field);
  }

  private static Object valueFromJson(Object json, DmnType type, Class<?> target) {
    if (json == null) {
      return null;
    }
    if (type.isTemporal()) {
      Optional<Temporal> temporal = json instanceof String text
          ? DmnDateTimeConverter.parse(text)
          : Optional.empty();
      return temporal.flatMap(value -> DmnDateTimeConverter.toField(value, target))
          .orElseThrow(() -> mismatch(json, target, null));
    }
    if (DmnType.ofJava(json.getClass()).orElse(null) != type) {
      throw mismatch(json, target, null);
    }
    try {
      return type == DmnType.NUMBER ? toNumber((Number) json, target) : json;
    } catch (ArithmeticException ex) {
      throw mismatch(json, target, ex);
    }
  }

  /** @throws ArithmeticException if the number has decimals or is too large for a whole number type */
  private static Object toNumber(Number json, Class<?> type) {
    BigDecimal number = json instanceof BigDecimal decimal ? decimal : new BigDecimal(json.toString());
    if (type == Integer.class || type == int.class) {
      return number.intValueExact();
    }
    if (type == Long.class || type == long.class) {
      return number.longValueExact();
    }
    if (type == Double.class || type == double.class) {
      return number.doubleValue();
    }
    if (type == Float.class || type == float.class) {
      return number.floatValue();
    }
    if (type == Short.class || type == short.class) {
      return number.shortValueExact();
    }
    if (type == Byte.class || type == byte.class) {
      return number.byteValueExact();
    }
    if (type == BigInteger.class) {
      return number.toBigIntegerExact();
    }
    if (type == BigDecimal.class) {
      return number;
    }
    return wholeOrDecimal(number);
  }

  /** For an Ivy field of the type Number: a whole number stays whole. */
  private static Number wholeOrDecimal(BigDecimal number) {
    if (number.stripTrailingZeros().scale() > 0) {
      return number.doubleValue();
    }
    try {
      return number.intValueExact();
    } catch (ArithmeticException tooLarge) {
      try {
        return number.longValueExact();
      } catch (ArithmeticException evenLarger) {
        return number;
      }
    }
  }

  private static String simpleName(Type type) {
    return type instanceof Class<?> raw ? raw.getSimpleName() : type.getTypeName();
  }

  private static IllegalArgumentException wrongType(DmnType declared, Object value) {
    return new IllegalArgumentException(
        Errors.WRONG_TYPE.formatted(declared.dmnName(), value.getClass().getSimpleName()));
  }

  private static IllegalArgumentException unsupportedField(Type type) {
    return new IllegalArgumentException(Errors.UNSUPPORTED_FIELD.formatted(simpleName(type)));
  }

  private static IllegalArgumentException mismatch(Object json, Type type, Exception cause) {
    var message = Errors.MISMATCH.formatted(json, json.getClass().getSimpleName(), simpleName(type));
    return new IllegalArgumentException(message, cause);
  }
}
