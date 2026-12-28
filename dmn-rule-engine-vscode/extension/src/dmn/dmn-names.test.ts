import { expect, test } from 'vitest';
import { decisionName, inputDataName } from './dmn-names';

test('inputDataName: the data class with a small first letter', () => {
  expect(inputDataName('InvoiceLine')).toBe('invoiceLine');
});

test('decisionName: like its single output, otherwise like the model, but never like its input', () => {
  expect(decisionName('pricing', 'invoice', [{ name: 'percent' }])).toBe('percent');
  expect(decisionName('invoice-discount', 'invoice', [{ name: 'percent' }, { name: 'reason' }])).toBe('invoice_discount');
  expect(decisionName('invoice', 'invoice', [{ name: 'percent' }, { name: 'reason' }])).toBe('invoiceResult');
});
