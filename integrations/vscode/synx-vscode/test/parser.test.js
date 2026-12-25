const test = require('node:test');
const assert = require('node:assert');
const { parseSynx } = require('../dist/parser');
const { toJson, fromJson } = require('../dist/engine');

const read = (text) => JSON.parse(toJson(text).json);

test('a |+ block keeps indent, and comment and directive lines in a block are text', () => {
  assert.deepStrictEqual(read('code |+\n  a:\n    b\n  # c\n  ###\n  !x\nnext 1'),
    { code: 'a:\n  b\n# c\n###\n!x', next: 1 });
  assert.deepStrictEqual(read('t |\n    one\n      two'), { t: 'one\ntwo' });
});

test('directives are not keys', () => {
  const doc = parseSynx('#!mode:active\n!use @a/b as c\n!llm\n!include ./x.synx x\nk 1');
  assert.strictEqual(doc.mode, 'active');
  assert.deepStrictEqual([...doc.keyMap.keys()], ['k']);
});

test('keys the core drops are dropped with their blocks', () => {
  assert.deepStrictEqual(read('p\n  __proto__\n    role admin\n  name a'), { p: { name: 'a' } });
});

test('nesting stops where the core stops instead of overflowing the stack', () => {
  const text = Array.from({ length: 2000 }, (_, i) => ' '.repeat(i) + 'k' + i).join('\n');
  assert.doesNotThrow(() => JSON.stringify(read(text)));
});

test('a constraint holding brackets does not eat the value', () => {
  assert.deepStrictEqual(read('cc[pattern:^[A-Z]{2}$] DE'), { cc: 'DE' });
});

test('indented text survives being written back', () => {
  const value = { t: 'a:\n  b' };
  assert.deepStrictEqual(read(fromJson(JSON.stringify(value))), value);
});

test(':secret values and their copies are masked in preview and JSON output', () => {
  process.env.SYNX_VSCODE_TEST = 'from-env';
  const out = read([
    '!active',
    'early:alias token',
    'token:secret:env:default:d SYNX_VSCODE_TEST',
    'late:ref token',
    '_base',
    '  pass:secret hunter2',
    'db:inherit:_base',
    '  user bob',
  ].join('\n'));
  assert.deepStrictEqual(out, { early: '[SECRET]', token: '[SECRET]', late: '[SECRET]', db: { pass: '[SECRET]', user: 'bob' } });
});

test('thousands of :calc keys resolve in linear time', () => {
  const n = 5000;
  const text = ['!active', 'base 2', ...Array.from({ length: n }, (_, i) => `k${i}:calc base * ${i}`)].join('\n');
  const start = Date.now();
  assert.strictEqual(read(text).k3, 6);
  assert.ok(Date.now() - start < 3000, `${Date.now() - start} ms`);
});

test('a comment may stand between a key and its list', () => {
  assert.deepStrictEqual(read('items\n# note\n  - a'), { items: ['a'] });
});

test('a list item with keys under it is an object, lists nest', () => {
  const text = 'a\n  - name n\n    sub\n      - 1\n    z 3\n  - name m\n\n  - last\nc 2';
  assert.deepStrictEqual(read(text), { a: [{ name: 'n', sub: [1], z: 3 }, 'name m', 'last'], c: 2 });
});
