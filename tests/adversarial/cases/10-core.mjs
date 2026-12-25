/**
 * Found while the core was read for 3.8.2: values and paths under `:secret`
 * that reached the output or an error, and documents that came back from the
 * writers with something missing.
 */
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { agree, all, field, has, lacks, survive } from '../lib/expect.mjs';
import { T, container, stringTable, varint } from '../lib/synxb.mjs';

const A = '!active\n';

/** The needle is nowhere in the answer, and the implementations give the same one. */
const hidden = (id, title, input, extra = {}) => ({
  id, zone: 'both', title, op: 'active', input,
  req: { env: { PW: 'hunter2', FILE: 'hunter2.synx' } },
  expect: all(survive, lacks('hunter2'), lacks('7731'), agree),
  ...extra,
});

/** The same with files in the base directory. */
const hiddenFile = (id, title, files, input) => hidden(id, title, input, {
  setup: () => {
    const base = fs.mkdtempSync(path.join(os.tmpdir(), 'synx-core10-'));
    for (const [name, text] of Object.entries(files)) fs.writeFileSync(path.join(base, name), text);
    return { base };
  },
  cleanup: (ctx) => fs.rmSync(ctx.base, { recursive: true, force: true }),
  req: (ctx) => ({ base: ctx.base, env: { PW: 'hunter2', FILE: 'hunter2.synx' } }),
});

/** An active container with an empty tree and one `!include`. */
const includeContainer = (file, alias) => container(
  Buffer.concat([stringTable([file, alias]), Buffer.from([T.obj, ...varint(0), ...varint(0), ...varint(1), ...varint(0), ...varint(1)])]),
  { flags: 0b0101 },
);

export default [
  // ── what an error quotes ──
  hidden('B-091.1', 'a constraint error does not quote a value of a group under :secret',
    `${A}db:secret\n  port[max:5] 7731\n  name[enum:a|b] hunter2\n`),
  hidden('B-091.2', 'a :calc error does not quote an expression under :secret',
    `${A}k:secret:calc hunter2 + (\ng:secret\n  x:calc hunter2 * (\n`),
  hiddenFile('B-091.3', 'an error about a file does not quote a path under :secret', {},
    `${A}a:secret:include hunter2.synx\nb:secret:watch hunter2.txt\nc:env:include:secret FILE\ng:secret\n  d:include ../hunter2.synx\n`),
  hiddenFile('B-091.4', 'an error inside a file included under :secret does not quote it',
    { 'inc.synx': `${A}a\n  port[max:5] 1\nb\n  port 7731\nc:calc hunter2 * (\nd:include hunter2.synx\n` },
    `${A}k:secret:include inc.synx\n`),

  // ── where :secret is written ──
  hidden('B-092.1', 'constraints after :secret do not unhide the value',
    `${A}a:secret[required] hunter2\nb:env:secret[max:3] PW\nc:secret(string) hunter2\n`),
  hidden('B-092.2', ':secret on a dash line hides the item',
    `${A}l\n  - token:secret hunter2\n  - token:env:secret PW\n  - 'token':secret 'hunter2'\n  - plain\n`,
    { expect: all(survive, lacks('hunter2'), has('plain'), agree) }),
  hidden('B-092.3', '- key:secret with deeper lines hides what stands under it',
    `${A}l\n  - db:secret\n    pass hunter2\n  - db(object):secret\n    pass hunter2\n  - db(string):secret\n    in\n      pass hunter2\n`),
  hidden('B-092.4', '- key:secret with a value of its own leaves its neighbours readable',
    `${A}l\n  - id(int):secret 7731\n    name Ann\n`,
    { expect: all(survive, lacks('7731'), has('Ann'), agree) }),
  hidden('B-092.5', 'a key line under a list with :secret is hidden in the object it goes to',
    `${A}geo:secret:geo\n  US hunter2\n  DE:env PW\nlist:secret\n  - hunter2\n  after hunter2\n`),
  hidden('B-092.6', 'a key line after a plain list keeps its value',
    `${A}list:join\n  - a\n  after shown\nfree 1\n`, { expect: all(survive, has('shown'), agree) }),

  // ── what the writers lose ──
  {
    id: 'B-093.1', zone: 'both', title: 'compile keeps the !include of an active document without markers', op: 'compile_check',
    input: `${A}!include base.synx b\nz {x:b}\na 2\n`,
    expect: field('text', (v) => v.includes('!include base.synx b') && v.indexOf('\nz ') < v.indexOf('\na '), 'the !include line, and z before a'),
  },
  {
    id: 'B-093.2', zone: 'both', title: 'a list item that is a text in both kinds of quotes keeps them', op: 'json2synx',
    input: '{"l":["\'a\\"b\'","\\"a\'b\\""],"k":"\'a\\"b\'"}',
    expect: field('p1', (v, o) => v === o.p0, 'the tree that was written'),
  },
  {
    id: 'B-094', zone: 'both', title: 'a container cannot write lines of its own through an include path', op: 'decompile',
    input: () => includeContainer('a.synx b\nleak:env PW\n!include c.synx', 'al'),
    expect: (view) => {
      for (const [name, r] of Object.entries(view.answers)) {
        if (r.ok && /^leak:env/m.test(r.out.text)) return `${name}: ${JSON.stringify(r.out.text)}`;
      }
      return survive(view);
    },
  },
];
