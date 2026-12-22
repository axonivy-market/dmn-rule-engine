package com.axonivy.utils.dmn.rule.engine.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.DmnModels;
import com.axonivy.utils.dmn.rule.engine.RuleEngine;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException.ErrorCode;
import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;

import ch.ivyteam.ivy.environment.IvyTest;
import ch.ivyteam.ivy.project.model.basic.BasicProject;

@IvyTest
class TestEvaluator {

  private static final Map<String, Object> INPUT = Map.of("a", 2);

  @TempDir
  private Path directory;

  @Test
  void evaluate_answersTheAskedDecision_evenIfAnotherFails() throws IOException {
    try (var loader = loader()) {
      var response = Evaluator.evaluate(RuleEngine.client(), loader, "numbers", "doubled", INPUT);

      assertThat(response).isEqualTo(new EvaluateResponse("numbers", "doubled", 4, List.of()));
    }
  }

  @ParameterizedTest
  @MethodSource("refusals")
  void evaluate_refusesWithAReadableMessage(String model, String decision, ErrorCode code, String message)
      throws IOException {
    try (var loader = loader()) {
      assertThatThrownBy(() -> Evaluator.evaluate(RuleEngine.client(), loader, model, decision, INPUT))
          .hasMessageStartingWith(message)
          .isInstanceOfSatisfying(RuleEngineException.class, ex -> assertThat(ex.code()).isEqualTo(code));
    }
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> refusals() {
    return Stream.of(
        argumentSet("an unknown model", "missing", "doubled", ErrorCode.MODEL_NOT_FOUND,
            "The project has no model 'missing'."),
        argumentSet("no model", null, "doubled", ErrorCode.MODEL_NOT_FOUND, "The project has no model 'null'."),
        argumentSet("an unknown decision", "numbers", "bonus", ErrorCode.DECISION_NOT_FOUND,
            "Model 'numbers' has no decision 'bonus'. Its decisions are: doubled, tripled"),
        argumentSet("a decision that fails", "numbers", "tripled", ErrorCode.EVALUATION_FAILED,
            "Decision 'tripled' of model 'numbers' failed: Required dependency 'b' not found"));
  }

  private DmnFileLoader loader() throws IOException {
    var root = directory.resolve("shop");
    Files.createDirectories(root.resolve("dmn"));
    Files.writeString(root.resolve("dmn/numbers.dmn"), DmnModels.TWO_DECISIONS);
    return new DmnFileLoader(BasicProject.create().id("shop").name("shop").path(root).required(List.of()).build());
  }
}
