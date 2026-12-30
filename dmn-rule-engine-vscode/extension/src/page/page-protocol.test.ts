import fs from 'fs';
import path from 'path';
import { expect, test } from 'vitest';

const protocol = (...file: string[]) =>
  fs
    .readFileSync(path.join(import.meta.dirname, ...file), 'utf8')
    .split('\n')
    .filter(line => !line.startsWith('// keep in sync'));

test('the page has the same protocol as the extension', () => {
  expect(protocol('..', '..', '..', 'webviews', 'dmn-rule-page', 'src', 'protocol.ts')).toEqual(protocol('page-protocol.ts'));
});
