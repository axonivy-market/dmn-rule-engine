package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.Map;
import java.util.function.Function;

import org.apache.commons.lang3.ClassUtils;
import org.kie.dmn.feel.lang.types.BuiltInType;

public final class DmnResultConverter implements DmnConverter<Type> {

  private static final Map<Class<?>, Function<BigDecimal, Number>> NUMBER_CONVERSIONS = Map.of(
      Integer.class, BigDecimal::intValueExact,
      Long.class, BigDecimal::longValueExact,
      Short.class, BigDecimal::shortValueExact,
      Byte.class, BigDecimal::byteValueExact,
      BigInteger.class, BigDecimal::toBigIntegerExact,
      Double.class, BigDecimal::doubleValue,
      Float.class, BigDecimal::floatValue,
      BigDecimal.class, number -> number,
      Number.class, number -> number);

  @Override
  public Object convert(String fieldName, Object dmnValue, Type target) {
    BuiltInType type = DmnTypeExtension.ofJava(target)
        .orElseThrow(() -> unsupportedType(fieldName, target.getTypeName()));
    return simpleFromDmnValue(fieldName, dmnValue, type, (Class<?>) target);
  }

  private Object simpleFromDmnValue(String name, Object dmnValue, BuiltInType type, Class<?> target) {
    if (dmnValue == null) {
      return null;
    }
    BuiltInType dmnValueType = DmnTypeExtension.isTemporal(type) ? BuiltInType.STRING : type;
    if (DmnTypeExtension.ofJava(dmnValue.getClass()).orElse(null) != dmnValueType) {
      throw wrongValue(name, dmnValue, target, null);
    }
    String text = dmnValue.toString();
    try {
      return switch (type) {
        case STRING, BOOLEAN -> dmnValue;
        case NUMBER -> toNumber(name, text, target);
        case DATE -> LocalDate.parse(text);
        case TIME -> LocalTime.parse(text, DateTimeFormatter.ISO_TIME);
        case DATE_TIME -> toDateTime(text);
        default -> throw unsupportedType(name, target.getTypeName());
      };
    } catch (ArithmeticException | DateTimeException ex) {
      throw wrongValue(name, dmnValue, target, ex);
    }
  }

  private static LocalDateTime toDateTime(String text) {
    return switch (DateTimeFormatter.ISO_DATE_TIME.parseBest(text, ZonedDateTime::from, LocalDateTime::from)) {
      case ZonedDateTime zoned -> zoned.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
      case TemporalAccessor local -> LocalDateTime.from(local);
    };
  }

  private Object toNumber(String name, String text, Class<?> type) {
    var conversion = NUMBER_CONVERSIONS.get(ClassUtils.primitiveToWrapper(type));
    if (conversion == null) {
      throw unsupportedType(name, type.getTypeName());
    }
    return conversion.apply(new BigDecimal(text));
  }
}
