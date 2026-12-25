import * as fs from 'fs';
import * as os from 'os';
import * as path from 'path';
import Synx from '../src/index';
import BrowserSynx from '../src/browser';

// safety: the entry point for text nobody trusts. Whatever the text asks for,
// the environment and the disk stay untouched.
describe.each([['Node', Synx], ['browser', BrowserSynx]] as const)('parseStatic (%s build)', (_name, api) => {
  const active = '!active\n!include ./secret.synx s\nq:env SYNX_STATIC_PROBE\nf:include ./secret.synx\n'
    + 'w:watch:k ./secret.synx\no:once\nc:calc 2 + 2\nt {q}\n';

  test('markers of an !active document resolve nothing', () => {
    const before = process.env.SYNX_STATIC_PROBE;
    process.env.SYNX_STATIC_PROBE = 'from-the-host';
    const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'synx-static-'));
    const cwd = process.cwd();
    try {
      fs.writeFileSync(path.join(dir, 'secret.synx'), 'k stolen\n');
      process.chdir(dir);
      const r = api.parseStatic(active);
      expect(JSON.parse(JSON.stringify(r))).toEqual(
        { q: 'SYNX_STATIC_PROBE', f: './secret.synx', w: './secret.synx', o: {}, c: '2 + 2', t: '{q}' });
      expect(fs.readdirSync(dir)).toEqual(['secret.synx']);
    } finally {
      process.chdir(cwd);
      if (before === undefined) delete process.env.SYNX_STATIC_PROBE;
      else process.env.SYNX_STATIC_PROBE = before;
      fs.rmSync(dir, { recursive: true, force: true });
    }
  });

  test('a static document reads as with parse, and !lock holds', () => {
    const text = '!lock\na 1\nb\n  - x\n';
    expect(api.parseStatic(text)).toEqual(api.parse(text));
    expect(() => Synx.set(api.parseStatic(text), 'a', 2)).toThrow(/locked/);
    expect(() => api.parseStatic(1 as unknown as string)).toThrow(/Synx\.parseStatic/);
  });
});
