package com.axonivy.utils.dmn.rule.engine.mapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.kie.dmn.feel.lang.types.BuiltInType;

import com.axonivy.utils.dmn.rule.engine.mapping.MappedType.CompositeObject;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType.ListOf;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType.Unsupported;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType.Value;

class TestMappedType {

  @ParameterizedTest
  @MethodSource("types")
  void of(String dmnType, Class<? extends MappedType> kind, String name) {
    var type = MappedTypes.type(dmnType);

    assertThat(type).isInstanceOf(kind);
    assertThat(type.name()).isEqualTo(name);
  }

  @ParameterizedTest
  @ValueSource(strings = {"tAddresses", "tCities"})
  void of_aListOfCompositeObjects_knowsTheComponents(String name) {
    var list = (ListOf) MappedTypes.type(name);

    assertThat(((CompositeObject) list.element()).components())
        .containsExactly(entry("city", new Value(BuiltInType.STRING)));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> types() {
    return Stream.of(
        argumentSet("a value", "date and time", Value.class, "date and time"),
        argumentSet("a type of the model on a built-in type", "tAmount", Value.class, "number"),
        argumentSet("a type that is not supported", "days and time duration", Unsupported.class,
            "days and time duration"),
        argumentSet("no type", "Any", Unsupported.class, "Any"),
        argumentSet("a composite object", "tAddress", CompositeObject.class, "tAddress"),
        argumentSet("a composite object used twice", "tDelivery", CompositeObject.class, "tDelivery"),
        argumentSet("a composite object with a component that is not supported", "tService", Unsupported.class,
            "tService (wait: days and time duration)"),
        argumentSet("a composite object that contains itself", "tNode", Unsupported.class,
            "tNode (next: tNode contains itself)"),
        argumentSet("a composite object that contains itself in another one", "tEmployee", Unsupported.class,
            "tEmployee (company: tCompany (owner: tEmployee contains itself))"),
        argumentSet("a composite object that contains a list of itself", "tCategory", Unsupported.class,
            "tCategory (children: list of tCategory contains itself)"),
        argumentSet("a list of composite objects", "tAddresses", ListOf.class, "list of tAddress"),
        argumentSet("a list that spells out its composite object", "tCities", ListOf.class, "list of tCities"),
        argumentSet("a list of values", "tNames", ListOf.class, "list of string"),
        argumentSet("a list without a type", "tAnything", Unsupported.class, "list of Any"));
  }
}
