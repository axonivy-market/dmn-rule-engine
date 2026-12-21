package com.axonivy.utils.dmn.rule.engine.utils;

import java.util.Collection;
import java.util.List;

import org.kie.dmn.api.core.DMNModel;
import org.kie.dmn.api.core.ast.DecisionNode;
import org.kie.dmn.api.core.ast.InputDataNode;

import com.axonivy.utils.dmn.rule.engine.engine.DmnModelInfo;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType;

public final class DmnModelInfoUtils {

  private DmnModelInfoUtils() {}

  public static DmnModelInfo fromKie(DMNModel model) {
    var decisions = model.getDecisions().stream().map(decision -> decision(model, decision)).toList();
    return new DmnModelInfo(inputs(model.getInputs()), decisions);
  }

  private static DmnModelInfo.Decision decision(DMNModel model, DecisionNode decision) {
    var required = model.getRequiredInputsForDecisionName(decision.getName());
    // KIE gives them unordered, so take them in the order of the model
    var ordered = model.getInputs().stream().filter(required::contains).toList();
    return new DmnModelInfo.Decision(decision.getName(), inputs(ordered), MappedType.of(decision.getResultType()));
  }

  private static List<DmnModelInfo.Input> inputs(Collection<InputDataNode> inputs) {
    return inputs.stream()
        .map(input -> new DmnModelInfo.Input(input.getName(), MappedType.of(input.getType())))
        .toList();
  }
}
