package com.axonivy.utils.dmn.rule.engine.program.internal;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

import org.apache.commons.lang3.StringUtils;

import com.axonivy.utils.dmn.rule.engine.mapping.DmnInputConverter;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType;

final class InputMapping {

  private interface Errors {
    String NO_OBJECT = "Choose the object the inputs come from, e.g. in.order, in Inputs from.";
    String NO_FIELDS = "%s has no field for the inputs %s: each input reads the field with its name.";
  }

  private static final DmnInputConverter CONVERTER = new DmnInputConverter();

  private InputMapping() {}

  /** Each input reads the field of the object with its name; the only input may read the object itself. */
  public static Map<String, Object> read(ProcessData data, String object, Map<String, MappedType> inputs) {
    if (inputs.isEmpty()) {
      return Map.of();
    }
    if (StringUtils.isBlank(object)) {
      throw RuleErrors.mapping(Errors.NO_OBJECT);
    }
    var values = new HashMap<String, Object>();
    var missing = new TreeSet<String>();
    inputs.forEach((input, type) -> {
      var field = ProcessData.field(object, input);
      if (data.has(field)) {
        values.put(input, CONVERTER.convert(field, data.read(field), type));
      } else if (inputs.size() == 1) {
        values.put(input, CONVERTER.convert(object, data.read(object), type));
      } else {
        missing.add(input);
      }
    });
    if (!missing.isEmpty()) {
      throw RuleErrors.mapping(Errors.NO_FIELDS.formatted(object, missing));
    }
    return values;
  }
}
