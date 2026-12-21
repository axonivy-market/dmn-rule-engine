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
import java.util.Map;
import java.util.function.Function;

import org.apache.commons.lang3.ClassUtils;
import org.apache.commons.lang3.time.DateFormatUtils;

import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import ch.ivyteam.ivy.scripting.objects.Time;

/** An input follows the type the model declares, a result the type of its field. */
public final class ValueConverter {

  private interface Errors {
    String UNSUPPORTED_TYPE = "%s: type %s is unsupported.";
    String WRONG_TYPE = "%s: type %s is expected, but the value has type %s.";
    String WRONG_VALUE = "%s: value '%s' of type %s does not fit type %s.";
  }

  private static final ZoneId ZONE = ZoneId.systemDefault();

  private static final Map<Class<?>, Function<BigDecimal, Number>> NUMBERS = Map.of(
      Integer.class, BigDecimal::intValueExact,
      Long.class, BigDecimal::longValueExact,
      Short.class, BigDecimal::shortValueExact,
      Byte.class, BigDecimal::byteValueExact,
      BigInteger.class, BigDecimal::toBigIntegerExact,
      Double.class, BigDecimal::doubleValue,
      Float.class, BigDecimal::floatValue,
      BigDecimal.class, number -> number,
      Number.class, number -> number);

  private ValueConverter() {}

  public static Object toDmnValue(String inputName, Object value, MappedType type) {
    if (value == null) {
      return null;
    }
    return switch (type) {
      case MappedType.Value simple -> simpleToDmnValue(inputName, value, simple.type());
      case MappedType.Unsupported unsupported -> throw unsupportedType(inputName, unsupported.name());
    };
  }

  private static Object simpleToDmnValue(String name, Object value, DmnType type) {
    Object dmnValue = switch (value) {
      case java.util.Date date -> new DateTime(date);
      default -> value;
    };
    if (DmnType.ofJava(dmnValue.getClass()).orElse(null) != type) {
      throw wrongType(name, type, value);
    }
    return switch (dmnValue) {
      case DateTime dateTime -> DateFormatUtils.ISO_8601_EXTENDED_DATETIME_FORMAT.format(dateTime.toJavaDate());
      default -> type.isTemporal() ? dmnValue.toString() : dmnValue;
    };
  }

  public static Object fromDmnValue(String fieldName, Object dmnValue, Type target) {
    DmnType type = DmnType.ofJava(target).orElseThrow(() -> unsupportedType(fieldName, target.getTypeName()));
    return simpleFromDmnValue(fieldName, dmnValue, type, (Class<?>) target);
  }

  private static Object simpleFromDmnValue(String name, Object dmnValue, DmnType type, Class<?> target) {
    if (dmnValue == null) {
      return null;
    }
    DmnType dmnValueType = type.isTemporal() ? DmnType.STRING : type;
    if (DmnType.ofJava(dmnValue.getClass()).orElse(null) != dmnValueType) {
      throw wrongValue(name, dmnValue, target, null);
    }
    try {
      return switch (type) {
        case STRING, BOOLEAN -> dmnValue;
        case NUMBER -> toNumber((Number) dmnValue, target);
        case DATE -> toDate((String) dmnValue, target);
        case TIME -> toTime((String) dmnValue, target);
        case DATE_AND_TIME -> toDateTime((String) dmnValue, target);
      };
    } catch (ArithmeticException | DateTimeException ex) {
      throw wrongValue(name, dmnValue, target, ex);
    }
  }

  private static Object toDate(String text, Class<?> type) {
    var date = LocalDate.parse(text);
    return type == Date.class ? new Date(date.getYear(), date.getMonthValue(), date.getDayOfMonth()) : date;
  }

  private static Object toTime(String text, Class<?> type) {
    var time = DateTimeFormatter.ISO_TIME.parse(text, LocalTime::from);
    return type == Time.class ? new Time(time.getHour(), time.getMinute(), time.getSecond()) : time;
  }

  private static Object toDateTime(String text, Class<?> type) {
    var moment = DateTimeFormatter.ISO_DATE_TIME.withZone(ZONE).parse(text, Instant::from);
    if (type == LocalDateTime.class) {
      return LocalDateTime.ofInstant(moment, ZONE);
    }
    var date = java.util.Date.from(moment);
    return type == DateTime.class ? new DateTime(date) : date;
  }

  private static Object toNumber(Number number, Class<?> type) {
    return NUMBERS.get(ClassUtils.primitiveToWrapper(type)).apply(new BigDecimal(number.toString()));
  }

  private static IllegalArgumentException unsupportedType(String name, String type) {
    return new IllegalArgumentException(Errors.UNSUPPORTED_TYPE.formatted(name, type));
  }

  private static IllegalArgumentException wrongType(String name, DmnType expected, Object value) {
    return new IllegalArgumentException(
        Errors.WRONG_TYPE.formatted(name, expected.dmnName(), value.getClass().getTypeName()));
  }

  private static IllegalArgumentException wrongValue(String name, Object dmnValue, Type type, Exception cause) {
    var message = Errors.WRONG_VALUE.formatted(name, dmnValue, dmnValue.getClass().getTypeName(), type.getTypeName());
    return new IllegalArgumentException(message, cause);
  }
}
