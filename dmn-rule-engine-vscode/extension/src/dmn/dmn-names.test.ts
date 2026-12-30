import { expect, test } from 'vitest';
import { isFeelName, onlyOutput, ruleNames } from './dmn-names';

const names = (model: string, inputClass: string, inputFields: string[], outputFields: string[]) =>
  ruleNames({ model, inputClass, inputFields, outputFields, singleOutput: onlyOutput(outputFields) });

test('isFeelName: no keyword of FEEL and no other characters than letters, digits and underscores', () => {
  expect(['total', 'eMail', 'date', 'in_stock', 'ifActive', 'If', '_x', 'straße'].every(isFeelName)).toBe(true);
  expect(['in', 'if', 'function', 'null', 'a$b', '2nd', ''].some(isFeelName)).toBe(false);
});

test('onlyOutput: the output when there is one', () => {
  expect(onlyOutput(['total'])).toBe('total');
  expect(onlyOutput(['total', 'reason'])).toBeUndefined();
  expect(onlyOutput([])).toBeUndefined();
});

test('ruleNames: the input like its data class, the decision like the model or the single output', () => {
  expect(names('invoice-discount', 'Invoice', ['amount'], ['percent', 'reason'])).toEqual({
    input: 'invoice',
    decision: 'invoice_discount'
  });
  expect(names('a.b-c', 'Invoice', ['amount'], ['percent'])).toEqual({ input: 'invoice', decision: 'percent' });
});

test('ruleNames: the decision is not named like the input or one of several outputs', () => {
  expect(names('invoice', 'Invoice', ['amount'], ['percent', 'reason']).decision).toBe('invoiceResult');
  expect(names('total', 'Invoice', ['amount'], ['total', 'reason']).decision).toBe('totalResult');
  expect(names('total', 'Invoice', ['amount'], ['total', 'totalResult']).decision).toBe('totalResultResult');
});

test('ruleNames: the input is not named like a field of its data class or the single output', () => {
  expect(names('rule', 'Party', ['party'], ['a', 'b']).input).toBe('partyInput');
  expect(names('rule', 'Score', ['x'], ['score'])).toEqual({ input: 'scoreInput', decision: 'score' });
});

test('ruleNames: names that FEEL can read', () => {
  expect(names('if', 'Function', ['x'], ['a', 'b'])).toEqual({ input: 'functionInput', decision: 'ifResult' });
  expect(names('2026-discount', 'Invoice', ['x'], ['a', 'b']).decision).toBe('_2026_discount');
});
