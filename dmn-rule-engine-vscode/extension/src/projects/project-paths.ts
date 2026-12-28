import path from 'path';

const IVY_PROJECT_NATURE = '<nature>ch.ivyteam.ivy.project.IvyProjectNature</nature>';

export const isIvyProjectFile = (fileName: string, content: () => string) =>
  fileName === '.ivyproject' || (fileName === '.project' && content().includes(IVY_PROJECT_NATURE));

const contains = (directory: string, file: string) => {
  const relative = path.relative(directory, file);
  return relative === '' || (!relative.startsWith('..') && !path.isAbsolute(relative));
};

/** The innermost project, as projects can be nested. */
export const projectOf = (file: string, projects: string[]) =>
  projects.filter(project => contains(project, file)).sort((first, second) => second.length - first.length)[0];
