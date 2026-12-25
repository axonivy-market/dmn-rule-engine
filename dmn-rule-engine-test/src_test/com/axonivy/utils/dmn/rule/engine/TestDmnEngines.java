package com.axonivy.utils.dmn.rule.engine;

import static com.axonivy.utils.dmn.rule.engine.DmnModels.NO_DMN;
import static com.axonivy.utils.dmn.rule.engine.DmnModels.discount;
import static com.axonivy.utils.dmn.rule.engine.utils.DmnMessageUtils.hasErrors;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.axonivy.utils.dmn.rule.engine.engine.DmnEngine;
import com.axonivy.utils.dmn.rule.engine.engine.DmnModelInfo;
import com.axonivy.utils.dmn.rule.engine.engine.DmnResult;
import com.axonivy.utils.dmn.rule.engine.engine.RuleEngineClient;
import com.axonivy.utils.dmn.rule.engine.engine.entity.DmnMessage;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException.ErrorCode;
import com.axonivy.utils.dmn.rule.engine.jit.KieDmnEngine;

import ch.ivyteam.ivy.environment.IvyTest;

@IvyTest
class TestDmnEngines {

  @Test
  void client_usesTheJitEngine() {
    var client = RuleEngine.client();
    Map<String, Object> input = Map.of("purchaseAmount", 1200, "type", "Gold", "country", "DE");

    var decision = client.evaluate(discount(), "discount", input).decisions().get("discount");

    assertThat(hasErrors(client.validate(discount()))).isFalse();
    assertThat(hasErrors(client.validate(NO_DMN))).isTrue();
    assertThat(client.describe(discount()).decisions()).containsKey("discount");
    assertThat(decision.result()).hasToString("15");
  }

  @Test
  void evaluate_takesTheModelFromTheProject() {
    var input = Map.<String, Object>of("purchaseAmount", 1200, "type", "Gold", "country", "DE");

    assertThat(RuleEngine.evaluate("discount", "discount", input).result()).hasToString("15");
  }

  @Test
  void evaluate_needsTheCurrentProject() {
    ThrowingCallable evaluate = () -> RuleEngine.evaluate("discount", "discount", Map.of());

    var thrown = CompletableFuture.supplyAsync(() -> catchThrowable(evaluate)).join();

    assertThat(thrown).isInstanceOf(RuleEngineException.class)
        .hasMessage("There is no current project to take the model from.");
  }

  @Test
  void replacedEngine_isUsedUntilReset() {
    var replaced = new DmnResult(Map.of(), List.of());
    RuleEngine.engine(engine(() -> replaced));
    try {
      assertThat(RuleEngine.client().evaluate(discount(), "discount", Map.of())).isSameAs(replaced);
    } finally {
      RuleEngine.engine(null);
    }
    var result = RuleEngine.client().evaluate(discount(), "discount", Map.of());
    assertThat(result.decisions().keySet()).containsExactly("discount");
  }

  @ParameterizedTest
  @MethodSource("failingEngines")
  void failingEngine_throwsRuleEngineException(DmnEngine engine, ErrorCode code, String message) {
    var client = RuleEngineClient.builder().engine(engine).build();

    assertThatThrownBy(() -> client.evaluate(NO_DMN, "discount", Map.of())).hasMessageContaining(message)
        .isInstanceOfSatisfying(RuleEngineException.class, ex -> assertThat(ex.code()).isEqualTo(code));
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> failingEngines() {
    return Stream.of(
        argumentSet("broken", engine(() -> {
          throw new IllegalStateException("out of memory");
        }), null, "out of memory"),
        argumentSet("invalid model", engine(() -> {
          throw new RuleEngineException(ErrorCode.INVALID_MODEL, "no DMN", null);
        }), ErrorCode.INVALID_MODEL, "no DMN"));
  }

  static DmnEngine engine(Supplier<DmnResult> evaluate) {
    return new DmnEngine() {

      @Override
      public List<DmnMessage> validate(String dmn) {
        return List.of();
      }

      @Override
      public DmnModelInfo describe(String dmn) {
        return KieDmnEngine.instance().describe(dmn);
      }

      @Override
      public DmnResult evaluate(String dmn, String decision, Map<String, Object> input) {
        return evaluate.get();
      }
    };
  }
}
