package com.axonivy.utils.dmn.rule.engine.mapping;

import org.apache.commons.lang3.time.DateFormatUtils;

import ch.ivyteam.ivy.scripting.objects.DateTime;

public final class DmnInputConverter implements DmnConverter<MappedType> {

  @Override
  public Object convert(String inputName, Object value, MappedType type) {
    if (value == null) {
      return null;
    }
    return switch (type) {
      case MappedType.Value simple -> simpleToDmnValue(inputName, value, simple.type());
      case MappedType.Unsupported unsupported -> throw unsupportedType(inputName, unsupported.name());
    };
  }

  private Object simpleToDmnValue(String name, Object value, DmnType type) {
    Object dmnValue = switch (value) {
      case java.util.Date date -> new DateTime(date);
      default -> value;
    };
    if (DmnType.ofJava(dmnValue.getClass()).orElse(null) != type) {
      throw wrongType(name, type.dmnName(), value);
    }
    return switch (dmnValue) {
      case DateTime dateTime -> DateFormatUtils.ISO_8601_EXTENDED_DATETIME_FORMAT.format(dateTime.toJavaDate());
      default -> type.isTemporal() ? dmnValue.toString() : dmnValue;
    };
  }
}
