/** A `:secret` value must serialise as the redaction mask in every JSON path,
 *  matching the Rust writer's `"[SECRET]"`, and must never leak the plaintext. */
import Synx from '../src/index';

describe('secret redaction', () => {
  test('a :secret value projects to "[SECRET]", not {} or plaintext', () => {
    const out = Synx.parse('!active\ntoken:secret abc123\n');
    const json = Synx.toJSON(out, false);
    expect(json).toContain('[SECRET]');
    expect(json).not.toContain('abc123');
  });
  test('a secret does not leak through {interpolation}', () => {
    const out = Synx.parse('!active\ntoken:secret abc123\nmsg hello {token} world\n');
    const json = Synx.toJSON(out, false);
    expect(json).not.toContain('abc123');
    expect((out as Record<string, unknown>).msg).toBe('hello [SECRET] world');
  });
});

describe('secret not leaked through nested interpolation', () => {
  test('a nested field interpolating a root-level secret sees [SECRET]', () => {
    const out = Synx.parse<{ section: { msg: string } }>(
      '!active\ntoken:secret abc123\nsection\n  msg use {token} now\n'
    );
    const json = Synx.toJSON(out, false);
    expect(json).not.toContain('abc123');
    expect(out.section.msg).toBe('use [SECRET] now');
  });
});

describe('a path under :secret is not quoted by the error about it', () => {
  const fs = require('fs') as typeof import('fs');
  const dir: string = fs.mkdtempSync(require('path').join(require('os').tmpdir(), 'synx-hidden-'));
  fs.writeFileSync(require('path').join(dir, 'outer.synx'), '!active\np:include gone-hush\nw:watch gone-hush\n');
  afterAll(() => fs.rmSync(dir, { recursive: true, force: true }));
  const P = 'gone-hush';

  test.each([
    `p:include:secret ${P}`,
    `p:secret:import ${P}`,
    `p:secret:watch ${P}`,
    `p:secret:watch:a ${P}`,
    `p:secret:include /${P}`,
    `p:secret:watch ../${P}`,
    `p:secret:env:watch NAME`,
    `p:secret:split:include ${P}`,
    `g:secret\n  p:include ${P}\n  h\n    w:watch ${P}`,
    'p:secret:include outer.synx',
    'g:secret\n  p:include outer.synx',
  ])('%j', (text) => {
    const json = JSON.stringify(Synx.parse(`!active\n${text}\n`, { env: { NAME: P }, basePath: dir }));
    expect(json).toContain('_ERR: ');
    expect(json).toContain('[SECRET]');
    expect(json).not.toContain('hush');
  });

  test('a path that is not secret is still named', () => {
    const r = Synx.parse(`!active\ng:secret x\np:include ${P}\n`, { basePath: dir }) as Record<string, unknown>;
    expect(r.p).toBe(`INCLUDE_ERR: file not found: ${P}`);
  });
});

