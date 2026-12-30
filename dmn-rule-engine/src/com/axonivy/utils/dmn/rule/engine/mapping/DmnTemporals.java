package com.axonivy.utils.dmn.rule.engine.mapping;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.Temporal;
import java.util.function.Function;

import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import ch.ivyteam.ivy.scripting.objects.Time;
import ch.ivyteam.ivy.scripting.objects.util.IvyDefaultValues;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.deser.std.StdDeserializer;
import tools.jackson.databind.module.SimpleModule;

final class DmnTemporals {

  private DmnTemporals() {}

  static String toIsoText(Object value) {
    return isSet(value) ? toJavaTime(value).toString() : null;
  }

  static JacksonModule jacksonModule() {
    var module = new SimpleModule("DmnTemporals");
    add(module, LocalDate.class, LocalDate::parse);
    add(module, Date.class, text -> toIvyDate(LocalDate.parse(text)));
    add(module, LocalTime.class, DmnTemporals::parseTime);
    add(module, Time.class, text -> toIvyTime(parseTime(text)));
    add(module, LocalDateTime.class, DmnTemporals::parseDateTime);
    add(module, DateTime.class, text -> toIvyDateTime(parseDateTime(text)));
    add(module, java.util.Date.class, text -> toJavaDate(parseDateTime(text)));
    return module;
  }

  private static boolean isSet(Object value) {
    return switch (value) {
      case Date date -> !date.equals(Date.UNINITIALIZED_DATE);
      case DateTime dateTime -> !dateTime.equals(DateTime.UNINITIALIZED_DATE_TIME);
      default -> !IvyDefaultValues.isDefaultObject(value);
    };
  }

  private static Temporal toJavaTime(Object value) {
    return switch (value) {
      case Date date -> toLocalDate(date);
      case Time time -> toLocalTime(time);
      case DateTime dateTime ->
        LocalDateTime.of(toLocalDate(dateTime.getDate()), toLocalTime(dateTime.getTime()));
      case java.util.Date date -> LocalDateTime.ofInstant(Instant.ofEpochMilli(date.getTime()), ZoneId.systemDefault());
      default -> (Temporal) value;
    };
  }

  private static LocalDate toLocalDate(Date date) {
    return LocalDate.of(date.getYear(), date.getMonth(), date.getDay());
  }

  private static LocalTime toLocalTime(Time time) {
    return LocalTime.of(time.getHours(), time.getMinutes(), time.getSeconds());
  }

  private static LocalTime parseTime(String text) {
    return LocalTime.parse(text, DateTimeFormatter.ISO_TIME);
  }

  private static LocalDateTime parseDateTime(String text) {
    var dateTime = DateTimeFormatter.ISO_DATE_TIME.parseBest(text, ZonedDateTime::from, LocalDateTime::from);
    return dateTime instanceof ZonedDateTime zoned
        ? zoned.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
        : LocalDateTime.from(dateTime);
  }

  private static Date toIvyDate(LocalDate date) {
    return new Date(date.getYear(), date.getMonthValue(), date.getDayOfMonth());
  }

  private static Time toIvyTime(LocalTime time) {
    return new Time(time.getHour(), time.getMinute(), time.getSecond());
  }

  private static DateTime toIvyDateTime(LocalDateTime dateTime) {
    return new DateTime(toIvyDate(dateTime.toLocalDate()), toIvyTime(dateTime.toLocalTime()));
  }

  private static java.util.Date toJavaDate(LocalDateTime dateTime) {
    return java.util.Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
  }

  private static <T> void add(SimpleModule module, Class<T> type, Function<String, T> parser) {
    module.addDeserializer(type, new IsoTextDeserializer<>(type, parser));
  }

  private static final class IsoTextDeserializer<T> extends StdDeserializer<T> {

    private final Class<T> type;
    private final Function<String, T> parser;

    IsoTextDeserializer(Class<T> type, Function<String, T> parser) {
      super(type);
      this.type = type;
      this.parser = parser;
    }

    @Override
    public T deserialize(JsonParser json, DeserializationContext context) {
      if (!json.hasToken(JsonToken.VALUE_STRING)) {
        return type.cast(context.handleUnexpectedToken(type, json));
      }
      var text = json.getString();
      try {
        return parser.apply(text);
      } catch (DateTimeException ex) {
        throw context.weirdStringException(text, type, ex.getMessage());
      }
    }
  }
}
