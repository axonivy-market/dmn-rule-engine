package com.axonivy.utils.dmn.rule.engine.program.internal;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.apache.commons.lang3.StringUtils;

import com.axonivy.utils.dmn.rule.engine.RuleEngine;
import com.axonivy.utils.dmn.rule.engine.core.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.evaluation.Evaluator;
import com.axonivy.utils.dmn.rule.engine.mapping.DmnInputConverter;
import com.axonivy.utils.dmn.rule.engine.mapping.DmnResultConverter;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType;
import com.axonivy.utils.dmn.rule.engine.program.internal.RuleElementEditor.Conf;
import com.axonivy.utils.dmn.rule.engine.project.DmnFileLoader;

import ch.ivyteam.ivy.application.project.Project;
import ch.ivyteam.ivy.process.program.exec.ProgramContext;

public final class RuleElementExecutor {

  private interface Errors {
    String NO_INPUTS_OBJECT = "Choose the object the inputs come from, e.g. in.order, in Inputs from.";
    String NO_SINGLE_DATA_CLASS = "The decision must have exactly one input, a structure. Its inputs are: %s.";
    String NO_RESULTS_OBJECT = "Choose the object the results go to, e.g. in.order, in Results to.";
    String NO_RESULT_FIELDS = "%s has no field for the results %s: each result fills the field with its name.";
  }

  private static final DmnInputConverter INPUT_CONVERTER = new DmnInputConverter();
  private static final DmnResultConverter RESULT_CONVERTER = new DmnResultConverter();

  private final ProgramContext context;
  private final ProcessData data;

  public RuleElementExecutor(ProgramContext context) {
    this.context = context;
    this.data = new ProcessData(context.script());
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
    var client = RuleEngine.client();
    try (var loader = new DmnFileLoader(Project.current().model())) {
      var file = Evaluator.file(loader, selection.model());
      var decisions = client.describe(file.content()).decisions();
      var decision = decisions.get(selection.decision());
      if (decision == null) {
        throw RuleEngineException.decisionNotFound(selection.decision(), decisions.keySet());
      }
      var input = readInput(config.get(Conf.INPUT), decision.inputs());
      var response = Evaluator.evaluate(client, file, selection.decision(), input);
      writeResult(config.get(Conf.OUTPUT), selection.decision(), decision.type(), response.result());
    }
  }

  private Map<String, Object> readInput(String object, Map<String, MappedType> inputs) {
    if (StringUtils.isBlank(object)) {
      throw RuleErrors.mapping(Errors.NO_INPUTS_OBJECT);
    }
    if (inputs.size() != 1 || !(inputs.values().iterator().next() instanceof MappedType.CompositeObject type)) {
      throw RuleErrors.mapping(Errors.NO_SINGLE_DATA_CLASS.formatted(new TreeSet<>(inputs.keySet())));
    }
    var input = inputs.keySet().iterator().next();
    return Collections.singletonMap(input, INPUT_CONVERTER.convert(object, data.read(object), type));
  }

  private void writeResult(String object, String decision, MappedType type, Object result) {
    if (StringUtils.isBlank(object)) {
      throw RuleErrors.mapping(Errors.NO_RESULTS_OBJECT);
    }
    if (type instanceof MappedType.CompositeObject composite) {
      writeFields(object, composite.components().keySet(), result instanceof Map<?, ?> row ? row : Map.of());
    } else if (result instanceof Map<?, ?> row) {
      writeFields(object, row.keySet(), row);
    } else {
      writeFields(object, List.of(decision), Collections.singletonMap(decision, result));
    }
  }

  private void writeFields(String object, Collection<?> results, Map<?, ?> values) {
    var names = results.stream().map(String::valueOf).toList();
    var missing = new TreeSet<>(names);
    missing.removeIf(name -> data.has(ProcessData.field(object, name)));
    if (!missing.isEmpty()) {
      throw RuleErrors.mapping(Errors.NO_RESULT_FIELDS.formatted(object, missing));
    }
    names.forEach(name -> write(ProcessData.field(object, name), values.get(name)));
  }

  private void write(String field, Object result) {
    data.write(field, RESULT_CONVERTER.convert(field, result, data.type(field)));
  }
}
