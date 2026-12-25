/** Guards for text that comes from a document nobody vouched for. */

import * as path from 'path';

/**
 * Where an `:include` path leads, or null when the core would refuse it:
 * rooted, absolute or climbing out of the document's folder. Such a path must
 * not reach the file system — on Windows, merely asking whether
 * `\\host\share` exists sends the user's credentials to that host.
 */
export function resolveIncludePath(docDir: string, includePath: string): string | null {
  if (/^[\\/]|^[A-Za-z]:/.test(includePath) || path.isAbsolute(includePath)) return null;
  const resolved = path.resolve(docDir, includePath);
  const relative = path.relative(docDir, resolved);
  const outside = relative === '..' || relative.startsWith('..' + path.sep) || path.isAbsolute(relative);
  return outside ? null : resolved;
}

export function escapeRegExp(text: string): string {
  return text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}
