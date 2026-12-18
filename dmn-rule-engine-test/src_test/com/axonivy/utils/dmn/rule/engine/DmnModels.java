package com.axonivy.utils.dmn.rule.engine;

import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.io.IOException;
import java.nio.file.Files;
import java.util.stream.Stream;

import org.junit.jupiter.params.provider.Arguments;

import ch.ivyteam.ivy.application.project.Project;

public final class DmnModels {

  public static final String NO_DMN = "<definitions>this is not DMN</definitions>";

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
        argumentSet("no DMN", NO_DMN, "Cannot find the declaration of element 'definitions'"));
  }
}
