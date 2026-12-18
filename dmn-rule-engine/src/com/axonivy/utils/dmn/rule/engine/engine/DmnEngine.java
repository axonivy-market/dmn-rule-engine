package com.axonivy.utils.dmn.rule.engine.engine;

import java.util.List;
import java.util.Map;

import com.axonivy.utils.dmn.rule.engine.engine.entity.DmnMessage;

/** A client runs the engine on a worker thread: no Ivy environment, no thread locals or locks of the caller. */
public interface DmnEngine {

  List<DmnMessage> validate(String dmn);

  DmnResult evaluate(String dmn, Map<String, Object> input);
}
