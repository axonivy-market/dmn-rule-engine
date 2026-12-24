package com.axonivy.utils.dmn.rule.engine.program.internal;

import java.util.List;

import com.axonivy.utils.dmn.rule.engine.RuleEngine;
import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;

import ch.ivyteam.ivy.application.project.Project;
import ch.ivyteam.ivy.process.program.ui.ProgramUiBuilder;
import ch.ivyteam.ivy.process.program.ui.select.SelectItem;

public final class RuleElementEditor {

  public interface Conf {
    String DECISION = "decision";
    String INPUT = "input";
    String OUTPUT = "output";
  }

  private interface Texts {
    String DECISION_GROUP = "Decision";
    String DECISION = "Decision";
    String DECISION_HELP = "A decision of a .dmn file in the dmn folder of the project or of a project it requires.";
    String MAPPING_GROUP = "Mapping";
    String INPUT = "Inputs from";
    String INPUT_HELP = "Each input reads the field with its name. A decision with one input may read the object "
        + "itself.";
    String OUTPUT = "Results to";
    String OUTPUT_HELP = "The result fills the field named like the decision, or a structure fills the fields named "
        + "like its components. Else the result is the object itself.";
  }

  private RuleElementEditor() {}

  public static void editor(ProgramUiBuilder ui) {
    ui.group(Texts.DECISION_GROUP)
        .add(ui.select(Conf.DECISION).items(decisions()).label(Texts.DECISION).help(Texts.DECISION_HELP).create())
        .create();
    ui.group(Texts.MAPPING_GROUP)
        .add(ui.scriptField(Conf.INPUT).requireType(Object.class).label(Texts.INPUT).help(Texts.INPUT_HELP).create())
        .add(ui.scriptField(Conf.OUTPUT).requireType(Object.class).label(Texts.OUTPUT).help(Texts.OUTPUT_HELP)
            .create())
        .create();
  }

  private static List<SelectItem> decisions() {
    var project = Project.current();
    if (project == null) {
      return List.of();
    }
    try (var loader = new DmnFileLoader(project.model())) {
      return DecisionItems.of(RuleEngine.client(), loader.list());
    }
  }
}
