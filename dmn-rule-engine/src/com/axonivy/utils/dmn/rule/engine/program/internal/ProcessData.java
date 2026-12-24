package com.axonivy.utils.dmn.rule.engine.program.internal;

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.reflect.TypeUtils;

import ch.ivyteam.ivy.process.program.script.ScriptingService;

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

  /** IvyScript reads a null field as its default, e.g. 0 for a number, so a field path is read by its getters. */
  public Object read(String expression) {
    if (!isFieldPath(expression)) {
      return script.executeExpression(expression, Object.class).orElse(null);
    }
    Object value = data;
    for (var name : names(expression)) {
      if (value == null) {
        return null;
      }
      value = invoke(getter(value.getClass(), name).orElseThrow(() -> noField(expression)), value);
    }
    return value;
  }

  public void write(String path, Object value) {
    if (value == null) {
      script.executeScript(path + " = null;");
    } else {
      script.variable(VALUE, value).executeScript(path + " = " + VALUE + ";");
    }
  }

  private Optional<Type> declaredType(String path) {
    if (!isFieldPath(path)) {
      return Optional.empty();
    }
    Optional<Type> type = Optional.of(data.getClass());
    for (var name : names(path)) {
      type = type.flatMap(object -> getter(object, name)).map(Method::getGenericReturnType);
    }
    return type;
  }

  private static boolean isFieldPath(String expression) {
    return FIELD_PATH.matcher(expression).matches();
  }

  private static List<String> names(String path) {
    return Arrays.stream(path.split(Pattern.quote(FIELD_SEPARATOR))).skip(1).toList();
  }

  private static Optional<Method> getter(Type type, String name) {
    try {
      var properties = Introspector.getBeanInfo(TypeUtils.getRawType(type, null)).getPropertyDescriptors();
      return Arrays.stream(properties)
          .filter(property -> property.getName().equals(propertyName(name)))
          .map(PropertyDescriptor::getReadMethod)
          .filter(Objects::nonNull)
          .findFirst();
    } catch (IntrospectionException ex) {
      throw new IllegalStateException(ex);
    }
  }

  /** The getter of the field eMail is getEMail, which makes it the property EMail. */
  private static String propertyName(String field) {
    return Introspector.decapitalize(StringUtils.capitalize(field));
  }

  private static Object invoke(Method getter, Object object) {
    try {
      return getter.invoke(object);
    } catch (IllegalAccessException | InvocationTargetException ex) {
      throw new IllegalStateException(ex);
    }
  }

  private static RuntimeException noField(String path) {
    return RuleErrors.mapping(Errors.NO_FIELD.formatted(path));
  }
}
