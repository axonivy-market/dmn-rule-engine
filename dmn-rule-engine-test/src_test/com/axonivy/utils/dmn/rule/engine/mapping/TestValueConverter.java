package com.axonivy.utils.dmn.rule.engine.mapping;

import static com.axonivy.utils.dmn.rule.engine.mapping.MappedTypes.type;
import static com.axonivy.utils.dmn.rule.engine.mapping.MappedTypes.value;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.test.Segment;

import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import ch.ivyteam.ivy.scripting.objects.Duration;
import ch.ivyteam.ivy.scripting.objects.Time;

class TestValueConverter {

  @ParameterizedTest
  @MethodSource("values")
  void toJson_followsTheTypeOfTheModel(Object data, DmnType type, Object json) {
    assertThat(ValueConverter.toJson(data, value(type))).isEqualTo(json);
  }

  @ParameterizedTest
  @MethodSource("wrongValues")
  void toJson_refusesAValueThatDoesNotFit(Object value, MappedType type, String message) {
    assertThatThrownBy(() -> ValueConverter.toJson(value, type)).isInstanceOf(IllegalArgumentException.class)
        .hasMessage(message);
  }

  @ParameterizedTest
  @MethodSource("results")
  void fromJson_givesTheTypeOfTheField(Object json, Type field, Object value) {
    assertThat(ValueConverter.fromJson(json, field)).isEqualTo(value);
  }

  @ParameterizedTest
  @MethodSource("wrongResults")
  void fromJson_refusesAResultThatDoesNotFit(Object json, Type field, String message) {
    assertThatThrownBy(() -> ValueConverter.fromJson(json, field)).isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(message);
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> values() {
    var noon = java.util.Date.from(LocalDateTime.of(2026, 3, 1, 12, 0).atZone(ZoneId.systemDefault()).toInstant());
    return Stream.of(
        argumentSet("a text", "Gold", DmnType.STRING, "Gold"),
        argumentSet("a number", new BigDecimal("1.50"), DmnType.NUMBER, new BigDecimal("1.50")),
        argumentSet("a truth value", true, DmnType.BOOLEAN, true),
        argumentSet("no value", null, DmnType.DATE, null),
        argumentSet("a date", new Date(2026, 1, 5), DmnType.DATE, "2026-01-05"),
        argumentSet("a LocalDate", LocalDate.of(2026, 1, 5), DmnType.DATE, "2026-01-05"),
        argumentSet("a time", new Time(7, 5, 9), DmnType.TIME, "07:05:09"),
        argumentSet("a date and time", new DateTime(2026, 11, 14, 8, 15, 30), DmnType.DATE_AND_TIME,
            "2026-11-14T08:15:30"),
        argumentSet("in the time zone of the engine", noon, DmnType.DATE_AND_TIME, "2026-03-01T12:00:00"));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> wrongValues() {
    return Stream.of(
        argumentSet("a number for a text", 7, value(DmnType.STRING),
            "the model declares a string, but the value has the type java.lang.Integer"),
        argumentSet("a text for a date", "2026-01-05", value(DmnType.DATE),
            "the model declares a date, but the value has the type java.lang.String"),
        argumentSet("a date and time for a date", new java.util.Date(), value(DmnType.DATE),
            "the model declares a date, but the value has the type java.util.Date"),
        argumentSet("a date for a date and time", new Date(2026, 1, 5), value(DmnType.DATE_AND_TIME),
            "the model declares a date and time, but the value has the type " + Date.class.getName()),
        argumentSet("an enum for a text", Segment.GOLD, value(DmnType.STRING),
            "the model declares a string, but the value has the type " + Segment.class.getName()),
        argumentSet("a type that is not supported", "P1D", type("days and time duration"),
            "the model declares the type days and time duration, which is not supported"),
        argumentSet("no type", "P1D", type("Any"), "the model declares the type Any, which is not supported"));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> results() {
    var utc = ZonedDateTime.of(2026, 12, 24, 17, 30, 0, 0, ZoneOffset.UTC);
    return Stream.of(
        argumentSet("a text", "Gold", String.class, "Gold"),
        argumentSet("a truth value", true, Boolean.class, true),
        argumentSet("a whole number", new BigDecimal("3"), Integer.class, 3),
        argumentSet("a decimal", new BigDecimal("3.5"), Double.class, 3.5),
        argumentSet("a BigDecimal", 7, BigDecimal.class, new BigDecimal("7")),
        argumentSet("a whole Number of Ivy", new BigDecimal("3.0"), Number.class, 3),
        argumentSet("a decimal Number of Ivy", new BigDecimal("3.25"), Number.class, 3.25),
        argumentSet("no value", null, Integer.class, null),
        argumentSet("a date", "2026-12-24", Date.class, new Date(2026, 12, 24)),
        argumentSet("a LocalDate", "2026-12-24", LocalDate.class, LocalDate.of(2026, 12, 24)),
        argumentSet("a time", "18:30:00", Time.class, new Time(18, 30, 0)),
        argumentSet("a LocalTime", "18:30:00", LocalTime.class, LocalTime.of(18, 30)),
        argumentSet("a time with an offset", "18:30:00+02:00", LocalTime.class, LocalTime.of(18, 30)),
        argumentSet("a date and time", "2026-12-24T18:30:00", DateTime.class, new DateTime(2026, 12, 24, 18, 30, 0)),
        argumentSet("the same moment", "2026-12-24T17:30:00Z", java.util.Date.class,
            java.util.Date.from(utc.toInstant())),
        argumentSet("in the time zone of the engine", "2026-12-24T17:30:00+00:00", LocalDateTime.class,
            utc.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> wrongResults() {
    return Stream.of(
        argumentSet("a text for a number", "a lot", Integer.class,
            "the value 'a lot' (java.lang.String) cannot be converted to java.lang.Integer"),
        argumentSet("a decimal for a whole number", new BigDecimal("3.5"), Integer.class,
            "the value '3.5' (java.math.BigDecimal) cannot be converted to java.lang.Integer"),
        argumentSet("a number for a text", 7, String.class, "cannot be converted to java.lang.String"),
        argumentSet("a list for a number", List.of(1, 2), Integer.class, "cannot be converted to java.lang.Integer"),
        argumentSet("no ISO date", "soon", Date.class, "cannot be converted to " + Date.class.getName()),
        argumentSet("a number for a date", 7, Date.class, "cannot be converted to " + Date.class.getName()),
        argumentSet("a date and time for a date", "2026-12-24T18:30:00", Date.class,
            "cannot be converted to " + Date.class.getName()),
        argumentSet("a date for a date and time", "2026-12-24", DateTime.class,
            "cannot be converted to " + DateTime.class.getName()),
        argumentSet("a duration", null, Duration.class,
            "the field has the type " + Duration.class.getName() + ". Supported are String"),
        argumentSet("an enum", null, Segment.class, "the field has the type " + Segment.class.getName()),
        argumentSet("Object", null, Object.class, "the field has the type java.lang.Object."));
  }
}
