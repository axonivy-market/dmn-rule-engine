import { XMLValidator } from 'fast-xml-parser';
import { expect, test } from 'vitest';
import { generateDmn, generateTemplate } from './dmn-generator';
import type { DmnField, DmnObject, DmnRule } from './dmn-model';

const object = (fullQualifiedName: string, fields: DmnField[], leftOut: string[] = []): DmnObject => ({
  dataClass: fullQualifiedName.slice(fullQualifiedName.lastIndexOf('.') + 1),
  fullQualifiedName,
  fields,
  fieldNames: [...fields.map(field => field.name), ...leftOut]
});
const invoice = object('com.acme.Invoice', [
  { name: 'customerTier', type: 'string' },
  { name: 'orderAmount', type: 'number' },
  { name: 'customer', type: { dataClass: 'com.acme.Customer' } },
  { name: 'lines', type: { listOf: { dataClass: 'com.acme.Line' } } },
  { name: 'tags', type: { listOf: 'string' } }
]);
const customer = object('com.acme.Customer', [
  { name: 'tier', type: 'string' },
  { name: 'since', type: 'date' }
]);
const line = object('com.acme.Line', [{ name: 'amount', type: 'number' }]);
const discount = object('com.acme.Discount', [
  { name: 'percent', type: 'number' },
  { name: 'reason', type: 'string' },
  { name: 'validUntil', type: 'date' },
  { name: 'approver', type: { dataClass: 'com.acme.Customer' } }
]);
const objects = [invoice, customer, line, discount];

const rule = (input: string, output: string, more: DmnObject[] = []): DmnRule => ({
  model: 'invoice-discount',
  input,
  output,
  objects: [...objects, ...more],
  description: 'd'
});
const invoiceDiscount = generateDmn(rule('com.acme.Invoice', 'com.acme.Discount'));

test('a type per data class and per list', () => {
  const names = [...invoiceDiscount.matchAll(/<itemDefinition id="[^"]+" name="([^"]+)" isCollection="(true|false)"/g)];
  expect(names.map(([, name, collection]) => `${name}${collection === 'true' ? '[]' : ''}`)).toEqual([
    'tInvoice',
    'tCustomer',
    'tLine',
    'tLineList[]',
    'tStringList[]',
    'tDiscount'
  ]);
  expect(invoiceDiscount).toContain(
    '<itemComponent id="_type_1_3" name="customer" isCollection="false">\n      <typeRef>tCustomer</typeRef>'
  );
  expect(invoiceDiscount).toContain('<itemDefinition id="_type_4" name="tLineList" isCollection="true">\n    <typeRef>tLine</typeRef>');
});

test('the input data class is one input data, with a column per value down through its data classes', () => {
  expect(invoiceDiscount).toContain('<variable id="_input_1_variable" name="invoice" typeRef="tInvoice"/>');
  const columns = [...invoiceDiscount.matchAll(/<inputExpression id="[^"]+" typeRef="([^"]+)">\s*<text>([^<]+)<\/text>/g)];
  expect(columns.map(([, typeRef, text]) => `${text}: ${typeRef}`)).toEqual([
    'invoice.customerTier: string',
    'invoice.orderAmount: number',
    'invoice.customer.tier: string',
    'invoice.customer.since: date',
    'invoice.lines: tLineList',
    'invoice.tags: tStringList'
  ]);
});

test('the output data class types the result, with a column per field', () => {
  expect(invoiceDiscount).toContain('<variable id="_decision_variable" name="invoice_discount" typeRef="tDiscount"/>');
  expect(invoiceDiscount).toContain('<output id="_table_output_4" name="approver" typeRef="tCustomer"/>');
  const defaults = [...invoiceDiscount.matchAll(/<outputEntry id="[^"]+">\s*<text>([^<]+)<\/text>/g)].map(([, text]) => text);
  expect(defaults).toEqual(['0', '&quot;&quot;', 'null', 'null']);
});

test('a single output field is the result of the decision', () => {
  const price = object('com.acme.Price', [{ name: 'amount', type: 'number' }]);
  const dmn = generateDmn(rule('com.acme.Invoice', 'com.acme.Price', [price]));
  expect(dmn).toContain('<variable id="_decision_variable" name="amount" typeRef="number"/>');
  expect(dmn).not.toContain('tPrice');
});

test('a data class that is input and output has one type, data classes of the same name are numbered', () => {
  const same = generateDmn(rule('com.acme.Invoice', 'com.acme.Invoice'));
  expect(same.match(/name="tInvoice"/g)).toHaveLength(1);
  expect(same).toContain('<variable id="_decision_variable" name="invoice_discount" typeRef="tInvoice"/>');
  const namesake = object('com.other.Invoice', [
    { name: 'total', type: 'number' },
    { name: 'paid', type: 'boolean' }
  ]);
  const dmn = generateDmn(rule('com.acme.Invoice', 'com.other.Invoice', [namesake]));
  expect(dmn).toContain('<variable id="_decision_variable" name="invoice_discount" typeRef="tInvoice2"/>');
});

test('the names of the input and the decision do not hide the fields of the data classes', () => {
  const party = object('com.acme.Party', [{ name: 'size', type: 'number' }], ['party']);
  const total = object('com.acme.Total', [
    { name: 'invoice_discount', type: 'number' },
    { name: 'reason', type: 'string' }
  ]);
  const dmn = generateDmn(rule('com.acme.Party', 'com.acme.Total', [party, total]));
  expect(dmn).toContain('<variable id="_input_1_variable" name="partyInput" typeRef="tParty"/>');
  expect(dmn).toContain('<text>partyInput.size</text>');
  expect(dmn).toContain('<variable id="_decision_variable" name="invoice_discountResult" typeRef="tTotal"/>');
});

test('the template reads a text and gives a text', async () => {
  await expect(generateTemplate('template-rule')).toMatchFileSnapshot('./fixtures/template-rule.dmn');
});

test('the file is well-formed, every reference points to an element of it, every type is defined once', () => {
  for (const dmn of [invoiceDiscount, generateTemplate('member-discount')]) {
    expect(XMLValidator.validate(dmn)).toBe(true);
    const ids = [...dmn.matchAll(/ id="([^"]+)"/g)].map(([, id]) => id);
    const references = [...dmn.matchAll(/ (?:href="#|dmnElementRef="|sourceElement="|targetElement=")([^"]+)"/g)].map(([, id]) => id);
    expect(new Set(ids).size).toBe(ids.length);
    expect(references.filter(reference => !ids.includes(reference))).toEqual([]);
    const typeNames = [...dmn.matchAll(/<itemDefinition id="[^"]+" name="([^"]+)"/g)].map(([, name]) => name);
    expect(new Set(typeNames).size).toBe(typeNames.length);
  }
});
