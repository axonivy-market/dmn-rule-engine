package com.axonivy.utils.dmn.rule.engine.program.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TestRuleSelection {

  @Test
  void of_readsADecisionWhoseNameHasTheSeparator() {
    var selection = new RuleSelection("discount", "net/gross");

    assertThat(RuleSelection.of(selection.value())).isEqualTo(selection);
  }
}
