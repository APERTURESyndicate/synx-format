import Synx from '../src/index';

// ─── Static mode tests ───────────────────────────────────

describe('SYNX Parser — Static Mode', () => {
  test('parses simple key-value pairs', () => {
    const data = Synx.parse(`
      name Wario
      age 30
      active true
      score 99.5
      empty null
    `);
    expect(data.name).toBe('Wario');
    expect(data.age).toBe(30);
    expect(data.active).toBe(true);
    expect(data.score).toBe(99.5);
    expect(data.empty).toBe(null);
  });

  test('parses nested objects', () => {
    const data = Synx.parse(`
server
  host 0.0.0.0
  port 8080
  ssl
    enabled true
    `);
    expect(data.server).toBeDefined();
    expect((data.server as any).host).toBe('0.0.0.0');
    expect((data.server as any).port).toBe(8080);
    expect((data.server as any).ssl.enabled).toBe(true);
  });

  test('parses lists', () => {
    const data = Synx.parse(`
inventory
  - Sword
  - Shield
  - Potion
    `);
    expect(data.inventory).toEqual(['Sword', 'Shield', 'Potion']);
  });

  test('parses multiline blocks', () => {
    const data = Synx.parse(`
rules |
  Rule one.
  Rule two.
  Rule three.
    `);
    expect(data.rules).toBe('Rule one.\nRule two.\nRule three.');
  });

  test('parses |+ multiline blocks preserving relative indent (SYNX 3.7)', () => {
    const data = Synx.parse(`
prompt |+
  Top-level line
    Indented two
      Indented four
    Back to two
  Top again`);
    expect(data.prompt).toBe(
      'Top-level line\n  Indented two\n    Indented four\n  Back to two\nTop again'
    );
  });

  test('|+ block: base indent locks to first non-empty line', () => {
    // Even if the opener is at column 0, the base indent is the first
    // continuation line's indent (4 here), not the opener's indent + 1.
    const data = Synx.parse(`
code |+
    function foo() {
      return 1;
    }`);
    expect(data.code).toBe('function foo() {\n  return 1;\n}');
  });

  test('|+ block: keys at <= opener indent end the block', () => {
    const data = Synx.parse(`
intro |+
  hello
    world
next plain`);
    expect(data.intro).toBe('hello\n  world');
    expect(data.next).toBe('plain');
  });

  test('ignores # comments', () => {
    const data = Synx.parse(`
# This is a comment
name Wario # inline comment
    `);
    expect(data.name).toBe('Wario');
  });

  test('ignores // comments', () => {
    const data = Synx.parse(`
// This is a comment
name Wario // inline comment
    `);
    expect(data.name).toBe('Wario');
  });

  test('markers are ignored without !active', () => {
    const data = Synx.parse(`
price 100
total:calc price * 2
    `);
    // Without !active, ":calc" is part of the key, or treated as plain text
    // The parser should still parse it but engine won't resolve
    expect(data['total']).toBe('price * 2');
  });
});

// ─── Active mode tests ───────────────────────────────────

