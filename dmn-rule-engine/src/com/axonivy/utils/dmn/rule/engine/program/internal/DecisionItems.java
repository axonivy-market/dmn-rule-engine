package com.axonivy.utils.dmn.rule.engine.program.internal;

import java.util.Comparator;
import java.util.List;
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
    String UNREADABLE = "cannot be read";
  }

  private DecisionItems() {}

  public static List<SelectItem> of(RuleEngineClient client, List<DmnFile> files) {
    return files.stream()
        .flatMap(file -> items(client, file))
        .sorted(Comparator.comparing(SelectItem::id))
        .toList();
  }

  private static Stream<SelectItem> items(RuleEngineClient client, DmnFile file) {
    DmnModelInfo info;
    try {
      info = client.describe(file.content());
    } catch (RuleEngineException ex) {
      var value = new RuleSelection(file.model(), "").value();
      return Stream.of(SelectItem.of(value, file.model(), Icons.WARNING, Texts.UNREADABLE));
    }
    return info.decisions().keySet().stream().map(decision -> item(file.model(), decision));
  }

  private static SelectItem item(String model, String decision) {
    var label = Texts.LABEL.formatted(model, decision);
    return SelectItem.of(new RuleSelection(model, decision).value(), label, Icons.DECISION, null);
  }
}
