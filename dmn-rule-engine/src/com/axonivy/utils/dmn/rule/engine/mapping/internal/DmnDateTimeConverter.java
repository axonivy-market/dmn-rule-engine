package com.axonivy.utils.dmn.rule.engine.mapping.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.Temporal;
import java.util.Optional;
import java.util.function.Function;

import com.axonivy.utils.dmn.rule.engine.mapping.DmnType;

import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import ch.ivyteam.ivy.scripting.objects.Time;

/** Dates and times are ISO texts for the DMN engine, in the time zone of the Ivy Engine. */
public final class DmnDateTimeConverter {

  private DmnDateTimeConverter() {}

  public static Optional<Temporal> of(Object value) {
    return Optional.ofNullable(switch (value) {
      case Date date -> LocalDate.of(date.getYear(), date.getMonth(), date.getDay());
      case DateTime dateTime -> LocalDateTime.of(dateTime.getYear(), dateTime.getMonth(), dateTime.getDay(),
          dateTime.getHours(), dateTime.getMinutes(), dateTime.getSeconds());
      case Time time -> LocalTime.of(time.getHours(), time.getMinutes(), time.getSeconds());
      case java.util.Date date -> LocalDateTime.ofInstant(Instant.ofEpochMilli(date.getTime()), zone());
      case LocalDate date -> date;
      case LocalTime time -> time;
      case LocalDateTime dateTime -> dateTime;
      default -> null;
    });
  }

  public static Optional<Temporal> parse(String text) {
    if (text.contains("T")) {
      return parsed(text, LocalDateTime::parse).or(() -> parsed(text, DmnDateTimeConverter::zonedToLocal));
    }
    if (text.contains(":")) {
      return parsed(text, LocalTime::parse).or(() -> parsed(text, value -> OffsetTime.parse(value).toLocalTime()));
    }
    return parsed(text, LocalDate::parse);
  }

  public static Optional<String> toJson(Temporal value, DmnType type) {
    return switch (type) {
      case DATE -> date(value).map(DateTimeFormatter.ISO_LOCAL_DATE::format);
      case TIME -> time(value).map(DateTimeFormatter.ISO_LOCAL_TIME::format);
      case DATE_AND_TIME -> dateTime(value).map(DateTimeFormatter.ISO_LOCAL_DATE_TIME::format);
      default -> Optional.empty();
    };
  }

  public static Optional<Object> toField(Temporal value, Class<?> target) {
    if (target == Date.class) {
      return date(value).map(date -> new Date(date.getYear(), date.getMonthValue(), date.getDayOfMonth()));
    }
    if (target == DateTime.class) {
      return dateTime(value).map(dateTime -> new DateTime(dateTime.getYear(), dateTime.getMonthValue(),
          dateTime.getDayOfMonth(), dateTime.getHour(), dateTime.getMinute(), dateTime.getSecond()));
    }
    if (target == Time.class) {
      return time(value).map(time -> new Time(time.getHour(), time.getMinute(), time.getSecond()));
    }
    if (target == java.util.Date.class) {
      return dateTime(value).map(dateTime -> java.util.Date.from(dateTime.atZone(zone()).toInstant()));
    }
    if (target == LocalDate.class) {
      return date(value).map(Object.class::cast);
    }
    if (target == LocalTime.class) {
      return time(value).map(Object.class::cast);
    }
    if (target == LocalDateTime.class) {
      return dateTime(value).map(Object.class::cast);
    }
    return Optional.empty();
  }

  private static Optional<LocalDate> date(Temporal value) {
    return switch (value) {
      case LocalDate date -> Optional.of(date);
      case LocalDateTime dateTime -> Optional.of(dateTime.toLocalDate());
      default -> Optional.empty();
    };
  }

  private static Optional<LocalTime> time(Temporal value) {
    return switch (value) {
      case LocalTime time -> Optional.of(time);
      case LocalDateTime dateTime -> Optional.of(dateTime.toLocalTime());
      default -> Optional.empty();
    };
  }

  private static Optional<LocalDateTime> dateTime(Temporal value) {
    return switch (value) {
      case LocalDateTime dateTime -> Optional.of(dateTime);
      case LocalDate date -> Optional.of(date.atStartOfDay());
      default -> Optional.empty();
    };
  }

  private static LocalDateTime zonedToLocal(String text) {
    return ZonedDateTime.parse(text).withZoneSameInstant(zone()).toLocalDateTime();
  }

  private static Optional<Temporal> parsed(String text, Function<String, Temporal> parser) {
    try {
      return Optional.of(parser.apply(text));
    } catch (DateTimeParseException ex) {
      return Optional.empty();
    }
  }

  private static ZoneId zone() {
    return ZoneId.systemDefault();
  }
}
