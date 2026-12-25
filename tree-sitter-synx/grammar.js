/// tree-sitter grammar for SYNX — The Active Data Format
/// https://github.com/APERTURESyndicate/synx-format

// The rest of a line. A lone CR is content; the one before LF is not.
const REST = /([^\r\n]|\r+[^\r\n])*/;
const line = (start) => token(seq(start, REST));

module.exports = grammar({
  name: "synx",

  extras: $ => [/\r/],

  // Order is shared with `enum TokenType` in src/scanner.c.
  externals: $ => [
    $._indent,
    $._eol,
    $.block_indicator,
    $.block_content,
    $.block_comment_body,
    $._error_sentinel,
  ],

  rules: {
    // Every line starts with `_indent`: the scanner measures it there, which is
    // what tells it later where a `|` block ends.
    document: $ => repeat(choice(
      $.shebang_mode,
      $.directive,
      $.block_comment,
      $.comment,
      $.pair,
      $.list_item,
      $.ignored_line,
      $.blank_line,
    )),

    blank_line: $ => seq($._indent, $._eol),

    // #!mode:active | #!mode:static (wins over the generic # comment)
    shebang_mode: $ => seq($._indent, token(prec(2, seq("#!mode:", REST))), $._eol),

    // Any line starting with ! after indentation: !active, !llm, !include path, !tool, …
    directive: $ => seq($._indent, line("!"), $._eol),

    // ### on a line of its own, up to the next such line or the end of the file.
    block_comment: $ => seq($._indent, $.block_comment_body),

    // Comments: # ... or // ...
    comment: $ => seq($._indent, line(choice("#", "//")), $._eol),

    // Key-value pair: key value  (first space or tab separates).
    // `key |` and `key |+` take every deeper-indented line that follows.
    pair: $ => seq(
      $._indent,
      $.key,
      optional($._space),
      choice(
        seq(
          $.block_indicator,
          optional($._space),
          optional(alias($._inline_comment, $.comment)),
          $._eol,
          optional($.block_content),
        ),
        seq(optional($.value), $._eol),
      ),
    ),

    _space: _ => /[ \t]+/,

    _inline_comment: _ => line(choice("#", "//")),

    // Keys may have type casts, constraints and markers:
    //   key_name(type)[constraints]:marker:arg VALUE
    key: $ => seq(
      $.key_name,
      optional($.type_cast),
      optional($.constraints),
      repeat($.marker),
    ),

    // Anything the core takes as a key: `my-key`, `ключ`, `a.b`.
    key_name: _ => /[^ \t\r\n\[:#\/\-(!][^ \t\r\n\[:(]*/,

    // (int), (float), (bool), (string), (random), (random:int), …
    type_cast: _ => token(prec(2, /\([^)\r\n]*\)/)),

    // [min:1, max:100, required]; brackets may nest, as in [pattern:^[A-Z]{2}$].
    // An unclosed block runs to the first `]`, or to the end of the line.
    constraints: _ => token(prec(2, choice(
      /\[([^\[\]\r\n]|\[([^\[\]\r\n]|\[[^\[\]\r\n]*\])*\])*\]/,
      /\[[^\]\r\n]*\]?/,
    ))),

    // :marker (chained markers are multiple marker nodes in repeat($.marker) on key)
    // a segment is a marker or its argument: :clamp:0:100, :version:>=:1.0
    marker: _ => token(prec(2, /:[^ \t\r\n:]*/)),

    // List item: - value
    list_item: $ => seq($._indent, "- ", optional($._space), optional($.value), $._eol),

    // Lines the engine skips: they cannot be a key, a comment or a list item.
    ignored_line: $ => seq(
      $._indent,
      choice(
        line(/[\[:(]/),
        line(/-([^ \r\n]|\r+[^\r\n])/),
        "-",
        line(/\/([^\/\r\n]|\r+[^\r\n])/),
        "/",
      ),
      $._eol,
    ),

    // NOTE: Inline comments (" // ..." or " # ..." after a value) are stripped
    // by the SYNX engine but stay part of `value` here. Inline comment
    // highlighting is handled by the TextMate (VSCode), Sublime, and Visual
    // Studio grammars instead.

    // Values: everything after the separator up to the end of the line.
    value: _ => line(/[^ \t\r\n]/),
  },
});
