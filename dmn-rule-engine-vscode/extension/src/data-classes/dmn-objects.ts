import type { DataClassField } from '../designer/designer-api';
import type { DmnObject, DmnType } from '../dmn/dmn-model';
import { isFeelName } from '../dmn/dmn-names';
import { dmnTypeOf } from './java-types';

const LISTS = ['List', 'java.util.List'];

export const listElement = (type: string) => {
  const start = type.indexOf('<');
  return start > 0 && type.endsWith('>') && LISTS.includes(type.slice(0, start)) ? type.slice(start + 1, -1) : undefined;
};

const simpleName = (fullQualifiedName: string) => fullQualifiedName.slice(fullQualifiedName.lastIndexOf('.') + 1);

export const dmnObjects = (fieldsByDataClass: Map<string, DataClassField[]>, roots: string[]) => {
  const objects = new Map<string, DmnObject>();
  const resolving = new Set<string>();

  const resolveObject = (fullQualifiedName: string): DmnObject | undefined => {
    const known = objects.get(fullQualifiedName);
    const dataClassFields = fieldsByDataClass.get(fullQualifiedName);
    if (known || !dataClassFields) {
      return known;
    }
    const fieldNames = dataClassFields.map(field => field.name);
    const object: DmnObject = { dataClass: simpleName(fullQualifiedName), fullQualifiedName, fields: [], fieldNames };
    objects.set(fullQualifiedName, object);
    resolving.add(fullQualifiedName);
    object.fields = dataClassFields.flatMap(field => {
      const type = isFeelName(field.name) ? resolveType(field.type) : undefined;
      return type ? [{ name: field.name, type }] : [];
    });
    resolving.delete(fullQualifiedName);
    if (object.fields.length === 0) {
      objects.delete(fullQualifiedName);
      return undefined;
    }
    return object;
  };

  const resolveType = (type: string): DmnType | undefined => {
    const value = dmnTypeOf(type);
    if (value) {
      return value;
    }
    const element = listElement(type);
    if (element !== undefined) {
      const listOf = resolveType(element);
      return listOf && { listOf };
    }
    // the rule engine cannot read recursive types
    return !resolving.has(type) && resolveObject(type) ? { dataClass: type } : undefined;
  };

  roots.forEach(resolveObject);
  return objects;
};