describe('SYNX Engine — Active Mode', () => {
  test(':calc computes arithmetic', () => {
    const data = Synx.parse(`
!active
price 100
tax:calc price * 0.2
total:calc price + 20
    `);
    expect(data.tax).toBe(20);
    expect(data.total).toBe(120);
  });

  test(':random picks one item', () => {
    const data = Synx.parse(`
!active
pick:random
  - Alpha
  - Beta
  - Gamma
    `);
    expect(['Alpha', 'Beta', 'Gamma']).toContain(data.pick);
  });

  test(':random with weights works', () => {
    // Run many times to test distribution isn't broken
    for (let i = 0; i < 20; i++) {
      const data = Synx.parse(`
!active
tier:random 90 5 5
  - common
  - rare
  - legendary
      `);
      expect(['common', 'rare', 'legendary']).toContain(data.tier);
    }
  });

  test(':env reads environment variable', () => {
    const data = Synx.parse(`
!active
home:env TEST_SYNX_VAR
    `, { env: { TEST_SYNX_VAR: 'hello_synx' } });
    expect(data.home).toBe('hello_synx');
  });

  test(':env with :default falls back', () => {
    const data = Synx.parse(`
!active
port:env:default:3000 NONEXISTENT_PORT
    `, { env: {} });
    expect(data.port).toBe(3000);
  });

  // 3.7.4: `[type:string]` keeps env text a string instead of failing its own check.
  test(':env with [type:string] keeps numeric-looking text', () => {
    const data = Synx.parse(`
!active
id[type:string]:env SNOW
zip[type:string]:env ZIP
fallback[type:string]:env:default:0042 MISSING
plain:env ZIP
    `, { env: { SNOW: '1550184245153112174', ZIP: '007' } });
    expect(data.id).toBe('1550184245153112174');
    expect(data.zip).toBe('007');
    expect(data.fallback).toBe('0042');
    expect(data.plain).toBe(7);
  });

  test(':env casts a 64-bit id exactly, like synx-core', () => {
    const data = Synx.parse(`
!active
id:env SNOW
    `, { env: { SNOW: '1550184245153112174' } });
    expect(data.id).toBe(1550184245153112174n);
  });

  test('[type:string] accepts a :secret', () => {
    const data = Synx.parse(`
!active
token[type:string]:secret:env SNOW
    `, { env: { SNOW: 'sk-123' } });
    expect(String(data.token)).toBe('[SECRET]');
    expect((data.token as unknown as { reveal(): string }).reveal()).toBe('sk-123');
  });

  test('a backtracking [pattern] is refused instead of hanging (ReDoS)', () => {
    const started = Date.now();
    const data = Synx.parse(`
!active
v[pattern:^(a+)+$] ${'a'.repeat(45)}!
    `);
    expect(Date.now() - started).toBeLessThan(1000);
    expect(data.v).toBe(`${'a'.repeat(45)}!`);
  });

  test('[min]/[max] count a string in Unicode characters', () => {
    const data = Synx.parse(`
!active
short[max:4] мир
long[max:4] мирок
emoji[max:2] 😀😀
    `);
    expect(data.short).toBe('мир');
    expect(data.long).toBe("CONSTRAINT_ERR: 'long' value 5 exceeds max 4");
    expect(data.emoji).toBe('😀😀');
  });

  test(':alias references another key', () => {
    const data = Synx.parse(`
!active
admin admin@test.com
contact:alias admin
    `);
    expect(data.contact).toBe('admin@test.com');
  });

  test(':unique deduplicates list', () => {
    const data = Synx.parse(`
!active
tags:unique
  - action
  - rpg
  - action
  - sim
  - rpg
    `);
    expect(data.tags).toEqual(['action', 'rpg', 'sim']);
  });

  test(':secret hides value in toString/JSON', () => {
    const data = Synx.parse(`
!active
key:secret my_api_key_123
    `);
    expect(String(data.key)).toBe('[SECRET]');
    expect(JSON.stringify(data.key)).toBe('"[SECRET]"');
    // But valueOf reveals it for code usage
    expect((data.key as any).reveal()).toBe('my_api_key_123');
  });

  test(':secret value is not leaked by Synx.stringify', () => {
    const data = Synx.parse(`
!active
key:secret my_api_key_123
nested
  token:secret super_sensitive_456
    `);
    const out = Synx.stringify(data, true);
    expect(out).not.toContain('my_api_key_123');
    expect(out).not.toContain('super_sensitive_456');
    expect(out).not.toContain('_value');
    expect(out).toContain('[SECRET]');
  });

  test(':template substitutes {placeholders} (legacy marker)', () => {
    const data = Synx.parse(`
!active
name Wario
age 30
greeting:template Hello, {name}! You are {age} years old.
    `);
    expect(data.greeting).toBe('Hello, Wario! You are 30 years old.');
  });

  test(':template with nested references (legacy marker)', () => {
    const data = Synx.parse(`
!active
server
  host localhost
  port 8080
url:template http://{server.host}:{server.port}/api
    `);
    expect(data.url).toBe('http://localhost:8080/api');
  });

  test('auto-{} interpolation without :template marker', () => {
    const data = Synx.parse(`
!active
name Wario
age 30
greeting Hello, {name}! You are {age} years old.
    `);
    expect(data.greeting).toBe('Hello, Wario! You are 30 years old.');
  });

  test('auto-{} with nested dot-path references', () => {
    const data = Synx.parse(`
!active
server
  host localhost
  port 8080
url http://{server.host}:{server.port}/api
    `);
    expect(data.url).toBe('http://localhost:8080/api');
  });

  test(':split splits string by delimiter', () => {
    const data = Synx.parse(`
!active
raw:split red, green, blue
    `);
    expect(data.raw).toEqual(['red', 'green', 'blue']);
  });

  test(':split with space delimiter', () => {
    const data = Synx.parse(`
!active
words:split:space hello world foo
    `);
    expect(data.words).toEqual(['hello', 'world', 'foo']);
  });

  test(':split auto-casts numeric values', () => {
    const data = Synx.parse(`
!active
nums:split 1, 2, 3
    `);
    expect(data.nums).toEqual([1, 2, 3]);
  });

  test(':join joins array into string', () => {
    const data = Synx.parse(`
!active
tags:join
  - red
  - green
  - blue
    `);
    expect(data.tags).toBe('red,green,blue');
  });

  test(':join with space delimiter', () => {
    const data = Synx.parse(`
!active
words:join:space
  - hello
  - world
    `);
    expect(data.words).toBe('hello world');
  });

  test('strict=false keeps INCLUDE_ERR as value', () => {
    const data = Synx.parse(`
!active
db:include ./__missing__.synx
    `);
    expect(String(data.db)).toContain('INCLUDE_ERR:');
  });

  test('strict=true throws on INCLUDE_ERR', () => {
    expect(() => {
      Synx.parse(`
!active
db:include ./__missing__.synx
      `, { strict: true });
    }).toThrow(/INCLUDE_ERR/);
  });

  test(':ref resolves reference', () => {
    const data = Synx.parse(`
!active
base_rate 50
quick_rate:ref base_rate
    `);
    expect(data.quick_rate).toBe(50);
  });

  test(':ref:calc with shorthand expression', () => {
    const data = Synx.parse(`
!active
base_rate 50
double_rate:ref:calc:*2 base_rate
    `);
    expect(data.double_rate).toBe(100);
  });

  test(':inherit merges parent fields', () => {
    const data = Synx.parse(`
!active
_base_resource
  weight 10
  stackable true
  category misc
steel:inherit:_base_resource
  weight 25
  material metal
    `);
    expect(data.steel).toBeDefined();
    expect((data.steel as any).weight).toBe(25);
    expect((data.steel as any).stackable).toBe(true);
    expect((data.steel as any).category).toBe('misc');
    expect((data.steel as any).material).toBe('metal');
    // Private blocks excluded from output
    expect(data._base_resource).toBeUndefined();
  });

  test(':i18n selects language', () => {
    const data = Synx.parse(`
!active
title:i18n
  en Hello
  ru Привет
  de Hallo
    `, { lang: 'ru' });
    expect(data.title).toBe('Привет');
  });

  test(':i18n falls back to en', () => {
    const data = Synx.parse(`
!active
title:i18n
  en Hello
  ru Привет
    `, { lang: 'fr' });
    expect(data.title).toBe('Hello');
  });

  test(':spam limits repeated access within window', () => {
    const src = `
!active
secret_token abc
access:spam:1:5 secret_token
`;

    const first = Synx.parse(src);
    expect(first.access).toBe('abc');

    const second = Synx.parse(src);
    expect(String(second.access)).toContain('SPAM_ERR:');
  });

  test('returns ALIAS_ERR for circular alias (a→b→a)', () => {
    const data = Synx.parse('!active\na:alias b\nb:alias a') as any;
    expect(data.a).toMatch(/^ALIAS_ERR:/);
    expect(data.b).toMatch(/^ALIAS_ERR:/);
  });

  test('returns ALIAS_ERR for self-alias (a→a)', () => {
    const data = Synx.parse('!active\na:alias a') as any;
    expect(data.a).toMatch(/^ALIAS_ERR:/);
  });

  test('valid alias to another key still works after circular fix', () => {
    const data = Synx.parse('!active\nbase 42\ncopy:alias base') as any;
    expect(data.copy).toBe(42);
  });

  test('alias to string-valued key does not produce false ALIAS_ERR', () => {
    // 'a' is a plain string "b". 'b' aliases 'a'. Should resolve to "b", not ALIAS_ERR.
    const data = Synx.parse('!active\na b\nb:alias a') as any;
    expect(data.b).toBe('b');
    expect(typeof data.b).toBe('string');
    expect(String(data.b)).not.toMatch(/^ALIAS_ERR:/);
  });

  test(':spam defaults window to 1 second when omitted', () => {
    const uniqueKey = `key_${Date.now()}`;
    const src = `
!active
${uniqueKey} 1
x:spam:2 ${uniqueKey}
`;
    const data = Synx.parse(src);
    expect(data.x).toBe(1);
  });
});

