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

import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import ch.ivyteam.ivy.scripting.objects.Time;

public final class DmnResultConverter implements DmnConverter<Type> {

  private static final ZoneId ZONE = ZoneId.systemDefault();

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
    DmnType type = DmnType.ofJava(target).orElseThrow(() -> unsupportedType(fieldName, target.getTypeName()));
    return simpleFromDmnValue(fieldName, dmnValue, type, (Class<?>) target);
  }

  private Object simpleFromDmnValue(String name, Object dmnValue, DmnType type, Class<?> target) {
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
    return NUMBER_CONVERSIONS.get(ClassUtils.primitiveToWrapper(type)).apply(new BigDecimal(number.toString()));
  }
}
