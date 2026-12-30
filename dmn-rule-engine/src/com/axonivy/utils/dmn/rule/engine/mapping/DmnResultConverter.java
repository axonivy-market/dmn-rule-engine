package com.axonivy.utils.dmn.rule.engine.mapping;

import java.lang.reflect.Array;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalQueries;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.apache.commons.lang3.ClassUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.apache.commons.lang3.reflect.TypeUtils;
import org.kie.dmn.feel.lang.types.BuiltInType;

import ch.ivyteam.ivy.scripting.objects.CompositeObject;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.DeserializationConfig;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.deser.BeanDeserializerBuilder;
import tools.jackson.databind.deser.SettableBeanProperty;
import tools.jackson.databind.deser.ValueDeserializerModifier;
import tools.jackson.databind.deser.std.StdScalarDeserializer;
import tools.jackson.databind.exc.InvalidDefinitionException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;
import tools.jackson.databind.exc.ValueInstantiationException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.type.LogicalType;

public final class DmnResultConverter implements DmnConverter<Type> {

  private static final ObjectMapper MAPPER = JsonMapper.builder()
      .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
      .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
      .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
      .withCoercionConfig(LogicalType.Textual,
          config -> config.setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
              .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
              .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail))
      .addModule(new SimpleModule()
          .addSerializer(BigDecimal.class, new BigDecimalSerializer())
          .addDeserializer(LocalDate.class, new LocalDateDeserializer())
          .addDeserializer(LocalTime.class, new LocalTimeDeserializer())
          .addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer())
          .setDeserializerModifier(new SupportedFieldModifier()))
      .build();
  private static final Set<Class<?>> NUMBER_TYPES = Set.of(
      Byte.class, Short.class, Integer.class, Long.class, Float.class, Double.class, BigInteger.class, BigDecimal.class,
      Number.class);

  @Override
  public Object convert(String fieldName, Object dmnValue, Type target) {
    if (!isMapped(target)) {
      throw unsupportedType(fieldName, target.getTypeName());
    }
    try {
      return MAPPER.convertValue(dmnValue, MAPPER.constructType(target));
    } catch (UnrecognizedPropertyException ex) {
      throw noField(fieldName, ex.getReferringClass(), ex.getPropertyName());
    } catch (JacksonException ex) {
      throw wrongResultValue(fieldName, dmnValue, target, ex);
    }
  }

  private static IllegalArgumentException wrongResultValue(String name, Object dmnValue, Type target,
      JacksonException exception) {
    var path = new StringBuilder(name);
    Object value = dmnValue;
    Type type = target;
    for (var reference : exception.getPath()) {
      String property = reference.getPropertyName();
      int index = reference.getIndex();
      if (property != null) {
        path.append('.').append(property);
        type = componentType(type, property);
        value = componentValue(value, property);
      } else if (index >= 0) {
        path.append('[').append(index).append(']');
        type = elementType(type);
        value = itemValue(value, index);
      }
    }
    String rootCause = ExceptionUtils.getRootCauseMessage(exception);
    if (exception instanceof ValueInstantiationException) {
      return new IllegalArgumentException("$%s cannot be created: %s".formatted(rawType(type).getSimpleName(), rootCause),
          exception);
    }
    String valueType = value == null ? "null" : value.getClass().getTypeName();
    String message = WRONG_VALUE.formatted(path, value, valueType, type.getTypeName());
    if (exception instanceof InvalidDefinitionException) {
      message += " " + rootCause;
    }
    return new IllegalArgumentException(message, exception);
  }

  private static Type componentType(Type type, String component) {
    var field = FieldUtils.getDeclaredField(rawType(type), component, true);
    return field == null ? type : field.getGenericType();
  }

  private static Object componentValue(Object value, String component) {
    return value instanceof Map<?, ?> map && map.containsKey(component) ? map.get(component) : value;
  }

  private static Object itemValue(Object value, int index) {
    if (value instanceof List<?> list && index < list.size()) {
      return list.get(index);
    }
    if (value != null && value.getClass().isArray() && index < Array.getLength(value)) {
      return Array.get(value, index);
    }
    return value;
  }

  private static boolean isMapped(Type type) {
    if (isList(type)) {
      boolean creatable = isIvyList(type) || rawType(type).isAssignableFrom(ArrayList.class);
      return creatable && isMapped(elementType(type));
    }
    var builtIn = DmnTypes.ofJava(type);
    if (builtIn.filter(BuiltInType.NUMBER::equals).isPresent()) {
      return NUMBER_TYPES.contains(ClassUtils.primitiveToWrapper(rawType(type)));
    }
    return builtIn.isPresent() || isDataClass(type);
  }

  private static boolean isMapped(JavaType type) {
    if (type.isCollectionLikeType()) {
      Class<?> rawType = type.getRawClass();
      JavaType element = type.getContentType();
      boolean creatable = isIvyList(rawType) || rawType.isAssignableFrom(ArrayList.class);
      return creatable && element != null && isMapped(element);
    }
    Class<?> rawType = type.getRawClass();
    var builtIn = DmnTypes.ofJava(rawType);
    if (builtIn.filter(BuiltInType.NUMBER::equals).isPresent()) {
      return NUMBER_TYPES.contains(ClassUtils.primitiveToWrapper(rawType));
    }
    return builtIn.isPresent() || isDataClass(rawType);
  }

  private static boolean isList(Type type) {
    return TypeUtils.isAssignable(type, Collection.class);
  }

  private static boolean isIvyList(Type type) {
    return rawType(type) == ch.ivyteam.ivy.scripting.objects.List.class;
  }

  private static boolean isDataClass(Type type) {
    Class<?> dataClass = rawType(type);
    return CompositeObject.class.isAssignableFrom(dataClass) && !Modifier.isAbstract(dataClass.getModifiers());
  }

  private static Type elementType(Type list) {
    return list instanceof ParameterizedType parameterized ? parameterized.getActualTypeArguments()[0] : Object.class;
  }

  private static Class<?> rawType(Type type) {
    return Optional.<Class<?>> ofNullable(TypeUtils.getRawType(type, null)).orElse(Object.class);
  }

  private static final class SupportedFieldModifier extends ValueDeserializerModifier {

    @Override
    public BeanDeserializerBuilder updateBuilder(DeserializationConfig config, BeanDescription.Supplier description,
        BeanDeserializerBuilder builder) {
      var properties = new ArrayList<SettableBeanProperty>();
      builder.getProperties().forEachRemaining(properties::add);
      properties.stream()
          .filter(property -> !isMapped(property.getType()))
          .forEach(property -> builder.addOrReplaceProperty(
              property.withValueDeserializer(new UnsupportedFieldDeserializer(property.getType())), true));
      return builder;
    }
  }

  private static final class UnsupportedFieldDeserializer extends ValueDeserializer<Object> {

    private final JavaType type;

    UnsupportedFieldDeserializer(JavaType type) {
      this.type = type;
    }

    @Override
    public Object deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
      return context.reportBadDefinition(type,
          "type %s is unsupported.".formatted(type.getRawClass().getTypeName()));
    }
  }

  private static final class BigDecimalSerializer extends ValueSerializer<BigDecimal> {

    @Override
    public void serialize(BigDecimal value, JsonGenerator generator, SerializationContext context) throws JacksonException {
      if (value.stripTrailingZeros().scale() <= 0) {
        generator.writeNumber(value.toBigIntegerExact());
      } else {
        generator.writeNumber(value);
      }
    }
  }

  private static final class LocalDateDeserializer extends StdScalarDeserializer<LocalDate> {

    LocalDateDeserializer() {
      super(LocalDate.class);
    }

    @Override
    public LocalDate deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
      String value = textValue(parser, context, LocalDate.class);
      try {
        return LocalDate.parse(value);
      } catch (DateTimeParseException ex) {
        return context.reportInputMismatch(LocalDate.class, "Invalid ISO date '%s'", value);
      }
    }
  }

  private static final class LocalTimeDeserializer extends StdScalarDeserializer<LocalTime> {

    LocalTimeDeserializer() {
      super(LocalTime.class);
    }

    @Override
    public LocalTime deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
      String value = textValue(parser, context, LocalTime.class);
      try {
        return LocalTime.parse(value, DateTimeFormatter.ISO_TIME);
      } catch (DateTimeParseException ex) {
        return context.reportInputMismatch(LocalTime.class, "Invalid ISO time '%s'", value);
      }
    }
  }

  private static final class LocalDateTimeDeserializer extends StdScalarDeserializer<LocalDateTime> {

    LocalDateTimeDeserializer() {
      super(LocalDateTime.class);
    }

    @Override
    public LocalDateTime deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
      String value = textValue(parser, context, LocalDateTime.class);
      try {
        TemporalAccessor parsed = DateTimeFormatter.ISO_DATE_TIME.parse(value);
        LocalDateTime local = LocalDateTime.from(parsed);
        ZoneOffset offset = parsed.query(TemporalQueries.offset());
        if (offset != null) {
          return local.atOffset(offset).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        }
        ZoneId zone = parsed.query(TemporalQueries.zone());
        return zone == null ? local : local.atZone(zone).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
      } catch (DateTimeException ex) {
        return context.reportInputMismatch(LocalDateTime.class, "Invalid ISO date-time '%s'", value);
      }
    }
  }

  private static String textValue(JsonParser parser, DeserializationContext context, Class<?> targetType)
      throws JacksonException {
    if (!parser.hasToken(JsonToken.VALUE_STRING)) {
      return context.reportInputMismatch(targetType, "Expected ISO text, got %s", parser.currentToken());
    }
    return parser.getString();
  }
}
