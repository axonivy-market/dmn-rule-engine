package com.axonivy.utils.dmn.rule.engine;

import static com.axonivy.utils.dmn.rule.engine.DmnModels.NO_DMN;
import static com.axonivy.utils.dmn.rule.engine.DmnModels.TWO_DECISIONS;
import static com.axonivy.utils.dmn.rule.engine.DmnModels.discount;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.axonivy.utils.dmn.rule.engine.engine.DmnEngine;
import com.axonivy.utils.dmn.rule.engine.engine.DmnResult;
import com.axonivy.utils.dmn.rule.engine.engine.RuleEngineClient;
import com.axonivy.utils.dmn.rule.engine.engine.entity.DmnMessage;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;

import ch.ivyteam.ivy.environment.IvyTest;

@IvyTest
class TestDmnEngines {

  @Test
  void client_usesTheJitEngine() {
    var client = RuleEngine.client();
    Map<String, Object> input = Map.of("purchaseAmount", 1200, "type", "Gold", "country", "DE");

    var decision = client.evaluate(discount(), input).decision("discount").orElseThrow();

    assertThat(client.validate(discount()).valid()).isTrue();
    assertThat(client.validate(NO_DMN).valid()).isFalse();
    assertThat(decision.result()).hasToString("15");
  }

  @Test
  void missingInput_failsOnlyTheDecisionThatNeedsIt() {
    var result = RuleEngine.client().evaluate(TWO_DECISIONS, Map.of("a", 2));

    var doubled = result.decision("doubled").orElseThrow();
    var tripled = result.decision("tripled").orElseThrow();
    assertThat(doubled.succeeded()).isTrue();
    assertThat(doubled.result()).isEqualTo(4);
    assertThat(tripled.succeeded()).isFalse();
    assertThat(tripled.messages()).extracting(DmnMessage::message)
        .anySatisfy(message -> assertThat(message).contains("Required dependency 'b' not found"));
  }

  @Test
  void brokenEngine_throwsRuleEngineException() {
    var client = RuleEngineClient.builder().engine(engine(() -> {
      throw new IllegalStateException("out of memory");
    })).build();

    assertThatThrownBy(() -> client.evaluate(NO_DMN, Map.of())).isExactlyInstanceOf(RuleEngineException.class)
        .hasMessageContaining("out of memory");
  }

  private static DmnEngine engine(Supplier<DmnResult> evaluate) {
    return new DmnEngine() {

      @Override
      public List<DmnMessage> validate(String dmn) {
        return List.of();
      }

      @Override
      public DmnResult evaluate(String dmn, Map<String, Object> input) {
        return evaluate.get();
      }
    };
  }
}
