package com.axonivy.utils.dmn.rule.engine.program.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.axonivy.utils.dmn.rule.engine.DmnModels;
import com.axonivy.utils.dmn.rule.engine.RuleEngine;
import com.axonivy.utils.dmn.rule.engine.project.DmnFile;

import ch.ivyteam.ivy.environment.IvyTest;
import ch.ivyteam.ivy.process.program.ui.select.SelectItem;

@IvyTest
class TestDecisionItems {

  @Test
  void of_offersEachDecisionOfEachFileByName() {
    var files = List.of(new DmnFile("numbers", "shop", DmnModels.TWO_DECISIONS),
        new DmnFile("discount", "shop", DmnModels.discount()), new DmnFile("broken", "shop", DmnModels.NO_DMN));

    var items = DecisionItems.of(RuleEngine.client(), files);

    assertThat(items)
        .extracting(SelectItem::id, SelectItem::label, SelectItem::icon, SelectItem::description)
        .containsExactly(
            tuple("broken#", "broken", "⚠️", "cannot be read"),
            tuple("discount#discount", "discount › discount", "📋", null),
            tuple("numbers#doubled", "numbers › doubled", "📋", null),
            tuple("numbers#tripled", "numbers › tripled", "📋", null));
  }
}
