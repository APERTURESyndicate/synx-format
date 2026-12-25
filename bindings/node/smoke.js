'use strict';

const assert = require('assert');
const synx = require('./index.js');

const parsed = synx.parse('name John\nage 25\n');
assert.strictEqual(parsed.name, 'John');
assert.strictEqual(parsed.age, 25);

const active = synx.parseActive('!active\nname John\n', { env: {}, basePath: '.' });
assert.strictEqual(active.name, 'John');

const synxText = synx.stringify({ name: 'John', age: 25, tags: ['x', 'y'] });
assert.ok(synxText.includes('name John'));
assert.ok(synxText.includes('age 25'));

const formatted = synx.format('b 2\na 1\n');
assert.ok(formatted.includes('a 1'));
assert.ok(formatted.includes('b 2'));

// `env` is all the document may see; a value of the wrong type is an error,
// not the process environment.
process.env.SYNX_SMOKE = 'from-process';
const leak = '!active\nv:env SYNX_SMOKE\n';
assert.strictEqual(synx.parseActive(leak, { env: {} }).v, null);
for (const options of [{ env: 'x' }, { basePath: 5 }]) {
    assert.throws(() => synx.parseActive(leak, options), /must be/);
}

// `parseTool` resolves files in `basePath`, as `parseActive` does.
const fs = require('fs');
const path = require('path');
const base = fs.mkdtempSync(path.join(require('os').tmpdir(), 'synx-smoke-'));
fs.writeFileSync(path.join(base, 'part.synx'), 'name inside\n');
const tool = synx.parseTool('!tool\n!active\nsearch\n  q:include part.synx\n', { basePath: base });
assert.deepStrictEqual(tool.params.q, { name: 'inside' });
fs.unlinkSync(path.join(base, 'part.synx'));
fs.rmdirSync(base);

console.log('Node binding smoke tests passed.');
