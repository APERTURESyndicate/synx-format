/**
 * The markers the core resolves (`marker_bits` in synx-core/src/engine.rs),
 * plus those it reads elsewhere or passes through: inherit, template, vision
 * and audio. test/markers.test.js holds this list against the core.
 */
export const KNOWN_MARKERS: ReadonlySet<string> = new Set([
  'random', 'calc', 'env', 'alias', 'ref', 'inherit', 'i18n', 'secret', 'default',
  'unique', 'include', 'import', 'geo', 'template', 'split', 'join',
  'clamp', 'round', 'map', 'format', 'fallback', 'once', 'version', 'watch', 'spam',
  'prompt', 'vision', 'audio', 'replace', 'sort', 'sum',
]);

/** How many of the following chain segments are a marker's arguments. */
const ARG_COUNTS: ReadonlyMap<string, number> = new Map([
  ['calc', 1], ['map', 1], ['round', 1], ['format', 1], ['fallback', 1], ['watch', 1],
  ['i18n', 1], ['include', 1], ['import', 1], ['prompt', 1], ['split', 1], ['join', 1],
  ['sort', 1], ['once', 1],
  ['clamp', 2], ['replace', 2], ['spam', 2], ['version', 2],
]);

/** Positions in a chain that are arguments, not markers. */
export function collectMarkerArgIndexes(markers: string[]): Set<number> {
  const result = new Set<number>();
  for (let i = 0; i < markers.length; i++) {
    if (result.has(i)) continue;
    const marker = markers[i];

    // `default` takes the rest of the chain (an address keeps its colons);
    // `inherit` takes parent names up to the next marker.
    if (marker === 'default' || marker === 'inherit') {
      for (let j = i + 1; j < markers.length; j++) {
        if (marker === 'inherit' && KNOWN_MARKERS.has(markers[j])) break;
        result.add(j);
      }
      continue;
    }

    const count = ARG_COUNTS.get(marker) ?? 0;
    for (let j = i + 1; j <= i + count && j < markers.length; j++) result.add(j);
  }
  return result;
}
