package com.axonivy.utils.dmn.rule.engine.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.kie.dmn.feel.lang.types.BuiltInType;

import com.axonivy.utils.dmn.rule.engine.DmnModels;
import com.axonivy.utils.dmn.rule.engine.engine.DmnModelInfo;
import com.axonivy.utils.dmn.rule.engine.engine.DmnModelInfo.Decision;
import com.axonivy.utils.dmn.rule.engine.engine.DmnModelInfo.Input;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType.CompositeObject;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType.ListOf;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType.Unsupported;
import com.axonivy.utils.dmn.rule.engine.mapping.MappedType.Value;

class TestDmnModelInfoUtils {

  private static final String PARCEL = """
      <definitions xmlns="https://www.omg.org/spec/DMN/20230324/MODEL/"
          id="_parcel" name="parcel" namespace="https://axonivy.com/dmn/parcel">
        <itemDefinition name="tShipping">
          <itemComponent name="carrier"><typeRef>string</typeRef></itemComponent>
          <itemComponent name="price"><typeRef>number</typeRef></itemComponent>
        </itemDefinition>
        <itemDefinition name="tPrices" isCollection="true"><typeRef>number</typeRef></itemDefinition>
        <inputData id="_weight" name="weight"><variable name="weight" typeRef="number"/></inputData>
        <inputData id="_country" name="country"><variable name="country" typeRef="string"/></inputData>
        <inputData id="_wait" name="wait"><variable name="wait" typeRef="days and time duration"/></inputData>
        <decision id="_shipping" name="shipping">
          <variable name="shipping" typeRef="tShipping"/>
          <informationRequirement id="_shipping_prices"><requiredDecision href="#_prices"/></informationRequirement>
          <informationRequirement id="_shipping_weight"><requiredInput href="#_weight"/></informationRequirement>
          <literalExpression><text>{carrier: "Post", price: prices[1] * weight}</text></literalExpression>
        </decision>
        <decision id="_prices" name="prices">
          <variable name="prices" typeRef="tPrices"/>
          <informationRequirement id="_prices_country"><requiredInput href="#_country"/></informationRequirement>
          <literalExpression><text>if country = "CH" then [1, 2] else [3]</text></literalExpression>
        </decision>
        <decision id="_note" name="note">
          <variable name="note"/>
          <literalExpression><text>"fragile"</text></literalExpression>
        </decision>
      </definitions>
      """;

  private final DmnModelInfo info = DmnModelInfoUtils.fromKie(DmnModels.compile(PARCEL));

  @Test
  void fromKie_takesInputsAndDecisionsInTheOrderOfTheModel() {
    assertThat(info.inputs()).extracting(Input::name).containsExactly("weight", "country", "wait");
    assertThat(info.decisions()).extracting(Decision::name).containsExactly("shipping", "prices", "note");
    assertThat(info.decision("missing")).isEmpty();
  }

  @Test
  void fromKie_flagsAnInputWithAnUnsupportedType() {
    assertThat(info.inputs()).extracting(Input::type)
        .containsExactly(new Value(BuiltInType.NUMBER), new Value(BuiltInType.STRING),
            new Unsupported("days and time duration"));
  }

  @ParameterizedTest
  @MethodSource("decisions")
  void fromKie_knowsWhatADecisionNeedsAndGives(String name, List<String> inputs, MappedType type) {
    var decision = info.decision(name).orElseThrow();

    assertThat(decision.inputs()).extracting(Input::name).isEqualTo(inputs);
    assertThat(decision.type()).isEqualTo(type);
  }

  @SuppressWarnings("unused")
  static Stream<Arguments> decisions() {
    var number = new Value(BuiltInType.NUMBER);
    var shipping = new CompositeObject("tShipping",
        Map.of("carrier", new Value(BuiltInType.STRING), "price", number));
    return Stream.of(
        argumentSet("a composite object, with an input of another decision", "shipping",
            List.of("weight", "country"), shipping),
        argumentSet("a list", "prices", List.of("country"), new ListOf(number)),
        argumentSet("no type and no input", "note", List.of(), new Unsupported("Any")));
  }
}
