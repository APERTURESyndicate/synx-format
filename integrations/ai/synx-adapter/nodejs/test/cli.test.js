// Run: node --test
import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { test } from 'node:test';
import { fileURLToPath, pathToFileURL } from 'node:url';

const HERE = path.dirname(fileURLToPath(import.meta.url));

test('synx-context reads JSON from a pipe', (t) => {
  const local = path.resolve(HERE, '../../../../../packages/synx-js/dist/index.js');
  if (!fs.existsSync(local)) {
    t.skip('packages/synx-js is not built');
    return;
  }
  const hooks = `
    export async function resolve(specifier, context, next) {
      if (specifier === '@aperturesyndicate/synx-format') {
        return { url: ${JSON.stringify(pathToFileURL(local).href)}, shortCircuit: true };
      }
      return next(specifier, context);
    }`;
  const register = `import { register } from 'node:module';
    register(${JSON.stringify(`data:text/javascript,${encodeURIComponent(hooks)}`)});`;
  const run = spawnSync(
    process.execPath,
    ['--import', `data:text/javascript,${encodeURIComponent(register)}`, path.resolve(HERE, '../src/cli.js'), '--no-fence'],
    { input: '{"port": 8080}', encoding: 'utf8' },
  );
  assert.equal(run.status, 0, run.stderr);
  assert.match(run.stdout, /port 8080/);
});
