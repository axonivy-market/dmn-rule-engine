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

    assertThat(items).extracting(SelectItem::id, SelectItem::label, SelectItem::icon).containsExactly(
        tuple("broken", "broken (cannot be read)", "⚠️"),
        tuple("discount#discount", "discount › discount", "📋"),
        tuple("numbers#doubled", "numbers › doubled", "📋"),
        tuple("numbers#tripled", "numbers › tripled", "📋"));
    assertThat(items).extracting(SelectItem::description).zipSatisfy(List.of(
        "The DMN engine cannot read the model: ",
        "in: country: string, purchaseAmount: number, type: string · out: number",
        "in: a: number · out: number",
        "in: b: number · out: number"), (description, start) -> assertThat(description).startsWith(start));
  }
}
