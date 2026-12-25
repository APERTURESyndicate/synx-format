/**
 * SYNX Formatter — normalizes indentation to 2 spaces, trims trailing whitespace.
 */

import * as vscode from 'vscode';
import { formatLines } from './format-text';

export function createFormattingProvider(): vscode.Disposable {
  return vscode.languages.registerDocumentFormattingEditProvider('synx', {
    provideDocumentFormattingEdits(doc): vscode.TextEdit[] {
      const lines = Array.from({ length: doc.lineCount }, (_, i) => doc.lineAt(i).text);
      const edits: vscode.TextEdit[] = [];
      formatLines(lines).forEach((formatted, i) => {
        if (formatted !== lines[i]) edits.push(vscode.TextEdit.replace(doc.lineAt(i).range, formatted));
      });
      return edits;
    },
  });
}
