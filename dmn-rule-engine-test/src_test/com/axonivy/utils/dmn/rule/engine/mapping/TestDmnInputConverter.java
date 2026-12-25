package com.axonivy.utils.dmn.rule.engine.mapping;

import static com.axonivy.utils.dmn.rule.engine.mapping.MappedTypes.type;
import static com.axonivy.utils.dmn.rule.engine.mapping.MappedTypes.value;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.kie.dmn.feel.lang.types.BuiltInType;

import com.axonivy.utils.dmn.rule.engine.test.Address;
import com.axonivy.utils.dmn.rule.engine.test.Customer;
import com.axonivy.utils.dmn.rule.engine.test.Segment;

import ch.ivyteam.ivy.scripting.objects.Date;

class TestDmnInputConverter {

  private static final String NAME = "order.value";
  private static final DmnInputConverter CONVERTER = new DmnInputConverter();

  @ParameterizedTest
  @MethodSource("values")
  void convert_followsTheTypeOfTheModel(Object data, BuiltInType type, Object dmnValue) {
    assertThat(CONVERTER.convert(NAME, data, value(type))).isEqualTo(dmnValue);
  }

  @Test
  void convert_ofAList_givesItsElements() {
    var tags = ch.ivyteam.ivy.scripting.objects.List.create(String.class, List.of("vip", "newsletter"));

    assertThat(CONVERTER.convert(NAME, tags, type("tNames"))).isEqualTo(List.of("vip", "newsletter"));
    assertThat(CONVERTER.convert(NAME, new String[] {"vip"}, type("tNames"))).isEqualTo(List.of("vip"));
    assertThat(CONVERTER.convert(NAME, new int[] {1, 2}, new MappedType.ListOf(value(BuiltInType.NUMBER))))
        .isEqualTo(List.of(1, 2));
  }

  @Test
  void convert_ofADataClass_givesTheComponentsOfTheCompositeObject() {
    assertThat(CONVERTER.convert(NAME, customer(), type("tCustomer"))).isEqualTo(Map.of("name", "Jane Doe",
        "birthday", "1985-03-07", "tags", List.of("vip", "newsletter"), "address", Map.of("city", "Zug")));
    assertThat(CONVERTER.convert(NAME, List.of(new Address()), type("tAddresses")))
        .isEqualTo(List.of(nullValued("city")));
  }

  @ParameterizedTest
  @MethodSource("wrongValues")
  void convert_refusesAValueThatDoesNotFit(Object value, MappedType type, String message) {
    assertThatThrownBy(() -> CONVERTER.convert(NAME, value, type)).isInstanceOf(IllegalArgumentException.class)
        .hasMessage(message);
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> values() {
    return Stream.of(
        argumentSet("a text", "Gold", BuiltInType.STRING, "Gold"),
        argumentSet("a number", new BigDecimal("1.50"), BuiltInType.NUMBER, new BigDecimal("1.50")),
        argumentSet("a truth value", true, BuiltInType.BOOLEAN, true),
        argumentSet("no value", null, BuiltInType.DATE, null),
        argumentSet("a date", LocalDate.of(2026, 1, 5), BuiltInType.DATE, "2026-01-05"),
        argumentSet("a time", LocalTime.of(7, 5, 9), BuiltInType.TIME, "07:05:09"),
        argumentSet("a date and time", LocalDateTime.of(2026, 11, 14, 8, 15, 30), BuiltInType.DATE_TIME,
            "2026-11-14T08:15:30"));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> wrongValues() {
    var number = value(BuiltInType.NUMBER);
    return Stream.of(
        argumentSet("a number for a text", 7, value(BuiltInType.STRING),
            "order.value: type string is expected, but the value has type java.lang.Integer."),
        argumentSet("a text for a date", "2026-01-05", value(BuiltInType.DATE),
            "order.value: type date is expected, but the value has type java.lang.String."),
        argumentSet("a date and time for a date", LocalDateTime.of(2026, 1, 5, 8, 15), value(BuiltInType.DATE),
            "order.value: type date is expected, but the value has type java.time.LocalDateTime."),
        argumentSet("a date for a date and time", LocalDate.of(2026, 1, 5), value(BuiltInType.DATE_TIME),
            "order.value: type date and time is expected, but the value has type java.time.LocalDate."),
        argumentSet("a date of Axon Ivy", new Date(2026, 1, 5), value(BuiltInType.DATE),
            "order.value: type date is expected, but the value has type " + Date.class.getName() + "."),
        argumentSet("an enum for a text", Segment.GOLD, value(BuiltInType.STRING),
            "order.value: type string is expected, but the value has type " + Segment.class.getName() + "."),
        argumentSet("a text for a composite object", "Gold", type("tAddress"),
            "order.value: type tAddress is expected, but the value has type java.lang.String."),
        argumentSet("a Map for a composite object", new HashMap<>(Map.of("city", "Zug")), type("tAddress"),
            "order.value: type tAddress is expected, but the value has type java.util.HashMap."),
        argumentSet("a component of a composite object", customer(),
            compositeObject("address", compositeObject("city", number)),
            "order.value.address.city: type number is expected, but the value has type java.lang.String."),
        argumentSet("a component the data class lacks", new Address(), type("tPostalAddress"),
            "order.value: data class " + Address.class.getName() + " has no field 'zip'."),
        argumentSet("an element of a list", List.of("a", 7), type("tNames"),
            "order.value[1]: type string is expected, but the value has type java.lang.Integer."),
        argumentSet("a single value for a list", "vip", type("tNames"),
            "order.value: type list of string is expected, but the value has type java.lang.String."),
        argumentSet("a set for a list", new HashSet<>(List.of("vip")), type("tNames"),
            "order.value: type list of string is expected, but the value has type java.util.HashSet."),
        argumentSet("an empty list without a type", List.of(), type("tAnything"),
            "order.value: type list of Any is unsupported."),
        argumentSet("no value for a type that is not supported", null, type("Any"),
            "order.value: type Any is unsupported."),
        argumentSet("no value for a composite object with a component that is not supported", null, type("tService"),
            "order.value: type tService (wait: days and time duration) is unsupported."),
        argumentSet("a type that is not supported", "P1D", type("days and time duration"),
            "order.value: type days and time duration is unsupported."),
        argumentSet("no type", "P1D", type("Any"), "order.value: type Any is unsupported."));
  }

  private static MappedType compositeObject(String component, MappedType type) {
    return new MappedType.CompositeObject("tCompositeObject", Map.of(component, type));
  }

  private static Customer customer() {
    var address = new Address();
    address.setCity("Zug");
    address.setCountry("CH");
    var customer = new Customer();
    customer.setName("Jane Doe");
    customer.setAge(41);
    customer.setBirthday(LocalDate.of(1985, 3, 7));
    customer.setTags(ch.ivyteam.ivy.scripting.objects.List.create(String.class, List.of("vip", "newsletter")));
    customer.setAddress(address);
    return customer;
  }

  private static Map<String, Object> nullValued(String key) {
    var map = new HashMap<String, Object>();
    map.put(key, null);
    return map;
  }
}
