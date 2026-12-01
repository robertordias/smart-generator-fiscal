import test from 'node:test';
import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
const root = resolve(dirname(fileURLToPath(import.meta.url)), '../../src');
function sourceFiles(directory) {
  return readdirSync(directory, { withFileTypes: true }).flatMap(item => {
    const file = join(directory, item.name);
    return item.isDirectory() ? sourceFiles(file) : /\.jsx?$/.test(file) ? [file] : [];
  });
}

test('views contain no HTTP endpoints or direct HTTP transport', () => {
  for (const file of sourceFiles(join(root, 'views'))) {
    const text = readFileSync(file, 'utf8');
    assert.doesNotMatch(text, /\bfetch\s*\(|\/api\/|['"`]\/(?:issuers|nfse|drafts|auth)\//, file);
  }
});

test('services and models do not depend on React or UI layers', () => {
  for (const layer of ['services', 'models', 'domain', 'dtos']) {
    for (const file of sourceFiles(join(root, layer))) {
      const text = readFileSync(file, 'utf8');
      assert.doesNotMatch(text, /from\s*['"](?:react|@mui\/|[^'"]*\/(?:views|controllers|contexts)\/)/, file);
    }
  }
});

test('controllers do not render JSX or import visual components', () => {
  for (const file of sourceFiles(join(root, 'controllers'))) {
    const text = readFileSync(file, 'utf8');
    assert.doesNotMatch(text, /from\s*['"](?:@mui\/|[^'"]*\/views\/)/, file);
  }
});
