package com.axonivy.utils.dmn.rule.engine.program.internal;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.axonivy.utils.dmn.rule.engine.engine.DmnModelInfo;
import com.axonivy.utils.dmn.rule.engine.engine.RuleEngineClient;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.project.DmnFile;

import ch.ivyteam.ivy.process.program.ui.select.SelectItem;

public final class DecisionItems {

  private interface Icons {
    String DECISION = "📋";
    String WARNING = "⚠️";
  }

  private interface Texts {
    String LABEL = "%s › %s";
    String UNREADABLE = "%s (cannot be read)";
    String DESCRIPTION = "in: %s · out: %s";
    String INPUT = "%s: %s";
  }

  private DecisionItems() {}

  public static List<SelectItem> of(RuleEngineClient client, List<DmnFile> files) {
    return files.stream()
        .sorted(Comparator.comparing(DmnFile::model))
        .flatMap(file -> items(client, file))
        .toList();
  }

  private static Stream<SelectItem> items(RuleEngineClient client, DmnFile file) {
    DmnModelInfo info;
    try {
      info = client.describe(file.content());
    } catch (RuleEngineException ex) {
      var label = Texts.UNREADABLE.formatted(file.model());
      return Stream.of(SelectItem.of(file.model(), label, Icons.WARNING, ex.getMessage()));
    }
    return info.decisions().entrySet().stream()
        .sorted(Map.Entry.comparingByKey())
        .map(decision -> item(file.model(), decision.getKey(), decision.getValue()));
  }

  private static SelectItem item(String model, String name, DmnModelInfo.Decision decision) {
    var inputs = decision.inputs().entrySet().stream()
        .sorted(Map.Entry.comparingByKey())
        .map(input -> Texts.INPUT.formatted(input.getKey(), input.getValue().name()))
        .collect(Collectors.joining(", "));
    var description = Texts.DESCRIPTION.formatted(inputs, decision.type().name());
    return SelectItem.of(new RuleSelection(model, name).value(), Texts.LABEL.formatted(model, name), Icons.DECISION,
        description);
  }
}
