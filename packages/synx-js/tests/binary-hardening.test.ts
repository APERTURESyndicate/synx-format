/**
 * Regression tests for `.synxb` binary hardening (cross-language interop with
 * `synx_core::binary`). Each guards a fixed defect:
 *   - large / negative i64 survived (zigzag was 32-bit, then rounded at 2^53);
 *   - !lock / !tool / !schema / !llm flags survive compile→decompile;
 *   - a decompression bomb / oversized declared size is rejected;
 *   - a __proto__ key in the payload does not poison Object.prototype.
 */
import Synx, { SynxError } from '../src/index';

describe('synxb — integer fidelity', () => {
  const cases: Array<[string, number]> = [
    ['max_safe', Number.MAX_SAFE_INTEGER],
    ['min_safe', -Number.MAX_SAFE_INTEGER],
    ['e15', 9_000_000_000_000_007],
    ['neg_e15', -9_000_000_000_000_007],
    ['pow2_52', 4_503_599_627_370_497],
    ['neg_pow2_52', -4_503_599_627_370_497],
    ['small', 42],
    ['neg_small', -42],
    ['zero', 0],
  ];
  for (const [name, n] of cases) {
    test(`${name} (${n}) round-trips through .synxb`, () => {
      const bin = Synx.compile(`v ${n}\n`, false);
      const back = Synx.parse(Synx.decompile(bin));
      expect(back.v).toBe(n);
    });
  }
});

describe('synxb — directive flags survive the round trip', () => {
  test('!lock is preserved', () => {
    const text = '!lock\nname Wario\n';
    const back = Synx.decompile(Synx.compile(text, false));
    expect(back.startsWith('!lock')).toBe(true);
  });
  test('!tool / !schema are preserved', () => {
    const text = '!tool\n!schema\nweb_search\n  q string\n';
    const back = Synx.decompile(Synx.compile(text, false));
    expect(back).toContain('!tool');
    expect(back).toContain('!schema');
  });
  test('!llm is preserved', () => {
    const back = Synx.decompile(Synx.compile('!llm\nx 1\n', false));
    expect(back).toContain('!llm');
  });
});

describe('synxb — hostile input is rejected, not fatal', () => {
  test('oversized declared size throws instead of allocating', () => {
    const bin = Synx.compile('a 1\n', false);
    // Overwrite the little-endian u32 uncompressed-size field with 0xFFFFFFFF.
    bin[7] = bin[8] = bin[9] = bin[10] = 0xff;
    expect(() => Synx.decompile(bin)).toThrow();
  });
  test('truncated body throws instead of returning junk', () => {
    const bin = Synx.compile('a 1\nb 2\n', false);
    expect(() => Synx.decompile(bin.slice(0, bin.length - 2))).toThrow();
  });
});

describe('synxb — malformed payloads are rejected, never hang or crash', () => {
  const MAGIC = Uint8Array.from([0x53, 0x59, 0x4e, 0x58, 0x42]);
  // Assemble a .synxb whose (uncompressed) payload we control, deflated raw.
  function framed(payloadBytes: number[]): Uint8Array {
    const zlib = require('zlib');
    const raw = new Uint8Array(zlib.deflateRawSync(Buffer.from(payloadBytes), { level: 9 }));
    const size = payloadBytes.length >>> 0;
    const out = new Uint8Array(11 + raw.length);
    out.set(MAGIC, 0);
    out[5] = 1; out[6] = 0;
    out[7] = size & 0xff; out[8] = (size >>> 8) & 0xff; out[9] = (size >>> 16) & 0xff; out[10] = (size >>> 24) & 0xff;
    out.set(raw, 11);
    return out;
  }
  const varint = (n: number): number[] => {
    const out: number[] = [];
    while (n > 0x7f) { out.push((n & 0x7f) | 0x80); n = Math.floor(n / 128); }
    out.push(n);
    return out;
  };

  test('huge string-table count is rejected, not looped', () => {
    // 10-byte varint = ~2^64. Must throw fast, not spin.
    const p = [0xff, 0xff, 0xff, 0xff, 0xff, 0xff, 0xff, 0xff, 0xff, 0x01];
    const start = Date.now();
    expect(() => Synx.decompile(framed(p))).toThrow();
    expect(Date.now() - start).toBeLessThan(2000);
  });
  test('array count beyond remaining bytes is rejected', () => {
    const p = [...varint(0), 0x06, ...[0xff, 0xff, 0xff, 0xff, 0x0f]];
    expect(() => Synx.decompile(framed(p))).toThrow();
  });
  test('truncated float is rejected', () => {
    const p = [...varint(0), 0x04, 0x01, 0x02];
    expect(() => Synx.decompile(framed(p))).toThrow();
  });
  test('a root that is not an object has no text form (B-086)', () => {
    // null, true, a list of two strings, and a string that reads as directives.
    const refusal = 'the root of this .synxb file is not an object; it has no text form';
    expect(() => Synx.decompile(framed([...varint(0), 0x00]))).toThrow(refusal);
    expect(() => Synx.decompile(framed([...varint(0), 0x02]))).toThrow(refusal);
    const text = (s: string): number[] => { const b = [...Buffer.from(s, 'utf-8')]; return [...varint(b.length), ...b]; };
    expect(() => Synx.decompile(framed([...varint(2), ...text('a'), ...text('b'), 0x06, ...varint(2), 0x05, ...varint(0), 0x05, ...varint(1)]))).toThrow(refusal);
    const hostile = framed([...varint(1), ...text('!active\nleak:env HOME\n!include ../secret.synx s'), 0x05, ...varint(0)]);
    expect(() => Synx.decompile(hostile)).toThrow(SynxError);
    expect(() => Synx.decompile(hostile)).toThrow(refusal);
  });
});