describe('no error under a :secret group quotes what it holds', () => {
  test(':spam, :calc and min/max', () => {
    const out = Synx.parse<any>(`!active
f:secret
  k:spam:1:60 spam-group
g:secret
  k:spam:1:60 spam-group
  c:calc hunter2 +
  lo[min:10000] 7731
  hi[max:1] 7731
`);
    expect(out.g).toEqual({
      k: "SPAM_ERR: '[SECRET]' exceeded 1 calls per 60s",
      c: "CALC_ERR: SYNX :calc — unexpected character: '[SECRET]' in expression",
      lo: "CONSTRAINT_ERR: 'lo' value [SECRET] is below min 10000",
      hi: "CONSTRAINT_ERR: 'hi' value [SECRET] exceeds max 1",
    });
  });

  test('a document included under :secret is secret in every error', () => {
    const fs = require('fs') as typeof import('fs');
    const dir = fs.mkdtempSync(require('path').join(require('os').tmpdir(), 'synx-secinc-'));
    try {
      fs.writeFileSync(`${dir}/in.synx`, '!active\npw hunter2\nk:spam:1:60 spam-inc\nc:calc hunter2 +\n');
      Synx.parse('!active\ndb:include:secret in.synx\n', { basePath: dir });
      const out = Synx.parse<any>('!active\ndb:include:secret in.synx\nx {pw:db}\n', { basePath: dir });
      expect(out.db).toEqual({
        pw: expect.anything(),
        k: "SPAM_ERR: '[SECRET]' exceeded 1 calls per 60s",
        c: "CALC_ERR: SYNX :calc — unexpected character: '[SECRET]' in expression",
      });
      expect(Synx.toJSON(out, false)).not.toContain('hunter2');
      expect(out.x).toBe('[SECRET]');
    } finally {
      fs.rmSync(dir, { recursive: true, force: true });
    }
  });

  test(':secret before misplaced constraints still hides', () => {
    const doc = `!active
a:secret[enum:x] hunter2
b:secret[required] hunter2
c:env:secret[min:3, max:9] V
d:secret(int) 7731
e:secret[required]:env V
f:secret[x
  user hunter2
g:include:secret[required] hunter2
h:alias a
i {b} {c}
j:secretary hunter3
`;
    const out = Synx.parse<any>(doc, { env: { V: 'hunter2' } });
    const json = Synx.toJSON(out, false);
    expect(json).not.toContain('hunter2');
    expect(json).not.toContain('7731');
    expect(String(out.a)).toBe('[SECRET]');
    expect(out.c).toBeNull();
    expect(String(out.f.user)).toBe('[SECRET]');
    expect(out.j).toBe('hunter3');
  });

  const DASH = `!active
one
  - token:secret hunter2
  - plain text
  - token:secret:default:hunter2
  - token:secret[required] hunter2
  - 'quoted:secret text'
  - admin:secret
  - read:org:secret
in
  many
    - token:env:secret hunter2
db
  - db:secret
    pass hunter2
    from:env V
    deep
      key hunter2
    list
      - hunter2
  - db:secret[required]
    pass hunter2
  - id:secret:default:7
    name Ann
  - name Bob
    db:secret
    age 5
copy:alias one
text:join
  - token:secret hunter2
  - b
`;

  test(':secret on a dash line and under `- key:secret` hides', () => {
    const out = Synx.parse<any>(DASH, { env: { V: 'hunter2' } });
    expect(Synx.toJSON(out, false)).not.toContain('hunter2');
    expect(String(out.one[0])).toBe('[SECRET]');
    expect(out.one[1]).toBe('plain text');
    expect(out.one.slice(4)).toEqual(['quoted:secret text', 'admin:secret', 'read:org:secret']);
    expect(String(out.db[0].from)).toBe('[SECRET]');
    expect(out.db[2].name).toBe('Ann');
    expect(out.db[3].age).toBe(5);
    expect(out.text).toBe('[SECRET],b');
  });

  test('a compiled file keeps what a dash line hides, and a quoted text stays a text', () => {
    expect(Synx.decompile(Synx.compile(DASH))).toContain('- token:secret hunter2');
    const out = Synx.parse<any>(Synx.decompile(Synx.compile(DASH)), { env: { V: 'hunter2' } });
    expect(Synx.toJSON(out, false)).not.toContain('hunter2');
    const quoted = `!active\nl\n  - 'quoted:secret text'\n  - "quoted:secret it's"\n`;
    expect(Synx.parse<any>(Synx.decompile(Synx.compile(quoted))).l).toEqual(['quoted:secret text', "quoted:secret it's"]);
  });
});

