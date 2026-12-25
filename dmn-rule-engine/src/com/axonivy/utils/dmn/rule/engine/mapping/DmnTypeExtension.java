package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.apache.commons.lang3.ClassUtils;
import org.kie.dmn.feel.lang.types.BuiltInType;
import org.kie.dmn.feel.util.BuiltInTypeUtils;

/** Adds to {@link BuiltInTypeUtils} of KIE what it lacks. */
public final class DmnTypeExtension {

  private static final Set<BuiltInType> SUPPORTED_TYPES = Set.of(BuiltInType.STRING, BuiltInType.BOOLEAN,
      BuiltInType.NUMBER, BuiltInType.DATE, BuiltInType.TIME, BuiltInType.DATE_TIME);

  // KIE gives all three types for each of these classes
  private static final Map<Class<?>, BuiltInType> TEMPORAL_TYPES = Map.of(
      LocalDate.class, BuiltInType.DATE,
      LocalTime.class, BuiltInType.TIME,
      LocalDateTime.class, BuiltInType.DATE_TIME);

  private DmnTypeExtension() {}

  public static Optional<BuiltInType> ofDmn(String name) {
    return supported(Set.of(BuiltInTypeUtils.determineTypeFromName(name)));
  }

  public static Optional<BuiltInType> ofJava(Type javaType) {
    if (!(javaType instanceof Class<?> javaClass)) {
      return Optional.empty();
    }
    if (TEMPORAL_TYPES.containsKey(javaClass)) {
      return Optional.of(TEMPORAL_TYPES.get(javaClass));
    }
    return supported(BuiltInTypeUtils.determineTypesFromClass(ClassUtils.primitiveToWrapper(javaClass)));
  }

  public static boolean isTemporal(BuiltInType type) {
    return TEMPORAL_TYPES.containsValue(type);
  }

  private static Optional<BuiltInType> supported(Set<?> types) {
    return SUPPORTED_TYPES.stream().filter(type -> types.equals(Set.of(type))).findFirst();
  }
}
