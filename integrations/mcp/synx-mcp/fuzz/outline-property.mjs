// The outline of synx-lsp against the same generator: no value synx-core hides
// may appear in a symbol.
//
// Usage: node fuzz/outline-property.mjs <seed> [seconds]
//   SYNX_ADDON  the synx-node binary, as a `.node` file
//   SYNX_LSP    the synx-lsp binary
import { spawn } from 'node:child_process';
import { generator, hiddenByCore } from './mask-property.mjs';

const server = spawn(process.env.SYNX_LSP, [], { stdio: ['pipe', 'pipe', 'inherit'] });
let buffer = Buffer.alloc(0);
const waiting = new Map();
server.stdout.on('data', (chunk) => {
  buffer = Buffer.concat([buffer, chunk]);
  for (;;) {
    const end = buffer.indexOf('\r\n\r\n');
    if (end < 0) return;
    const length = Number(/Content-Length: (\d+)/i.exec(buffer.subarray(0, end).toString())[1]);
    if (buffer.length < end + 4 + length) return;
    const message = JSON.parse(buffer.subarray(end + 4, end + 4 + length).toString());
    buffer = buffer.subarray(end + 4 + length);
    if (message.method === undefined) waiting.get(message.id)?.(message);
  }
});
const send = (message) => {
  const body = JSON.stringify({ jsonrpc: '2.0', ...message });
  server.stdin.write(`Content-Length: ${Buffer.byteLength(body)}\r\n\r\n${body}`);
};
let id = 0;
const request = (method, params) =>
  new Promise((resolve) => {
    waiting.set(++id, resolve);
    send({ id, method, params });
  });

await request('initialize', { capabilities: {} });
send({ method: 'initialized', params: {} });

const seed = Number(process.argv[2] ?? 1);
const until = Date.now() + Number(process.argv[3] ?? 60) * 1000;
const next = generator(seed);
let documents = 0;
let secrets = 0;
let failures = 0;
while (Date.now() < until) {
  const { text, needles } = next();
  const hidden = hiddenByCore(text, needles);
  documents++;
  secrets += hidden.length;
  const uri = `file:///outline-${documents}.synx`;
  send({ method: 'textDocument/didOpen', params: { textDocument: { uri, languageId: 'synx', version: 1, text } } });
  const answer = await request('textDocument/documentSymbol', { textDocument: { uri } });
  send({ method: 'textDocument/didClose', params: { textDocument: { uri } } });
  // why: symbol names are keys, which stay; a value is only ever in `detail`.
  const details = [];
  const walk = (symbols) => symbols?.forEach((s) => (details.push(s.detail), walk(s.children)));
  walk(answer.result);
  const leaked = hidden.filter((n) => details.some((d) => d?.includes(n)));
  if (leaked.length && failures++ < 3) console.log(leaked, JSON.stringify(text));
}
console.log(`seed ${seed}: ${documents} documents, ${secrets} secret needles, ${failures} outline failures`);
server.kill();
process.exit(failures ? 1 : 0);
