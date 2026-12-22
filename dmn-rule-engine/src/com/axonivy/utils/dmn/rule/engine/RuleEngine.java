package com.axonivy.utils.dmn.rule.engine;

import java.util.Map;
import java.util.Optional;

import com.axonivy.utils.dmn.rule.engine.engine.DmnEngine;
import com.axonivy.utils.dmn.rule.engine.engine.RuleEngineClient;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.engine.internal.Engines;
import com.axonivy.utils.dmn.rule.engine.evaluation.EvaluateResponse;
import com.axonivy.utils.dmn.rule.engine.evaluation.Evaluator;
import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;

import ch.ivyteam.ivy.application.project.Project;

public final class RuleEngine {

  private interface Errors {
    String NO_PROJECT = "There is no current project to take the model from.";
  }

  private static volatile DmnEngine engine;

  private RuleEngine() {}

  public static RuleEngineClient client() {
    var replacement = engine;
    if (replacement != null) {
      return RuleEngineClient.builder().engine(replacement).build();
    }
    return Engines.client();
  }

  public static void engine(DmnEngine replacement) {
    engine = replacement;
  }

  public static EvaluateResponse evaluate(String model, String decision, Map<String, Object> input) {
    var project = Optional.ofNullable(Project.current())
        .orElseThrow(() -> new RuleEngineException(Errors.NO_PROJECT));
    try (var loader = new DmnFileLoader(project.model())) {
      return Evaluator.evaluate(client(), loader, model, decision, input);
    }
  }
}
