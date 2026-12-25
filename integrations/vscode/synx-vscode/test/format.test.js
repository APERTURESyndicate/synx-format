const test = require('node:test');
const assert = require('node:assert');
const { formatLines } = require('../dist/format-text');
const { toJson } = require('../dist/engine');

const read = (lines) => JSON.parse(toJson(lines.join('\n')).json);

test('the body of a block is not reformatted', () => {
  const lines = ['code |+', '  if x:', '     y  ', '', '  key :  v', 'next   '];
  assert.deepStrictEqual(formatLines(lines), ['code |+', '  if x:', '     y  ', '', '  key :  v', 'next']);
});

test('a block moves with its key line and keeps its value', () => {
  const lines = ['a', '   t |+', '     one', '       two'];
  const formatted = formatLines(lines);
  assert.deepStrictEqual(formatted, ['a', '    t |+', '      one', '        two']);
  assert.deepStrictEqual(read(formatted), read(lines));
});
