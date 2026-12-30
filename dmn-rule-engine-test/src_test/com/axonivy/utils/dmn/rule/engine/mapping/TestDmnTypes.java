package com.axonivy.utils.dmn.rule.engine.mapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.kie.dmn.feel.lang.types.BuiltInType;

import com.axonivy.utils.dmn.rule.engine.test.Customer;
import com.axonivy.utils.dmn.rule.engine.test.Segment;
import com.axonivy.utils.dmn.rule.engine.test.TestData;

import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import ch.ivyteam.ivy.scripting.objects.Duration;
import ch.ivyteam.ivy.scripting.objects.Time;

class TestDmnTypes {

  @ParameterizedTest
  @MethodSource("javaTypes")
  void ofJava(Type type, BuiltInType dmnType) {
    assertThat(DmnTypes.ofJava(type)).isEqualTo(Optional.ofNullable(dmnType));
  }

  @ParameterizedTest
  @EnumSource(names = {"STRING", "BOOLEAN", "NUMBER", "DATE", "TIME", "DATE_TIME"})
  void ofDmn_findsEachTypeByItsName(BuiltInType type) {
    assertThat(DmnTypes.ofDmn(type.getName())).contains(type);
  }

  @ParameterizedTest
  @CsvSource(textBlock = """
      dateTime,               DATE_TIME
      tAddress,
      list of number,
      Any,
      days and time duration,
      ,
      """)
  void ofDmn_otherNames(String name, BuiltInType type) {
    assertThat(DmnTypes.ofDmn(name)).isEqualTo(Optional.ofNullable(type));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> javaTypes() throws NoSuchMethodException {
    return Stream.of(
        arguments(String.class, BuiltInType.STRING),
        arguments(Boolean.class, BuiltInType.BOOLEAN),
        arguments(boolean.class, BuiltInType.BOOLEAN),
        arguments(Number.class, BuiltInType.NUMBER),
        arguments(Integer.class, BuiltInType.NUMBER),
        arguments(double.class, BuiltInType.NUMBER),
        arguments(BigDecimal.class, BuiltInType.NUMBER),
        arguments(LocalDate.class, BuiltInType.DATE),
        arguments(LocalTime.class, BuiltInType.TIME),
        arguments(LocalDateTime.class, BuiltInType.DATE_TIME),
        arguments(ZonedDateTime.class, null),
        arguments(Date.class, BuiltInType.DATE),
        arguments(Time.class, BuiltInType.TIME),
        arguments(DateTime.class, BuiltInType.DATE_TIME),
        arguments(java.util.Date.class, BuiltInType.DATE_TIME),
        arguments(Duration.class, null),
        arguments(Segment.class, null),
        arguments(Customer.class, null),
        arguments(TestData.class.getMethod("getLabels").getGenericReturnType(), null),
        arguments(Object.class, null));
  }
}
