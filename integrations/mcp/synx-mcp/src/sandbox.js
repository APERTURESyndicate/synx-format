/**
 * Filesystem sandbox for synx_validate_path / synx_read_path / synx_write_path / synx_apply_patch.
 *
 * Set exactly one of:
 *   SYNX_MCP_ROOT          — single allowed root directory (absolute path)
 *   SYNX_MCP_ROOTS         — comma-separated absolute roots (first match wins containment)
 *
 * A requested path is resolved with path.resolve() and then to its real path
 * (links followed); the real path must be equal to a root's real path or lie
 * under it. Credential files and version-control directories are refused
 * unless SYNX_MCP_ALLOW_SECRET_FILES=1.
 */
import fs from 'node:fs';
import path from 'node:path';

export const MAX_FILE_BYTES = 10 * 1024 * 1024;

function normalizeRoot(p) {
  const resolved = path.resolve(p);
  if (!path.isAbsolute(resolved)) {
    throw new Error(`Sandbox root must be absolute: ${p}`);
  }
  const withSep =
    resolved.endsWith(path.sep) || resolved.endsWith('/') || resolved.endsWith('\\')
      ? resolved
      : resolved + path.sep;
  return { resolved, withSep };
}

export function getSandboxRoots() {
  const multi = process.env.SYNX_MCP_ROOTS?.trim();
  const single = process.env.SYNX_MCP_ROOT?.trim();
  const raw = multi || single || '';
  if (!raw) return [];
  return raw
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)
    .map((r) => normalizeRoot(r));
}

export function requireSandboxRoots() {
  const roots = getSandboxRoots();
  if (!roots.length) {
    throw new Error(
      'Filesystem MCP tools require SYNX_MCP_ROOT (one directory) or SYNX_MCP_ROOTS (comma-separated). Paths must be absolute.',
    );
  }
  return roots;
}

function pathContainedInRoot(resolvedFile, root) {
  const normFile = path.normalize(resolvedFile);
  if (process.platform === 'win32') {
    const f = normFile.toLowerCase();
    if (f === root.resolved.toLowerCase()) return true;
    return f.startsWith(root.withSep.toLowerCase());
  }
  if (normFile === root.resolved) return true;
  return normFile.startsWith(root.withSep);
}

/**
 * Real path of `abs`: links followed for the part that exists, the rest
 * (a file about to be created, its missing parent directories) appended as
 * written.
 */
function realOfExistingPrefix(abs) {
  let probe = abs;
  const rest = [];
  for (;;) {
    try {
      return path.join(fs.realpathSync.native(probe), ...rest);
    } catch {
      const up = path.dirname(probe);
      if (up === probe) return abs;
      rest.unshift(path.basename(probe));
      probe = up;
    }
  }
}

const SECRET_DIRS = new Set(['.git', '.svn', '.hg', '.ssh', '.aws', '.gnupg']);
const SECRET_NAMES = new Set([
  'id_rsa',
  'id_dsa',
  'id_ecdsa',
  'id_ed25519',
  '.npmrc',
  '.pypirc',
  '.netrc',
  '.htpasswd',
  'credentials.toml',
  'signing-key.hex',
  // The list `synx pack` refuses too (crates/synx-cli/src/pkg_guard.rs).
  '_netrc',
  '.envrc',
  '.pgpass',
  '.my.cnf',
  '.git-credentials',
  '.dockercfg',
  'credentials',
  'kubeconfig',
]);
/** Private keys under a suffix: `id_rsa_github`, `id_ed25519.old` (not `.pub`). */
const SECRET_KEY_PREFIXES = ['id_rsa', 'id_dsa', 'id_ecdsa', 'id_ed25519'];
const SECRET_EXTENSIONS = ['.pem', '.key', '.p12', '.pfx', '.p8', '.jks', '.keystore', '.kdbx'];
const ENV_TEMPLATES = new Set(['example', 'sample', 'template', 'dist']);

