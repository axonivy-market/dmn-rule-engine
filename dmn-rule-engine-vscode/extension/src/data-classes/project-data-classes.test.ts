import { extensions } from 'vscode';
import { beforeEach, expect, test, vi } from 'vitest';
import type { DataClass } from '../designer/designer-api';
import { projectDataClasses } from './project-data-classes';

vi.mock('vscode', () => ({
  extensions: { getExtension: vi.fn() },
  l10n: { t: (message: string, ...args: string[]) => args.reduce((text, arg, index) => text.replace(`{${index}}`, arg), message) }
}));

const invoice: DataClass = { name: 'Invoice', fullQualifiedName: 'com.acme.Invoice', packageName: 'com.acme', fields: [] };
const api = { project: vi.fn(), dataClasses: vi.fn() };
const installDesigner = (designer?: object) =>
  vi.mocked(extensions.getExtension).mockReturnValue(designer as ReturnType<typeof extensions.getExtension>);

beforeEach(() => {
  vi.resetAllMocks();
  api.project.mockResolvedValue({ app: 'app', project: 'demo' });
  api.dataClasses.mockResolvedValue([invoice]);
});

test('the data classes of the project from an active Designer', async () => {
  const getApi = vi.fn(() => api);
  installDesigner({ isActive: true, exports: { getApi } });
  expect(await projectDataClasses('/workspace/demo')).toEqual([invoice]);
  expect(getApi).toHaveBeenCalledWith(1);
  expect(api.project).toHaveBeenCalledWith('/workspace/demo');
  expect(api.dataClasses).toHaveBeenCalledWith({ app: 'app', project: 'demo' });
});

test('a Designer that is not active yet is activated', async () => {
  const activate = vi.fn(async () => ({ getApi: () => api }));
  installDesigner({ isActive: false, activate });
  expect(await projectDataClasses('/workspace/demo')).toEqual([invoice]);
  expect(activate).toHaveBeenCalledOnce();
});

test.each([
  ['no Designer', undefined],
  ['a Designer without exports', { isActive: true, exports: undefined }],
  ['a Designer without an API', { isActive: true, exports: {} }],
  [
    'a Designer without this version of the API',
    {
      isActive: true,
      exports: {
        getApi: () => {
          throw new Error('unknown version');
        }
      }
    }
  ]
])('%s: a newer one is needed', async (_, designer) => {
  installDesigner(designer);
  await expect(projectDataClasses('/workspace/demo')).rejects.toThrow('needs a newer Designer');
});

test('a project the engine does not know', async () => {
  installDesigner({ isActive: true, exports: { getApi: () => api } });
  api.project.mockResolvedValue(undefined);
  await expect(projectDataClasses('/workspace/demo')).rejects.toThrow('does not know the project /workspace/demo');
  expect(api.dataClasses).not.toHaveBeenCalled();
});
