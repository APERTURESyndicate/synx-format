/**
 * Regressions found while working on the TypeScript package. Each case wants
 * the two implementations to agree.
 */
import { agree } from '../lib/expect.mjs';

export default [
  ...[
    ['JS-1.1', ':env', '!active\nb:env\nb: z\n'],
    ['JS-1.2', ':calc', '!active\nb:calc\nb: 1+1\n'],
    ['JS-1.3', ':alias', '!active\nb:alias y\nb: z\n'],
    ['JS-1.4', 'a type constraint', '!active\nb[type:int]\nb: z\n'],
  ].map(([id, title, input]) => ({
    id, zone: 'both', title: `a key that ends with ":" replaces its earlier ${title}`,
    op: 'active', input, expect: agree,
  })),
];
