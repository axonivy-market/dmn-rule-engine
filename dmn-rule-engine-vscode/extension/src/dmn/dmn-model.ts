export type FeelType = 'string' | 'number' | 'boolean' | 'date' | 'time' | 'date and time';
/** A data class is referred to by its full qualified name. */
export type DmnType = FeelType | { dataClass: string } | { listOf: DmnType };
export type DmnField = { name: string; type: DmnType };
export type DmnObject = { dataClass: string; fullQualifiedName: string; fields: DmnField[] };
export type DmnRule = { model: string; input: string; output: string; objects: DmnObject[]; description: string };
