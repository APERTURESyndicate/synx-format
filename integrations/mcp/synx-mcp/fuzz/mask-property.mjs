// The `[SECRET]` mask of the MCP server is a text scanner beside the parser.
// This generates documents with a needle under `:secret`, asks synx-core which
// needle is secret, and checks that the masked text never shows one.
//
// Not generated: `:prompt`, which renders key names into a value, and `:random`,
// which makes the judge nondeterministic.
//
// Usage: node fuzz/mask-property.mjs <seed> [seconds]
//   SYNX_ADDON    the synx-node binary, as a `.node` file (the judge)
//   SYNX_SANDBOX  another sandbox.js to test (for checking that this test can fail)
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import os from 'node:os';
import path from 'node:path';
import { pathToFileURL } from 'node:url';

const sandbox = await import(
  process.env.SYNX_SANDBOX ? pathToFileURL(path.resolve(process.env.SYNX_SANDBOX)) : '../src/sandbox.js'
);
const core = createRequire(import.meta.url)(path.resolve(process.env.SYNX_ADDON));
const { maskSecretLiterals, applyVisibleReplacements, SECRET_MASK } = sandbox;

export function generator(seed) {
  let state = seed >>> 0;
  const below = (n) => {
    state = (state + 0x6d2b79f5) >>> 0;
    let t = Math.imul(state ^ (state >>> 15), 1 | state);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) % n;
  };
  const pick = (list) => list[below(list.length)];
  const chance = (percent) => below(100) < percent;

  return function document() {
    const needles = [];
    const needle = () => {
      const n = `zq${needles.length}xv`;
      needles.push(n);
      return n;
    };
    const unit = pick(['  ', '  ', '  ', ' ', '    ', '\t', '\t ']);
    const gap = () => pick([' ', ' ', ' ', '  ', '\t', ' \t', '\u00a0', '\u2003', ' \u00a0']);
    const word = () => pick(['a', 'b', 'db', 'pass', 'user', 'k1', 'a-b', 'a.b', 'ключ', 'x y']).replace(' ', '_');

    const value = () => {
      const n = needle();
      return pick([n, n, n, `two ${n}`, `${n} two`, `"${n}"`, `a,${n}`, `[${n}]`, `(${n}`, `${n}]`, `: ${n}`, `- ${n}`, `# ${n}`, `${n} # c`, `${n} // c`, `| ${n}`, `\u00a0${n}`, `${n}:secret`, `{x}${n}`, `1+${n}`]);
    };

    const head = () => {
      let out = word();
      if (chance(15)) out += pick(['(string)', '(str)', '(int)', '(random)', '(a b)', '(', '(x']);
      if (chance(20)) {
        out += pick(['[required]', '[min:1,max:9]', '[type:string]', '[pattern:^(a|b) c$]', '[enum:a|b]', '[readonly]', '[min:1', '[', '[]', ']', '[a[b]', '[:secret]']);
      }
      const before = chance(20) ? pick([':env', ':unique', ':sort', ':upper', ':ref', ':default:q', ':x']) : '';
      let after = '';
      if (chance(35)) {
        after = pick([
          () => `:default:${needle()}`,
          () => `:env:default:${needle()}`,
          () => `:fallback:${needle()}`,
          () => ':default',
          () => ':env',
          () => ':env:default',
          () => ':ref',
          () => ':ref:calc',
          () => ':alias',
          () => ':inherit',
          () => ':include',
          () => ':split',
          () => ':split:comma',
          () => ':join',
          () => ':template',
          () => ':calc',
          () => ':once',
          () => ':replace:a:b',
          () => ':format:%s',
          () => ':unique',
          () => ':map:ENV',
          () => ':i18n',
          () => ':watch:k',
          () => `:replace:a:${needle()}`,
          () => ':clamp:1:9',
        ])();
      }
      const marker = chance(8) ? '' : ':secret';
      return `${out}${before}${marker}${after}`;
    };

    const lines = [];
    const emit = (depth, text) => lines.push(unit.repeat(depth) + text);
    const body = (depth) => {
      for (let i = 0, n = 1 + below(3); i < n; i++) emit(depth, `${pick(['', '', '# ', '###', '- ', 'k:secret '])}${needle()}${pick(['', '', ' word'])}`);
    };
    const children = (depth) => {
      for (let i = 0, n = 1 + below(4); i < n; i++) node(depth, true);
    };
    function node(depth, isUnder) {
      const shape = below(isUnder ? 12 : 9);
      const nested = depth < 3;
      if (shape === 0) return emit(depth, `${head()}${gap()}${value()}`);
      if (shape === 1) {
        emit(depth, `${head()}${gap()}${pick(['|', '|', '|+', '| ', '|+ ', '|\u00a0', '|x', '| # c'])}`);
        return body(depth + 1);
      }
      if (shape === 2 && nested) {
        emit(depth, head());
        return children(depth + 1);
      }
      if (shape === 3 && nested) {
        emit(depth, head());
        for (let i = 0, n = 1 + below(3); i < n; i++) {
          if (chance(60)) emit(depth + 1, `- ${value()}`);
          else {
            emit(depth + 1, `- ${chance(50) ? head() : word()}${gap()}${value()}`);
            if (chance(50)) node(depth + 2, true);
          }
        }
        return undefined;
      }
      if (shape === 4) {
        emit(depth, '###');
        if (chance(70)) emit(below(3), `${pick(['', 'k:secret ', 'g:secret '])}${chance(50) ? needle() : ''}`);
        if (chance(85)) emit(below(3), '###');
        return undefined;
      }
      if (shape === 5) return emit(below(4), `${pick(['#', '//', '# k:secret', '#!'])} ${chance(50) ? needle() : 'c'}`);
      if (shape === 6) return emit(depth, pick(['', '   ', '\t', '!lock', '!use @a/b', '!include ./none.synx', '!include ./none.synx al']));
      if (shape === 7) return emit(depth, `- ${head()}${gap()}${value()}`);
      if (shape === 8) return emit(depth, `${word()} ${pick(['1', '|', '|+', 'text'])}`);
      if (shape === 9) return emit(depth, `${word()}${gap()}${value()}`);
      if (shape === 10) return emit(depth, `${pick(['', '- '])}${needle()}`);
      if (nested) {
        emit(depth, word());
        return children(depth + 1);
      }
      return emit(depth, `${word()} ${needle()}`);
    }

    for (let i = 0, n = 1 + below(4); i < n; i++) node(chance(90) ? 0 : 1, false);
    const first = 'zzfirst 1';
    const last = 'zzlast 2';
    let text = [chance(85) ? '!active' : pick(['#!mode:active', '!active ', '!tool\n!active']), first, ...lines, last].join('\n') + '\n';
    if (chance(15)) text = text.replaceAll('\n', '\r\n');
    if (chance(8)) text = `\ufeff${text}`;
    return { text, needles, first, last, below, pick };
  };
}

