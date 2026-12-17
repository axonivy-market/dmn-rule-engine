package com.axonivy.utils.dmn.rule.engine;

import com.axonivy.utils.dmn.rule.engine.engine.DmnEngine;
import com.axonivy.utils.dmn.rule.engine.engine.RuleEngineClient;
import com.axonivy.utils.dmn.rule.engine.engine.internal.Engines;

/** Java API of the rule engine: check and evaluate DMN files. */
public final class RuleEngine {

  private static volatile DmnEngine engine;

  private RuleEngine() {}

  /**
   * @return the client of the internal JIT executor
   */
  public static RuleEngineClient client() {
    if (engine != null) {
      return RuleEngineClient.builder().engine(engine).build();
    }
    return Engines.client();
  }

  /** Overrides the engine, e.g. in tests; null restores the application's engine. */
  public static void engine(DmnEngine replacement) {
    engine = replacement;
  }
}
