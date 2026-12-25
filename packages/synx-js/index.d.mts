// The typings an ES module sees. The package is CommonJS and its `module.exports`
// is the Synx class, so a default import is the class — the CommonJS typings
// alone made TypeScript read it as the module namespace.
export * from './dist/index.js';
import { Synx } from './dist/index.js';
export default Synx;
