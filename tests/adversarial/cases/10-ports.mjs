/**
 * Cases found in the native ports for 3.8.2. `ports.mjs` compares each port's
 * answer with the core's; `run.mjs` checks the core and TypeScript.
 */
import { agree } from '../lib/expect.mjs';

const A = '!active\n';

export default [
  { id: 'P-001', zone: 'both', title: '[pattern] a repeat of what only matches the empty string', op: 'active',
    input: `${A}a[pattern:a(?:){4000000000}b] zz\nb[pattern:^(?:|){4000000000}$] zz\nc[pattern:^(?:^){4000000000}a] zz\nd[pattern:a(?:){4000000000}b] ab\n`,
    expect: agree },
  { id: 'P-002', zone: 'both', title: 'a field inherited from a :secret group is a secret', op: 'active',
    input: `${A}child:inherit base\nbase:secret\n  p hunter2\n  n 7\nleak:alias child.p\nshown {child.p}\n`, expect: agree },
  { id: 'P-003', zone: 'both', title: ':secret on :include with a value that is no path', op: 'active',
    input: `${A}k:secret:include\n  - hunter2\nn:include:secret 7731\n`, expect: agree },
  { id: 'P-004', zone: 'both', title: 'the resolution budget stops an :inherit chain', op: 'active',
    input: `${A}b0\n  v 0\n` + Array.from({ length: 800 }, (_, i) => `b${i + 1}:inherit b${i}\n  w${i} 1\n`).join(''), expect: agree },
  { id: 'P-005', zone: 'both', title: 'the resolution budget stops text built by :replace and :alias', op: 'active',
    input: `${A}a:replace:x:${'y'.repeat(4000)} ${'x'.repeat(20000)}\nb ${'z'.repeat(8)}\nc:alias b\nd {b}{b}\ne:format:%05d 7\n`, expect: agree },
];
