/** What a consumer of the published package gets: typings per module system,
 *  and an `exports` map that answers any tool. */
import { execFileSync } from 'child_process';
import * as fs from 'fs';
import * as os from 'os';
import * as path from 'path';

const root = path.join(__dirname, '..');
const manifest = JSON.parse(fs.readFileSync(path.join(root, 'package.json'), 'utf8'));
const tsc = require.resolve('typescript/bin/tsc');

test('every file the manifest points a consumer at is published, and each entry has a default', () => {
  for (const entry of ['.', './browser']) {
    const conditions = manifest.exports[entry];
    expect(Object.keys(conditions).pop()).toBe('default');
    for (const condition of Object.values<Record<string, string>>(conditions)) {
      for (const file of Object.values(condition)) {
        const published = (manifest.files as string[]).some(f => file === `./${f}` || file.startsWith(`./${f}/`));
        expect([file, published]).toEqual([file, true]);
      }
    }
  }
});

test('strict consumers type-check, as CommonJS and as ES modules, without @types/node', () => {
  const app = fs.mkdtempSync(path.join(os.tmpdir(), 'synx-consumer-'));
  try {
    const pkg = path.join(app, 'node_modules', '@aperturesyndicate', 'synx-format');
    fs.mkdirSync(pkg, { recursive: true });
    for (const file of ['package.json', 'index.d.mts', 'browser.d.mts']) {
      fs.copyFileSync(path.join(root, file), path.join(pkg, file));
    }
    execFileSync(process.execPath, [tsc, '-p', root, '--outDir', path.join(pkg, 'dist'), '--emitDeclarationOnly']);
    const consumer = [
      "import Synx, { Synx as Named, writeSynxl } from '@aperturesyndicate/synx-format';",
      "import Browser from '@aperturesyndicate/synx-format/browser';",
      "export const out = [Synx.parse('a 1'), Named.parseStatic('a 1'), writeSynxl([{ a: 1 }]), Browser.parseStatic('a 1')];",
      '',
    ].join('\n');
    fs.writeFileSync(path.join(app, 'a.ts'), consumer);
    fs.writeFileSync(path.join(app, 'b.mts'), consumer);
    const check = (resolution: string, module: string, files: string[]): void => {
      // An empty type root: no @types/node, as in a browser project.
      const args = ['--noEmit', '--strict', '--target', 'ES2020', '--lib', 'ES2020',
        '--typeRoots', './none', '--moduleResolution', resolution, '--module', module, ...files];
      try {
        execFileSync(process.execPath, [tsc, ...args], { cwd: app, stdio: 'pipe' });
      } catch (e) {
        throw new Error(`${resolution}: ${String((e as { stdout: Buffer }).stdout)}`);
      }
    };
    check('node16', 'node16', ['a.ts', 'b.mts']);
    check('bundler', 'esnext', ['a.ts', 'b.mts']);
    check('node10', 'commonjs', ['a.ts']);
  } finally {
    fs.rmSync(app, { recursive: true, force: true });
  }
}, 120000);
