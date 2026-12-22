package com.axonivy.utils.dmn.rule.engine.evaluation;

import java.util.List;

import com.axonivy.utils.dmn.rule.engine.engine.entity.DmnMessage;

public record EvaluateResponse(String model, String decision, Object result, List<DmnMessage> messages) {}
