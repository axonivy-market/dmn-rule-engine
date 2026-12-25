# DMN Rule Engine

[![CI Build](https://github.com/axonivy-market/dmn-rule-engine/actions/workflows/ci.yml/badge.svg)](https://github.com/axonivy-market/dmn-rule-engine/actions/workflows/ci.yml)

Evaluate DMN decision tables in Axon Ivy processes. The DMN engine of Apache KIE runs inside the Axon Ivy Engine, so
there is no extra server to run.

Read our [documentation](dmn-rule-engine-product/README.md).

## Modules

| Module | Content |
| --- | --- |
| [dmn-rule-engine](dmn-rule-engine) | The connector: the Business Rule element, the Java API `RuleEngine`, the mapping between process data and DMN, and the DMN engine of Apache KIE 10.2.0 |
| [dmn-rule-engine-demo](dmn-rule-engine-demo) | The demos: invoice discounts decided by a DMN table, and the review of an invoice the rules cannot decide |
| [dmn-rule-engine-test](dmn-rule-engine-test) | The tests of the connector and of the demos |
| [dmn-rule-engine-product](dmn-rule-engine-product) | The Market product: its README and `product.json` |

## Build and test

You need Java 25, Maven and the Axon Ivy Engine 14.0.3.

| Command | What runs |
| --- | --- |
| `mvn verify` | The build, and the tests of the connector and of the demos |
| `mvn verify -P e2e.test` | The E2E tests only, such as a complex model (`dmn/insurance.dmn`) with structures, a BKM, UNIQUE and COLLECT tables and date arithmetic. CI runs them in the workflow E2E-Build, every Sunday and on demand. |
