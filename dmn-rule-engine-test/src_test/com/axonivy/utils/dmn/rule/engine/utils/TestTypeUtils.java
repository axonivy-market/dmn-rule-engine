package com.axonivy.utils.dmn.rule.engine.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.lang.reflect.Type;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.test.TestData;

class TestTypeUtils {

  @ParameterizedTest
  @MethodSource("types")
  void rawType(Type type, Class<?> raw) {
    assertThat(TypeUtils.rawType(type)).isEqualTo(raw);
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> types() throws NoSuchMethodException {
    return Stream.of(
        argumentSet("a class", String.class, String.class),
        argumentSet("a generic type", TestData.class.getMethod("getLabels").getGenericReturnType(),
            ch.ivyteam.ivy.scripting.objects.List.class),
        argumentSet("a type variable", List.class.getTypeParameters()[0], Object.class),
        argumentSet("no type", null, Object.class));
  }
}