/**
 * Whether a path names a credential file or lies in a directory that holds
 * them. Judged on every component, so `root/.git/config` and
 * `root/.ssh/known_hosts` count.
 */
export function isSecretPath(filePath) {
  const parts = filePath.split(/[\\/]+/).filter(Boolean);
  const name = (parts[parts.length - 1] ?? '').toLowerCase();
  if (parts.some((part) => SECRET_DIRS.has(part.toLowerCase()))) return true;
  // safety: `.env` as a part of the name after a dot — `.env`, `.env.local`,
  // `prod.env`, `docker.env.production`. Only names starting with `.env` were
  // caught, so `prod.env` next to it was read. A template (`.env.example`)
  // holds no values; `env.synx` is an ordinary document.
  const env = /\.env(?:\.(.*))?$/.exec(name);
  if (env) return !ENV_TEMPLATES.has(env[1] ?? '');
  if (SECRET_NAMES.has(name)) return true;
  if (SECRET_KEY_PREFIXES.some((p) => name.startsWith(p)) && !name.endsWith('.pub')) return true;
  return SECRET_EXTENSIONS.some((ext) => name.endsWith(ext));
}

function allowsSecretFiles() {
  return process.env.SYNX_MCP_ALLOW_SECRET_FILES?.trim() === '1';
}

const WINDOWS_DEVICE = /^(con|prn|aux|nul|conin\$|conout\$|com[0-9¹²³]|lpt[0-9¹²³])(\..*)?$/i;

/**
 * Whether Windows would open something other than the file the text names:
 * a device (`NUL`, `con.txt`), an alternate data stream (`a.synx:x`,
 * `.env::$DATA`) or a name it rewrites (trailing dot or space).
 */
export function hasWindowsPathTrap(filePath) {
  const parts = filePath.split(/[\\/]+/).filter(Boolean);
  return parts.some((part, i) => {
    const isDrive = i === 0 && /^[a-z]:$/i.test(part);
    if (isDrive || part === '.' || part === '..' || part === '?') return false;
    return part.includes(':') || /[. ]$/.test(part) || WINDOWS_DEVICE.test(part);
  });
}

/**
 * The real path of `userPath`, which must lie under a sandbox root.
 *
 * safety: containment was judged on the text of the path. A symlink or a
 * junction inside the root leads anywhere, and both reads and writes went
 * through it. The path returned is the real one, so the caller does not pass
 * through the link again.
 *
 * @param {string} userPath — absolute or relative; relative is resolved from cwd (discouraged — pass absolute under a root)
 */
export function resolveInSandbox(userPath) {
  const roots = requireSandboxRoots();
  if (typeof userPath !== 'string' || userPath.includes('\0')) {
    throw new Error('Path must be a string without NUL bytes');
  }
  const abs = path.resolve(userPath);
  // safety: judged on the text first — resolving a link means asking the
  // disk, and for `\\host\share\x` that is a connection to `host`.
  if (!roots.some((root) => pathContainedInRoot(abs, root))) {
    throw new Error(`Path escapes sandbox (not under SYNX_MCP_ROOT[S]): ${userPath}\nResolved: ${abs}`);
  }
  if (process.platform === 'win32' && hasWindowsPathTrap(abs)) {
    throw new Error(`Refused: ${userPath} names a device, a data stream, or ends in a dot or a space`);
  }
  const real = realOfExistingPrefix(abs);
  for (const root of roots) {
    const realRoot = normalizeRoot(realOfExistingPrefix(root.resolved));
    if (!pathContainedInRoot(real, realRoot)) continue;
    // safety: a model reading `.env` or `.git/config`, or writing a git hook,
    // is outside what a SYNX tool is for; the operator opts in explicitly.
    if (!allowsSecretFiles() && isSecretPath(path.relative(realRoot.resolved, real))) {
      throw new Error(
        `Refused: ${userPath} looks like a credential file or a version-control directory (set SYNX_MCP_ALLOW_SECRET_FILES=1 to allow)`,
      );
    }
    return real;
  }
  throw new Error(
    `Path escapes sandbox (not under SYNX_MCP_ROOT[S]): ${userPath}\nResolved: ${real}`,
  );
}

