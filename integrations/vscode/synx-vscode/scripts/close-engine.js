// The bundled engine gets no file system: a document open in the editor must not
// make the extension read `:include` / `:watch` targets or write `.synx.lock`.
// Without `fs` the engine behaves as in a browser.
const fs = require('node:fs');
const path = require('node:path');

const file = path.join(__dirname, '..', 'dist', 'synx', 'engine.js');
const source = fs.readFileSync(file, 'utf8');
const parts = source.split(/require\(["']fs["']\)/);
if (parts.length !== 2) {
  throw new Error(`expected one require('fs') in ${file}, found ${parts.length - 1}`);
}
fs.writeFileSync(file, parts.join("(() => { throw new Error('no file access'); })()"));
