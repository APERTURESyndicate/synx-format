; SYNX highlight queries for tree-sitter

(shebang_mode) @keyword

(directive) @keyword

(comment) @comment
(block_comment) @comment

(key_name) @variable
(type_cast) @type
(constraints) @attribute
(marker) @function

(list_item "- " @punctuation.delimiter)

(value) @string

(block_indicator) @punctuation.special
(block_content) @string
