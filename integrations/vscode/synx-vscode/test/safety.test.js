const test = require('node:test');
const assert = require('node:assert');
const path = require('node:path');
const { resolveIncludePath, escapeRegExp } = require('../dist/safety');

test('include paths the core refuses never reach the file system', () => {
  const dir = path.resolve('project', 'config');
  for (const bad of ['\\\\host\\share\\x', '//host/share/x', '/etc/passwd', 'C:\\x', 'C:x', '../x.synx', 'a/../../x', '..']) {
    assert.strictEqual(resolveIncludePath(dir, bad), null, bad);
  }
  assert.strictEqual(resolveIncludePath(dir, './db.synx'), path.join(dir, 'db.synx'));
  assert.strictEqual(resolveIncludePath(dir, '..data/x'), path.join(dir, '..data', 'x'));
});

test('a key name is matched as text, not as a pattern', () => {
  const key = 'a*a*a*+?|{}';
  assert.ok(new RegExp(`^${escapeRegExp(key)}$`).test(key));
});
