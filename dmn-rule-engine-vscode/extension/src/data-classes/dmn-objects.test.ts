import { expect, test } from 'vitest';
import type { DataClassField } from '../designer/designer-api';
import { dmnObjects, listElement } from './dmn-objects';

const field = (name: string, type: string): DataClassField => ({ name, type });

const fieldsByDataClass = new Map<string, DataClassField[]>([
  [
    'com.acme.Invoice',
    [
      field('customerTier', 'String'),
      field('orderAmount', 'BigDecimal'),
      field('due', 'Date'),
      field('customer', 'com.acme.Customer'),
      field('lines', 'List<com.acme.Line>'),
      field('tags', 'List<String>'),
      field('locale', 'java.util.Locale'),
      field('extras', 'java.util.Map<String,String>'),
      field('attachment', 'com.acme.Attachment'),
      field('odd', 'constructor')
    ]
  ],
  ['com.acme.Customer', [field('tier', 'String'), field('since', 'DateTime')]],
  ['com.acme.Line', [field('amount', 'BigDecimal'), field('product', 'String')]],
  ['com.acme.Attachment', [field('file', 'java.io.File')]],
  ['com.acme.Person', [field('name', 'String'), field('parent', 'com.acme.Person'), field('children', 'List<com.acme.Person>')]]
]);

test('listElement: the element of an Ivy or a Java list', () => {
  expect(listElement('List<com.acme.Line>')).toBe('com.acme.Line');
  expect(listElement('java.util.List<String>')).toBe('String');
  expect(listElement('java.util.Map<String,String>')).toBeUndefined();
  expect(listElement('MyList<String>')).toBeUndefined();
  expect(listElement('String')).toBeUndefined();
});

test('values, lists and data classes, as deep as they go', () => {
  const objects = dmnObjects(fieldsByDataClass, ['com.acme.Invoice']);
  expect(objects.get('com.acme.Invoice')?.fieldNames).toContain('locale');
  expect(objects.get('com.acme.Invoice')?.fields).toEqual([
    { name: 'customerTier', type: 'string' },
    { name: 'orderAmount', type: 'number' },
    { name: 'due', type: 'date' },
    { name: 'customer', type: { dataClass: 'com.acme.Customer' } },
    { name: 'lines', type: { listOf: { dataClass: 'com.acme.Line' } } },
    { name: 'tags', type: { listOf: 'string' } }
  ]);
  expect([...objects.keys()]).toEqual(['com.acme.Invoice', 'com.acme.Customer', 'com.acme.Line']);
  expect(objects.get('com.acme.Customer')).toEqual({
    dataClass: 'Customer',
    fullQualifiedName: 'com.acme.Customer',
    fields: [
      { name: 'tier', type: 'string' },
      { name: 'since', type: 'date and time' }
    ],
    fieldNames: ['tier', 'since']
  });
});

test('a data class without a field to use is left out, as root too', () => {
  const objects = dmnObjects(fieldsByDataClass, ['com.acme.Invoice', 'com.acme.Attachment', 'com.acme.Unknown']);
  expect(objects.has('com.acme.Attachment')).toBe(false);
  expect(objects.has('com.acme.Unknown')).toBe(false);
});

test('a field that leads back to a data class that contains it is left out', () => {
  const person = dmnObjects(fieldsByDataClass, ['com.acme.Person']).get('com.acme.Person');
  expect(person?.fields).toEqual([{ name: 'name', type: 'string' }]);
  const order = dmnObjects(
    new Map([
      ['Order', [field('id', 'String'), field('positions', 'List<Position>')]],
      ['Position', [field('amount', 'Integer'), field('order', 'Order')]]
    ]),
    ['Order']
  );
  expect(order.get('Order')?.fields.map(({ name }) => name)).toEqual(['id', 'positions']);
  expect(order.get('Position')?.fields.map(({ name }) => name)).toEqual(['amount']);
});

test('a data class that comes twice, but not in itself, is used twice', () => {
  const order = dmnObjects(
    new Map([
      ['Order', [field('billing', 'Address'), field('shipping', 'Address')]],
      ['Address', [field('city', 'String')]]
    ]),
    ['Order']
  );
  expect(order.get('Order')?.fields.map(({ name }) => name)).toEqual(['billing', 'shipping']);
});

test('a field whose name FEEL cannot read is left out', () => {
  const fields = [field('function', 'String'), field('a$b', 'String'), field('in_stock', 'Integer')];
  expect(
    dmnObjects(new Map([['Item', fields]]), ['Item'])
      .get('Item')
      ?.fields.map(({ name }) => name)
  ).toEqual(['in_stock']);
});
