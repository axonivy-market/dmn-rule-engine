# DMN Rule Engine

*[Deutsche Version](README_DE.md)*

Keep the business rules of your processes in [DMN](https://www.omg.org/dmn/) decision tables, as `.dmn` files of your Axon Ivy project. The DMN engine of Apache KIE evaluates them inside the Axon Ivy Engine, so there is nothing else to install or run.

- **Business Rule element:** a process element that evaluates a decision with your process data and writes the result back.
- **Java API:** `RuleEngine.evaluate` evaluates a decision from your own code.
- **Clear errors:** every error is a BPMN error whose code starts with `rule:engine`, so one error boundary event catches all of them.

## Demo

The demo pages are in English, German, French, Spanish and Japanese.

### Invoice discount

Start **Rule Engine Demo: invoice discount**. It shows an invoice with six lines, whose discounts are decided by the table of `dmn/invoice-discount.dmn`. Change the invoice and click **Apply rules** to see the discounts, the total and the rule that decided.

Try these:

1. **Customer tier:** change Silver to Gold. The discount goes from 2 % to 5 %, and the special discount from 0.5 % for the 4 categories to 1 % for the 3 accessory lines.
2. **Categories:** move a line to another category. With fewer accessory lines or fewer categories, another rule decides the special discount.
3. **Order amount:** change the laptops from 4 to 5. The order amount goes from 9,200 to 10,400, and a Silver customer gets 4 % instead of 2 %.
4. **The table:** change `dmn/invoice-discount.dmn` in the Designer and click **Apply rules** again. The next evaluation uses the changed file.

How the demo is built:

- The callable sub-process `InvoicePricing`, `price(Invoice)`, sums the lines into the order amount, runs a Business Rule element with **Inputs from** and **Results to** both set to `in.invoice`, and applies the discounts. If the rules fail, it returns the error in `errorCode` and `errorMessage`.
- The table `invoice_discount` has 16 rules and the hit policy FIRST: the first rule that matches decides. Two of its columns compute their value from the lines of the invoice, in FEEL: `count(invoice.lines[category = "Accessories"])` and `count(distinct values(invoice.lines.category))`.

### An error of the rules

Start **Rule Engine Demo: an error of the rules** and click **Next**. The Gold invoice matches two rules of `dmn/invoice-discount-unique.dmn`, a copy of the table with the hit policy UNIQUE, so the rules cannot decide. The Business Rule element throws `rule:engine:dmn:evaluation_failed`, its error boundary event catches it, and a task asks a person to approve or reject the invoice. If you change the customer tier before you click **Next**, the rules decide and no task is created.

The error boundary event catches only `rule:engine:dmn:evaluation_failed`. Other errors, such as a missing DMN file, are faults of the process and are not handled there.

## Setup

### Install

Install the product from the Market. It adds the connector `dmn-rule-engine` to your project as a dependency, and can import the demo project `dmn-rule-engine-demo`. The connector has no variables.

### Create a DMN rule

The VS Code extension **Axon Ivy DMN Rules** (`axonivy.dmn-rule-engine`) creates a decision table from the data classes of your project. It works next to the Axon Ivy Designer extension.

1. Choose **Axon Ivy > New > New DMN Rule** in the menu of a file of your project, or **Axon Ivy: New DMN Rule** in the command palette.
2. Choose the project and enter a name, for example `member-discount`. The rule is the file `dmn/member-discount.dmn`.
3. Choose a data class as input and one as output, and click **Create decision table**. Or click **Skip** to keep a default table with one text input and one text output.
4. The file opens. Add your rules above the placeholder rule, which matches everything.
5. Use the decision in a process, as described below: **Inputs from** is an object of the input data class, for example `in.invoice`, and **Results to** is an object of the output data class.

The input data class becomes one input with a column for each value, also of the data classes it contains, for example `invoice.customer.tier`. The output data class becomes the result with a column for each field.

- **Dates and times:** use the types of `java.time` in these data classes. The extension also takes the Axon Ivy types `Date`, `Time` and `DateTime` and `java.util.Date` into the table, but the Business Rule element refuses them, see [Supported types](#supported-types).
- **Output:** every output column writes its field, also with an empty value. Choose an output data class with only the fields the rules decide, not the data class of the input.
- **Left out:** fields the table cannot use are left out, and the page marks them: other types such as enums, names that are keywords of the expression language FEEL such as `function`, and fields that lead back to a data class that contains them.

### Add a DMN file

Put your model directly into the `dmn` folder of your project, as `dmn/<model>.dmn`. The name of the file is the name of the model. Edit it with a DMN editor, for example the DMN editor of Apache KIE.

- The DMN files of the projects your project requires count too, also of packed projects (`.iar`).
- If two files have the same name, the one of your own project wins over the one of a required project. Between two required projects, the first in the order of Axon Ivy wins.

### Use a decision in a process

1. Add a **Program** element and choose the Java class `com.axonivy.utils.dmn.rule.engine.BusinessRuleElement`.
2. In its mask, set:
   - **Decision:** each decision of the DMN files is listed as `model › decision`. A file the DMN engine cannot read is marked with ⚠️, and the element gives the reason when it runs.
   - **Inputs from:** the object the inputs come from: an Axon Ivy data class such as `in.invoice`, or a value for a decision with a single input. Objects of plain Java classes are not supported.
   - **Results to:** the object the result goes to: an Axon Ivy data class, or a field for a result that is a single value.

Fields are matched by name:

- **Inputs:** each input of the decision reads the field with its name, for example the input `orderAmount` reads `in.invoice.orderAmount`. A decision with a single input may read the object itself, for example `in.customer.age`.
- **Results:** the result fills the field named like the decision. Otherwise, a structure fills the fields named like its components. Otherwise, the result is written to the object itself.
- Fields are read through their getters, so an empty number stays empty (`null`).

### Errors

Catch the errors with an error boundary event. The code `rule:engine` catches all of them, and the message of the error gives the cause.

| Error code | Raised when |
| --- | --- |
| `rule:engine:mapping` | No decision is chosen, the object of the inputs or of the results is missing, a field is missing, or a value doesn't fit its type. |
| `rule:engine:dmn:model_not_found` | The project has no DMN file with the name of the model. |
| `rule:engine:dmn:invalid_model` | The DMN engine cannot read the model. |
| `rule:engine:dmn:decision_not_found` | The model has no such decision. The message lists its decisions. |
| `rule:engine:dmn:evaluation_failed` | The decision failed, for example because two rules of a UNIQUE table match. |
| `rule:engine:dmn` | The DMN engine failed for another reason. |

### Evaluate a decision in Java

```java
EvaluateResponse response = RuleEngine.evaluate("discount", "discount",
    Map.of("purchaseAmount", 1200, "type", "Gold", "country", "DE"));
response.result();     // 15
response.messages();   // warnings of the engine, for example that no rule matched
```

- The model is a DMN file of the project, as for the Business Rule element. Only the decision you ask for and the decisions it needs are evaluated.
- An error is a `RuleEngineException`, whose `code()` is `MODEL_NOT_FOUND`, `INVALID_MODEL`, `DECISION_NOT_FOUND` or `EVALUATION_FAILED`.

### Supported types

| DMN | Process data |
| --- | --- |
| string | String |
| boolean | Boolean, boolean |
| number | Number, Integer, Long, Short, Byte, Double, Float, BigDecimal, BigInteger and their primitive types |
| date | `java.time.LocalDate` |
| time | `java.time.LocalTime` |
| date and time | `java.time.LocalDateTime` |
| structure (a type with components) | A data class: each component is the field with its name |
| list (a type that is a collection) | A List of Axon Ivy or a `java.util.List` of one of these types. An input may also be an array. |

- A type defined in the model counts as the basic type it builds on, for example `tAmount` on number.
- Dates and times go to the engine as ISO text: `2026-01-15`, `10:30:00`, `2026-01-15T10:30:00`. The type must match: a date doesn't fit a date and time.
- A data class sends only the components the model declares; its other fields stay out. A structure in a result becomes a new object of the data class of the field, also nested and in lists.
- Other types are refused. In the model, for example durations and `Any`, also when the value or the list is empty. In the process data, for example enums, the Axon Ivy types `Date`, `Time` and `DateTime`, and `java.util.Date`.

### Known limits

- A call to the DMN engine has no time limit yet, and failed calls are not logged.
- Results are not checked strictly yet: a decimal for a whole-number field is cut off (3.7 becomes 3), and a number for a date field becomes a date.
- The Axon Ivy types `Date`, `Time` and `DateTime` and `java.util.Date` are not supported yet.
- The rules change with the project: on an Axon Ivy Engine, deploy the project again to change a rule. In the Designer, the next evaluation uses the saved file.
- Each evaluation reads and compiles the model again, and the Business Rule element compiles it twice.
- Only the files directly in the `dmn` folder are found, not those in its subfolders.
- Only Axon Ivy data classes are supported for the inputs and results, not objects of plain Java classes.
- A model that imports another DMN file is refused with `rule:engine:dmn:invalid_model`.
