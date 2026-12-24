package com.axonivy.utils.dmn.rule.engine.program.internal;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

import org.apache.commons.lang3.StringUtils;

import com.axonivy.utils.dmn.rule.engine.RuleEngine;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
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
    String NO_INPUT_FIELDS = "%s has no field for the inputs %s: each input reads the field with its name.";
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
      var decision = client.describe(file.content()).decisions().get(selection.decision());
      // the evaluation refuses an unknown decision and names the decisions of the model
      var inputs = decision == null ? Map.<String, MappedType>of() : decision.inputs();
      var input = readInputs(config.get(Conf.INPUT), inputs);
      var response = Evaluator.evaluate(client, file, selection.decision(), input);
      writeResult(config.get(Conf.OUTPUT), selection.decision(), decision.type(), response.result());
    }
  }

  /** Each input reads the field of the object with its name; the only input may read the object itself. */
  private Map<String, Object> readInputs(String object, Map<String, MappedType> inputs) {
    if (inputs.isEmpty()) {
      return Map.of();
    }
    if (StringUtils.isBlank(object)) {
      throw RuleErrors.mapping(Errors.NO_INPUTS_OBJECT);
    }
    var values = new HashMap<String, Object>();
    var missing = new TreeSet<String>();
    inputs.forEach((input, type) -> {
      var field = ProcessData.field(object, input);
      if (data.has(field)) {
        values.put(input, INPUT_CONVERTER.convert(field, data.read(field), type));
      } else if (inputs.size() == 1) {
        values.put(input, INPUT_CONVERTER.convert(object, data.read(object), type));
      } else {
        missing.add(input);
      }
    });
    if (!missing.isEmpty()) {
      throw RuleErrors.mapping(Errors.NO_INPUT_FIELDS.formatted(object, missing));
    }
    return values;
  }

  /**
   * The result fills the field of the object named like the decision, else a structure fills the fields named like
   * its components, whether the decision declares its type or not, else the result is the object itself.
   */
  private void writeResult(String object, String decision, MappedType type, Object result) {
    if (StringUtils.isBlank(object)) {
      throw RuleErrors.mapping(Errors.NO_RESULTS_OBJECT);
    }
    var field = ProcessData.field(object, decision);
    if (data.has(field)) {
      write(field, result);
    } else if (type instanceof MappedType.CompositeObject composite) {
      var row = result instanceof Map<?, ?> structure ? structure : Map.of();
      writeComponents(object, composite.components().keySet(), row);
    } else if (result instanceof Map<?, ?> row) {
      writeComponents(object, row.keySet(), row);
    } else {
      write(object, result);
    }
  }

  private void writeComponents(String object, Collection<?> components, Map<?, ?> row) {
    var names = components.stream().map(String::valueOf).toList();
    var missing = new TreeSet<>(names);
    missing.removeIf(component -> data.has(ProcessData.field(object, component)));
    if (!missing.isEmpty()) {
      throw RuleErrors.mapping(Errors.NO_RESULT_FIELDS.formatted(object, missing));
    }
    names.forEach(component -> write(ProcessData.field(object, component), row.get(component)));
  }

  private void write(String field, Object result) {
    data.write(field, RESULT_CONVERTER.convert(field, result, data.type(field)));
  }
}
