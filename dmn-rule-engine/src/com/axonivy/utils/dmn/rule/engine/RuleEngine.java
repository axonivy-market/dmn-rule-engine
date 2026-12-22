package com.axonivy.utils.dmn.rule.engine;

import java.util.Map;

import com.axonivy.utils.dmn.rule.engine.engine.DmnEngine;
import com.axonivy.utils.dmn.rule.engine.engine.RuleEngineClient;
import com.axonivy.utils.dmn.rule.engine.engine.internal.Engines;
import com.axonivy.utils.dmn.rule.engine.evaluation.EvaluateResponse;
import com.axonivy.utils.dmn.rule.engine.evaluation.Evaluator;
import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;

import ch.ivyteam.ivy.application.project.Project;

public final class RuleEngine {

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
    try (var loader = new DmnFileLoader(Project.current().model())) {
      return Evaluator.evaluate(client(), loader, model, decision, input);
    }
  }
}
