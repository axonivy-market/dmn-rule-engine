import { l10n } from 'vscode';
import { designerApi } from '../designer/designer-api';

export const projectDataClasses = async (projectDirectory: string) => {
  const api = await designerApi();
  if (!api) {
    throw new Error(l10n.t('The Axon Ivy Designer does not share the data classes of its engine: New DMN Rule needs a newer Designer.'));
  }
  const project = await api.project(projectDirectory);
  if (!project) {
    throw new Error(l10n.t('The Axon Ivy Engine does not know the project {0}.', projectDirectory));
  }
  return api.dataClasses(project);
};
