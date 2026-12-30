import type { FeelType } from '../dmn/dmn-model';

// names without a package are of java.lang, java.math or Ivy, e.g. Date
const DMN_TYPES = new Map<string, FeelType>([
  ['String', 'string'],
  ['Boolean', 'boolean'],
  ['boolean', 'boolean'],
  ['Number', 'number'],
  ['Byte', 'number'],
  ['Short', 'number'],
  ['Integer', 'number'],
  ['Long', 'number'],
  ['Float', 'number'],
  ['Double', 'number'],
  ['BigDecimal', 'number'],
  ['BigInteger', 'number'],
  ['byte', 'number'],
  ['short', 'number'],
  ['int', 'number'],
  ['long', 'number'],
  ['float', 'number'],
  ['double', 'number'],
  ['Date', 'date'],
  ['DateTime', 'date and time'],
  ['Time', 'time'],
  ['java.util.Date', 'date and time'],
  ['java.time.LocalDate', 'date'],
  ['java.time.LocalDateTime', 'date and time'],
  ['java.time.LocalTime', 'time']
]);

export const dmnTypeOf = (fieldType: string) => DMN_TYPES.get(fieldType);