export function readTextSafe(absPath) {
  const st = fs.statSync(absPath);
  if (!st.isFile()) throw new Error(`Not a file: ${absPath}`);
  if (st.size > MAX_FILE_BYTES) {
    throw new Error(`File too large (${st.size} bytes, max ${MAX_FILE_BYTES})`);
  }
  return fs.readFileSync(absPath, 'utf8');
}

export function atomicWriteText(absPath, content) {
  if (Buffer.byteLength(content, 'utf8') > MAX_FILE_BYTES) {
    throw new Error(`Content too large (max ${MAX_FILE_BYTES} bytes)`);
  }
  const dir = path.dirname(absPath);
  fs.mkdirSync(dir, { recursive: true });
  const tmp = path.join(
    dir,
    `.synx-mcp-${process.pid}-${Date.now()}-${Math.random().toString(16).slice(2)}.tmp`,
  );
  try {
    // `wx`: the temporary is created, never opened through something already there.
    fs.writeFileSync(tmp, content, { encoding: 'utf8', flag: 'wx' });
    fs.renameSync(tmp, absPath);
  } finally {
    try {
      fs.unlinkSync(tmp);
    } catch {
      /* ignore */
    }
  }
}

/**
 * @param {{ find: string, replace: string }[]} replacements — each `find` must appear exactly once
 */
export function applyReplacementsOnce(original, replacements) {
  let s = original;
  for (const { find, replace } of replacements) {
    if (!find) throw new Error('apply_patch: empty find');
    const n = s.split(find).length - 1;
    if (n === 0) throw new Error(`apply_patch: find not found (must appear exactly once): ${find.slice(0, 80)}${find.length > 80 ? '…' : ''}`);
    if (n > 1)
      throw new Error(`apply_patch: find is ambiguous (${n} occurrences), refine find string`);
    // safety: a string replacement still expands `$$`, `$&`, `` $` `` and `$'`;
    // `pa$$w0rd` was written as `pa$w0rd`. A function result is taken as is.
    s = s.replace(find, () => replace);
  }
  return s;
}

/**
 * Markers under which the value is a name or a path, never the secret itself.
 * Every other marker (`default`, `split`, `template`, `calc`, …) can turn
 * literal text into the value, so that text stays hidden.
 */
const SECRET_SOURCE_MARKERS = new Set(['env', 'ref', 'alias', 'include', 'import', 'watch', 'inherit']);

/** A literal written inside the head itself: `:env:default:dev`, `:replace:a:b`. */
const HEAD_LITERAL = /:(?:default|fallback|replace):(?=.)/;

export const SECRET_MASK = '[SECRET]';

/**
 * A key line as `{ lead, head, chain, value }`, split the way `parse_line` of
 * synx-core does: key, `(type)`, `[constraints]`, `:markers` up to a space or a
 * tab, then the value. Null for a line that is not a key.
 */
function splitKeyLine(line, indent) {
  let body = line.slice(indent);
  let lead = '';
  if (body.startsWith('- ')) {
    lead = '- ';
    body = body.slice(2);
  }
  if (!body || body.startsWith('#') || body.startsWith('//')) return null;
  let pos = 0;
  const skipTo = (stops) => {
    while (pos < body.length && !stops.includes(body[pos])) pos++;
  };
  skipTo(' \t[:(');
  if (body[pos] === '(') {
    const close = body.indexOf(')', pos + 1);
    pos = close < 0 ? pos + 1 : close + 1;
  }
  if (body[pos] === '[') {
    let depth = 1;
    let at = pos + 1;
    for (; at < body.length; at++) {
      if (body[at] === '[') depth++;
      else if (body[at] === ']' && --depth === 0) break;
    }
    if (depth) at = body.indexOf(']', pos + 1);
    pos = at < 0 || at >= body.length ? body.length : at + 1;
  }
  let chain = '';
  if (body[pos] === ':') {
    const from = pos;
    skipTo(' \t');
    chain = body.slice(from, pos);
  }
  const head = body.slice(0, pos);
  while (body[pos] === ' ' || body[pos] === '\t') pos++;
  return { lead, head, chain, value: body.slice(pos) };
}

