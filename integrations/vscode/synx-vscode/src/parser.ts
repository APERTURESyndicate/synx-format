/**
 * SYNX IDE Parser — lightweight parser that returns AST-like node tree
 * with position info for diagnostics, navigation, and IntelliSense.
 * Zero external deps. Used exclusively inside the VS Code extension.
 */

// ─── Types ───────────────────────────────────────────────────────────────────

export type SynxVal = string | number | boolean | null | SynxVal[] | { [k: string]: SynxVal };

export interface SynxNode {
  key: string;
  rawValue: string;
  value: SynxVal;
  line: number;
  column: number;
  indent: number;
  markers: string[];
  markerArgs: string[];
  constraints: string;
  typeHint: string;
  children: SynxNode[];
  parent: SynxNode | null;
  isListItem: boolean;
  /** Under `:secret`, its own or an ancestor's: its text must not be shown. */
  secret: boolean;
  /** Full dot-path from root, e.g. "gameplay.boss_hp" */
  dotPath: string;
}

export interface ParsedDoc {
  mode: 'static' | 'active';
  modeLine: number;
  nodes: SynxNode[];
  /** Flat map: dotPath → node (e.g. "server.ssl.cert") */
  keyMap: Map<string, SynxNode>;
  /** All nodes in document order */
  allNodes: SynxNode[];
  lines: string[];
  /** Lines whose text must not be shown: they are, or may be, under `:secret`. */
  secretLines: Set<number>;
}

// ─── Regex ───────────────────────────────────────────────────────────────────

