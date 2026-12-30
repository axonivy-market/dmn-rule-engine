# DMN Rule Engine

DMN rules for Axon Ivy projects, next to the Axon Ivy Designer: **New DMN Rule** creates a decision table whose inputs and outputs come from the data classes of the project.

## Requirements

The Axon Ivy Designer extension (`axonivy.vscode-designer-14`): this extension adds to its menus. New DMN Rule reads the data classes that its engine compiled: it needs a Designer that shares them with other extensions.

## New DMN Rule

**Axon Ivy > New > New DMN Rule** in the menu of a file of a project, or **Axon Ivy: New DMN Rule** in the command palette, asks for the project and a name, writes `dmn/<name>.dmn` with a default table and opens a page to choose a data class as input and one as output. **Create decision table** writes the table from their fields; **Skip** keeps the default one. The rule file opens when the page closes. The name follows the rule of the Designer for artifact ids, e.g. `member-discount`.

## The decision table

A DMN 1.5 file with one decision table, hit policy FIRST and a placeholder row:

- The input data class is one input data, e.g. `invoice`, with a column per value down through the data classes it contains: `invoice.customer.tier`. A list is one column.
- The output data class types the result of the decision, with a column per field. A single output field is the result itself.
- Values are texts, numbers, truth values, dates and times.

Some fields are left out; the page marks them. The table is created from the other fields, as long as there is one:

- fields of other types, e.g. enums, durations, maps and objects of plain Java classes, and data classes with only such fields
- fields that lead back to a data class that contains them, e.g. `parent` of a `Person` that is a `Person`
- fields named like a keyword of the expression language FEEL, e.g. `function` or `in`, or with a `$`

The decision is named like the rule, e.g. `member_discount`, or like the single output field. A name that FEEL cannot read or that a field already has gets an addition: `totalResult` for a rule `total` whose output has a field `total`, `partyInput` for a data class `Party` with a field `party`. The name of the file stays.

Add your rules above the placeholder row, which matches everything.

## Run the rule

The Business Rule element of the connector `dmn-rule-engine` evaluates the decision in a process: **Inputs from** is an object of the input data class, and **Results to** is an object of the output data class.

| Field of the data class                                     | Column          | Business Rule element |
| ----------------------------------------------------------- | --------------- | --------------------- |
| `String`                                                    | `string`        | yes                   |
| `Boolean`                                                   | `boolean`       | yes                   |
| `Number`, `Integer`, `Long`, `Double`, `BigDecimal`, ...    | `number`        | yes                   |
| `java.time.LocalDate`                                       | `date`          | yes                   |
| `java.time.LocalTime`                                       | `time`          | yes                   |
| `java.time.LocalDateTime`                                   | `date and time` | yes                   |
| `Date`, `Time`, `DateTime` of Axon Ivy and `java.util.Date` | as above        | not yet: an error     |
| a `List` of one of these types or of a data class           | a list type     | like its elements     |

## Known limits

- Every output column writes its field, also with an empty value: choose an output data class with only the fields the rules decide. The page warns when input and output are the same data class.
