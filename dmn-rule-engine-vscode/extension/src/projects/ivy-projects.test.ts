import fs from 'fs';
import os from 'os';
import path from 'path';
import { type Uri, workspace } from 'vscode';
import { afterAll, expect, test, vi } from 'vitest';
import { ivyProjects } from './ivy-projects';

vi.mock('vscode', () => ({ workspace: { findFiles: vi.fn() } }));

const root = fs.mkdtempSync(path.join(os.tmpdir(), 'ivy-projects-'));
afterAll(() => fs.rmSync(root, { recursive: true, force: true }));

const projectFile = (project: string, fileName: string, content = '') => {
  const file = path.join(root, project, fileName);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, content);
  return { fsPath: file } as Uri;
};

test('the sorted directories of the Ivy projects, each once', async () => {
  const ivyNature = '<nature>ch.ivyteam.ivy.project.IvyProjectNature</nature>';
  vi.mocked(workspace.findFiles).mockResolvedValue([
    projectFile('demo', '.project', ivyNature),
    projectFile('demo', '.ivyproject'),
    projectFile('java', '.project', '<natures/>'),
    projectFile('core', '.project', ivyNature)
  ]);
  expect(await ivyProjects()).toEqual([path.join(root, 'core'), path.join(root, 'demo')]);
});
