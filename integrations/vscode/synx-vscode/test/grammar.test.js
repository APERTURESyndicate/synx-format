const test = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');

const grammar = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'syntaxes', 'synx.tmLanguage.json'), 'utf-8'));

/** The first top-level rule that takes the line from its start, as TextMate picks it. */
function ruleFor(line) {
  for (const { include } of grammar.patterns) {
    const name = include.slice(1);
    const rule = grammar.repository[name];
    for (const r of rule.match || rule.begin ? [rule] : rule.patterns) {
      const source = r.match ?? r.begin;
      const found = source && new RegExp(source).exec(line);
      if (found && found.index === 0) return { name, groups: found.slice(1) };
    }
  }
  return undefined;
}

test('directives of the core are highlighted as directives', () => {
  for (const line of ['!active', '!lock', '!tool', '!schema', '!llm', '!include ./a.synx a', '!use @s/n as x', '#!mode:active']) {
    assert.match(ruleFor(line).name, /-(declaration|pragma)$/, line);
  }
  assert.doesNotMatch(ruleFor('!static')?.name ?? '', /declaration/);
});

test('markers with arguments, casts and bracketed constraints are key lines', () => {
  const lines = [
    'volume:clamp:0:100 75', 'port:env:default:8080 PORT', 'price:format:%.2f 1.5', 'v:version:>=:1.0 2.0',
    'r:ref:calc:*2 base', 's:replace:_:- a_b', 'l:sort:desc x', 'd(random:int) 0', 'cc[pattern:^[A-Z]{2}$] DE',
    'pick:random', 'name[required] x', 'db:inherit:_base:_more',
  ];
  for (const line of lines) assert.strictEqual(ruleFor(line)?.name, 'level0-keys', line);
  assert.strictEqual(ruleFor('  volume:clamp:0:100 75').name, 'level1-keys');
});

test('| and |+ open a block that ends at the key indent', () => {
  for (const line of ['t |', 't |+', '  t:secret |+']) {
    const { name, groups } = ruleFor(line);
    assert.strictEqual(name, 'multiline-block', line);
    const body = new RegExp(grammar.repository['multiline-block'].while.replace('\\1', groups[0]));
    assert.ok(body.test(groups[0] + '  # text'));
    assert.ok(!body.test(groups[0] + 'next 1'));
  }
});
