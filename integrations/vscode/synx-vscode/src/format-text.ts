/** The formatter's rules, line by line. No `vscode` import: tests run it. */

const BLOCK_OPENER = /^\s*[^\s\[:#/!\-(][^\s\[:(]*(?:\([\w:]+\))?(?:\[(?:[^\[\]]|\[[^\]]*\])*\])?(?::\S*)?\s+\|\+?\s*$/;

function formatLine(text: string): string {
  if (text.trim().length === 0) return '';

  let formatted = text;

  // Replace tabs with 2 spaces
  if (formatted.includes('\t')) {
    const match = formatted.match(/^(\s*)/);
    if (match) {
      formatted = match[1].replace(/\t/g, '  ') + formatted.trimStart();
    }
  }

  // Normalize indentation: detect current indent, ensure it's a multiple of 2
  const leadingSpaces = formatted.match(/^( *)/)?.[1].length ?? 0;
  if (leadingSpaces % 2 !== 0) {
    formatted = ' '.repeat(Math.round(leadingSpaces / 2) * 2) + formatted.trimStart();
  }

  // Trim trailing whitespace
  formatted = formatted.trimEnd();

  // Normalize key-value separator spacing: `key  :  value` → `key: value`
  // Only for lines that have a key (not list items, not comments)
  if (!formatted.trimStart().startsWith('#') && !formatted.trimStart().startsWith('-')) {
    const trimmed = formatted.trimStart();
    const indent = formatted.length - trimmed.length;
    // Match key followed by optional markers/constraints, then colon separator
    const kvMatch = trimmed.match(/^(\S+(?:\s*\([^)]*\))?(?:\s*\[[^\]]*\])?)\s*:\s+/);
    if (kvMatch) {
      formatted = ' '.repeat(indent) + kvMatch[1] + ': ' + trimmed.substring(kvMatch[0].length);
    }
  }

  return formatted;
}

export function formatLines(lines: string[]): string[] {
  // The `|` / `|+` block being passed through: its body is text, so it is
  // only moved together with its key line, never reindented line by line.
  let block: { indent: number; shift: number } | null = null;

  return lines.map((text) => {
    const indent = text.length - text.trimStart().length;
    if (block) {
      if (!text.trim()) return text;
      if (indent > block.indent) {
        return block.shift >= 0 ? ' '.repeat(block.shift) + text : text.slice(-block.shift);
      }
      block = null;
    }
    const formatted = formatLine(text);
    if (BLOCK_OPENER.test(text)) {
      block = { indent, shift: formatted.length - formatted.trimStart().length - indent };
    }
    return formatted;
  });
}
