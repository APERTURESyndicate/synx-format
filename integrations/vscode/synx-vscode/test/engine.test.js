const test = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { toJson, freeze, fromJson, MAX_DOCUMENT_CHARS } = require('../dist/engine');

const cases = path.join(__dirname, '..', '..', '..', '..', 'tests', 'conformance', 'cases');

test('the JSON the extension writes is the conformance corpus', () => {
  const names = fs.readdirSync(cases).filter((f) => f.endsWith('.synx'));
  assert.ok(names.length > 0);
  for (const name of names) {
    const read = (file) => fs.readFileSync(path.join(cases, file), 'utf8');
    const expected = JSON.parse(read(name.replace(/synx$/, 'expected.json')));
    assert.deepStrictEqual(JSON.parse(toJson(read(name)).json), expected, name);
  }
});

test('a document cannot reach the environment or the files of the host', (t) => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'synx-vscode-'));
  const was = process.cwd();
  process.chdir(dir);
  t.after(() => { process.chdir(was); fs.rmSync(dir, { recursive: true, force: true }); });
  fs.writeFileSync('seen.synx', 'k FILE_TEXT');
  process.env.SYNX_VSCODE_HOST = 'HOST_VALUE';
  const text = [
    '!active', '!include ./seen.synx other', 'a:env SYNX_VSCODE_HOST', 'b:env:default:d SYNX_VSCODE_HOST',
    'c:include ./seen.synx', 'd:watch ./seen.synx', 'e {k:other}', 'f:once uuid', 'g:env constructor',
  ].join('\n');
  for (const out of [toJson(text).json, freeze(text)]) {
    assert.ok(!out.includes('HOST_VALUE') && !out.includes('FILE_TEXT') && !out.includes('function'), out);
  }
  assert.deepStrictEqual(fs.readdirSync(dir), ['seen.synx']);
});

test('a document too large for the editor thread is refused', () => {
  assert.throws(() => toJson('a'.repeat(MAX_DOCUMENT_CHARS + 1)), /larger than/);
});

test('JSON survives the trip into SYNX', () => {
  const value = { flag: 'true', n: '007', 'k': 'a\n  b', list: [{ x: null }] };
  assert.deepStrictEqual(JSON.parse(toJson(fromJson(JSON.stringify(value))).json), value);
  assert.throws(() => fromJson('[1]'), /object/);
});
