package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import ch.ivyteam.ivy.scripting.objects.Time;

/** An input follows the type the model declares, a result the type of its field. */
public final class ValueConverter {

  private interface Errors {
    String UNSUPPORTED_FIELD = "the field has the type %s. Supported are String, Boolean, Number (Integer, Long, "
        + "Double, BigDecimal and the like), Date, Time, DateTime, java.util.Date, LocalDate, LocalTime and "
        + "LocalDateTime.";
    String UNSUPPORTED_TYPE = "the model declares the type %s, which is not supported";
    String MISMATCH = "the value '%s' (%s) cannot be converted to %s";
    String WRONG_TYPE = "the model declares a %s, but the value has the type %s";
  }

  private static final ZoneId ZONE = ZoneId.systemDefault();

  private ValueConverter() {}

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
    Object json = value instanceof java.util.Date date ? new DateTime(date) : value;
    if (DmnType.ofJava(json.getClass()).orElse(null) != type) {
      throw wrongType(type, value);
    }
    // all of them print as ISO texts, only a DateTime has a space instead of the T
    return type.isTemporal() ? json.toString().replace(' ', 'T') : json;
  }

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
    DmnType jsonType = type.isTemporal() ? DmnType.STRING : type;
    if (DmnType.ofJava(json.getClass()).orElse(null) != jsonType) {
      throw mismatch(json, target, null);
    }
    try {
      return switch (type) {
        case STRING, BOOLEAN -> json;
        case NUMBER -> toNumber((Number) json, target);
        case DATE -> toDate((String) json, target);
        case TIME -> toTime((String) json, target);
        case DATE_AND_TIME -> toDateTime((String) json, target);
      };
    } catch (ArithmeticException | DateTimeException ex) {
      throw mismatch(json, target, ex);
    }
  }

  private static Object toDate(String json, Class<?> type) {
    var date = LocalDate.parse(json);
    return type == Date.class ? new Date(date.getYear(), date.getMonthValue(), date.getDayOfMonth()) : date;
  }

  private static Object toTime(String json, Class<?> type) {
    var time = DateTimeFormatter.ISO_TIME.parse(json, LocalTime::from);
    return type == Time.class ? new Time(time.getHour(), time.getMinute(), time.getSecond()) : time;
  }

  private static Object toDateTime(String json, Class<?> type) {
    var moment = DateTimeFormatter.ISO_DATE_TIME.withZone(ZONE).parse(json, Instant::from);
    if (type == LocalDateTime.class) {
      return LocalDateTime.ofInstant(moment, ZONE);
    }
    var date = java.util.Date.from(moment);
    return type == DateTime.class ? new DateTime(date) : date;
  }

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

  /** For an Ivy Number field: a whole number stays whole. */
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

  private static IllegalArgumentException wrongType(DmnType declared, Object value) {
    return new IllegalArgumentException(
        Errors.WRONG_TYPE.formatted(declared.dmnName(), value.getClass().getTypeName()));
  }

  private static IllegalArgumentException unsupportedField(Type type) {
    return new IllegalArgumentException(Errors.UNSUPPORTED_FIELD.formatted(type.getTypeName()));
  }

  private static IllegalArgumentException mismatch(Object json, Type type, Exception cause) {
    var message = Errors.MISMATCH.formatted(json, json.getClass().getTypeName(), type.getTypeName());
    return new IllegalArgumentException(message, cause);
  }
}
