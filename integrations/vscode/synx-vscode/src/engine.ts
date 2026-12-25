/**
 * Preview, JSON, freeze and JSON → SYNX run on the engine of `packages/synx-js`,
 * compiled into `dist/synx` by `npm run build`. The extension only chooses what
 * a document opened in an editor may reach: no environment of the host, no
 * files (`scripts/close-engine.js`), nothing written.
 */

interface Parsed { mode: string; tool?: boolean }

const { Synx } = require('./synx/index') as {
  Synx: {
    parse(text: string, options: object): object;
    parseTool(text: string, options: object): object;
    stringify(obj: object): string;
  };
};
const { parseData } = require('./synx/parser') as { parseData(text: string): Parsed };
const { toCanonicalJSONString } = require('./synx/json') as {
  toCanonicalJSONString(obj: object, pretty: boolean): string;
};

/** The engine runs on the extension host's only thread. */
export const MAX_DOCUMENT_CHARS = 4 * 1024 * 1024;

const sandbox = () => ({ env: Object.create(null) as Record<string, string>, readOnly: true });

function read(text: string): Parsed {
  if (text.length > MAX_DOCUMENT_CHARS) {
    throw new Error(`document is larger than ${MAX_DOCUMENT_CHARS} characters; use the synx command line`);
  }
  return parseData(text);
}

/** The JSON `synx parse` prints for a document that has nothing to reach. */
export function toJson(text: string): { mode: string; json: string } {
  const { mode, tool } = read(text);
  const root = tool ? Synx.parseTool(text, sandbox()) : Synx.parse(text, sandbox());
  return { mode, json: toCanonicalJSONString(root, true) };
}

export function freeze(text: string): string {
  read(text);
  return Synx.stringify(Synx.parse(text, sandbox()));
}

/** Throws on text that is not a JSON object or list of values SYNX can hold. */
export function fromJson(text: string): string {
  const value: unknown = JSON.parse(text);
  if (typeof value !== 'object' || value === null || Array.isArray(value)) {
    throw new Error('the top level of a SYNX document is an object');
  }
  return Synx.stringify(value);
}
