package com.axonivy.utils.dmn.rule.engine.program.internal;

import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.apache.commons.lang3.reflect.FieldUtils;
import org.apache.commons.lang3.reflect.TypeUtils;

import ch.ivyteam.ivy.process.program.script.ScriptingService;
import ch.ivyteam.ivy.scripting.objects.CompositeObject;

final class ProcessData {

  private interface Errors {
    String NO_FIELD = "%s is no field of the process data.";
  }

  private static final String DATA = "in";
  private static final String VALUE = "value";
  private static final String FIELD_SEPARATOR = ".";
  private static final Pattern FIELD_PATH = Pattern.compile("in(\\.[A-Za-z_$][\\w$]*)*");

  private final ScriptingService script;
  private final Object data;

  public ProcessData(ScriptingService script) {
    this.script = script;
    this.data = script.executeExpression(DATA, Object.class).orElseThrow();
  }

  public static String field(String object, String name) {
    return object + FIELD_SEPARATOR + name;
  }

  public boolean has(String path) {
    return declaredType(path).isPresent();
  }

  /** The declared type of a field path like in.order.discount, known also while the field is null. */
  public Type type(String path) {
    return declaredType(path).orElseThrow(() -> noField(path));
  }

  /** IvyScript reads a null field as its default, e.g. 0 for a number, so a field path is read field by field. */
  public Object read(String expression) {
    if (!isFieldPath(expression)) {
      return script.executeExpression(expression, Object.class).orElse(null);
    }
    Object value = data;
    for (var name : names(expression)) {
      if (value == null) {
        return null;
      }
      value = get(value, name, expression);
    }
    return value;
  }

  public void write(String path, Object value) {
    script.variable(VALUE, value).executeScript(path + " = " + VALUE + ";");
  }

  private Optional<Type> declaredType(String path) {
    if (!isFieldPath(path)) {
      return Optional.empty();
    }
    Optional<Type> type = Optional.of(data.getClass());
    for (var name : names(path)) {
      type = type.flatMap(object -> declaredField(object, name)).map(Field::getGenericType);
    }
    return type;
  }

  private static boolean isFieldPath(String expression) {
    return FIELD_PATH.matcher(expression).matches();
  }

  private static List<String> names(String path) {
    return Arrays.stream(path.split(Pattern.quote(FIELD_SEPARATOR))).skip(1).toList();
  }

  private static Optional<Field> declaredField(Type type, String name) {
    var dataClass = TypeUtils.getRawType(type, null);
    if (dataClass == null || !CompositeObject.class.isAssignableFrom(dataClass)) {
      return Optional.empty();
    }
    return Optional.ofNullable(FieldUtils.getDeclaredField(dataClass, name, true));
  }

  private static Object get(Object object, String name, String path) {
    if (!(object instanceof CompositeObject dataClass)) {
      throw noField(path);
    }
    try {
      return dataClass.get(name);
    } catch (NoSuchFieldException ex) {
      throw noField(path);
    }
  }

  private static RuntimeException noField(String path) {
    return RuleErrors.mapping(Errors.NO_FIELD.formatted(path));
  }
}