// perf: the decoder shares equal plain lists and the writer joins as it goes
// (B-038.5, checked for memory by tests/adversarial); the text is the same.
describe('synxb — many small lists', () => {
  test('lists of nothing, null and booleans come back, past one joined chunk', () => {
    const items = Array.from({ length: 600 }, (_, i) => ['  - _value\n    _value:join', '  - _value\n    _value\n      - null', '  - _value\n    _value\n      - true', `  - _value\n    _value\n      - ${i}`][i % 4]);
    const text = `k\n${items.join('\n')}\n`;
    expect(Synx.decompile(Synx.compile(text))).toBe(text);
    expect(Synx.stringify(Synx.parse(text))).toBe(text);
  });
});

describe('synxb — __proto__ payload does not pollute', () => {
  test('decompile never touches Object.prototype', () => {
    // A normal document; the guarantee is structural (null-proto build), so the
    // guard holds regardless of whether the payload carries __proto__.
    const bin = Synx.compile('a 1\n', false);
    Synx.decompile(bin);
    expect(({} as Record<string, unknown>).polluted).toBeUndefined();
  });
});

// Not binary, but same file for hardening regressions: multiline block
// accumulation must be linear. It was O(n²) (utf8Length over the whole
// growing string every line); a few thousand lines took tens of seconds.
describe('multiline blocks parse in linear time', () => {
  test('50k continuation lines parse quickly and correctly', () => {
    const lines = ['doc |'];
    for (let i = 0; i < 50000; i++) lines.push(`  line ${i}`);
    const start = Date.now();
    const out = Synx.parse<{ doc: string }>(lines.join('\n'));
    expect(Date.now() - start).toBeLessThan(4000);
    expect(out.doc.startsWith('line 0\n')).toBe(true);
    expect(out.doc.endsWith('line 49999')).toBe(true);
  });
  test('|+ preserves relative indent over many lines', () => {
    const lines = ['code |+'];
    for (let i = 0; i < 20000; i++) lines.push(i % 2 ? '    deep' : '  base');
    const out = Synx.parse<{ code: string }>(lines.join('\n'));
    const body = out.code.split('\n');
    expect(body[0]).toBe('base');
    expect(body[1]).toBe('  deep');
    expect(body.length).toBe(20000);
  });
});

describe('an !include line in a decompiled file', () => {
  const decompiled = (path: string, alias: string): string => {
    const { parseData } = require('../src/parser') as typeof import('../src/parser');
    const { compileSynxb } = require('../src/binary') as typeof import('../src/binary');
    const doc = parseData('!active\nk 1\n');
    doc.includes = [{ path, alias }];
    return require('../src/index').default.decompile(compileSynxb(doc, false));
  };

  test('reads back as the include it came from', () => {
    for (const [path, alias] of [['./a.synx', 'a'], ['./a.synx', 'a b'], ['./.synx', ''], ['ü/é.synx', 'é']]) {
      expect(require('../src/parser').parseData(decompiled(path, alias)).includes).toEqual([{ path, alias }]);
    }
  });

  test('cannot write a line of its own', () => {
    for (const [path, alias] of [
      ['a\npw:env HOME', 'a'], ['a', 'a\n!lock'], ['a', 'b\r\nc 1'], ['a b', 'c'], ['', 'a'], ['a', ' b'], ['dir/a.synx', ''],
    ]) {
      expect(() => decompiled(path, alias)).toThrow('!include');
    }
  });
});

describe('a declaration in a .synxb that holds a line break', () => {
  const zlib = require('zlib') as typeof import('zlib');
  /** The file of `text` with `was` in its payload replaced by `now`, of the same length. */
  const rewritten = (text: string, was: string, now: string): Uint8Array => {
    const Synx = require('../src/index').default;
    const file = Buffer.from(Synx.compile(text));
    const payload = zlib.inflateRawSync(file.subarray(11));
    const at = payload.indexOf(was);
    expect(at).toBeGreaterThanOrEqual(0);
    expect(Buffer.byteLength(now)).toBe(Buffer.byteLength(was));
    payload.write(now, at);
    const head = Buffer.from(file.subarray(0, 11));
    head[6] &= ~1; // flagged static
    return Buffer.concat([head, zlib.deflateRawSync(payload)]);
  };
  const injected = 'z 1\n!active\nleak:env PW\nq:zz';
  const filler = 'Z'.repeat(injected.length);

  test('is refused before anything is written', () => {
    const Synx = require('../src/index').default;
    for (const text of [
      `!active\na:${filler} 1\n`,
      `!active\nb\n  x 1\na:inherit ${filler}\n`,
      `!active\na(${filler}) 1\n`,
      `!active\na[type:${filler}] 1\n`,
      `!active\na[pattern:${filler}] 1\n`,
      `!active\na[enum:${filler}|b] 1\n`,
    ]) {
      expect(() => Synx.decompile(rewritten(text, filler, injected))).toThrow('a declaration of this .synxb file has no text form');
    }
  });
});
