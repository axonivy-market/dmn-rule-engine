import type { DmnObject, DmnType, FeelType } from './dmn-model';

export type Variable = { name: string; typeRef: string };
export type ItemDefinition = { name: string; components: Variable[] } | { name: string; collectionOf: string };

const FEEL_TYPE_NAMES: Record<FeelType, string> = {
  string: 'String',
  number: 'Number',
  boolean: 'Boolean',
  date: 'Date',
  time: 'Time',
  'date and time': 'DateTime'
};

const capitalize = (text: string) => text.charAt(0).toUpperCase() + text.slice(1);

/** Collects an item definition for each data class and list that is referred to. */
export class DmnTypes {
  readonly definitions: ItemDefinition[] = [];
  private readonly names = new Map<string, string>();
  private readonly taken = new Set<string>();

  constructor(private readonly objects: Map<string, DmnObject>) {}

  typeRef(type: DmnType): string {
    if (typeof type === 'string') {
      return type;
    }
    return 'listOf' in type ? this.listType(type.listOf) : this.objectType(type.dataClass);
  }

  object(fullQualifiedName: string) {
    const object = this.objects.get(fullQualifiedName);
    if (!object) {
      throw new Error(`Unknown data class ${fullQualifiedName}`);
    }
    return object;
  }

  private objectType(fullQualifiedName: string) {
    const key = `object ${fullQualifiedName}`;
    const known = this.names.get(key);
    if (known) {
      return known;
    }
    const object = this.object(fullQualifiedName);
    // registered before its components are resolved, so that a data class can contain itself
    const definition = {
      name: this.register(key, `t${capitalize(object.dataClass)}`),
      components: [] as Variable[]
    };
    this.definitions.push(definition);
    definition.components.push(...object.fields.map(field => ({ name: field.name, typeRef: this.typeRef(field.type) })));
    return definition.name;
  }

  private listType(element: DmnType) {
    const collectionOf = this.typeRef(element);
    const key = `list ${collectionOf}`;
    const known = this.names.get(key);
    if (known) {
      return known;
    }
    const elementName = typeof element === 'string' ? `t${FEEL_TYPE_NAMES[element]}` : collectionOf;
    const definition = { name: this.register(key, `${elementName}List`), collectionOf };
    this.definitions.push(definition);
    return definition.name;
  }

  /** Numbers data classes of the same name from other packages: tInvoice, tInvoice2. */
  private register(key: string, base: string) {
    let name = base;
    for (let number = 2; this.taken.has(name); number++) {
      name = `${base}${number}`;
    }
    this.taken.add(name);
    this.names.set(key, name);
    return name;
  }
}
