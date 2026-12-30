// same rule as for artifact ids in the Designer
export const isRuleName = (name: string) => /^\w+([.-]\w+)*$/.test(name);
