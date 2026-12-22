package com.axonivy.utils.dmn.rule.engine.utils;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.kie.dmn.api.core.DMNModel;
import org.kie.dmn.api.core.ast.DMNNode;
import org.kie.dmn.api.core.ast.DecisionNode;
import org.kie.dmn.api.core.ast.InputDataNode;

import com.axonivy.utils.dmn.rule.engine.engine.DmnModelInfo;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType;

public final class DmnModelInfoUtils {

  private DmnModelInfoUtils() {}

  public static DmnModelInfo toDmnModelInfo(DMNModel model) {
    var decisions = byName(model.getDecisions(), decision -> decision(model, decision));
    return new DmnModelInfo(byName(model.getInputs(), DmnModelInfoUtils::type), decisions);
  }

  private static DmnModelInfo.Decision decision(DMNModel model, DecisionNode decision) {
    var required = model.getRequiredInputsForDecisionName(decision.getName());
    // KIE gives them unordered, so take them in the order of the model
    var ordered = model.getInputs().stream().filter(required::contains).toList();
    return new DmnModelInfo.Decision(byName(ordered, DmnModelInfoUtils::type), MappedType.of(decision.getResultType()));
  }

  private static MappedType type(InputDataNode input) {
    return MappedType.of(input.getType());
  }

  private static <T extends DMNNode, V> Map<String, V> byName(Collection<T> nodes, Function<T, V> value) {
    return Collections.unmodifiableMap(nodes.stream()
        .collect(Collectors.toMap(DMNNode::getName, value, (first, second) -> first, LinkedHashMap::new)));
  }
}
