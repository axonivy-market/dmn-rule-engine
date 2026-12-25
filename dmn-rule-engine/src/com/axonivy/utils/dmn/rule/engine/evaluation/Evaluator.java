package com.axonivy.utils.dmn.rule.engine.evaluation;

import java.util.Map;

import com.axonivy.utils.dmn.rule.engine.engine.DmnResult;
import com.axonivy.utils.dmn.rule.engine.engine.RuleEngineClient;
import com.axonivy.utils.dmn.rule.engine.engine.entity.DmnMessage;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException.ErrorCode;
import com.axonivy.utils.dmn.rule.engine.project.DmnFile;
import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;

public final class Evaluator {

  private interface Errors {
    String MODEL_NOT_FOUND = "The project has no model '%s'.";
    String EVALUATION_FAILED = "Decision '%s' of model '%s' failed: %s";
  }

  private Evaluator() {}

  public static EvaluateResponse evaluate(RuleEngineClient client, DmnFileLoader loader, String model,
      String decision, Map<String, Object> input) {
    return evaluate(client, file(loader, model), decision, input);
  }

  public static DmnFile file(DmnFileLoader loader, String model) {
    return loader.find(model)
        .orElseThrow(() -> refused(ErrorCode.MODEL_NOT_FOUND, Errors.MODEL_NOT_FOUND.formatted(model)));
  }

  public static EvaluateResponse evaluate(RuleEngineClient client, DmnFile file, String decision,
      Map<String, Object> input) {
    var result = client.evaluate(file.content(), decision, input);
    var evaluated = result.decisions().get(decision);
    if (!evaluated.succeeded()) {
      var error = Errors.EVALUATION_FAILED.formatted(decision, file.model(), error(result, evaluated));
      throw refused(ErrorCode.EVALUATION_FAILED, error);
    }
    return new EvaluateResponse(evaluated.result(), result.messages());
  }

  /** The decision itself only says that it failed; the cause is in the messages of the result. */
  private static String error(DmnResult result, DmnResult.Decision decision) {
    return result.messages().stream()
        .filter(DmnMessage::isError)
        .map(DmnMessage::message)
        .findFirst()
        .orElse(decision.status());
  }

  private static RuleEngineException refused(ErrorCode code, String message) {
    return new RuleEngineException(code, message, null);
  }
}
