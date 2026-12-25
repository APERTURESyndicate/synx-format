const test = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');
const { KNOWN_MARKERS, collectMarkerArgIndexes } = require('../dist/markers');

const repo = path.join(__dirname, '..', '..', '..', '..');
const engine = fs.readFileSync(path.join(repo, 'crates', 'synx-core', 'src', 'engine.rs'), 'utf-8');
const start = engine.indexOf('fn marker_bits');
const core = [...engine.slice(start, engine.indexOf('_ => 0', start)).matchAll(/"(\w+)" => mk::/g)].map((m) => m[1]);
const completion = fs.readFileSync(path.join(__dirname, '..', 'src', 'completion.ts'), 'utf-8');

test('every core marker is known to diagnostics and offered by completion', () => {
  assert.ok(core.length >= 27);
  for (const name of [...core, 'inherit', 'vision', 'audio']) {
    assert.ok(KNOWN_MARKERS.has(name), `diagnostics does not know :${name}`);
    assert.ok(completion.includes(`label: '${name}'`), `completion does not offer :${name}`);
  }
});

test('marker arguments are not reported as unknown markers', () => {
  const unknown = (chain) => {
    const parts = chain.split(':');
    const args = collectMarkerArgIndexes(parts);
    return parts.filter((p, i) => !args.has(i) && !KNOWN_MARKERS.has(p));
  };
  for (const chain of ['replace:a:b', 'sort:desc', 'ref:calc:*2', 'once:uuid', 'split:space', 'version:>=:v1', 'env:default:a:b']) {
    assert.deepStrictEqual(unknown(chain), [], chain);
  }
  assert.deepStrictEqual(unknown('sum:nope'), ['nope']);
});
