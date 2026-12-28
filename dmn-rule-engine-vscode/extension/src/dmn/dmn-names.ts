export const inputDataName = (dataClass: string) => dataClass.charAt(0).toLowerCase() + dataClass.slice(1);

export const onlyOutput = <T>(outputs: T[]) => (outputs.length === 1 ? outputs[0] : undefined);

/** Never the name of the input: DMN does not allow two elements of the same name. */
export const decisionName = (model: string, input: string, outputs: { name: string }[]) => {
  const name = onlyOutput(outputs)?.name ?? model.replace(/[.-]/g, '_');
  return name === input ? `${name}Result` : name;
};
