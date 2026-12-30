export type FeelType = 'string' | 'number' | 'boolean' | 'date' | 'time' | 'date and time';
export type DmnType = FeelType | { dataClass: string } | { listOf: DmnType };
export type DmnField = { name: string; type: DmnType };
// fieldNames also has the fields that are left out
export type DmnObject = { dataClass: string; fullQualifiedName: string; fields: DmnField[]; fieldNames: string[] };
export type DmnRule = { model: string; input: string; output: string; objects: DmnObject[]; description: string };