/** Whether every `[` and `(` of a head is closed, so its end can be trusted. */
function isBalanced(head) {
  const open = [];
  for (const c of head) {
    if (c === '[' || c === '(') open.push(c);
    else if (c === ']' && open.pop() !== '[') return false;
    else if (c === ')' && open.pop() !== '(') return false;
  }
  return open.length === 0;
}

const DIRECTIVE = /^!(?:active|lock|tool|schema|llm|include|use)\b/;

/** Indentation as synx-core counts it (Unicode White_Space; a BOM is text). */
const INDENT = /^\p{White_Space}*/u;

/** Whether a value opens a `|` / `|+` block once its comment is cut off. */
const opensBlock = (value) => /^\|\+?$/.test(value.replace(/ (?:#|\/\/).*$/, '').replace(/\p{White_Space}+$/u, ''));

/**
 * Replaces every value written under a `:secret` key with `[SECRET]`: the
 * key's own, a block body, and everything in the group or list below it.
 * Line count, indentation and key names stay.
 *
 * why: a `.synx` file can hold `db_password:secret hunter2`; the format keeps
 * that out of every output it produces, and a model reading the file is one
 * more output.
 *
 * safety: this is not the parser, so no line is skipped on a guess: what looks
 * like a comment or a plain block is still searched for `:secret`, and a group
 * ends only at a key that neither reading of `###` calls a comment. Every
 * doubt hides more. `fuzz/mask-property.mjs` checks this against synx-core.
 *
 * @returns {{ text: string, masked: number }}
 */
export function maskSecretLiterals(text) {
  // why: twice — a path declared secret further down hides the lines above too.
  const secretPaths = new Set();
  scanSecrets(text, secretPaths);
  return scanSecrets(text, secretPaths);
}

/** One pass of the mask; adds the key paths it saw declared secret to `secretPaths`. */
function scanSecrets(text, secretPaths) {
  const lines = text.split('\n');
  let masked = 0;
  // Indent of the open `:secret` key, of its open block, and of a plain block.
  let secretIndent = -1;
  let secretBlock = -1;
  let plainBlock = -1;
  // `###` read with and without the blocks around it.
  let isInComment = false;
  let isInNaiveComment = false;
  // The keys above the current line, for its path.
  const above = [];
  // safety: with `- ` items about, synx-core puts keys under other groups than
  // the indentation says, so there a secret name is secret wherever it stands.
  const hasList = lines.some((l) => /^\p{White_Space}*- /u.test(l));
  // Whether the next line with text on it is indented deeper than `indent`.
  const hasChildren = (from, indent) => {
    for (let j = from + 1; j < lines.length; j++) {
      const at = INDENT.exec(lines[j])[0].length;
      const rest = lines[j].slice(at);
      if (!rest || (rest.trimEnd() !== '###' && (rest.startsWith('#') || rest.startsWith('//')))) continue;
      return rest.trimEnd() !== '###' && at > indent;
    }
    return false;
  };
  for (let i = 0; i < lines.length; i++) {
    const raw = lines[i];
    const cr = raw.endsWith('\r') ? '\r' : '';
    const line = cr ? raw.slice(0, -1) : raw;
    const indent = INDENT.exec(line)[0].length;
    if (indent === line.length) continue;
    const trimmed = line.slice(indent).trimEnd();
    const hide = (keptLength) => {
      if (line.slice(keptLength) === SECRET_MASK) return;
      lines[i] = `${line.slice(0, keptLength)}${SECRET_MASK}${cr}`;
      masked++;
    };
    if (trimmed === '###') isInNaiveComment = !isInNaiveComment;
    if (secretBlock >= 0) {
      if (indent > secretBlock) {
        hide(indent);
        continue;
      }
      secretBlock = -1;
    }
    if (indent <= plainBlock) plainBlock = -1;
    if (trimmed === '###' && plainBlock < 0) isInComment = !isInComment;
    const isMarked = trimmed.startsWith('#') || trimmed.startsWith('//');
    const isComment = isMarked || isInComment || isInNaiveComment;
    // why: a directive ends no group, and `- ` items may sit at their key's indent.
    const staysOpen = DIRECTIVE.test(trimmed) || (indent === secretIndent && trimmed.startsWith('- '));
    if (!isComment && !staysOpen && indent <= secretIndent) secretIndent = -1;
    const isUnder = secretIndent >= 0;
    if (isUnder && (isComment || trimmed === '###')) {
      hide(indent);
      continue;
    }
    const parts = splitKeyLine(line, indent);
    if (!parts) {
      if (isUnder) hide(indent);
      continue;
    }
    const { lead, head, chain, value } = parts;
    const valueStart = line.length - value.length;
    const markers = chain.split(':').slice(1);
    const secretAt = head.indexOf(':secret');
    const name = head.split(/[[(:]/)[0];
    const keyIndent = indent + lead.length;
    while (above.length && above[above.length - 1].indent >= keyIndent) above.pop();
    const keyPath = hasList ? name : [...above.map((k) => k.name), name].join('\0');
    // why: a key with a value holds no other keys; synx-core attaches a deeper
    // line to the group above it.
    if (!value) above.push({ indent: keyIndent, name });
    const isMarker = markers.some((m) => m.split(/\p{White_Space}/u)[0] === 'secret');
    if (secretAt >= 0 && (!isMarker || !isBalanced(head))) {
      secretPaths.add(keyPath);
      // Where such a head ends is the parser's guess: hide all that follows.
      hide(isUnder ? indent : line.indexOf(':secret') + ':secret'.length);
      if (!isUnder) secretIndent = indent;
      if (opensBlock(trimmed.replace(/ (?:#|\/\/).*$/, '').split(/[ \t]/).pop())) secretBlock = indent;
      continue;
    }
    const isDeclared = isMarker;
    if (isDeclared) secretPaths.add(keyPath);
    // spec: synx-core files markers by the key path, so a later `a` under an
    // earlier `a:secret` is hidden too.
    const isSecretKey = isDeclared || secretPaths.has(keyPath);
    // A blank that is neither space nor tab is part of the marker to synx-core,
    // and the start of the value to whoever typed it.
    const oddBlank = isSecretKey || isUnder ? /[^\S \t]|\u0085/u.exec(chain || (isUnder ? head : '')) : null;
    if (isSecretKey && !isUnder) secretIndent = indent + lead.length;
    if (opensBlock(value)) {
      if (isUnder || isSecretKey) secretBlock = indent;
      else if (plainBlock < 0) plainBlock = indent;
    }
    const literal = isSecretKey || isUnder ? HEAD_LITERAL.exec(head) : null;
    const headAt = indent + lead.length;
    if (oddBlank || literal) {
      const blankAt = oddBlank ? (chain ? head.length - chain.length : 0) + oddBlank.index : head.length;
      hide(headAt + Math.min(blankAt, literal ? literal.index + literal[0].length : head.length));
    } else if (opensBlock(value)) {
      continue;
    } else if (isUnder) {
      // An item may be bare text with blanks in it: none of it is a key name.
      if (lead) hide(headAt);
      else if (value) hide(valueStart);
      // A bare word with nothing under it is as likely a value as a key.
      else if (!chain && !hasChildren(i, indent)) hide(indent);
    } else if (isSecretKey && value) {
      const others = markers.filter((m) => m !== 'secret');
      if (!others.length || !others.every((m) => SECRET_SOURCE_MARKERS.has(m))) hide(valueStart);
    }
  }
  return { text: lines.join('\n'), masked };
}

/**
 * The `[start, end)` ranges of `text` that its masked view hides.
 * `shown` is `maskSecretLiterals(text).text`: same lines, each hidden tail
 * replaced by the mask.
 */
function hiddenRanges(text, shown) {
  const ranges = [];
  const shownLines = shown.split('\n');
  let start = 0;
  text.split('\n').forEach((line, i) => {
    if (line !== shownLines[i]) {
      const kept = shownLines[i].replace(/\r$/, '').length - SECRET_MASK.length;
      ranges.push([start + kept, start + line.replace(/\r$/, '').length]);
    }
    start += line.length + 1;
  });
  return ranges;
}

/**
 * Applies replacements to a file the model has only seen masked: each `find`
 * must appear exactly once in that view and lie outside the masked values,
 * and every character hidden before an edit must be hidden after it.
 *
 * safety: matched against the real text, "not found" against "replaced" told
 * the model whether a guess at a secret was right, one substring at a time.
 * Hidden characters are followed by position, not looked up by their text: a
 * value may be shown in part, and a list of guesses holding the right one
 * passed for text the model had typed. Checked after every edit, because the
 * next `find` is answered from the view that edit leaves.
 *
 * @param {{ find: string, replace: string }[]} replacements
 */
export function applyVisibleReplacements(original, replacements) {
  let s = original;
  let shown = maskSecretLiterals(s).text;
  let hidden = hiddenRanges(s, shown);
  for (const replacement of replacements) {
    // Throws what the model is entitled to know: absent or ambiguous in its view.
    applyReplacementsOnce(shown, [replacement]);
    const before = shown.slice(0, shown.indexOf(replacement.find)).split('\n');
    const lines = s.split('\n');
    let at = before[before.length - 1].length;
    for (let i = 0; i < before.length - 1; i++) at += lines[i].length + 1;
    const end = at + replacement.find.length;
    if (!s.startsWith(replacement.find, at) || hidden.some(([from, to]) => at < to && from < end)) {
      throw new Error('apply_patch: find touches a [SECRET] value; choose text outside it');
    }
    s = s.slice(0, at) + replacement.replace + s.slice(end);
    const shift = replacement.replace.length - replacement.find.length;
    const moved = hidden.map(([from, to]) => (from >= end ? [from + shift, to + shift] : [from, to]));
    shown = maskSecretLiterals(s).text;
    hidden = hiddenRanges(s, shown);
    if (!moved.every(([from, to]) => hidden.some(([f, t]) => f <= from && to <= t))) {
      throw new Error('Refused: the edit would show a value that is masked as [SECRET]; keep its :secret marker.');
    }
  }
  return s;
}

/**
 * Throws if writing `next` over `current` would replace a literal secret with
 * its mask — a model that read the masked text and wrote it back.
 */
export function assertNoMaskWrittenOverSecret(current, next) {
  if (!next.includes(SECRET_MASK)) return;
  const maskedCurrent = maskSecretLiterals(current);
  if (maskedCurrent.masked === 0) return;
  const before = current.split('\n');
  const shown = maskedCurrent.text.split('\n');
  const wanted = new Set(next.split('\n').map((l) => l.replace(/\r$/, '')));
  for (let i = 0; i < before.length; i++) {
    const real = before[i].replace(/\r$/, '');
    const mask = shown[i].replace(/\r$/, '');
    if (real !== mask && wanted.has(mask) && !wanted.has(real)) {
      throw new Error(
        'Refused: the new text holds the [SECRET] mask where the file holds a secret value. ' +
          'Use synx_apply_patch for the lines you mean to change.',
      );
    }
  }
}
