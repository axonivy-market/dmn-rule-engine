import type { FeelType } from './dmn-model';

export const DMN_NAMESPACES = {
  model: 'https://www.omg.org/spec/DMN/20230324/MODEL/',
  dmndi: 'https://www.omg.org/spec/DMN/20230324/DMNDI/',
  // DMN 1.5 still uses the diagram namespaces of DMN 1.2
  dc: 'http://www.omg.org/spec/DMN/20180521/DC/',
  di: 'http://www.omg.org/spec/DMN/20180521/DI/'
};
export const FEEL = 'https://www.omg.org/spec/DMN/20230324/FEEL/';

// the placeholder row at the bottom applies only when no row above matches
export const HIT_POLICY = 'FIRST';
export const ANY_VALUE = '-';

const DEFAULT_VALUES = new Map<string, string>([
  ['string', '""'],
  ['number', '0'],
  ['boolean', 'false']
] satisfies [FeelType, string][]);

export const defaultValue = (typeRef: string) => DEFAULT_VALUES.get(typeRef) ?? 'null';

export const EXPORTER = 'Axon Ivy';
export const DIAGRAM_NAME = 'Default diagram';
export const ANNOTATION_COLUMN = 'Description';
export const modelNamespace = (model: string) => `https://axonivy.com/dmn/${model}`;

export const DECISION_ID = '_decision';
export const typeId = (index: number) => `_type_${index + 1}`;
export const inputId = (index: number) => `_input_${index + 1}`;
export const requirementId = (index: number) => `_requirement_${index + 1}`;
export const shapeId = (elementId: string) => `${elementId}_shape`;

/** fast-xml-parser expects attributes with the prefix @_. */
export const attributes = (values: Record<string, string | number | boolean>) =>
  Object.fromEntries(Object.entries(values).map(([name, value]) => [`@_${name}`, value]));