// ─── Export format tests ─────────────────────────────────

describe('SYNX Export Formats', () => {
  const obj = Synx.parse(`
name Wario
age 30
server
  host localhost
  port 8080
tags
  - red
  - green
  - blue
  `);

  test('toJSON produces valid JSON', () => {
    const json = Synx.toJSON(obj);
    const parsed = JSON.parse(json);
    expect(parsed.name).toBe('Wario');
    expect(parsed.server.port).toBe(8080);
  });

  test('toYAML produces YAML', () => {
    const yaml = Synx.toYAML(obj);
    expect(yaml).toContain('name: Wario');
    expect(yaml).toContain('port: 8080');
    expect(yaml).toContain('- red');
  });

  test('toTOML produces TOML', () => {
    const toml = Synx.toTOML(obj);
    expect(toml).toContain('name = "Wario"');
    expect(toml).toContain('[server]');
    expect(toml).toContain('port = 8080');
  });

  test('toEnv produces KEY=VALUE', () => {
    const env = Synx.toEnv(obj);
    expect(env).toContain('NAME=Wario');
    expect(env).toContain('AGE=30');
    expect(env).toContain('SERVER_HOST=localhost');
    expect(env).toContain('SERVER_PORT=8080');
  });

  test('toEnv with prefix', () => {
    const env = Synx.toEnv(obj, 'APP');
    expect(env).toContain('APP_NAME=Wario');
    expect(env).toContain('APP_SERVER_PORT=8080');
  });
});

