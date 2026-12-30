import { commands, type ExtensionContext, type Uri, window, workspace } from 'vscode';
import type { Messenger } from 'vscode-messenger';
import { beforeEach, expect, test, vi } from 'vitest';
import { projectDataClasses } from '../data-classes/project-data-classes';
import { openDmnRulePage } from './dmn-rule-page';
import { ApplyRequest, PageDataRequest, SkipNotification } from './page-protocol';

vi.mock('../data-classes/project-data-classes', () => ({ projectDataClasses: vi.fn() }));
vi.mock('./webview-helper', () => ({ createWebViewContent: () => '<html/>', webviewRoot: () => ({}) }));
vi.mock('vscode', () => ({
  commands: { executeCommand: vi.fn() },
  l10n: { t: (message: string, arg: string) => message.replace('{0}', arg) },
  ViewColumn: { Active: -1 },
  window: { createWebviewPanel: vi.fn() },
  workspace: { fs: { writeFile: vi.fn() } }
}));

const dataClass = (name: string, type: string) => ({
  name,
  fullQualifiedName: `com.acme.${name}`,
  packageName: 'com.acme',
  fields: [{ name: 'field', type }]
});
const uri = { fsPath: '/demo/dmn/discount.dmn' } as Uri;

const openPage = () => {
  const handlers = new Map<string, (params?: unknown) => unknown>();
  const disposeHandler = vi.fn();
  const register = ({ method }: { method: string }, handler: (params?: unknown) => unknown) => {
    handlers.set(method, handler);
    return { dispose: disposeHandler };
  };
  let onDispose = () => {};
  const panel = {
    webview: { html: '' },
    onDidDispose: (listener: () => void) => (onDispose = listener),
    dispose: vi.fn(() => onDispose())
  };
  vi.mocked(window.createWebviewPanel).mockReturnValue(panel as unknown as ReturnType<typeof window.createWebviewPanel>);
  const messenger = { registerWebviewPanel: () => ({}), onRequest: register, onNotification: register } as unknown as Messenger;
  openDmnRulePage({} as ExtensionContext, messenger, { uri, model: 'discount', project: '/demo' });
  return { panel, disposeHandler, send: (method: string, params?: unknown) => handlers.get(method)?.(params) };
};

beforeEach(() => {
  vi.resetAllMocks();
  vi.mocked(projectDataClasses).mockResolvedValue([dataClass('Invoice', 'String'), dataClass('Attachment', 'java.io.File')]);
});

test('answers the data classes of the project', async () => {
  const data = await openPage().send(PageDataRequest.method);
  expect(projectDataClasses).toHaveBeenCalledWith('/demo');
  expect(data).toMatchObject({ model: 'discount', dataClasses: [{ name: 'Attachment' }, { name: 'Invoice' }] });
});

test('apply writes the rule, answers, then closes the page', async () => {
  const { panel, send } = openPage();
  expect(await send(ApplyRequest.method, { input: 'com.acme.Invoice', output: 'com.acme.Invoice' })).toEqual({});
  expect(workspace.fs.writeFile).toHaveBeenCalledWith(uri, expect.any(Uint8Array));
  expect(panel.dispose).not.toHaveBeenCalled();
  await vi.waitFor(() => expect(panel.dispose).toHaveBeenCalledOnce());
});

test('apply keeps the page open when a data class has no field to use', async () => {
  const { panel, send } = openPage();
  const result = await send(ApplyRequest.method, { input: 'com.acme.Invoice', output: 'com.acme.Attachment' });
  expect(result).toEqual({ error: 'com.acme.Attachment has no field that can be a column of a decision table.' });
  expect(workspace.fs.writeFile).not.toHaveBeenCalled();
  expect(panel.dispose).not.toHaveBeenCalled();
});

test('apply does not write the rule when the page closes before the data classes are there', async () => {
  const { send } = openPage();
  const applied = send(ApplyRequest.method, { input: 'com.acme.Invoice', output: 'com.acme.Invoice' });
  send(SkipNotification.method);
  expect(await applied).toEqual({});
  expect(workspace.fs.writeFile).not.toHaveBeenCalled();
});

test('skip closes the page, which opens the rule and removes the handlers', () => {
  const { disposeHandler, send } = openPage();
  send(SkipNotification.method);
  expect(workspace.fs.writeFile).not.toHaveBeenCalled();
  expect(disposeHandler).toHaveBeenCalledTimes(3);
  expect(commands.executeCommand).toHaveBeenCalledWith('vscode.open', uri);
});
