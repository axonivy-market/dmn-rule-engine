package com.axonivy.utils.dmn.rule.engine.evaluation;

import java.util.List;

import com.axonivy.utils.dmn.rule.engine.core.entity.DmnMessage;

public record EvaluateResponse(Object result, List<DmnMessage> messages) {}