// ─── Schema tests ────────────────────────────────────────

describe('SYNX Schema Export', () => {
  test('extracts constraints as JSON Schema', () => {
    const schema = Synx.schema(`
!active
app_name[required, min:3, max:30] TotalWario
volume[min:0, max:100, type:int] 75
theme[enum:light|dark|auto] dark
    `);
    expect(schema.$schema).toContain('json-schema.org');
    expect(schema.type).toBe('object');
    expect(schema.required).toContain('app_name');
    expect(schema.properties.app_name?.minimum).toBe(3);
    expect(schema.properties.volume?.type).toBe('integer');
    expect(schema.properties.theme?.enum).toEqual(['light', 'dark', 'auto']);
  });
});

// ─── Safe Calc tests ─────────────────────────────────────

describe('Safe Calculator', () => {
  test('basic arithmetic', () => {
    const data = Synx.parse('!active\nresult:calc 2 + 3 * 4');
    expect(data.result).toBe(14); // 2 + 12, not (2+3)*4
  });

  test('parentheses', () => {
    const data = Synx.parse('!active\nresult:calc (2 + 3) * 4');
    expect(data.result).toBe(20);
  });

  test('modulo', () => {
    const data = Synx.parse('!active\nresult:calc 10 % 3');
    expect(data.result).toBe(1);
  });

  test('negative numbers', () => {
    const data = Synx.parse('!active\nresult:calc -5 + 3');
    expect(data.result).toBe(-2);
  });
});