/**
 * The needles synx-core hides in `text`: in a value there without `:secret`,
 * nowhere in its output with it. A key name is not a value: the mask keeps
 * those on purpose.
 */
export function hiddenByCore(text, needles) {
  const parse = (document) => {
    try {
      // basePath: resolving `:once` writes a lock file there.
      return core.parseActive(document, { env: {}, basePath: os.tmpdir() });
    } catch {
      return {};
    }
  };
  const values = (node) => {
    if (node === null || typeof node !== 'object') return [String(node)];
    return Object.values(node).flatMap(values);
  };
  const output = JSON.stringify(parse(text));
  // why: an unknown marker of the same length, so a value that spells `:secret`
  // keeps its length under `[max:…]`.
  const bare = values(parse(text.replaceAll(':secret', ':secrex'))).join('\n');
  return needles.filter((n) => !holds(output, n) && holds(bare, n));
}

/** Needles are `zq<digits>xv`, so none is found inside another. */
function holds(text, needle) {
  return text.includes(needle);
}

function checkMask({ text, needles, first, last }) {
  const secret = hiddenByCore(text, needles);
  const shown = maskSecretLiterals(text).text;
  const leaked = secret.filter((n) => holds(shown, n));
  assert.deepEqual(leaked, [], `shown: ${JSON.stringify(shown)}`);
  const before = text.split('\n');
  const after = shown.split('\n');
  assert.equal(after.length, before.length, 'line count');
  after.forEach((line, i) => {
    if (line === before[i]) return;
    const kept = line.replace(/\r$/, '').slice(0, -SECRET_MASK.length);
    assert.ok(line.replace(/\r$/, '').endsWith(SECRET_MASK) && before[i].startsWith(kept), `rewritten: ${JSON.stringify(line)}`);
  });
  const lines = after.map((l) => l.replace(/\r$/, ''));
  assert.ok(lines.includes(first), 'the key before every secret was touched');
  return secret;
}

function checkPatch({ text, below, pick }, secret) {
  let current = text;
  const tried = [];
  for (let i = 0, n = 1 + below(4); i < n; i++) {
    const shown = maskSecretLiterals(current).text;
    const at = below(shown.length);
    const find = shown.slice(at, at + 1 + below(14));
    tried.push({ find, replace: pick(['', 'z', ':secret', '\n', '\n  ', 'g:secret\n  ', '###\n', ' |\n  ', '[', ']', ' ', '\u00a0', '#', ':env', ':default:', '- ', `${find} `, 'g\n', '\t', '!active\n', '|', '(']) });
    try {
      current = applyVisibleReplacements(current, [tried.at(-1)]);
    } catch {
      continue;
    }
    const view = maskSecretLiterals(current).text;
    const leaked = secret.filter((n) => holds(view, n));
    assert.deepEqual(leaked, [], `after ${JSON.stringify(tried)}`);
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const seed = Number(process.argv[2] ?? 1);
  const until = Date.now() + Number(process.argv[3] ?? 60) * 1000;
  const next = generator(seed);
  let documents = 0;
  let secrets = 0;
  const failures = { mask: 0, patch: 0 };
  while (Date.now() < until) {
    const document = next();
    documents++;
    let secret = hiddenByCore(document.text, document.needles);
    secrets += secret.length;
    try {
      checkMask(document);
    } catch (error) {
      if (failures.mask++ < 3) console.log('mask', JSON.stringify(document.text), '\n     ', error.message.slice(0, 300));
      secret = secret.filter((n) => !maskSecretLiterals(document.text).text.includes(n));
    }
    try {
      checkPatch(document, secret);
    } catch (error) {
      if (failures.patch++ < 3) console.log('patch', JSON.stringify(document.text), '\n     ', error.message.slice(0, 300));
    }
  }
  console.log(`seed ${seed}: ${documents} documents, ${secrets} secret needles, ${failures.mask} mask failures, ${failures.patch} patch failures`);
  process.exit(failures.mask || failures.patch ? 1 : 0);
}
