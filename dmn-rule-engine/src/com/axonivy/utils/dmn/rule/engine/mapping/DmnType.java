package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.kie.dmn.feel.lang.types.BuiltInType;
import org.kie.dmn.feel.util.BuiltInTypeUtils;

import ch.ivyteam.ivy.scripting.objects.Date;
import ch.ivyteam.ivy.scripting.objects.DateTime;
import ch.ivyteam.ivy.scripting.objects.Time;

/** A type of DMN that values of process data are mapped to. */
public enum DmnType {

  STRING(BuiltInType.STRING, String.class),
  BOOLEAN(BuiltInType.BOOLEAN, Boolean.class, boolean.class),
  NUMBER(BuiltInType.NUMBER, Number.class, Integer.class, Long.class, Short.class, Byte.class, Double.class,
      Float.class, BigDecimal.class, BigInteger.class, int.class, long.class, short.class, byte.class, double.class,
      float.class),
  DATE(BuiltInType.DATE, Date.class, LocalDate.class),
  TIME(BuiltInType.TIME, Time.class, LocalTime.class),
  DATE_AND_TIME(BuiltInType.DATE_TIME, DateTime.class, java.util.Date.class, LocalDateTime.class);

  private static final Map<Class<?>, DmnType> BY_JAVA_CLASS = new HashMap<>();

  static {
    for (DmnType type : values()) {
      type.javaClasses.forEach(javaClass -> BY_JAVA_CLASS.put(javaClass, type));
    }
  }

  private final BuiltInType feelType;
  private final List<Class<?>> javaClasses;

  DmnType(BuiltInType feelType, Class<?>... javaClasses) {
    this.feelType = feelType;
    this.javaClasses = List.of(javaClasses);
  }

  /** @return the name in a .dmn file, e.g. <code>date and time</code> */
  public String dmnName() {
    return feelType.getName();
  }

  public boolean isTemporal() {
    return this == DATE || this == TIME || this == DATE_AND_TIME;
  }

  /** @return empty for every other type, also for none and for Any */
  public static Optional<DmnType> ofDmn(String name) {
    var feelType = BuiltInTypeUtils.determineTypeFromName(name);
    return Stream.of(values()).filter(type -> type.feelType == feelType).findFirst();
  }

  /** @return empty for a data class, a list and a type that is not supported */
  public static Optional<DmnType> ofJava(Type type) {
    return Optional.ofNullable(BY_JAVA_CLASS.get(type));
  }
}
