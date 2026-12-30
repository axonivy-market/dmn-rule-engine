import { expect, test } from 'vitest';
import type { DataClass } from '../designer/designer-api';
import engineDataClasses from './fixtures/engine-data-classes.json';
import { pageDataClasses, ruleDmn, simpleTypeName } from './page-data';

const dataClass = (packageName: string, name: string, fields: [string, string][]): DataClass => ({
  fullQualifiedName: `${packageName}.${name}`,
  name,
  packageName,
  fields: fields.map(([fieldName, type]) => ({ name: fieldName, type }))
});

const dataClasses = [
  dataClass('com.acme', 'Invoice', [
    ['customerTier', 'String'],
    ['customer', 'com.acme.Customer'],
    ['lines', 'List<com.acme.Line>'],
    ['attachment', 'com.acme.Attachment'],
    ['extras', 'java.util.Map<String,String>']
  ]),
  dataClass('com.acme', 'Line', [['amount', 'BigDecimal']]),
  dataClass('com.acme', 'Customer', [['tier', 'String']]),
  dataClass('com.acme', 'Attachment', [['file', 'java.io.File']]),
  dataClass('com.acme', 'Discount', [
    ['percent', 'BigDecimal'],
    ['reason', 'String']
  ])
];

test('simpleTypeName: types without their packages', () => {
  expect(simpleTypeName('List<com.acme.Line>')).toBe('List<Line>');
  expect(simpleTypeName('java.util.Map<String,java.util.Date>')).toBe('Map<String,Date>');
  expect(simpleTypeName('BigDecimal')).toBe('BigDecimal');
});

test('pageDataClasses: sorted by name, a field is used when it can be a column', () => {
  const page = pageDataClasses(dataClasses);
  expect(page.map(({ name }) => name)).toEqual(['Attachment', 'Customer', 'Discount', 'Invoice', 'Line']);
  expect(page.find(({ name }) => name === 'Invoice')?.fields).toEqual([
    { name: 'customerTier', type: 'String', used: true },
    { name: 'customer', type: 'Customer', used: true },
    { name: 'lines', type: 'List<Line>', used: true },
    { name: 'attachment', type: 'Attachment', used: false },
    { name: 'extras', type: 'Map<String,String>', used: false }
  ]);
  expect(page.find(({ name }) => name === 'Attachment')?.fields.every(field => !field.used)).toBe(true);
});

test('ruleDmn: the DMN file of the rule, or the data class without a field to be a column', () => {
  const rule = ruleDmn('invoice-discount', 'com.acme.Invoice', 'com.acme.Discount', dataClasses);
  expect(rule.dmn).toContain('<text>invoice.customer.tier</text>');
  expect(rule.dmn).toContain('<description>Created with New DMN Rule. Input: com.acme.Invoice. Output: com.acme.Discount.</description>');
  expect(ruleDmn('invoice-discount', 'com.acme.Invoice', 'com.acme.Attachment', dataClasses)).toEqual({
    withoutFields: 'com.acme.Attachment'
  });
});

test('ruleDmn: every supported type, from the data classes of dmn-rule-engine-test as the engine answers them', async () => {
  const testPackage = 'com.axonivy.utils.dmn.rule.engine.test';
  const rule = ruleDmn('generated-rule', `${testPackage}.TestData`, `${testPackage}.Recommendation`, engineDataClasses);
  await expect(rule.dmn).toMatchFileSnapshot('./fixtures/generated-rule.dmn');
});
