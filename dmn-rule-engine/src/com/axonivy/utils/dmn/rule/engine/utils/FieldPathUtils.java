package com.axonivy.utils.dmn.rule.engine.utils;

/** Paths for messages, e.g. <code>[1]</code> for the second element of a list; empty for the value itself. */
public final class FieldPathUtils {

  private FieldPathUtils() {}

  public static String element(String path, int index) {
    return path + "[" + index + "]";
  }

  /** @return e.g. <code> in '[1]'</code>; nothing for an empty path */
  public static String at(String path) {
    return path.isEmpty() ? "" : " in '" + path + "'";
  }
}
