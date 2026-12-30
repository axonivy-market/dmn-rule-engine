import fs from 'fs';
import os from 'os';
import path from 'path';
import { Uri, window, workspace } from 'vscode';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';
import { generateTemplate } from './dmn/dmn-generator';
import { newDmnRule } from './new-dmn-rule';
import { ivyProjects } from './projects/ivy-projects';

vi.mock('./projects/ivy-projects', () => ({ ivyProjects: vi.fn() }));
vi.mock('vscode', () => {
  class Uri {
    constructor(readonly fsPath: string) {}
    static file = (file: string) => new Uri(file);
    static joinPath = (base: Uri, ...segments: string[]) => new Uri(path.join(base.fsPath, ...segments));
  }
  return {
    Uri,
    l10n: { t: (message: string) => message },
    window: { showQuickPick: vi.fn(), showInputBox: vi.fn() },
    workspace: { asRelativePath: (uri: Uri) => uri.fsPath, fs: { createDirectory: vi.fn(), writeFile: vi.fn() } }
  };
});

const openPage = vi.fn();
let demo: string;

beforeEach(() => {
  vi.resetAllMocks();
  demo = fs.mkdtempSync(path.join(os.tmpdir(), 'new-dmn-rule-'));
  vi.mocked(ivyProjects).mockResolvedValue([demo]);
  vi.mocked(window.showInputBox).mockResolvedValue('member-discount');
});
afterEach(() => fs.rmSync(demo, { recursive: true, force: true }));

test('writes the template into the project of the selected file and opens the page', async () => {
  await newDmnRule(Uri.file(path.join(demo, 'pom.xml')), openPage);
  const uri = Uri.file(path.join(demo, 'dmn', 'member-discount.dmn'));
  expect(window.showQuickPick).not.toHaveBeenCalled();
  expect(workspace.fs.createDirectory).toHaveBeenCalledWith(Uri.file(path.join(demo, 'dmn')));
  expect(workspace.fs.writeFile).toHaveBeenCalledWith(uri, new TextEncoder().encode(generateTemplate('member-discount')));
  expect(openPage).toHaveBeenCalledWith({ uri, model: 'member-discount', project: demo });
});

test('asks for the project without a selected file', async () => {
  vi.mocked(window.showQuickPick).mockImplementation(async items => (await items)[0]);
  await newDmnRule(undefined, openPage);
  expect(openPage).toHaveBeenCalledWith(expect.objectContaining({ project: demo }));
});

test('writes nothing when the project or the name is not chosen', async () => {
  vi.mocked(window.showQuickPick).mockResolvedValue(undefined);
  await newDmnRule(undefined, openPage);
  vi.mocked(window.showInputBox).mockResolvedValue(undefined);
  await newDmnRule(Uri.file(demo), openPage);
  expect(workspace.fs.writeFile).not.toHaveBeenCalled();
  expect(openPage).not.toHaveBeenCalled();
});

test('refuses an invalid name and the name of an existing rule', async () => {
  fs.mkdirSync(path.join(demo, 'dmn'));
  fs.writeFileSync(path.join(demo, 'dmn', 'pricing.dmn'), '');
  await newDmnRule(Uri.file(demo), openPage);
  const validate = vi.mocked(window.showInputBox).mock.calls[0]?.[0]?.validateInput;
  expect(validate?.('member discount')).toContain('No spaces');
  expect(validate?.('pricing')).toContain('already exists');
  expect(validate?.('member-discount')).toBeUndefined();
});
