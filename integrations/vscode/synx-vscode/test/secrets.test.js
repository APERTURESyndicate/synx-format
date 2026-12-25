const test = require('node:test');
const assert = require('node:assert');
const path = require('node:path');
const Module = require('node:module');
const { documents, staticDocument, lookalikeDocument, NEEDLE } = require('./secret-documents');

// Just enough of `vscode` for the providers and commands to run.
const providers = {};
const commands = {};
const written = [];
let diagnostics = [];
let editorText = '';
const register = (kind) => (_lang, provider) => { providers[kind] = provider; return { dispose() {} }; };
const event = () => ({ dispose() {} });
class Range { constructor(a, b, c, d) { this.start = { line: a, character: b }; this.end = { line: c, character: d }; } }
const vscode = {
  Range,
  Position: class { constructor(line, character) { this.line = line; this.character = character; } },
  Hover: class { constructor(md) { this.contents = md; } },
  MarkdownString: class {
    text = '';
    appendMarkdown(t) { this.text += t; }
    appendCodeblock(t) { this.text += t; }
  },
  Diagnostic: class { constructor(range, message) { this.range = range; this.message = message; } },
  DocumentSymbol: class { constructor(name, detail) { this.name = name; this.detail = detail; this.children = []; } },
  InlayHint: class { constructor(_pos, label) { this.label = label; } },
  CompletionItem: class { constructor(label) { this.label = label; } },
  Location: class {},
  SymbolKind: {}, CompletionItemKind: {}, DiagnosticSeverity: {}, InlayHintKind: {}, ViewColumn: {},
  Uri: { file: (fsPath) => ({ fsPath }) },
  languages: {
    createDiagnosticCollection: () => ({ set: (_uri, list) => { diagnostics = list; }, delete() {} }),
    registerHoverProvider: register('hover'),
    registerCompletionItemProvider: register('completion'),
    registerDocumentSymbolProvider: register('symbols'),
    registerInlayHintsProvider: register('inlay'),
  },
  workspace: {
    onDidChangeTextDocument: event, onDidOpenTextDocument: event, onDidCloseTextDocument: event,
    openTextDocument: async () => ({}),
    fs: {
      stat: async () => { throw new Error('missing'); },
      writeFile: async (_uri, bytes) => { written.push(bytes.toString()); },
    },
  },
  window: {
    get activeTextEditor() { return { document: document(editorText) }; },
    showTextDocument: async () => {}, showInformationMessage() {}, showWarningMessage() {},
    createWebviewPanel: () => {
      const webview = {};
      Object.defineProperty(webview, 'html', { set: (html) => written.push(html) });
      return { webview, onDidDispose() {}, reveal() {} };
    },
  },
  commands: { registerCommand: (name, run) => { commands[name] = run; return { dispose() {} }; } },
};
const load = Module._load;
Module._load = function (request, ...rest) {
  return request === 'vscode' ? vscode : load.call(this, request, ...rest);
};

function document(text) {
  const lines = text.split('\n');
  const file = path.resolve('doc.synx');
  return {
    languageId: 'synx', fileName: file, uri: { fsPath: file, scheme: 'file', toString: () => text },
    lineCount: lines.length,
    getText: (range) => (range ? lines[range.start.line].slice(range.start.character, range.end.character) : text),
    lineAt: (at) => ({ text: lines[typeof at === 'number' ? at : at.line] }),
    getWordRangeAtPosition(position, pattern) {
      for (const m of lines[position.line].matchAll(new RegExp(pattern, 'g'))) {
        if (m.index <= position.character && position.character <= m.index + m[0].length) {
          return new Range(position.line, m.index, position.line, m.index + m[0].length);
        }
      }
      return undefined;
    },
  };
}

const context = { subscriptions: [] };
require('../dist/completion').createHoverProvider();
require('../dist/navigation').createDocumentSymbolProvider();
require('../dist/inlay-hints').createInlayHintsProvider();
const run = require('../dist/commands');
run.registerConvertToJson(context);
run.registerFreeze(context);
run.registerPreview(context);
const { createDiagnostics } = require('../dist/diagnostics');

async function outputs(text) {
  editorText = text;
  written.length = 0;
  await commands['synx.convertToJson']();
  await commands['synx.freeze']();
  commands['synx.preview']();
  const out = { files: written.join('\n') };

  createDiagnostics(context);
  out.diagnostics = diagnostics.map((d) => d.message).join('\n');

  const doc = document(text);
  const all = new Range(0, 0, doc.lineCount, 0);
  out.inlay = JSON.stringify(providers.inlay.provideInlayHints(doc, all));
  out.outline = JSON.stringify(providers.symbols.provideDocumentSymbols(doc));
  const hovers = [];
  for (let line = 0; line < doc.lineCount; line++) {
    for (let character = 0; character <= doc.lineAt(line).text.length; character++) {
      hovers.push(providers.hover.provideHover(doc, { line, character })?.contents.text ?? '');
    }
  }
  out.hover = hovers.join('\n');
  return out;
}

for (const [name, text] of Object.entries(documents)) {
  test(`no output shows a secret: ${name}`, async () => {
    process.env.SYNX_VSCODE_SECRET = NEEDLE;
    for (const [output, shown] of Object.entries(await outputs(text))) {
      assert.ok(!shown.includes(NEEDLE), `${output} shows it`);
    }
  });
}

for (const [name, text] of [['static mode', staticDocument], ['lines that only look secret', lookalikeDocument]]) {
  test(`${name}: hover, outline, inlay hints and diagnostics hide the value`, async () => {
    const { files, ...views } = await outputs(text);
    for (const [output, shown] of Object.entries(views)) assert.ok(!shown.includes(NEEDLE), `${output} shows it`);
  });
}