describe('Security — Deep Nesting', () => {
  test('does not stack overflow with 600 nesting levels', () => {
    let lines = ['!active'];
    let indent = '';
    for (let i = 0; i < 600; i++) {
      lines.push(`${indent}level_${i}`);
      indent += '  ';
    }
    lines.push(`${indent}value deep`);
    expect(() => {
      Synx.parse(lines.join('\n'));
    }).not.toThrow();
  });

  // The parser stops building at `MAX_PARSE_NESTING_DEPTH` (128), so the
  // engine's 512-deep resolve guard is never the thing that fires on a hostile
  // document — the tree simply stops. Anything past the parser cap is absent,
  // not marked.
  test('nesting past the parser cap is dropped, not resolved', () => {
    let lines = ['!active'];
    let indent = '';
    for (let i = 0; i < 600; i++) {
      lines.push(`${indent}level_${i}`);
      indent += '  ';
    }
    lines.push(`${indent}value deep`);
    const result = Synx.parse(lines.join('\n')) as any;

    // Walk down to just inside the parser cap — still a normal object.
    let cur = result;
    for (let i = 0; i < 126; i++) {
      expect(typeof cur).toBe('object');
      expect(cur).not.toBeNull();
      cur = cur[`level_${i}`];
    }
    expect(typeof cur).toBe('object');

    // Past the cap the tree ends rather than carrying resolved values.
    let cur2 = result;
    for (let i = 0; i < 512; i++) {
      if (typeof cur2 !== 'object' || cur2 === null) break;
      cur2 = cur2[`level_${i}`];
    }
    // At or beyond depth 512, values should be NESTING_ERR strings
    if (typeof cur2 === 'object' && cur2 !== null) {
      for (const v of Object.values(cur2 as any)) {
        if (typeof v === 'string') {
          expect(v).toMatch(/^NESTING_ERR:/);
        }
      }
    }
  });
});

describe('Synx.format — block bodies', () => {
  it('keeps a |+ block verbatim and is idempotent', () => {
    const src = 'code |+\n  zeta()\n    alpha()\n  beta\nname x\n';
    const out = Synx.format(src);
    expect(out).toBe('code |+\n  zeta()\n    alpha()\n  beta\n\nname x\n');
    expect(Synx.parse(out).code).toBe(Synx.parse(src).code);
    expect(Synx.format(out)).toBe(out);
  });

  it('sorts keys by code point, not by locale', () => {
    const out = Synx.format('b 1\n_a 2\nB 3\n');
    expect(out.split('\n').filter(Boolean).map((l) => l.split(' ')[0])).toEqual(['_a', 'b', 'B']);
  });
});

describe('3.8.0 — hostile documents end cleanly', () => {
  it('skips :clamp when a bound is not a finite number', () => {
    const r = Synx.parse('!active\nv:clamp:nan:5 3\nx:clamp:1:Infinity 7\nz:clamp:5abc:9 1\ny:clamp:2:9 12\n') as Record<string, unknown>;
    expect(r).toEqual({ v: 3, x: 7, z: 1, y: 9 });
  });

  it('formats a document nested past the depth cap', () => {
    let text = '';
    for (let i = 0; i < 140; i++) text += '  '.repeat(i) + `k${i}\n`;
    const out = Synx.format(text);
    expect(out.startsWith('k0')).toBe(true);
    // Past the cap the parser stops nesting; the formatter follows it, so the
    // keys below the cap are still there (they used to be dropped).
    expect(Synx.parse(out)).toEqual(Synx.parse(text));
    expect(Synx.format(out)).toBe(out);
  });
});

// spec: the reader drops these keys with everything under them; every writer
// renames them, as synx-core does.
describe('stringify and keys the reader refuses', () => {
  const data = JSON.parse('{"constructor":1,"prototype_":0,"prototype":2,"a":{"__proto__":3},"l":[{"constructor":4,"x":5}]}');

  test('they are renamed with a trailing _, a taken name gets a number', () => {
    const back = Synx.parse(Synx.stringify(data));
    expect(JSON.parse(Synx.toJSON(back, false))).toEqual(
      { constructor_: 1, prototype_: 0, prototype__2: 2, a: { __proto___: 3 }, l: [{ constructor_: 4, x: 5 }] });
  });

  test('so does a decompiled .synxb that holds them', () => {
    // string table ["constructor"], root object { constructor: 7 }
    const name = [...Buffer.from('constructor')];
    const payload = Buffer.from([1, name.length, ...name, 0x07, 1, 0, 0x03, 14]);
    const header = Buffer.from([0x53, 0x59, 0x4e, 0x58, 0x42, 1, 0, payload.length, 0, 0, 0]);
    const bin = Buffer.concat([header, require('zlib').deflateRawSync(payload)]);
    expect(Synx.decompile(bin)).toBe('constructor_ 7\n');
  });
});
