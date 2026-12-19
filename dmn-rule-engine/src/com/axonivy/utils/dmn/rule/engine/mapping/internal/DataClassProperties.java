package com.axonivy.utils.dmn.rule.engine.mapping.internal;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;

import ch.ivyteam.ivy.scripting.objects.CompositeObject;

/**
 * The properties of a data class: its fields that have a public getter, in declaration order, then the getters
 * without a field.
 */
public final class DataClassProperties {

  /**
   * @param type the declared type with its generics, e.g. List&lt;String&gt;
   * @param setter null if the property cannot be written
   */
  public record Property(String name, Type type, Method getter, Method setter) {

    public Object read(Object data) {
      try {
        return getter.invoke(data);
      } catch (ReflectiveOperationException ex) {
        throw new IllegalStateException(Errors.UNREADABLE.formatted(name, data.getClass().getName()), ex);
      }
    }

    public void write(Object data, Object value) {
      if (setter == null) {
        throw new IllegalArgumentException(Errors.NO_SETTER.formatted(name, data.getClass().getSimpleName()));
      }
      try {
        setter.invoke(data, value);
      } catch (ReflectiveOperationException ex) {
        throw new IllegalStateException(Errors.UNWRITABLE.formatted(name, data.getClass().getName()), ex);
      }
    }
  }

  private interface Errors {
    String UNREADABLE = "Cannot read '%s' of %s";
    String UNWRITABLE = "Cannot write '%s' of %s";
    String NO_SETTER = "the field '%s' of %s has no setter";
  }

  private static final List<String> GETTER_PREFIXES = List.of("get", "is");

  /** Reflection once per class, not on every evaluation. */
  private static final ClassValue<Map<String, Property>> PROPERTIES = new ClassValue<>() {
    @Override
    protected Map<String, Property> computeValue(Class<?> type) {
      return Collections.unmodifiableMap(scan(type));
    }
  };

  private DataClassProperties() {}

  public static List<Property> of(Class<?> dataClass) {
    return List.copyOf(PROPERTIES.get(dataClass).values());
  }

  public static Optional<Property> find(Class<?> dataClass, String name) {
    return Optional.ofNullable(PROPERTIES.get(dataClass).get(name));
  }

  private static Map<String, Property> scan(Class<?> dataClass) {
    var properties = new LinkedHashMap<String, Property>();
    addFieldProperties(dataClass, properties);
    addGetterOnlyProperties(dataClass, properties);
    return properties;
  }

  private static void addFieldProperties(Class<?> dataClass, Map<String, Property> properties) {
    for (Class<?> type : hierarchy(dataClass)) {
      for (Field field : type.getDeclaredFields()) {
        if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic()) {
          String name = field.getName();
          getter(dataClass, name).ifPresent(getter -> properties.putIfAbsent(name, property(dataClass, name, getter)));
        }
      }
    }
  }

  private static void addGetterOnlyProperties(Class<?> dataClass, Map<String, Property> properties) {
    for (Method method : dataClass.getMethods()) {
      propertyName(method).ifPresent(name -> properties.putIfAbsent(name, property(dataClass, name, method)));
    }
  }

  private static Property property(Class<?> dataClass, String name, Method getter) {
    return new Property(name, getter.getGenericReturnType(), getter, setter(dataClass, name, getter.getReturnType()));
  }

  private static Method setter(Class<?> dataClass, String name, Class<?> type) {
    try {
      Method method = dataClass.getMethod("set" + StringUtils.capitalize(name), type);
      return Modifier.isStatic(method.getModifiers()) ? null : method;
    } catch (NoSuchMethodException ex) {
      return null;
    }
  }

  /** The fields of a superclass come first. */
  private static List<Class<?>> hierarchy(Class<?> dataClass) {
    var hierarchy = new ArrayList<Class<?>>();
    for (Class<?> type = dataClass; type != null && !isBase(type); type = type.getSuperclass()) {
      hierarchy.addFirst(type);
    }
    return hierarchy;
  }

  /** CompositeObject, which every data class extends, and the types above it have no fields of the data. */
  private static boolean isBase(Class<?> type) {
    return type.isAssignableFrom(CompositeObject.class);
  }

  private static Optional<Method> getter(Class<?> dataClass, String field) {
    String suffix = StringUtils.capitalize(field);
    for (String prefix : GETTER_PREFIXES) {
      try {
        Method method = dataClass.getMethod(prefix + suffix);
        if (isGetter(method)) {
          return Optional.of(method);
        }
      } catch (NoSuchMethodException ex) {
        // the next prefix
      }
    }
    return Optional.empty();
  }

  private static Optional<String> propertyName(Method method) {
    if (!isGetter(method) || isBase(method.getDeclaringClass())) {
      return Optional.empty();
    }
    String name = method.getName();
    String suffix = name.startsWith("get") ? name.substring(3) : name.substring(2);
    return Optional.of(StringUtils.uncapitalize(suffix));
  }

  private static boolean isGetter(Method method) {
    if (Modifier.isStatic(method.getModifiers()) || !Modifier.isPublic(method.getModifiers())
        || method.getParameterCount() != 0 || method.getReturnType() == void.class) {
      return false;
    }
    String name = method.getName();
    if (name.startsWith("get") && name.length() > 3) {
      return true;
    }
    return name.startsWith("is") && name.length() > 2
        && (method.getReturnType() == boolean.class || method.getReturnType() == Boolean.class);
  }
}
