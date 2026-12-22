package com.axonivy.utils.dmn.rule.engine.evaluation;

import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

import com.axonivy.utils.dmn.rule.engine.engine.DmnResult;
import com.axonivy.utils.dmn.rule.engine.engine.RuleEngineClient;
import com.axonivy.utils.dmn.rule.engine.engine.entity.DmnMessage;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException.ErrorCode;
import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;

public final class Evaluator {

  private interface Errors {
    String MODEL_NOT_FOUND = "The project has no model '%s'.";
    String DECISION_NOT_FOUND = "Model '%s' has no decision '%s'. Its decisions are: %s";
    String EVALUATION_FAILED = "Decision '%s' of model '%s' failed: %s";
  }

  private Evaluator() {}

  public static EvaluateResponse evaluate(RuleEngineClient client, DmnFileLoader loader, String model,
      String decision, Map<String, Object> input) {
    var file = Optional.ofNullable(model).flatMap(loader::find)
        .orElseThrow(() -> refused(ErrorCode.MODEL_NOT_FOUND, Errors.MODEL_NOT_FOUND.formatted(model)));
    var result = client.evaluate(file.content(), input);
    var evaluated = result.decisions().get(decision);
    if (evaluated == null) {
      var decisions = String.join(", ", new TreeSet<>(result.decisions().keySet()));
      throw refused(ErrorCode.DECISION_NOT_FOUND, Errors.DECISION_NOT_FOUND.formatted(model, decision, decisions));
    }
    if (!evaluated.succeeded()) {
      throw refused(ErrorCode.EVALUATION_FAILED, Errors.EVALUATION_FAILED.formatted(decision, model, error(evaluated)));
    }
    return new EvaluateResponse(model, decision, evaluated.result(), evaluated.messages());
  }

  private static String error(DmnResult.Decision decision) {
    return decision.messages().stream()
        .filter(DmnMessage::isError)
        .map(DmnMessage::message)
        .findFirst()
        .orElse(decision.status());
  }

  private static RuleEngineException refused(ErrorCode code, String message) {
    return new RuleEngineException(code, message, null);
  }
}