describe('what else :secret reaches', () => {
  test('a constraint by field name in a document included under :secret', () => {
    const fs = require('fs') as typeof import('fs');
    const dir = fs.mkdtempSync(require('path').join(require('os').tmpdir(), 'synx-secname-'));
    try {
      fs.writeFileSync(`${dir}/in.synx`, '!active\na\n  port[max:5] 1\nb\n  port 7731\n');
      const out = Synx.parse<any>('!active\nk:secret:include in.synx\n', { basePath: dir });
      expect(out.k.b.port).toBe("CONSTRAINT_ERR: 'port' value [SECRET] exceeds max 5");
      expect(Synx.toJSON(out, false)).not.toContain('7731');
    } finally {
      fs.rmSync(dir, { recursive: true, force: true });
    }
  });

  test('a type hint on `- key:secret` does not uncover the lines under the dash', () => {
    const doc = `!active
r
  - one(object):secret
    pass hunter2
    deep
      key hunter2
r2
  - two(string):secret
    pass hunter2
r3
  - three(int):secret
    pass 7731
r4
  - four(float):secret[min:1]
    pass hunter2
`;
    for (const text of [doc, Synx.decompile(Synx.compile(doc))]) {
      const json = Synx.toJSON(Synx.parse(text), false);
      expect(json).not.toContain('hunter2');
      expect(json).not.toContain('7731');
    }
  });

  test('a key line under a list with :secret is hidden in the object it goes to', () => {
    const doc = `!active
geo:secret:geo
  US hunter2
  DE:env V
  deep
    key hunter2
list:secret
  - hunter2
  after hunter2
in
  one:join:secret
    a[max:3] 7731
  open 1
plain:join
  shown 2
last:secret
  - k hunter2
    m hunter2
free 3
`;
    const out = Synx.parse<any>(doc, { env: { V: 'hunter2' } });
    const json = Synx.toJSON(out, false);
    expect(json).not.toContain('hunter2');
    expect(json).not.toContain('7731');
    expect(String(out.DE)).toBe('[SECRET]');
    expect([out.in.open, out.shown, out.free]).toEqual([1, 2, 3]);
    const back = Synx.parse(Synx.decompile(Synx.compile(doc)), { env: { V: 'hunter2' } });
    expect(Synx.toJSON(back, false)).not.toContain('hunter2');
  });
});

describe('quoted names and typed heads on a dash line', () => {
  test('a quoted name with :secret hides its item; a quoted text does not', () => {
    const out = Synx.parse<any>(`!active
l
  - 'token':secret 'hunter2'
  - "token":secret:default:x "hunter2"
  - 'quoted:secret text'
  - 'a' is 'b:secret c'
`);
    expect(Synx.toJSON(out, false)).not.toContain('hunter2');
    expect(out.l.slice(2)).toEqual(['quoted:secret text', "a' is 'b:secret c"]);
  });

  test('a head with a value of its own hides that value only', () => {
    for (const head of ['id(int):secret 7', 'id(random:int):secret', 'id:secret x', 'id(string):secret x']) {
      const out = Synx.parse<any>(`!active\nl\n  - ${head}\n    name Ann\n`);
      expect(out.l[0].name).toBe('Ann');
    }
  });

  test('a field-name constraint quotes nothing from an !include inside a secret document', () => {
    const fs = require('fs') as typeof import('fs');
    const dir = fs.mkdtempSync(require('path').join(require('os').tmpdir(), 'synx-secdeep-'));
    try {
      fs.writeFileSync(`${dir}/inc.synx`, '!active\n!include deep.synx deep\nb\n  port 7731\nd {port:deep}\n');
      fs.writeFileSync(`${dir}/deep.synx`, '!active\nx[max:5] 1\nport[max:5] 7733\ny:calc 7.7.3.3\n');
      const out = Synx.parse<any>('!active\nk:secret:include inc.synx\ng:secret\n  k:include inc.synx\n', { basePath: dir });
      for (const quoted of ['773', '7.7']) expect(Synx.toJSON(out, false)).not.toContain(quoted);
    } finally {
      fs.rmSync(dir, { recursive: true, force: true });
    }
  });
});

describe('a type or a constraint after a quoted name', () => {
  test('does not uncover what :secret on the dash line hides', () => {
    for (const item of ["'token'(string):secret 'hunter2'", '"token"[required]:secret "hunter2"']) {
      const doc = `!active\nl\n  - ${item}\n`;
      for (const text of [doc, Synx.decompile(Synx.compile(doc))]) {
        expect(Synx.toJSON(Synx.parse(text), false)).not.toContain('hunter2');
      }
    }
  });

  test('a quoted text stays a text', () => {
    expect(Synx.parse<any>("!active\nl\n  - 'quoted (a):secret text'\n").l).toEqual(['quoted (a):secret text']);
  });
});
