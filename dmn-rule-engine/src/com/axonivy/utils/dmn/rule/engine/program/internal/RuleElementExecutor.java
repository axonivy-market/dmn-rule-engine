package com.axonivy.utils.dmn.rule.engine.program.internal;

import java.util.Map;

import com.axonivy.utils.dmn.rule.engine.RuleEngine;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.evaluation.Evaluator;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType;
import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;

import ch.ivyteam.ivy.application.project.Project;
import ch.ivyteam.ivy.process.program.exec.ProgramContext;

public final class RuleElementExecutor {

  private final ProgramContext context;

  public RuleElementExecutor(ProgramContext context) {
    this.context = context;
  }

  public void execute() {
    try {
      evaluate();
    } catch (RuleEngineException ex) {
      throw RuleErrors.dmn(ex);
    } catch (IllegalArgumentException ex) {
      throw RuleErrors.mapping(ex.getMessage(), ex);
    }
  }

  private void evaluate() {
    var config = context.config();
    var selection = RuleSelection.of(config.get(Conf.DECISION));
    var data = new ProcessData(context.script());
    var client = RuleEngine.client();
    try (var loader = new DmnFileLoader(Project.current().model())) {
      var file = Evaluator.file(loader, selection.model());
      var decision = client.describe(file.content()).decisions().get(selection.decision());
      // the evaluation refuses an unknown decision and names the decisions of the model
      var inputs = decision == null ? Map.<String, MappedType>of() : decision.inputs();
      var input = InputMapping.read(data, config.get(Conf.INPUT), inputs);
      var response = Evaluator.evaluate(client, file, selection.decision(), input);
      ResultMapping.write(data, config.get(Conf.OUTPUT), selection.decision(), decision.type(), response.result());
    }
  }
}
