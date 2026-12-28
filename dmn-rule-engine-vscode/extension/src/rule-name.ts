/** The same rule as the Designer has for artifact ids. */
export const isRuleName = (name: string) => /^\w+([.-]\w+)*$/.test(name);
