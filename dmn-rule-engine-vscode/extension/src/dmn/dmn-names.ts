const FEEL_KEYWORDS = [
  ...['for', 'return', 'if', 'then', 'else', 'some', 'every', 'satisfies', 'instance', 'of', 'in', 'function', 'external'],
  ...['or', 'and', 'between', 'not', 'null', 'true', 'false']
];

export const isFeelName = (name: string) => /^[\p{L}_][\p{L}\p{N}_]*$/u.test(name) && !FEEL_KEYWORDS.includes(name);

export const onlyOutput = <T>(outputs: T[]) => (outputs.length === 1 ? outputs[0] : undefined);

const freeName = (name: string, suffix: string, taken: string[]): string =>
  FEEL_KEYWORDS.includes(name) || taken.includes(name) ? freeName(`${name}${suffix}`, suffix, taken) : name;

const uncapitalize = (text: string) => text.charAt(0).toLowerCase() + text.slice(1);

type RuleParts = { model: string; inputClass: string; inputFields: string[]; outputFields: string[]; singleOutput?: string };

// the Business Rule element looks for a field of the name first, so other names must differ from all fields
export const ruleNames = ({ model, inputClass, inputFields, outputFields, singleOutput }: RuleParts) => {
  const input = freeName(uncapitalize(inputClass), 'Input', singleOutput ? [...inputFields, singleOutput] : inputFields);
  const modelName = model.replace(/[.-]/g, '_').replace(/^(?=\d)/, '_');
  return { input, decision: singleOutput ?? freeName(modelName, 'Result', [...outputFields, input]) };
};
