package com.axonivy.utils.dmn.rule.engine.engine;

import java.util.List;
import java.util.Map;

import com.axonivy.utils.dmn.rule.engine.engine.entity.DmnMessage;

public interface DmnEngine {

  List<DmnMessage> validate(String dmn);

  DmnModelInfo describe(String dmn);

  DmnResult evaluate(String dmn, String decision, Map<String, Object> input);
}
