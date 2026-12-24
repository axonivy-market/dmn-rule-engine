package com.axonivy.utils.dmn.rule.engine.program.internal;

import java.util.Collection;
import java.util.Map;
import java.util.TreeSet;

import org.apache.commons.lang3.StringUtils;

import com.axonivy.utils.dmn.rule.engine.mapping.DmnResultConverter;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType;

final class ResultMapping {

  private interface Errors {
    String NO_OBJECT = "Choose the object the results go to, e.g. in.order, in Results to.";
    String NO_FIELDS = "%s has no field for the results %s: each result fills the field with its name.";
  }

  private static final DmnResultConverter CONVERTER = new DmnResultConverter();

  private ResultMapping() {}

  /**
   * The result fills the field of the object named like the decision, else a structure fills the fields named like
   * its components, whether the decision declares its type or not, else the result is the object itself.
   */
  public static void write(ProcessData data, String object, String decision, MappedType type, Object result) {
    if (StringUtils.isBlank(object)) {
      throw RuleErrors.mapping(Errors.NO_OBJECT);
    }
    var field = ProcessData.field(object, decision);
    if (data.has(field)) {
      write(data, field, result);
    } else if (type instanceof MappedType.CompositeObject composite) {
      var row = result instanceof Map<?, ?> structure ? structure : Map.of();
      writeComponents(data, object, composite.components().keySet(), row);
    } else if (result instanceof Map<?, ?> row) {
      writeComponents(data, object, row.keySet(), row);
    } else {
      write(data, object, result);
    }
  }

  private static void writeComponents(ProcessData data, String object, Collection<?> components, Map<?, ?> row) {
    var names = components.stream().map(String::valueOf).toList();
    var missing = new TreeSet<>(names);
    missing.removeIf(component -> data.has(ProcessData.field(object, component)));
    if (!missing.isEmpty()) {
      throw RuleErrors.mapping(Errors.NO_FIELDS.formatted(object, missing));
    }
    names.forEach(component -> write(data, ProcessData.field(object, component), row.get(component)));
  }

  private static void write(ProcessData data, String field, Object result) {
    data.write(field, CONVERTER.convert(field, result, data.type(field)));
  }
}
