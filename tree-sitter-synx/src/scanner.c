// External scanner: line indentation, end of line, `|` / `|+` blocks and `###`
// comments. The rules follow crates/synx-core/src/parser.rs.

#include "tree_sitter/alloc.h"
#include "tree_sitter/parser.h"

#include <string.h>

enum TokenType {
  INDENT,
  EOL,
  BLOCK_INDICATOR,
  BLOCK_CONTENT,
  BLOCK_COMMENT_BODY,
  ERROR_SENTINEL,
};

typedef struct {
  // Indent of the current line in bytes, as the core counts it.
  uint32_t indent;
  // False until the first line, the only place a byte-order mark is skipped.
  uint32_t started;
} Scanner;

// Bytes a whitespace character adds to the indent; 0 when it is not whitespace.
static uint32_t space_width(int32_t c) {
  if (c == ' ' || c == '\t' || c == '\r' || c == '\v' || c == '\f') return 1;
  if (c == 0x85 || c == 0xA0) return 2;
  if (c == 0x1680 || (c >= 0x2000 && c <= 0x200A) || c == 0x2028 ||
      c == 0x2029 || c == 0x202F || c == 0x205F || c == 0x3000) return 3;
  return 0;
}

static void advance(TSLexer *lexer) { lexer->advance(lexer, false); }

static uint32_t take_indent(TSLexer *lexer) {
  uint32_t width = 0, w;
  while (!lexer->eof(lexer) && (w = space_width(lexer->lookahead)) != 0) {
    if (width < UINT32_MAX - 3) width += w;
    advance(lexer);
  }
  return width;
}

static bool at_line_end(TSLexer *lexer) {
  return lexer->eof(lexer) || lexer->lookahead == '\n';
}

// Consumes the rest of the line with its newline.
static void take_line(TSLexer *lexer) {
  while (!at_line_end(lexer)) advance(lexer);
  if (!lexer->eof(lexer)) advance(lexer);
}

// True when the lexer stands on `###` followed by nothing but whitespace.
// Whatever it consumed stays consumed.
static bool take_fence(TSLexer *lexer) {
  for (int i = 0; i < 3; i++) {
    if (lexer->lookahead != '#') return false;
    advance(lexer);
  }
  take_indent(lexer);
  return at_line_end(lexer);
}

// Called at a line start after a `|` line. Takes the deeper-indented lines; blank
// lines do not end the block, and trailing ones are left outside it. When there
// is no body, the line's indent is returned instead.
static bool scan_block_or_indent(Scanner *scanner, TSLexer *lexer,
                                 const bool *valid_symbols) {
  if (lexer->eof(lexer)) return false;
  uint32_t width = take_indent(lexer);
  lexer->mark_end(lexer);
  uint32_t first_width = width;
  bool has_body = false;

  for (;;) {
    if (!at_line_end(lexer)) {
      if (width <= scanner->indent) break;
      take_line(lexer);
      lexer->mark_end(lexer);
      has_body = true;
    } else if (!lexer->eof(lexer)) {
      advance(lexer);
    }
    if (lexer->eof(lexer)) break;
    width = take_indent(lexer);
  }

  if (has_body) {
    lexer->result_symbol = BLOCK_CONTENT;
    return true;
  }
  if (!valid_symbols[INDENT]) return false;
  scanner->indent = first_width;
  lexer->result_symbol = INDENT;
  return true;
}

void *tree_sitter_synx_external_scanner_create(void) {
  return ts_calloc(1, sizeof(Scanner));
}

void tree_sitter_synx_external_scanner_destroy(void *payload) {
  ts_free(payload);
}

unsigned tree_sitter_synx_external_scanner_serialize(void *payload, char *buffer) {
  memcpy(buffer, payload, sizeof(Scanner));
  return sizeof(Scanner);
}

void tree_sitter_synx_external_scanner_deserialize(void *payload,
                                                   const char *buffer,
                                                   unsigned length) {
  Scanner *scanner = payload;
  *scanner = (Scanner){0};
  if (length == sizeof(Scanner)) memcpy(scanner, buffer, sizeof(Scanner));
}

bool tree_sitter_synx_external_scanner_scan(void *payload, TSLexer *lexer,
                                            const bool *valid_symbols) {
  Scanner *scanner = payload;

  // During error recovery every symbol is marked valid; zero-width tokens
  // handed out there could repeat for ever.
  if (valid_symbols[ERROR_SENTINEL]) return false;

  if (valid_symbols[BLOCK_CONTENT]) {
    return scan_block_or_indent(scanner, lexer, valid_symbols);
  }

  if (valid_symbols[INDENT]) {
    // A leading byte-order mark is not indentation.
    if (!scanner->started && lexer->lookahead == 0xFEFF) {
      lexer->advance(lexer, true);
    }
    if (lexer->eof(lexer)) return false;
    scanner->indent = take_indent(lexer);
    scanner->started = 1;
    lexer->result_symbol = INDENT;
    return true;
  }

  if (valid_symbols[BLOCK_COMMENT_BODY] && lexer->lookahead == '#') {
    if (!take_fence(lexer)) return false;
    while (!lexer->eof(lexer)) {
      advance(lexer); // the newline
      take_indent(lexer);
      if (take_fence(lexer)) {
        take_line(lexer);
        break;
      }
      while (!at_line_end(lexer)) advance(lexer);
    }
    lexer->mark_end(lexer);
    lexer->result_symbol = BLOCK_COMMENT_BODY;
    return true;
  }

  if (valid_symbols[BLOCK_INDICATOR]) {
    while (lexer->lookahead == ' ' || lexer->lookahead == '\t') {
      lexer->advance(lexer, true);
    }
    if (lexer->lookahead == '|') {
      advance(lexer);
      if (lexer->lookahead == '+') advance(lexer);
      lexer->mark_end(lexer);
      // Only whitespace or an inline comment (` #`, ` //`) may follow.
      bool after_space = false;
      while (!at_line_end(lexer) && space_width(lexer->lookahead) != 0) {
        after_space = lexer->lookahead == ' ';
        advance(lexer);
      }
      if (!at_line_end(lexer)) {
        if (!after_space) return false;
        if (lexer->lookahead == '/') {
          advance(lexer);
          if (lexer->lookahead != '/') return false;
        } else if (lexer->lookahead != '#') {
          return false;
        }
      }
      lexer->result_symbol = BLOCK_INDICATOR;
      return true;
    }
  }

  if (valid_symbols[EOL]) {
    while (lexer->lookahead == '\r') advance(lexer);
    if (!at_line_end(lexer)) return false;
    if (!lexer->eof(lexer)) advance(lexer);
    lexer->result_symbol = EOL;
    return true;
  }

  return false;
}
