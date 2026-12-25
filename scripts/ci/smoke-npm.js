'use strict';
// Runs the built npm package on the oldest Node it supports, so: no test
// runner and nothing newer than that Node.
const assert = require('assert');
const Synx = require('../../packages/synx-js/dist');

assert.strictEqual(Synx.parse('name John\nage 25\n').name, 'John');
assert.strictEqual(Synx.parse('!active\nport:env:default:80 NOPE_PORT\n', { env: {} }).port, 80);
assert.ok(Synx.stringify({ a: 1 }).includes('a 1'));
assert.ok(Synx.format('b 2\na 1\n').indexOf('a 1') === 0);
console.log('npm package smoke test passed on Node ' + process.versions.node);
