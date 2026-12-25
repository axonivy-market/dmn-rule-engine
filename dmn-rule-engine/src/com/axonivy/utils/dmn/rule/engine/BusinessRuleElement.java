package com.axonivy.utils.dmn.rule.engine;

import java.net.URI;

import com.axonivy.utils.dmn.rule.engine.program.internal.RuleElementEditor;
import com.axonivy.utils.dmn.rule.engine.program.internal.RuleElementExecutor;

import ch.ivyteam.ivy.process.program.activity.AbortableExecution;
import ch.ivyteam.ivy.process.program.activity.ProgramExecutor;
import ch.ivyteam.ivy.process.program.element.ProgramIconDecorator;
import ch.ivyteam.ivy.process.program.ui.ProgramEditorUi;
import ch.ivyteam.ivy.process.program.ui.ProgramUiBuilder;

public class BusinessRuleElement implements ProgramExecutor, ProgramEditorUi, ProgramIconDecorator {

  private static final URI ICON = URI.create("res:/webContent/logo/business-rule-element.png");

  @Override
  public AbortableExecution newExecution() {
    return context -> new RuleElementExecutor(context).execute();
  }

  @Override
  public void editor(ProgramUiBuilder ui) {
    RuleElementEditor.editor(ui);
  }

  @Override
  public URI icon() {
    return ICON;
  }
}
