import { extensions } from 'vscode';

const DESIGNER_EXTENSION = 'axonivy.vscode-designer-14';

export type ProjectContext = { app: string; project: string };
export type DataClassField = { name: string; type: string };
export type DataClass = { name: string; fullQualifiedName: string; packageName: string; fields: DataClassField[] };

export interface DesignerApi {
  project(projectDirectory: string): Promise<ProjectContext | undefined>;
  dataClasses(project: ProjectContext): Promise<DataClass[]>;
}

type DesignerExports = { getApi?: (version: 1) => DesignerApi };

export const designerApi = async (): Promise<DesignerApi | undefined> => {
  const designer = extensions.getExtension<DesignerExports | undefined>(DESIGNER_EXTENSION);
  if (!designer) {
    return undefined;
  }
  const exports = designer.isActive ? designer.exports : await designer.activate();
  try {
    return exports?.getApi?.(1);
  } catch {
    // getApi throws for an unknown version
    return undefined;
  }
};
