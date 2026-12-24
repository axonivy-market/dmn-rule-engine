package com.axonivy.utils.dmn.rule.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import ch.ivyteam.ivy.environment.IvyTest;

@IvyTest
class RuleEngineE2E {

  @ParameterizedTest
  @MethodSource("offers")
  void evaluate_answersAComplexModelOfTheProject(Map<String, Object> input, Map<String, Object> offer) {
    var response = RuleEngine.evaluate("insurance", "offer", input);

    assertThat(response.result()).isEqualTo(offer);
    assertThat(response.messages()).isEmpty();
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> offers() {
    return Stream.of(
        argumentSet("a careful driver gets every discount",
            input(LocalDate.of(1990, 5, 20), "CH", 30000, "electric", List.of(), LocalDate.of(2027, 1, 1)),
            offer("low", new BigDecimal("510.00"), List.of("home market", "no claims", "green car"), "2027-01-31")),
        argumentSet("a young driver with claims",
            input(LocalDate.of(2005, 3, 10), "DE", 20000, "electric", List.of(1200, 300), LocalDate.of(2027, 2, 15)),
            offer("high", new BigDecimal("1092.50"), List.of("green car"), "2027-03-17")));
  }

  private static Map<String, Object> input(LocalDate birthDate, String country, int carValue, String carType,
      List<Integer> claims, LocalDate start) {
    return Map.of(
        "applicant", Map.of("birthDate", birthDate, "country", country),
        "car", Map.of("value", carValue, "type", carType),
        "claims", claims,
        "start", start);
  }

  private static Map<String, Object> offer(String risk, BigDecimal price, List<String> discounts, String validUntil) {
    return Map.of("risk", risk, "price", price, "discounts", discounts, "validUntil", validUntil);
  }
}
