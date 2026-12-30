package com.axonivy.utils.dmn.rule.engine.mapping;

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
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import org.apache.commons.lang3.reflect.TypeUtils;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.test.Address;
import com.axonivy.utils.dmn.rule.engine.test.Dates;
import com.axonivy.utils.dmn.rule.engine.test.Recommendation;
import com.axonivy.utils.dmn.rule.engine.test.Segment;
import com.axonivy.utils.dmn.rule.engine.test.TestData;

import ch.ivyteam.ivy.scripting.objects.CompositeObject;
import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import ch.ivyteam.ivy.scripting.objects.Duration;
import ch.ivyteam.ivy.scripting.objects.Time;

class TestDmnResultConverter {

  private static final String NAME = "order.value";
  private static final DmnResultConverter CONVERTER = new DmnResultConverter();

  @ParameterizedTest
  @MethodSource("results")
  void convert_givesTheTypeOfTheField(Object dmnValue, Type field, Object value) {
    assertThat(CONVERTER.convert(NAME, dmnValue, field)).isEqualTo(value);
  }

  @Test
  void convert_ofACompositeObject_fillsANewObjectOfTheDataClass() {
    var dmnValue = Map.of("product", "Gold offer", "score", new BigDecimal("2.5"), "validUntil", "2027-01-31");

    var recommendation = (Recommendation) CONVERTER.convert(NAME, dmnValue, Recommendation.class);

    assertThat(recommendation.getProduct()).isEqualTo("Gold offer");
    assertThat(recommendation.getScore()).isEqualTo(2.5);
    assertThat(recommendation.getValidUntil()).isEqualTo(LocalDate.of(2027, 1, 31));
    assertThat(CONVERTER.convert(NAME, null, Recommendation.class)).isNull();
  }

  @Test
  @SuppressWarnings("unchecked")
  void convert_ofAList_fillsTheListOfTheField() throws NoSuchMethodException {
    Object labels = CONVERTER.convert(NAME, List.of("a", "b"), field("Labels"));
    Object positions = CONVERTER.convert(NAME, List.of(Map.of("city", "Bern")), field("Positions"));

    assertThat(labels).isInstanceOf(ch.ivyteam.ivy.scripting.objects.List.class);
    assertThat((List<String>) labels).containsExactly("a", "b");
    assertThat((List<Address>) positions).singleElement().extracting(Address::getCity).isEqualTo("Bern");
  }

  @Test
  void convert_ofDatesInACompositeObjectAndAList_fillsTheirFields() {
    var dmnValue = new HashMap<String, Object>(Map.of("date", "2026-12-24", "time", "18:30:00",
        "dateTime", "2026-12-24T18:30:00", "javaDate", "2026-12-24T18:30:00"));
    dmnValue.put("dateList", Arrays.asList("2026-12-24", null));

    var dates = (Dates) CONVERTER.convert(NAME, dmnValue, Dates.class);

    assertThat(dates.getDate()).isEqualTo(new Date(2026, 12, 24));
    assertThat(dates.getTime()).isEqualTo(new Time(18, 30, 0));
    assertThat(dates.getDateTime()).isEqualTo(new DateTime(2026, 12, 24, 18, 30, 0));
    assertThat(dates.getJavaDate()).isEqualTo(javaDate(LocalDateTime.of(2026, 12, 24, 18, 30)));
    assertThat(dates.getDateList()).containsExactly(new Date(2026, 12, 24), null);
  }

  @ParameterizedTest
  @MethodSource("wrongResults")
  void convert_refusesAResultThatDoesNotFit(Object dmnValue, Type field, String message) {
    assertThatThrownBy(() -> CONVERTER.convert(NAME, dmnValue, field))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(message);
  }

