package com.axonivy.utils.dmn.rule.engine.mapping;

import static com.axonivy.utils.dmn.rule.engine.mapping.MappedTypes.type;
import static com.axonivy.utils.dmn.rule.engine.mapping.MappedTypes.value;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.test.Segment;

import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import ch.ivyteam.ivy.scripting.objects.Time;

class TestDmnInputConverter {

  private static final String NAME = "order.value";
  private static final DmnInputConverter CONVERTER = new DmnInputConverter();

  @ParameterizedTest
  @MethodSource("values")
  void convert_followsTheTypeOfTheModel(Object data, DmnType type, Object dmnValue) {
    assertThat(CONVERTER.convert(NAME, data, value(type))).isEqualTo(dmnValue);
  }

  @ParameterizedTest
  @MethodSource("wrongValues")
  void convert_refusesAValueThatDoesNotFit(Object value, MappedType type, String message) {
    assertThatThrownBy(() -> CONVERTER.convert(NAME, value, type)).isInstanceOf(IllegalArgumentException.class)
        .hasMessage(message);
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
            "order.value: type string is expected, but the value has type java.lang.Integer."),
        argumentSet("a text for a date", "2026-01-05", value(DmnType.DATE),
            "order.value: type date is expected, but the value has type java.lang.String."),
        argumentSet("a date and time for a date", new java.util.Date(), value(DmnType.DATE),
            "order.value: type date is expected, but the value has type java.util.Date."),
        argumentSet("a date for a date and time", new Date(2026, 1, 5), value(DmnType.DATE_AND_TIME),
            "order.value: type date and time is expected, but the value has type " + Date.class.getName() + "."),
        argumentSet("an enum for a text", Segment.GOLD, value(DmnType.STRING),
            "order.value: type string is expected, but the value has type " + Segment.class.getName() + "."),
        argumentSet("a type that is not supported", "P1D", type("days and time duration"),
            "order.value: type days and time duration is unsupported."),
        argumentSet("no type", "P1D", type("Any"), "order.value: type Any is unsupported."));
  }
}
