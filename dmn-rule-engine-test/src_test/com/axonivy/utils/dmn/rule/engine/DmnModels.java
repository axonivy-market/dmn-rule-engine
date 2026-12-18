package com.axonivy.utils.dmn.rule.engine;

import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.io.IOException;
import java.nio.file.Files;
import java.util.stream.Stream;

import org.junit.jupiter.params.provider.Arguments;

import ch.ivyteam.ivy.application.project.Project;

public final class DmnModels {

  public static final String NO_DMN = "<definitions>this is not DMN</definitions>";
  public static final String MISSING_INPUT = model(literal("doubled", "_missing", "a * 2"));

  private DmnModels() {}

  public static String discount() {
    try {
      return Files.readString(Project.current().directory().resolve("dmn/discount.dmn"));
    } catch (IOException ex) {
      throw new IllegalStateException(ex);
    }
  }

  public static Stream<Arguments> unreadable() {
    return Stream.of(
        argumentSet("no DMN", NO_DMN, "Cannot find the declaration of element 'definitions'"),
        argumentSet("missing input", MISSING_INPUT, "Required dependency '_missing' not found"));
  }

  /** A model with the number inputs a and b. */
  private static String model(String decisions) {
    return """
        <definitions xmlns="https://www.omg.org/spec/DMN/20230324/MODEL/"
            id="_model" name="model" namespace="https://axonivy.com/dmn/model">
          <inputData id="_a" name="a"><variable name="a" typeRef="number"/></inputData>
          <inputData id="_b" name="b"><variable name="b" typeRef="number"/></inputData>
        %s</definitions>
        """.formatted(decisions);
  }

  private static String literal(String name, String inputId, String expression) {
    return """
          <decision id="_%1$s" name="%1$s">
            <variable name="%1$s" typeRef="number"/>
            <informationRequirement id="_%1$s_input"><requiredInput href="#%2$s"/></informationRequirement>
            <literalExpression><text>%3$s</text></literalExpression>
          </decision>
        """.formatted(name, inputId, expression);
  }
}