const LINE_RE = /^([^\s\[:\-#/(][^\s\[:(]*)(?:\(([\w:]+)\))?(?:\[((?:[^\[\]]|\[[^\]]*\])*)\])?(?::(\S*))?\s*(.*)$/;

// The core drops these keys with everything under them, and nests no deeper.
const RESERVED_KEYS = new Set(['__proto__', 'constructor', 'prototype']);
const MAX_NESTING_DEPTH = 128;
const MAX_MARKER_CHAIN_SEGMENTS = 512;

// ─── Cast ────────────────────────────────────────────────────────────────────

function cast(val: string, hint?: string): SynxVal {
  const quoted =
    val.length >= 2 &&
    ((val.startsWith('"') && val.endsWith('"')) || (val.startsWith("'") && val.endsWith("'")));
  if (quoted) {
    return val.slice(1, -1);
  }
  if (hint === 'string') return val;
  if (hint === 'int') return parseInt(val, 10) || 0;
  if (hint === 'float') return parseFloat(val) || 0;
  if (hint === 'bool') return val === 'true';
  if (val === 'true') return true;
  if (val === 'false') return false;
  if (val === 'null') return null;
  if (/^-?\d+$/.test(val)) return parseInt(val, 10);
  if (/^-?\d+\.\d+$/.test(val)) return parseFloat(val);
  return val;
}

function stripComment(val: string): string {
  let r = val;
  const s1 = r.indexOf(' //');
  if (s1 !== -1) r = r.substring(0, s1);
  const s2 = r.indexOf(' #');
  if (s2 !== -1) r = r.substring(0, s2);
  return r.trimEnd();
}

// ─── Parse ───────────────────────────────────────────────────────────────────

export function parseSynx(text: string): ParsedDoc {
  const lines = text.split(/\r?\n/);
  const doc: ParsedDoc = {
    mode: 'static',
    modeLine: -1,
    nodes: [],
    keyMap: new Map(),
    allNodes: [],
    lines,
    secretLines: new Set(),
  };
  const opaque = findSecretLines(lines, doc.secretLines);

  const stack: Array<{ indent: number; nodes: SynxNode[]; path: string; secret: boolean }> = [
    { indent: -1, nodes: doc.nodes, path: '', secret: false },
  ];

  let block: { node: SynxNode; indent: number; keep: boolean; base: number } | null = null;
  let droppedBelow: number | null = null;
  // Open lists, outermost first.
  const lists: Array<{ indent: number; arr: SynxNode }> = [];
  let inBlockComment = false;

  for (let i = 0; i < lines.length; i++) {
    const raw = lines[i];
    const trimmed = raw.trim();

    if (!trimmed || opaque.has(i)) continue;
    const indent = raw.search(/\S/);

    if (droppedBelow !== null) {
      if (indent > droppedBelow) continue;
      droppedBelow = null;
    }

    // A `|` / `|+` body is text: comments, `###` and `!` lines in it are content.
    if (block) {
      if (indent > block.indent) {
        if (block.keep && block.base < 0) block.base = indent;
        const piece = block.keep ? raw.slice(Math.min(block.base, indent)).trimEnd() : trimmed;
        const existing = block.node.value as string;
        block.node.value = existing ? existing + '\n' + piece : piece;
        block.node.rawValue = block.node.value as string;
        continue;
      }
      block = null;
    }

    // Block comment toggle: ###
    if (trimmed === '###') {
      inBlockComment = !inBlockComment;
      continue;
    }
    if (inBlockComment) continue;

    // Directives
    if (trimmed.startsWith('#!mode:')) {
      doc.mode = trimmed.slice('#!mode:'.length).trim() === 'active' ? 'active' : 'static';
      doc.modeLine = i;
      continue;
    }
    if (trimmed === '!active') {
      doc.mode = 'active';
      doc.modeLine = i;
      continue;
    }
    // `!static` is not a directive of the core; files frozen by earlier versions carry it.
    if (/^!(?:lock|tool|schema|llm|static)$|^!(?:include|use) /.test(trimmed)) continue;
    if (trimmed.startsWith('#') || trimmed.startsWith('//')) continue;

    // List item: it belongs to the innermost open list to the left of its dash.
    const isItem = trimmed.startsWith('- ');
    let text = trimmed;
    let itemColumn = 0;
    if (isItem) {
      let accepting = lists.length;
      while (accepting > 0 && indent <= lists[accepting - 1].indent) accepting--;
      if (accepting === 0) continue;
      lists.length = accepting;
      const { arr } = lists[accepting - 1];
      while (stack.length > 1 && stack[stack.length - 1].indent >= indent) stack.pop();

      const itemVal = stripComment(trimmed.substring(2).trim());
      let next = i + 1;
      while (next < lines.length && /^\s*($|#(?!##\s*$)|\/\/)/.test(lines[next])) next++;
      const nested = next < lines.length
        && lines[next].search(/\S/) > indent && !lines[next].trim().startsWith('- ');

      const index = arr.children.length;
      const item: SynxNode = {
        key: `[${index}]`,
        rawValue: itemVal, value: nested ? {} : cast(itemVal),
        line: i, column: indent + 2, indent,
        markers: [], markerArgs: [], constraints: '', typeHint: '',
        children: [], parent: arr, isListItem: true, secret: arr.secret || doc.secretLines.has(i),
        dotPath: `${arr.dotPath}[${index}]`,
      };
      arr.children.push(item);
      doc.allNodes.push(item);
      if (!nested || stack.length >= MAX_NESTING_DEPTH) continue;

      stack.push({ indent, nodes: item.children, path: item.dotPath, secret: item.secret });
      // The text after the dash is the first key of the item.
      text = LINE_RE.test(itemVal) ? itemVal : `_value ${itemVal}`;
      itemColumn = raw.indexOf(itemVal);
    } else {
      while (lists.length > 0 && indent <= lists[lists.length - 1].indent) lists.pop();
    }

    const m = text.match(LINE_RE);
    if (!m) continue;

    const [, key, typeHint, constraintStr, markerChain, rawVal] = m;
    let cleanVal = rawVal ? stripComment(rawVal.trim()) : '';
    const markers = markerChain ? markerChain.split(':', MAX_MARKER_CHAIN_SEGMENTS).filter(Boolean) : [];
    let markerArgs: string[] = [];

    if (markers.includes('random') && cleanVal) {
      const nums = cleanVal.split(/\s+/).filter(s => /^\d+(\.\d+)?$/.test(s));
      if (nums.length && nums.length === cleanVal.split(/\s+/).length) {
        markerArgs = nums;
        cleanVal = '';
      }
    }

    if (RESERVED_KEYS.has(key)) {
      // under a `- ` line only this key goes; the rest of the item stays
      if (!isItem) droppedBelow = indent;
      continue;
    }

    // Pop stack; the head of a list item stays in the item just opened
    if (!isItem) {
      while (stack.length > 1 && stack[stack.length - 1].indent >= indent) stack.pop();
    }
    const parent = stack[stack.length - 1];

    const dotPath = parent.path ? `${parent.path}.${key}` : key;
    const column = isItem ? itemColumn : raw.indexOf(key);

    const node: SynxNode = {
      key,
      rawValue: cleanVal,
      value: cast(cleanVal, typeHint),
      line: i,
      column,
      indent: isItem ? column : indent,
      markers,
      markerArgs,
      constraints: constraintStr || '',
      typeHint: typeHint || '',
      children: [],
      parent: null,
      isListItem: false,
      secret: parent.secret || markers.includes('secret') || doc.secretLines.has(i),
      dotPath,
    };

    parent.nodes.push(node);
    doc.keyMap.set(dotPath, node);
    doc.allNodes.push(node);

    const isList = markers.some(mk => ['random', 'unique', 'geo', 'join'].includes(mk));

    if (!isItem && (cleanVal === '|' || cleanVal === '|+')) {
      node.value = '';
      node.rawValue = '';
      block = { node, indent, keep: cleanVal === '|+', base: -1 };
    } else if (isItem && !cleanVal) {
      // the keys below belong to the item, not to its first key
      node.value = {};
    } else if (isList && !cleanVal) {
      node.value = [];
      lists.push({ indent, arr: node });
    } else if (!cleanVal) {
      // peek next content line: a comment does not stand between a key and its list
      let pk = i + 1;
      while (pk < lines.length && /^\s*($|#(?!##\s*$)|\/\/)/.test(lines[pk])) pk++;
      if (pk < lines.length && lines[pk].trim().startsWith('- ')) {
        node.value = [];
        lists.push({ indent, arr: node });
      } else {
        node.value = {};
        if (stack.length < MAX_NESTING_DEPTH) {
          stack.push({ indent, nodes: node.children, path: dotPath, secret: node.secret });
        }
      }
    }
  }

  spreadSecrecy(doc.nodes, false);
  for (const n of doc.allNodes) if (n.secret) doc.secretLines.add(n.line);
  return doc;
}

/**
 * Finds what may sit under `:secret` by indentation alone, so that nothing the
 * scanner misreads can unhide it. Returns the lines to leave unread: those
 * whose declaring line it cannot read in full.
 */
function findSecretLines(lines: string[], secret: Set<number>): Set<number> {
  const opaque = new Set<number>();
  let region: { indent: number; opaque: boolean } | null = null;
  let inComment = false;
  for (let i = 0; i < lines.length; i++) {
    const trimmed = lines[i].trim();
    const indent = lines[i].search(/\S/);
    const skipped = !trimmed || inComment || trimmed.startsWith('#') || trimmed.startsWith('//');
    if (trimmed === '###') inComment = !inComment;
    if (region && (skipped || indent > region.indent)) {
      secret.add(i);
      if (region.opaque) opaque.add(i);
      continue;
    }
    region = null;
    const text = trimmed.startsWith('- ') ? trimmed.slice(2).trim() : trimmed;
    // with a bracket anywhere the key part cannot be told from the value
    const head = /[\[(]/.test(text) ? text : text.split(/\s/, 1)[0];
    if (!head.includes(':secret')) continue;
    const readable = LINE_RE.exec(text)?.[4]?.split(':').includes('secret') ?? false;
    region = { indent, opaque: !readable };
    secret.add(i);
    if (region.opaque) opaque.add(i);
  }
  return opaque;
}

/** A key declared `:secret` once is secret wherever its scope declares it, and so is all below. */
function spreadSecrecy(nodes: SynxNode[], inherited: boolean) {
  const secretKeys = new Set(nodes.filter(n => n.secret).map(n => n.key));
  for (const n of nodes) {
    n.secret = inherited || (!n.isListItem && secretKeys.has(n.key)) || (n.isListItem && n.secret);
    spreadSecrecy(n.children, n.secret);
  }
}

// ─── Calc evaluator (safe, no eval) ──────────────────────────────────────────

type CalcVars = Record<string, number> | ((name: string) => number | undefined);

export function safeCalc(expr: string, vars: CalcVars): number | null {
  const lookup = typeof vars === 'function'
    ? vars
    : (name: string) => (Object.prototype.hasOwnProperty.call(vars, name) ? vars[name] : undefined);
  // One pass over the expression: its cost must not grow with the number of keys.
  const resolved = expr.replace(/[^\s+\-*/%()]+/g, (name) => {
    const value = /^[\d.]+$/.test(name) ? undefined : lookup(name);
    return value === undefined ? name : String(value);
  });
  // Validate: only digits, operators, spaces, dots, parentheses
  if (!/^[\d\s+\-*/%().]+$/.test(resolved)) return null;
  try {
    // Recursive descent evaluator
    return evalExpr(resolved.replace(/\s+/g, ''));
  } catch {
    return null;
  }
}

function evalExpr(s: string): number {
  let pos = 0;
  function parseExpr(): number {
    let result = parseTerm();
    while (pos < s.length && (s[pos] === '+' || s[pos] === '-')) {
      const op = s[pos++];
      const right = parseTerm();
      result = op === '+' ? result + right : result - right;
    }
    return result;
  }
  function parseTerm(): number {
    let result = parseFactor();
    while (pos < s.length && (s[pos] === '*' || s[pos] === '/' || s[pos] === '%')) {
      const op = s[pos++];
      const right = parseFactor();
      result = op === '*' ? result * right : op === '/' ? result / right : result % right;
    }
    return result;
  }
  function parseFactor(): number {
    if (s[pos] === '(') {
      pos++;
      const result = parseExpr();
      pos++; // skip ')'
      return result;
    }
    if (s[pos] === '-') {
      pos++;
      return -parseFactor();
    }
    const start = pos;
    while (pos < s.length && (s[pos] >= '0' && s[pos] <= '9' || s[pos] === '.')) pos++;
    return parseFloat(s.substring(start, pos));
  }
  return parseExpr();
}