  // Our rules that Jackson doesn't follow yet. Enable these tests again once the Jackson problems are fixed.
  @Disabled("Jackson doesn't follow these rules yet")
  @ParameterizedTest
  @MethodSource("wrongResultsNotYetWithJackson")
  void convert_refusesAResultThatDoesNotFit_notYetWithJackson(Object dmnValue, Type field, String message) {
    convert_refusesAResultThatDoesNotFit(dmnValue, field, message);
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> results() {
    var evening = LocalDateTime.of(2026, 12, 24, 18, 30);
    var utc = ZonedDateTime.of(2026, 12, 24, 17, 30, 0, 0, ZoneOffset.UTC);
    return Stream.of(
        argumentSet("a text", "Gold", String.class, "Gold"),
        argumentSet("a truth value", true, Boolean.class, true),
        argumentSet("a whole number", new BigDecimal("3"), Integer.class, 3),
        argumentSet("a decimal", new BigDecimal("3.5"), Double.class, 3.5),
        argumentSet("a BigDecimal", 7, BigDecimal.class, new BigDecimal("7")),
        argumentSet("a Number of Ivy", new BigDecimal("3.25"), Number.class, new BigDecimal("3.25")),
        argumentSet("no value", null, Integer.class, null),
        argumentSet("a date", "2026-12-24", LocalDate.class, LocalDate.of(2026, 12, 24)),
        argumentSet("a time", "18:30:00", LocalTime.class, LocalTime.of(18, 30)),
        argumentSet("a date and time", "2026-12-24T18:30:00", LocalDateTime.class,
            LocalDateTime.of(2026, 12, 24, 18, 30)),
        argumentSet("a date of Axon Ivy", "2026-12-24", Date.class, new Date(2026, 12, 24)),
        argumentSet("a time of Axon Ivy", "18:30:00", Time.class, new Time(18, 30, 0)),
        argumentSet("a date and time of Axon Ivy", "2026-12-24T18:30:00", DateTime.class,
            new DateTime(2026, 12, 24, 18, 30, 0)),
        argumentSet("a java.util.Date in the time zone of the engine", "2026-12-24T18:30:00", java.util.Date.class,
            javaDate(evening)),
        argumentSet("no date of Axon Ivy", null, Date.class, null),
        argumentSet("no time of Axon Ivy", null, Time.class, null),
        argumentSet("no date and time of Axon Ivy", null, DateTime.class, null),
        argumentSet("no java.util.Date", null, java.util.Date.class, null),
        argumentSet("a time with an offset", "18:30:00+02:00", LocalTime.class, LocalTime.of(18, 30)),
        argumentSet("a date and time with an offset, in the time zone of the engine", "2026-12-24T17:30:00+00:00",
            LocalDateTime.class, utc.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()),
        argumentSet("the same moment", "2026-12-24T17:30:00Z", java.util.Date.class,
            java.util.Date.from(utc.toInstant())));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> wrongResults() throws NoSuchMethodException {
    return Stream.of(
        argumentSet("a text for a number", "a lot", Integer.class,
            "order.value: value 'a lot' of type java.lang.String does not fit type java.lang.Integer."),
        argumentSet("a list for a number", List.of(1, 2), Integer.class, "does not fit type java.lang.Integer."),
        argumentSet("no ISO date", "soon", LocalDate.class, "does not fit type java.time.LocalDate."),
        argumentSet("a date for a date and time", "2026-12-24", LocalDateTime.class,
            "does not fit type java.time.LocalDateTime."),
        argumentSet("a text for a list", "Zug", field("Labels"), "order.value: value 'Zug' of type java.lang.String"),
        argumentSet("a date and time for a date", "2026-12-24T18:30:00", LocalDate.class,
            "does not fit type java.time.LocalDate."),
        argumentSet("a number for a date", 7, LocalDate.class, "does not fit type java.time.LocalDate."),
        argumentSet("a date and time for a date of Axon Ivy", "2026-12-24T18:30:00", Date.class,
            "order.value: value '2026-12-24T18:30:00' of type java.lang.String does not fit type "
                + Date.class.getName() + "."),
        argumentSet("a date for a date and time of Axon Ivy", "2026-12-24", DateTime.class,
            "does not fit type " + DateTime.class.getName() + "."),
        argumentSet("a date for a java.util.Date", "2026-12-24", java.util.Date.class,
            "does not fit type java.util.Date."),
        argumentSet("a number for a java.util.Date", 7, java.util.Date.class, "does not fit type java.util.Date."),
        argumentSet("a date and time for a time of Axon Ivy", "2026-12-24T18:30:00", Time.class,
            "does not fit type " + Time.class.getName() + "."),
        argumentSet("a date and time for a date in a data class", Map.of("date", "2026-12-24T18:30:00"), Dates.class,
            "order.value: value '{date=2026-12-24T18:30:00}'"),
        argumentSet("a duration", null, Duration.class, "order.value: type " + Duration.class.getName()),
        argumentSet("an abstract data class", null, CompositeObject.class,
            "order.value: type " + CompositeObject.class.getName()),
        argumentSet("an enum", null, Segment.class, "order.value: type " + Segment.class.getName()),
        argumentSet("Object", null, Object.class, "order.value: type java.lang.Object is unsupported."),
        argumentSet("a list without a type of its elements", List.of(), java.util.List.class,
            "order.value: type java.util.List is unsupported."),
        argumentSet("a list with a wildcard", List.of(),
            TypeUtils.parameterize(java.util.List.class, TypeUtils.WILDCARD_ALL),
            "order.value: type java.util.List<?> is unsupported."));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> wrongResultsNotYetWithJackson() throws NoSuchMethodException {
    return Stream.of(
        argumentSet("a decimal for a whole number", new BigDecimal("3.5"), Integer.class,
            "order.value: value '3.5' of type java.math.BigDecimal does not fit type java.lang.Integer."),
        argumentSet("a number for a text", 7, String.class, "does not fit type java.lang.String."),
        argumentSet("a number in a list of texts", List.of("a", 7), field("Labels"),
            "order.value[1]: value '7' of type java.lang.Integer does not fit type java.lang.String."),
        argumentSet("a component", Map.of("score", "high"), Recommendation.class,
            "order.value.score: value 'high' of type java.lang.String does not fit type java.lang.Double."),
        argumentSet("a component the data class lacks", Map.of("rating", 5), Recommendation.class,
            "order.value: data class " + Recommendation.class.getName() + " has no field 'rating'."),
        argumentSet("a data class that cannot be created", Map.of(), Broken.class,
            "$Broken cannot be created: IllegalStateException: no connection"),
        argumentSet("a number class without a conversion", 7, AtomicInteger.class,
            "order.value: type java.util.concurrent.atomic.AtomicInteger is unsupported."));
  }

  private static java.util.Date javaDate(LocalDateTime dateTime) {
    return java.util.Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
  }

  private static Type field(String name) throws NoSuchMethodException {
    return TestData.class.getMethod("get" + name).getGenericReturnType();
  }

  public static final class Broken extends CompositeObject {

    public Broken() {
      throw new IllegalStateException("no connection");
    }
  }
}
