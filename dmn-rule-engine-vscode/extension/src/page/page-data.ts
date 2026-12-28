import { dmnObjects } from '../data-classes/dmn-objects';
import type { DataClass } from '../designer/designer-api';
import { generateDmn } from '../dmn/dmn-generator';
import type { PageDataClass } from './page-protocol';

const fieldsByDataClass = (dataClasses: DataClass[]) =>
  new Map(dataClasses.map(({ fullQualifiedName, fields }) => [fullQualifiedName, fields]));

/** List<com.acme.Line> becomes List<Line>. */
export const simpleTypeName = (type: string) => type.replace(/(?:[\w$]+\.)+([\w$]+)/g, '$1');

export const pageDataClasses = (dataClasses: DataClass[]): PageDataClass[] => {
  const allFields = fieldsByDataClass(dataClasses);
  return dataClasses
    .map(({ fullQualifiedName, name, packageName, fields }) => {
      const usedFields = new Set(
        dmnObjects(allFields, [fullQualifiedName])
          .get(fullQualifiedName)
          ?.fields.map(field => field.name)
      );
      return {
        fullQualifiedName,
        name,
        namespace: packageName,
        fields: fields.map(field => ({ name: field.name, type: simpleTypeName(field.type), used: usedFields.has(field.name) }))
      };
    })
    .sort((first, second) => first.name.localeCompare(second.name) || first.namespace.localeCompare(second.namespace));
};

/** The DMN file of the rule, or the data class without a field that can be a column. */
export const ruleDmn = (model: string, input: string, output: string, dataClasses: DataClass[]) => {
  const objects = dmnObjects(fieldsByDataClass(dataClasses), [input, output]);
  const withoutFields = [input, output].find(dataClass => !objects.has(dataClass));
  if (withoutFields) {
    return { withoutFields };
  }
  const description = `Created with New DMN Rule. Input: ${input}. Output: ${output}.`;
  return { dmn: generateDmn({ model, input, output, objects: [...objects.values()], description }) };
};
