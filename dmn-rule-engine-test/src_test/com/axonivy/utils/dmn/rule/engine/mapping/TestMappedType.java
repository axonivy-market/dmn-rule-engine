package com.axonivy.utils.dmn.rule.engine.mapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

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

  @SuppressWarnings("unused")
  static Stream<Arguments> types() {
    return Stream.of(
        argumentSet("a value", "date and time", Value.class, "date and time"),
        argumentSet("a type of the model on a built-in type", "tAmount", Value.class, "number"),
        argumentSet("a type that is not supported", "days and time duration", Unsupported.class,
            "days and time duration"),
        argumentSet("no type", "Any", Unsupported.class, "Any"),
        argumentSet("a list of values", "tNames", ListOf.class, "list of string"),
        argumentSet("a list without a type", "tAnything", Unsupported.class, "list of Any"));
  }
}
