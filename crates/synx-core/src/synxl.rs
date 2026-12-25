//! SYNXL — "SYNX Lines": the record-stream counterpart of JSONL and CSV.
//!
//! Reference implementation of `docs/spec/SYNXL-1-NORMATIVE.md` (format
//! version 1), which embeds the SYNX 3.7 language for the block portion of a
//! record. Section references in this file (`§7.1`, `§9.4`, …) are to that
//! document unless prefixed with `SYNX`.
//!
//! Three entry points:
//!
//! * [`parse_lines`] — whole-document parse into a [`SynxlDocument`].
//! * [`SynxlReader`] — streaming `Iterator` over records (§15.1).
//! * [`write_document`] / [`write_lines`] — canonical serialization (§14).
//!
//! ```rust
//! use synx_core::synxl;
//!
//! let doc = synxl::parse_lines("!synxl 1\n!fields id[type:int] ; name\n1 ; Wario\n").unwrap();
//! assert_eq!(doc.to_json(), r#"[{"id":1,"name":"Wario"}]"#);
//! ```

use std::collections::{HashMap, HashSet};
use std::fmt;

use memchr::memchr;

use crate::parser::{self, ParserOptions};
use crate::value::{Constraints, Map, Value};

// ─── §13 Resource limits ─────────────────────────────────────

/// SYNXL format version implemented by this crate (§1.3).
pub const SYNXL_VERSION: u32 = 1;

/// Per **record** (record line plus block). An oversized record is truncated
/// at a valid UTF-8 boundary and reported as [`DiagnosticKind::RecordTruncated`]
/// — never a hard error, because one pathological row must not invalidate a
/// multi-gigabyte dataset (§11.1).
pub const MAX_SYNXL_RECORD_BYTES: usize = 16 * 1024 * 1024;

/// A field list longer than this keeps an index of its names.
const FIELD_INDEX_FROM: usize = 32;

/// Fields per field list. Exceeding it is a hard error.
pub const MAX_SYNXL_FIELDS: usize = 4_096;

/// Field-name length in UTF-8 bytes. Exceeding it is a hard error.
pub const MAX_SYNXL_FIELD_NAME_BYTES: usize = 255;

/// Field lists per document. Exceeding it is a hard error.
pub const MAX_SYNXL_FIELD_LISTS: usize = 65_536;

/// Records per **in-memory** parse. [`SynxlReader`] has no record-count limit.
pub const MAX_SYNXL_RECORDS: usize = 16_777_216;

/// Nesting depth guard for the block writer (§14) — mirrors the crate's other
/// serializers, which all cap recursion rather than trusting the value tree.
///
/// Matched to the SYNX parser's own nesting cap: a shallower writer would
/// silently drop levels that a parse can produce, breaking §14.1 round-trip on
/// documents this crate accepts. Anything deeper than a parse can yield is
/// rejected up front (§14.3) instead of being trimmed away.
const MAX_WRITE_DEPTH: usize = parser::MAX_PARSE_NESTING_DEPTH;

/// Decimal places used when a float has to be expanded out of exponent form so
/// that it survives a SYNX cast round-trip (see `write_float`). Large enough to
/// spell out the smallest subnormal `f64` exactly.
const FLOAT_EXPANSION_PRECISION: usize = 1_100;

// ─── §5 Field list ───────────────────────────────────────────

/// One declaration from a `!fields` line: `name(type)[constraints]`.
#[derive(Debug, Clone, PartialEq)]
pub struct FieldDecl {
    /// Field name. Compared by exact Unicode scalar sequence (§5.1).
    pub name: String,
    /// The `(type)` production only. `type:<name>` lives in `constraints`;
    /// use [`FieldDecl::type_name`] for the effective hint (§8.2).
    pub type_hint: Option<String>,
    /// Parsed by the SYNX constraint parser (§5.2). Not enforced unless the
    /// caller opts into validating mode (§8.4).
    pub constraints: Constraints,
    /// The SYNXL-only `block` flag (§5.3).
    pub block: bool,
}

impl FieldDecl {
    /// A plain, untyped, unconstrained field.
    pub fn new(name: impl Into<String>) -> Self {
        Self {
            name: name.into(),
            type_hint: None,
            constraints: Constraints::default(),
            block: false,
        }
    }

    /// The same, flagged `[block]` (§5.3).
    pub fn new_block(name: impl Into<String>) -> Self {
        Self { block: true, ..Self::new(name) }
    }

    /// Effective type hint: `(type)` wins over `type:<name>` (§8.2).
    pub fn type_name(&self) -> Option<&str> {
        self.type_hint
            .as_deref()
            .or(self.constraints.type_name.as_deref())
    }
}

/// The ordered fields in effect for a run of records (§5).
#[derive(Debug, Clone, PartialEq)]
pub struct FieldList {
    fields: Vec<FieldDecl>,
    arity: usize,
    source: String,
    /// Position of each field by name (the first, should a name repeat);
    /// empty for a list of at most `FIELD_INDEX_FROM` fields.
    index: HashMap<String, usize>,
    /// 1-based source line of the `!fields` line (0 when synthesised).
    pub line: usize,
}

impl FieldList {
    /// Build a field list, precomputing its arity.
    ///
    /// No validation is performed here; [`parse_lines`] rejects duplicate
    /// names and the other §11.1 conditions while reading the `!fields` line.
    pub fn new(fields: Vec<FieldDecl>) -> Self {
        let arity = fields.iter().filter(|f| !f.block).count();
        // A short list is scanned faster than it is hashed.
        let mut index = HashMap::new();
        if fields.len() > FIELD_INDEX_FROM {
            index.reserve(fields.len());
            for (i, field) in fields.iter().enumerate() {
                index.entry(field.name.clone()).or_insert(i);
            }
        }
        Self { fields, arity, source: String::new(), index, line: 0 }
    }

    /// The `!fields` line exactly as it appeared in the document, trimmed of
    /// surrounding whitespace — empty for a programmatically built list.
    ///
    /// A tool that splits or concatenates documents (§15.3) has to re-emit the
    /// field list in effect at the split point; replaying the original bytes
    /// keeps the shards byte-identical to the source, which re-deriving the
    /// declaration from [`FieldList::fields`] would not (§14 normalises the
    /// separator to `; ` and drops the author's spacing).
    pub fn source(&self) -> &str {
        &self.source
    }

    /// Declarations in source order, block fields included.
    pub fn fields(&self) -> &[FieldDecl] {
        &self.fields
    }

    /// Number of fields **without** the `block` flag — the expected count of
    /// inline parts per record (§5.3).
    pub fn arity(&self) -> usize {
        self.arity
    }

    /// Look a declaration up by exact name.
    ///
    /// perf: by index. A scan of the list for every block key made one record
    /// with many keys cost keys × fields.
    pub fn get(&self, name: &str) -> Option<&FieldDecl> {
        if self.fields.len() <= FIELD_INDEX_FROM {
            return self.fields.iter().find(|f| f.name == name);
        }
        self.index.get(name).map(|i| &self.fields[*i])
    }
}

// ─── §11 Error model ─────────────────────────────────────────

/// Hard-error conditions (§11.1). Every one of these aborts the parse; no
/// partial result is produced.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum SynxlErrorKind {
    /// Missing or malformed `!synxl <version>` prologue (§4.1).
    MissingPrologue,
    /// Prologue declares a version this implementation does not support, or a
    /// repeated prologue declares a different version (§1.3, §4.1). For format
    /// version 1 the two conditions coincide: "different" implies "not 1".
    UnsupportedVersion,
    /// A line at indent 0 beginning with `!` that is neither a prologue nor a
    /// field list — including SYNX directives such as `!active` (§4.1).
    UnknownDirective,
    /// Record line encountered while no field list is in effect (§4.2).
    NoFieldList,
    /// Empty or unparsable `!fields` line (§5).
    MalformedFieldList,
    /// Duplicate field name within one field list (§5.1).
    DuplicateField,
    /// A marker run — chain (`:a:b`) or single (`:custom`) — in a field
    /// declaration (§5.2).
    MarkerChain,
    /// `random` / `random:int` / `random:float` / `random:bool` hint (§8.3).
    NonDeterministicHint,
    /// `block` combined with `(type)` or `type:` (§5.3).
    BlockWithType,
    /// A field list whose every field carries `block`, i.e. arity 0 (§5.3.4).
    ZeroArity,
    /// **Writer only.** A value has no SYNXL rendering: it must be promoted to
    /// a block (§14.3) but promoting it would leave the field list at arity 0
    /// (§5.3.4). §14.3 requires rejecting such a value loudly — emitting a
    /// document that reads back differently, or one that no reader accepts, is
    /// not permitted. Cannot arise for a value obtained by parsing (§14.1).
    Unwritable,
    /// A §13 limit other than `MAX_SYNXL_RECORD_BYTES` was exceeded.
    LimitExceeded,
}

impl SynxlErrorKind {
    pub fn as_str(self) -> &'static str {
        match self {
            SynxlErrorKind::MissingPrologue => "MissingPrologue",
            SynxlErrorKind::UnsupportedVersion => "UnsupportedVersion",
            SynxlErrorKind::UnknownDirective => "UnknownDirective",
            SynxlErrorKind::NoFieldList => "NoFieldList",
            SynxlErrorKind::MalformedFieldList => "MalformedFieldList",
            SynxlErrorKind::DuplicateField => "DuplicateField",
            SynxlErrorKind::MarkerChain => "MarkerChain",
            SynxlErrorKind::NonDeterministicHint => "NonDeterministicHint",
            SynxlErrorKind::BlockWithType => "BlockWithType",
            SynxlErrorKind::ZeroArity => "ZeroArity",
            SynxlErrorKind::Unwritable => "Unwritable",
            SynxlErrorKind::LimitExceeded => "LimitExceeded",
        }
    }
}

impl fmt::Display for SynxlErrorKind {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        f.write_str(self.as_str())
    }
}

/// A hard error (§11.1) with the 1-based source line that produced it.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct SynxlError {
    pub kind: SynxlErrorKind,
    pub line: usize,
    pub message: String,
}

impl SynxlError {
    /// Build an error.
    ///
    /// Public because wrappers around this crate — language bindings in
    /// particular — need to raise the same error type for conditions they
    /// enforce themselves (a writer rejecting `block` combined with a type,
    /// say) instead of assembling the struct literally.
    pub fn new(kind: SynxlErrorKind, line: usize, message: impl Into<String>) -> Self {
        Self { kind, line, message: message.into() }
    }
}

impl fmt::Display for SynxlError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        write!(f, "SYNXL {} at line {}: {}", self.kind, self.line, self.message)
    }
}

impl std::error::Error for SynxlError {}

/// Recoverable parse observations (§11.2). Reported, never dropped silently.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum DiagnosticKind {
    /// Fewer inline parts than the arity; trailing fields set to `null` (§7.3).
    MissingFields,
    /// More inline parts than the arity; the surplus was discarded (§7.3).
    ExtraFields,
    /// Typed casting failed; the field was set to `null` (§8.2).
    CastFailed,
    /// A block key that matches no declared field (§9.3).
    UnknownBlockKey,
    /// A block key matching a field that is **not** declared `[block]` (§9.3).
    BlockFieldNotDeclared,
    /// A line at indent > 0 where no record is open — for example right after
    /// a field list. Discarded, and attached to the *following* record (§11.2).
    OrphanBlockLine,
    /// A declared constraint was violated — validating mode only (§8.4).
    ConstraintViolation,
    /// The record exceeded `MAX_SYNXL_RECORD_BYTES` and was truncated (§13).
    RecordTruncated,
}

impl DiagnosticKind {
    pub fn as_str(self) -> &'static str {
        match self {
            DiagnosticKind::MissingFields => "MissingFields",
            DiagnosticKind::ExtraFields => "ExtraFields",
            DiagnosticKind::CastFailed => "CastFailed",
            DiagnosticKind::UnknownBlockKey => "UnknownBlockKey",
            DiagnosticKind::BlockFieldNotDeclared => "BlockFieldNotDeclared",
            DiagnosticKind::OrphanBlockLine => "OrphanBlockLine",
            DiagnosticKind::ConstraintViolation => "ConstraintViolation",
            DiagnosticKind::RecordTruncated => "RecordTruncated",
        }
    }
}

impl fmt::Display for DiagnosticKind {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        f.write_str(self.as_str())
    }
}

/// One diagnostic: record index (0-based), source line (1-based), kind, and a
/// human-readable message (§11.2).
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Diagnostic {
    pub record_index: usize,
    pub line: usize,
    pub kind: DiagnosticKind,
    pub message: String,
}

impl fmt::Display for Diagnostic {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        write!(
            f,
            "{} (record {}, line {}): {}",
            self.kind, self.record_index, self.line, self.message
        )
    }
}

// ─── Options ─────────────────────────────────────────────────

/// Parse options. Defaults follow §8.4: validation is opt-in.
#[derive(Debug, Clone, Default)]
pub struct SynxlOptions {
    /// Enforce declared constraints and report violations as
    /// [`DiagnosticKind::ConstraintViolation`] (§8.4).
    pub validate: bool,
}

// ─── Parse results ───────────────────────────────────────────

/// One record produced by [`SynxlReader`].
#[derive(Debug, Clone, PartialEq)]
pub struct SynxlRecord {
    /// 0-based position in the document.
    pub index: usize,
    /// 1-based source line of the record line.
    pub line: usize,
    /// Index into [`SynxlReader::field_lists`] of the list in effect.
    pub field_list: usize,
    /// Always a [`Value::Object`].
    pub value: Value,
    /// Diagnostics produced by this record alone (§11.2).
    pub diagnostics: Vec<Diagnostic>,
}

/// A fully materialised SYNXL document.
#[derive(Debug, Clone, PartialEq)]
pub struct SynxlDocument {
    /// Format version from the prologue (§4.1).
    pub version: u32,
    /// Records in document order; each is a [`Value::Object`].
    pub records: Vec<Value>,
    /// Every field list in declaration order (§4.2).
    pub field_lists: Vec<FieldList>,
    /// `records[i]` was parsed under `field_lists[record_field_lists[i]]`.
    pub record_field_lists: Vec<usize>,
    /// 1-based source line of each record's record line.
    pub record_lines: Vec<usize>,
    /// All diagnostics, in record order (§11.2).
    pub diagnostics: Vec<Diagnostic>,
}

impl SynxlDocument {
    pub fn len(&self) -> usize {
        self.records.len()
    }

    pub fn is_empty(&self) -> bool {
        self.records.is_empty()
    }

    /// The field list that was in effect for record `index`.
    pub fn field_list_for(&self, index: usize) -> Option<&FieldList> {
        self.record_field_lists
            .get(index)
            .and_then(|i| self.field_lists.get(*i))
    }

    /// Canonical JSON **array** projection (§12.1).
    pub fn to_json(&self) -> String {
        records_to_json_array(&self.records)
    }

    /// Canonical **NDJSON** projection (§12.2).
    pub fn to_ndjson(&self) -> String {
        records_to_ndjson(&self.records)
    }

    /// Canonical SYNXL serialization (§14).
    ///
    /// Infallible in practice for a parsed document (§14.1); see
    /// [`write_document`] for the one condition that rejects.
    pub fn to_synxl(&self) -> Result<String, SynxlError> {
        write_document(self)
    }
}

/// Canonical JSON array projection of a record slice (§12.1).
pub fn records_to_json_array(records: &[Value]) -> String {
    let mut out = String::with_capacity(records.len() * 64 + 2);
    out.push('[');
    crate::write_json_each(&mut out, records, ",", "");
    out.push(']');
    out
}

/// Canonical NDJSON projection of a record slice (§12.2): one canonical object
/// per line, `LF`-separated, no enclosing array.
pub fn records_to_ndjson(records: &[Value]) -> String {
    let mut out = String::with_capacity(records.len() * 64);
    crate::write_json_each(&mut out, records, "", "\n");
    out
}

// ─── §15.1 Streaming reader ──────────────────────────────────

/// A single physical line, kept as offsets into the document.
///
/// Offsets rather than slices are what let one state machine serve both the
/// borrowing and the owning reader: the state carries no lifetime, so the
/// owning reader can keep its `String` beside it without `unsafe`.
#[derive(Debug, Clone, Copy)]
struct Line {
    /// Byte offset of the line's first byte.
    start: usize,
    /// Byte offset one past its last byte, `CR` / `LF` excluded.
    end: usize,
    /// 1-based line number.
    no: usize,
}

impl Line {
    /// Line content with `CR`/`LF` removed, indentation intact.
    #[inline]
    fn raw<'t>(&self, text: &'t str) -> &'t str {
        &text[self.start..self.end]
    }

    #[inline]
    fn indent(&self, text: &str) -> usize {
        let raw = self.raw(text);
        raw.len() - raw.trim_start().len()
    }
}

/// What a non-empty line at indent 0 turned out to be (§4.3, §6).
enum LineKind {
    /// A comment, a directive, or a field list — already applied, nothing to
    /// hand back to the caller.
    Skip,
    /// A record line; the caller must frame its block and call `build`.
    Record,
}

/// One record's text, already framed by whichever line source produced it.
///
/// Framing is the only part of reading that differs between an in-memory
/// document (slices) and an `io::BufRead` (a bounded buffer); everything the
/// format defines happens in [`ReaderCore::build`], which takes this.
struct RecordFrame<'t> {
    /// The record line, `CR`/`LF` excluded.
    line: &'t str,
    /// 1-based number of the record line.
    line_no: usize,
    /// The block's raw text, original indentation intact, `LF`-joined (§9.3).
    block: &'t str,
    /// 1-based number of the block's first line (0 when there is no block).
    block_first_no: usize,
    /// Total bytes before truncation, when §13's per-record cap was hit.
    truncated_total: Option<usize>,
}

/// The reader state machine, independent of how the document is owned.
///
/// Both [`SynxlReader`] (borrowing) and [`SynxlReaderOwned`] (owning) drive
/// this one type, handing it their text on each call. The parse path is shared
/// rather than forked, and neither wrapper — nor any binding built on them —
/// needs `unsafe` to keep a document alive alongside its reader.
#[derive(Debug)]
struct ReaderCore {
    /// Byte offset of the next line to read.
    pos: usize,
    /// 1-based number of the next line to read.
    line_no: usize,
    /// Look-ahead line pushed back by the block scanner.
    pending: Option<Line>,
    /// §11.2 — `OrphanBlockLine` diagnostics found while looking for the next
    /// record, which they are attached to.
    pending_diagnostics: Vec<Diagnostic>,
    in_block_comment: bool,
    field_lists: Vec<FieldList>,
    current: Option<usize>,
    record_index: usize,
    version: u32,
    done: bool,
    opts: SynxlOptions,
}

impl ReaderCore {
    /// Fresh state, before any input has been seen.
    fn empty(opts: SynxlOptions) -> Self {
        Self {
            pos: 0,
            line_no: 1,
            pending: None,
            pending_diagnostics: Vec::new(),
            in_block_comment: false,
            field_lists: Vec::new(),
            current: None,
            record_index: 0,
            version: 0,
            done: false,
            opts,
        }
    }

    /// Build the state and validate the prologue eagerly (§4.1).
    fn start(text: &str, opts: SynxlOptions) -> Result<Self, SynxlError> {
        let mut core = Self {
            // §3.1 — a leading U+FEFF is ignored. Skipping it by offset instead
            // of re-slicing keeps every later offset relative to the caller's
            // own text, which is what the owning reader indexes into.
            pos: if text.starts_with('\u{feff}') {
                '\u{feff}'.len_utf8()
            } else {
                0
            },
            line_no: 1,
            pending: None,
            pending_diagnostics: Vec::new(),
            in_block_comment: false,
            field_lists: Vec::new(),
            current: None,
            record_index: 0,
            version: 0,
            done: false,
            opts,
        };
        core.read_prologue(text)?;
        Ok(core)
    }

    /// Next physical line, honouring the block scanner's push-back.
    fn read_line(&mut self, text: &str) -> Option<Line> {
        if let Some(line) = self.pending.take() {
            return Some(line);
        }
        let bytes = text.as_bytes();
        if self.pos >= bytes.len() {
            return None;
        }
        let start = self.pos;
        let (mut end, next) = match memchr(b'\n', &bytes[start..]) {
            Some(rel) => (start + rel, start + rel + 1),
            None => (bytes.len(), bytes.len()),
        };
        // §3.2 — a CR immediately before LF is not part of the line.
        if end > start && bytes[end - 1] == b'\r' {
            end -= 1;
        }
        self.pos = next;
        let no = self.line_no;
        self.line_no += 1;
        Some(Line { start, end, no })
    }

    /// One iteration step: the body behind both readers' `Iterator::next`.
    fn next_item(&mut self, text: &str) -> Option<Result<SynxlRecord, SynxlError>> {
        if self.done {
            return None;
        }
        match self.next_record(text) {
            Ok(Some(rec)) => Some(Ok(rec)),
            Ok(None) => {
                self.done = true;
                None
            }
            Err(err) => {
                // §11.1 — a hard error ends the document.
                self.done = true;
                Some(Err(err))
            }
        }
    }

    /// §4.1 — does the prologue scan skip this line? Toggles `###` state.
    ///
    /// Shared by every line source: the prologue must be found the same way
    /// whether the document is a `&str` or an `io::BufRead`.
    fn prologue_skip(&mut self, trimmed: &str) -> bool {
        if trimmed.is_empty() {
            return true;
        }
        // `###` is matched before the `#` line-comment rule (§4.3).
        if trimmed == "###" {
            self.in_block_comment = !self.in_block_comment;
            return true;
        }
        if self.in_block_comment {
            return true;
        }
        trimmed.starts_with('#') || trimmed.starts_with("//")
    }

    /// The error raised when input ends before a prologue is found (§4.1).
    fn missing_prologue(last_line: usize) -> SynxlError {
        SynxlError::new(
            SynxlErrorKind::MissingPrologue,
            last_line.max(1),
            "document has no `!synxl <version>` prologue",
        )
    }

    /// §4.1 — the first non-empty, non-comment line MUST be the prologue.
    fn read_prologue(&mut self, text: &str) -> Result<(), SynxlError> {
        while let Some(line) = self.read_line(text) {
            let trimmed = line.raw(text).trim();
            if self.prologue_skip(trimmed) {
                continue;
            }
            self.version = parse_prologue(trimmed, line.no)?;
            return Ok(());
        }
        Err(Self::missing_prologue(self.line_no.saturating_sub(1)))
    }

    /// §11.2 — record an indented line that has no open record.
    fn note_orphan(&mut self, trimmed: &str, no: usize) {
        self.pending_diagnostics.push(Diagnostic {
            record_index: self.record_index,
            line: no,
            kind: DiagnosticKind::OrphanBlockLine,
            message: format!("indented line `{}` has no open record; discarded", elide(trimmed)),
        });
    }

    /// Decide what a non-empty line at indent 0 is (§4.3, §6).
    ///
    /// This is the whole structural vocabulary of the format in one place, so
    /// every line source classifies identically; only the byte plumbing around
    /// it differs.
    fn classify(&mut self, trimmed: &str, no: usize) -> Result<LineKind, SynxlError> {
        if trimmed == "###" {
            self.in_block_comment = !self.in_block_comment;
            return Ok(LineKind::Skip);
        }
        if self.in_block_comment {
            return Ok(LineKind::Skip);
        }

        // §4.3 — the `!` forms are matched before the comment rules.
        if trimmed.starts_with('!') {
            if let Some(rest) = trimmed.strip_prefix("!fields") {
                if rest.is_empty() || starts_with_wsp(rest) {
                    let list = parse_field_list(rest.trim(), trimmed, no)?;
                    self.push_field_list(list)?;
                    return Ok(LineKind::Skip);
                }
            }
            if let Some(rest) = trimmed.strip_prefix("!synxl") {
                if rest.is_empty() || starts_with_wsp(rest) {
                    // §4.1 — a repeated prologue is accepted and ignored when it
                    // declares the same version (shards are concatenable), and
                    // rejected when it does not.
                    parse_prologue(trimmed, no)?;
                    return Ok(LineKind::Skip);
                }
            }
            // §4.1 — anything else beginning with `!` at indent 0 is a hard
            // error. Ignoring it would let a typo (`!filds …`) leave the
            // previous field list in effect and mis-populate every subsequent
            // record without any signal.
            return Err(SynxlError::new(
                SynxlErrorKind::UnknownDirective,
                no,
                format!(
                    "`{}` is neither a prologue nor a field list; a record starting with `!` must quote it",
                    elide(trimmed)
                ),
            ));
        }
        if trimmed.starts_with('#') || trimmed.starts_with("//") {
            return Ok(LineKind::Skip);
        }

        // §6 — anything else at indent 0 is a record line. The SYNX §7
        // first-character filter deliberately does NOT apply here.
        Ok(LineKind::Record)
    }

    /// The field list in effect, or the §4.2 hard error.
    fn require_field_list(&self, no: usize) -> Result<usize, SynxlError> {
        self.current.ok_or_else(|| {
            SynxlError::new(
                SynxlErrorKind::NoFieldList,
                no,
                "record line with no `!fields` in effect",
            )
        })
    }

    /// Install a freshly parsed field list, enforcing §13's list cap.
    fn push_field_list(&mut self, list: FieldList) -> Result<(), SynxlError> {
        if self.field_lists.len() >= MAX_SYNXL_FIELD_LISTS {
            return Err(SynxlError::new(
                SynxlErrorKind::LimitExceeded,
                list.line,
                format!("more than {} field lists in one document", MAX_SYNXL_FIELD_LISTS),
            ));
        }
        self.field_lists.push(list);
        self.current = Some(self.field_lists.len() - 1);
        Ok(())
    }

    /// Advance to the next record, consuming structural lines on the way.
    fn next_record(&mut self, text: &str) -> Result<Option<SynxlRecord>, SynxlError> {
        loop {
            let line = match self.read_line(text) {
                Some(l) => l,
                None => return Ok(None),
            };
            let trimmed = line.raw(text).trim();
            if trimmed.is_empty() {
                continue;
            }
            // §4.3 — a `###` block comment ignores every line until the closing
            // marker, whatever its indent. Checked before the orphan rule
            // below: a line that the format says to ignore must not also be
            // reported as an orphan.
            if self.in_block_comment {
                if trimmed == "###" {
                    self.in_block_comment = false;
                }
                continue;
            }
            // §3.4 — indent > 0 belongs to the current record's block. Reaching
            // this loop means no record is open, so the line is orphaned: it is
            // discarded and reported against the *following* record (§11.2).
            if line.indent(text) > 0 {
                self.note_orphan(trimmed, line.no);
                continue;
            }
            if let LineKind::Skip = self.classify(trimmed, line.no)? {
                continue;
            }

            let fl_idx = self.require_field_list(line.no)?;

            // §9.1 — the block is the maximal run of following lines up to the
            // next non-empty line at indent 0. Empty lines do not terminate it
            // (§3.5).
            let mut block_start: Option<usize> = None;
            let mut block_end: Option<usize> = None;
            let mut block_first_no = 0usize;
            while let Some(next) = self.read_line(text) {
                if next.raw(text).trim().is_empty() {
                    continue;
                }
                if next.indent(text) == 0 {
                    self.pending = Some(next);
                    break;
                }
                if block_start.is_none() {
                    block_start = Some(next.start);
                    block_first_no = next.no;
                }
                block_end = Some(next.end);
            }
            // Block lines are contiguous in the source, so the whole block is
            // one slice — no per-line copying, and `|+` base-indent locking
            // still sees the original indentation (§9.3).
            let block_raw = match (block_start, block_end) {
                (Some(s), Some(e)) => &text[s..e],
                _ => "",
            };

            // §13 — truncate rather than fail. The record line is kept first:
            // it carries the inline fields, the more valuable half.
            let mut record_line = line.raw(text);
            let mut block_text = block_raw;
            let total = record_line.len().saturating_add(block_text.len());
            let mut truncated_total = None;
            if total > MAX_SYNXL_RECORD_BYTES {
                truncated_total = Some(total);
                if record_line.len() >= MAX_SYNXL_RECORD_BYTES {
                    record_line = truncate_utf8(record_line, MAX_SYNXL_RECORD_BYTES);
                    block_text = "";
                } else {
                    block_text =
                        truncate_utf8(block_text, MAX_SYNXL_RECORD_BYTES - record_line.len());
                }
            }

            return self
                .build(
                    fl_idx,
                    RecordFrame {
                        line: record_line,
                        line_no: line.no,
                        block: block_text,
                        block_first_no,
                        truncated_total,
                    },
                )
                .map(Some);
        }
    }

    /// Turn one framed record into a [`SynxlRecord`] (§7, §8, §9, §11.2).
    ///
    /// Framing — finding the record line and its block — belongs to the line
    /// source; everything the format defines happens here, once.
    fn build(&mut self, fl_idx: usize, frame: RecordFrame<'_>) -> Result<SynxlRecord, SynxlError> {
        let RecordFrame {
            line: record_line,
            line_no,
            block: block_text,
            block_first_no,
            truncated_total,
        } = frame;

        let index = self.record_index;
        self.record_index += 1;
        // Orphan lines physically precede the record they are attached to, so
        // they lead its diagnostic list (§11.2 orders the other kinds).
        let mut diagnostics: Vec<Diagnostic> = std::mem::take(&mut self.pending_diagnostics);
        if let Some(total) = truncated_total {
            diagnostics.push(Diagnostic {
                record_index: index,
                line: line_no,
                kind: DiagnosticKind::RecordTruncated,
                message: format!(
                    "record is {} bytes, truncated to the {} byte limit",
                    total, MAX_SYNXL_RECORD_BYTES
                ),
            });
        }

        // §9.3 — delegate the block to the SYNX parser *before* borrowing the
        // field list, so the borrow checker keeps `self` free for the read.
        let block_root = if block_text.trim().is_empty() {
            None
        } else {
            // §9.4 — directives are disabled inside the embedded parse, and
            // §9.5 — no `!active` mode means no metadata capture.
            let parsed = parser::parse_with(
                block_text,
                ParserOptions { directives: false, nondeterministic_hints: false },
            );
            // SYNX's own caps (multiline body bytes, indexed lines) apply
            // within a block, scoped to that block (§13). When one of them
            // drops content, saying nothing would make an accepted record
            // indistinguishable from a complete one — the exact failure §16.4
            // tells consumers to guard against.
            if parsed.truncated {
                diagnostics.push(Diagnostic {
                    record_index: index,
                    line: line_no,
                    kind: DiagnosticKind::RecordTruncated,
                    message: "block content exceeded a SYNX parser limit (§13) and was truncated"
                        .to_string(),
                });
            }
            match parsed.root {
                Value::Object(map) => Some(map),
                _ => None,
            }
        };

        let fl = &self.field_lists[fl_idx];
        let mut obj: Map = Map::with_capacity_and_hasher(fl.fields.len(), Default::default());

        // `trim_wsp`, not `trim`: §3.3 draws the line between structure and
        // content, and trimming *within* a record line takes only spaces and
        // horizontal tabs. A trailing U+00A0 is field content (§7.1 step 4),
        // so `;\u{a0}` is a two-part record, not the all-null form.
        if trim_wsp(record_line) == ";" {
            // §7.2 — the all-null record. Matched *before* the §7.1 split,
            // whose result would otherwise depend on the arity: two null parts
            // at arity 2, but a spurious `MissingFields` at arity 3. At arity 1
            // this form is the only representation an all-null record has, an
            // empty line being invisible (§3.5).
            for field in fl.fields.iter().filter(|f| !f.block) {
                obj.insert(field.name.clone(), Value::Null);
            }
        } else {
            // §7 — inline fields, positionally matched against non-block fields.
            let mut inline_fields = fl.fields.iter().filter(|f| !f.block);
            let parts = PartSplitter::new(record_line);
            let mut part_count = 0usize;
            for part in parts {
                part_count += 1;
                // §7.3 — surplus parts are discarded but still counted.
                if let Some(field) = inline_fields.next() {
                    let value = cast_part(field, part, index, line_no, &mut diagnostics);
                    obj.insert(field.name.clone(), value);
                }
            }
            let mut missing = 0usize;
            for field in inline_fields {
                obj.insert(field.name.clone(), Value::Null);
                missing += 1;
            }
            if missing > 0 {
                diagnostics.push(Diagnostic {
                    record_index: index,
                    line: line_no,
                    kind: DiagnosticKind::MissingFields,
                    message: format!(
                        "record has {} inline part(s), field list declares {}; {} trailing field(s) set to null",
                        part_count,
                        fl.arity(),
                        missing
                    ),
                });
            } else if part_count > fl.arity() {
                diagnostics.push(Diagnostic {
                    record_index: index,
                    line: line_no,
                    kind: DiagnosticKind::ExtraFields,
                    message: format!(
                        "record has {} inline part(s), field list declares {}; {} discarded",
                        part_count,
                        fl.arity(),
                        part_count - fl.arity()
                    ),
                });
            }
        }

        // §9.2 — a block field with no block value is null.
        for field in fl.fields.iter().filter(|f| f.block) {
            obj.insert(field.name.clone(), Value::Null);
        }

        // §11.2 — block diagnostics report the line *inside the block* that
        // carries the offending key, so the block's key/line map is built the
        // first time one is needed (never for a clean record).
        let mut key_lines: Option<HashMap<String, usize>> = None;

        // §9.3 — match block keys by exact name, visiting them in lexicographic
        // order so the diagnostic sequence is reproducible despite the HashMap.
        if let Some(map) = block_root {
            let mut entries: Vec<(String, Value)> = map.into_iter().collect();
            entries.sort_unstable_by(|a, b| a.0.cmp(&b.0));
            for (key, value) in entries {
                match fl.get(&key) {
                    Some(field) if field.block => {
                        obj.insert(field.name.clone(), value);
                    }
                    Some(_) => {
                        let at = key_lines
                            .get_or_insert_with(|| block_key_lines(block_text, block_first_no))
                            .get(key.as_str())
                            .copied()
                            .unwrap_or(line_no);
                        diagnostics.push(Diagnostic {
                            record_index: index,
                            line: at,
                            kind: DiagnosticKind::BlockFieldNotDeclared,
                            message: format!(
                                "block key `{}` matches a field that is not declared [block]; inline value kept",
                                key
                            ),
                        });
                    }
                    None => {
                        let at = key_lines
                            .get_or_insert_with(|| block_key_lines(block_text, block_first_no))
                            .get(key.as_str())
                            .copied()
                            .unwrap_or(line_no);
                        diagnostics.push(Diagnostic {
                            record_index: index,
                            line: at,
                            kind: DiagnosticKind::UnknownBlockKey,
                            message: format!("block key `{}` matches no declared field", key),
                        });
                    }
                }
            }
        }

        // §8.4 — validation is opt-in.
        if self.opts.validate {
            for field in fl.fields.iter() {
                if let Some(value) = obj.get(&field.name) {
                    if let Some(msg) = check_constraints(&field.name, value, &field.constraints) {
                        // §11.2 — the record line for an inline field, the
                        // offending block line for a block field.
                        let at = if field.block {
                            key_lines
                                .get_or_insert_with(|| block_key_lines(block_text, block_first_no))
                                .get(field.name.as_str())
                                .copied()
                                .unwrap_or(line_no)
                        } else {
                            line_no
                        };
                        diagnostics.push(Diagnostic {
                            record_index: index,
                            line: at,
                            kind: DiagnosticKind::ConstraintViolation,
                            message: msg,
                        });
                    }
                }
            }
        }

        Ok(SynxlRecord {
            index,
            line: line_no,
            field_list: fl_idx,
            value: Value::Object(obj),
            diagnostics,
        })
    }
}

/// Streaming record reader over borrowed text (§15.1).
///
/// Record boundaries are decidable from a single byte (§3.4), so records are
/// produced incrementally without materialising the document. The prologue is
/// validated eagerly by [`SynxlReader::new`]; every later hard error surfaces
/// as an `Err` item, after which iteration stops.
///
/// Use [`SynxlReaderOwned`] when the reader has to outlive the expression that
/// produced the text — an FFI wrapper, for instance.
///
/// ```rust
/// use synx_core::synxl::SynxlReader;
///
/// let src = "!synxl 1\n!fields a ; b\n1 ; 2\n3 ; 4\n";
/// let mut n = 0;
/// for rec in SynxlReader::new(src).unwrap() {
///     assert!(rec.unwrap().diagnostics.is_empty());
///     n += 1;
/// }
/// assert_eq!(n, 2);
/// ```
#[derive(Debug)]
pub struct SynxlReader<'a> {
    text: &'a str,
    core: ReaderCore,
}

impl<'a> SynxlReader<'a> {
    /// Open a reader, validating the prologue (§4.1).
    pub fn new(text: &'a str) -> Result<Self, SynxlError> {
        Self::with_options(text, SynxlOptions::default())
    }

    /// Open a reader with explicit options (§8.4).
    pub fn with_options(text: &'a str, opts: SynxlOptions) -> Result<Self, SynxlError> {
        Ok(Self { text, core: ReaderCore::start(text, opts)? })
    }

    /// Declared format version (§4.1).
    pub fn version(&self) -> u32 {
        self.core.version
    }

    /// Field lists seen so far, in declaration order.
    pub fn field_lists(&self) -> &[FieldList] {
        &self.core.field_lists
    }

    /// The field list currently in effect, if any (§4.2).
    pub fn field_list(&self) -> Option<&FieldList> {
        self.core.current.map(|i| &self.core.field_lists[i])
    }

    /// Consume the reader, keeping the field lists it collected.
    pub fn into_field_lists(self) -> Vec<FieldList> {
        self.core.field_lists
    }

    /// Diagnostics that were found after the last record and therefore had no
    /// record to attach to — `OrphanBlockLine` at end of input (§11.2). Empty
    /// until iteration finishes.
    pub fn trailing_diagnostics(&self) -> &[Diagnostic] {
        &self.core.pending_diagnostics
    }
}

impl Iterator for SynxlReader<'_> {
    type Item = Result<SynxlRecord, SynxlError>;

    fn next(&mut self) -> Option<Self::Item> {
        self.core.next_item(self.text)
    }
}

/// Streaming record reader that **owns** its document (§15.1).
///
/// Identical to [`SynxlReader`] in behaviour and code path — the two share one
/// state machine — but it carries the text itself, so it has no lifetime
/// parameter and can be stored in a struct, returned from a function, or
/// handed to an FFI object without the caller keeping the source alive by hand.
/// That is the shape language bindings need, and it removes the only reason
/// they would otherwise have had to reach for `unsafe`.
///
/// ```rust
/// use synx_core::synxl::SynxlReaderOwned;
///
/// fn open() -> SynxlReaderOwned {
///     // The `String` is moved into the reader; nothing outlives it.
///     SynxlReaderOwned::new(String::from("!synxl 1\n!fields a\n1\n2\n")).unwrap()
/// }
///
/// let records: Vec<_> = open().map(|r| r.unwrap()).collect();
/// assert_eq!(records.len(), 2);
/// ```
#[derive(Debug)]
pub struct SynxlReaderOwned {
    text: String,
    core: ReaderCore,
}

impl SynxlReaderOwned {
    /// Open a reader over an owned document, validating the prologue (§4.1).
    pub fn new(text: String) -> Result<Self, SynxlError> {
        Self::with_options(text, SynxlOptions::default())
    }

    /// Open an owning reader with explicit options (§8.4).
    pub fn with_options(text: String, opts: SynxlOptions) -> Result<Self, SynxlError> {
        let core = ReaderCore::start(&text, opts)?;
        Ok(Self { text, core })
    }

    /// Declared format version (§4.1).
    pub fn version(&self) -> u32 {
        self.core.version
    }

    /// Field lists seen so far, in declaration order.
    pub fn field_lists(&self) -> &[FieldList] {
        &self.core.field_lists
    }

    /// The field list currently in effect, if any (§4.2).
    pub fn field_list(&self) -> Option<&FieldList> {
        self.core.current.map(|i| &self.core.field_lists[i])
    }

    /// Consume the reader, keeping the field lists it collected.
    pub fn into_field_lists(self) -> Vec<FieldList> {
        self.core.field_lists
    }

    /// Diagnostics recorded after the last record (§11.2). See
    /// [`SynxlReader::trailing_diagnostics`].
    pub fn trailing_diagnostics(&self) -> &[Diagnostic] {
        &self.core.pending_diagnostics
    }

    /// The document being read.
    pub fn text(&self) -> &str {
        &self.text
    }

    /// Consume the reader and give the document back.
    pub fn into_text(self) -> String {
        self.text
    }
}

impl Iterator for SynxlReaderOwned {
    type Item = Result<SynxlRecord, SynxlError>;

    fn next(&mut self) -> Option<Self::Item> {
        self.core.next_item(&self.text)
    }
}

// ─── §15.1 Streaming from `io::BufRead` ──────────────────────

/// What can go wrong while streaming from an [`io::BufRead`].
///
/// The two arms are kept apart deliberately: a [`SynxlError`] says the document
/// is malformed and is the same verdict every conforming implementation must
/// reach, while an [`io::Error`] says nothing about the document at all — the
/// disk, socket, or pipe failed. Folding the second into the first would make
/// a transient network hiccup indistinguishable from a spec violation.
#[derive(Debug)]
pub enum SynxlStreamError {
    /// A §11.1 hard error in the document.
    Format(SynxlError),
    /// The underlying reader failed, or produced bytes that are not UTF-8 (§3.1).
    Io(std::io::Error),
}

impl SynxlStreamError {
    /// The format error, if this is one.
    pub fn as_format(&self) -> Option<&SynxlError> {
        match self {
            SynxlStreamError::Format(e) => Some(e),
            SynxlStreamError::Io(_) => None,
        }
    }

    /// The I/O error, if this is one.
    pub fn as_io(&self) -> Option<&std::io::Error> {
        match self {
            SynxlStreamError::Io(e) => Some(e),
            SynxlStreamError::Format(_) => None,
        }
    }
}

impl fmt::Display for SynxlStreamError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            SynxlStreamError::Format(e) => write!(f, "{}", e),
            SynxlStreamError::Io(e) => write!(f, "I/O error while reading SYNXL: {}", e),
        }
    }
}

impl std::error::Error for SynxlStreamError {
    fn source(&self) -> Option<&(dyn std::error::Error + 'static)> {
        match self {
            SynxlStreamError::Format(e) => Some(e),
            SynxlStreamError::Io(e) => Some(e),
        }
    }
}

impl From<SynxlError> for SynxlStreamError {
    fn from(e: SynxlError) -> Self {
        SynxlStreamError::Format(e)
    }
}

impl From<std::io::Error> for SynxlStreamError {
    fn from(e: std::io::Error) -> Self {
        SynxlStreamError::Io(e)
    }
}

/// Streaming record reader over an [`io::BufRead`] — the reader §15.1 asks for.
///
/// [`SynxlReader`] and [`SynxlReaderOwned`] stream *records* out of a document
/// that is already in memory; this one streams the *document* too. §13
/// deliberately removed the whole-file byte cap ("datasets are routinely
/// gigabytes"), which only means something if a reader never has to hold the
/// file, and §3.4 made record boundaries decidable from a single byte precisely
/// so that buffering one record is enough.
///
/// Live memory is therefore one record — its line plus its block — and
/// `MAX_SYNXL_RECORD_BYTES` (§13) is the real bound on it: an oversized record
/// is cut at the same byte offset the in-memory readers cut it at, reported
/// with the same `RecordTruncated` diagnostic, and the rest of the document
/// keeps parsing.
///
/// Parsing is the same code as the other two readers; only the framing — how
/// bytes become a record line and a block — differs.
///
/// ```rust
/// use std::io::Cursor;
/// use synx_core::synxl::SynxlStreamReader;
///
/// let src = Cursor::new("!synxl 1\n!fields a ; b\n1 ; 2\n3 ; 4\n");
/// let mut n = 0;
/// for rec in SynxlStreamReader::new(src).unwrap() {
///     assert!(rec.unwrap().diagnostics.is_empty());
///     n += 1;
/// }
/// assert_eq!(n, 2);
/// ```
#[derive(Debug)]
pub struct SynxlStreamReader<R: std::io::BufRead> {
    inner: R,
    core: ReaderCore,
    /// Byte scratch for the line being read.
    scratch: Vec<u8>,
    /// The current line, `CR`/`LF` excluded.
    cur: String,
    /// 1-based number of `cur`.
    cur_no: usize,
    /// Bytes the §13 cap dropped from `cur`.
    cur_dropped: usize,
    /// The indent-0 line that ended the previous record's block, pushed back.
    lookahead: Option<(String, usize, usize)>,
    /// 1-based number of the last line read from `inner`.
    line_no: usize,
    /// The record being assembled (§13 bounds both buffers).
    record: String,
    block: String,
    /// Blank lines seen inside a block, held back until content follows so a
    /// trailing run of them stays out of the block (§9.1).
    deferred: String,
    /// Bytes of such lines that no longer fit the record and were not kept.
    deferred_dropped: usize,
    done: bool,
}

impl<R: std::io::BufRead> SynxlStreamReader<R> {
    /// Open a streaming reader, validating the prologue (§4.1).
    pub fn new(inner: R) -> Result<Self, SynxlStreamError> {
        Self::with_options(inner, SynxlOptions::default())
    }

    /// Open a streaming reader with explicit options (§8.4).
    pub fn with_options(inner: R, opts: SynxlOptions) -> Result<Self, SynxlStreamError> {
        let mut reader = Self {
            inner,
            core: ReaderCore::empty(opts),
            scratch: Vec::with_capacity(256),
            cur: String::with_capacity(256),
            cur_no: 0,
            cur_dropped: 0,
            lookahead: None,
            line_no: 0,
            record: String::new(),
            block: String::new(),
            deferred: String::new(),
            deferred_dropped: 0,
            done: false,
        };
        reader.read_prologue()?;
        Ok(reader)
    }

    /// Declared format version (§4.1).
    pub fn version(&self) -> u32 {
        self.core.version
    }

    /// Field lists seen so far, in declaration order.
    pub fn field_lists(&self) -> &[FieldList] {
        &self.core.field_lists
    }

    /// The field list currently in effect, if any (§4.2).
    pub fn field_list(&self) -> Option<&FieldList> {
        self.core.current.map(|i| &self.core.field_lists[i])
    }

    /// Consume the reader, keeping the field lists it collected.
    pub fn into_field_lists(self) -> Vec<FieldList> {
        self.core.field_lists
    }

    /// Diagnostics recorded after the last record (§11.2). See
    /// [`SynxlReader::trailing_diagnostics`].
    pub fn trailing_diagnostics(&self) -> &[Diagnostic] {
        &self.core.pending_diagnostics
    }

    /// Consume the reader and give the underlying source back.
    pub fn into_inner(self) -> R {
        self.inner
    }

    /// Advance `cur` to the next line. `Ok(false)` at end of input.
    fn advance(&mut self) -> Result<bool, SynxlStreamError> {
        if let Some((text, no, dropped)) = self.lookahead.take() {
            self.cur = text;
            self.cur_no = no;
            self.cur_dropped = dropped;
            return Ok(true);
        }
        let dropped =
            match read_capped_line(&mut self.inner, &mut self.scratch, MAX_SYNXL_RECORD_BYTES)? {
                Some(d) => d,
                None => return Ok(false),
            };
        // §13 — a cut must land on a valid UTF-8 boundary; the cap can only
        // have split a scalar, so at most three bytes come back off.
        if dropped > 0 {
            for _ in 0..3 {
                if std::str::from_utf8(&self.scratch).is_ok() {
                    break;
                }
                self.scratch.pop();
            }
        }
        let text = std::str::from_utf8(&self.scratch).map_err(|e| {
            std::io::Error::new(
                std::io::ErrorKind::InvalidData,
                format!("line {} is not valid UTF-8 (§3.1): {}", self.line_no + 1, e),
            )
        })?;
        self.cur.clear();
        // §3.1 — a byte order mark at the start of input is ignored.
        self.cur.push_str(if self.line_no == 0 {
            text.strip_prefix('\u{feff}').unwrap_or(text)
        } else {
            text
        });
        self.line_no += 1;
        self.cur_no = self.line_no;
        self.cur_dropped = dropped;
        Ok(true)
    }

    /// Push the current line back so the next `advance` returns it again.
    fn push_back(&mut self) {
        self.lookahead = Some((std::mem::take(&mut self.cur), self.cur_no, self.cur_dropped));
    }

    /// §4.1 — the first non-empty, non-comment line MUST be the prologue.
    fn read_prologue(&mut self) -> Result<(), SynxlStreamError> {
        loop {
            if !self.advance()? {
                return Err(ReaderCore::missing_prologue(self.line_no).into());
            }
            let trimmed = self.cur.trim();
            if self.core.prologue_skip(trimmed) {
                continue;
            }
            self.core.version = parse_prologue(trimmed, self.cur_no)?;
            return Ok(());
        }
    }

    /// Advance to the next record, framing it into `record` / `block`.
    fn next_record(&mut self) -> Result<Option<SynxlRecord>, SynxlStreamError> {
        loop {
            if !self.advance()? {
                return Ok(None);
            }
            let trimmed = self.cur.trim();
            if trimmed.is_empty() {
                continue;
            }
            // §4.3 — a `###` block comment ignores every line until the closing
            // marker, indent included; an ignored line is not an orphan.
            if self.core.in_block_comment {
                if trimmed == "###" {
                    self.core.in_block_comment = false;
                }
                continue;
            }
            // §3.4 — indent > 0 with no record open is an orphan (§11.2).
            if self.cur.len() - self.cur.trim_start().len() > 0 {
                let no = self.cur_no;
                self.core.note_orphan(trimmed, no);
                continue;
            }
            if let LineKind::Skip = self.core.classify(trimmed, self.cur_no)? {
                continue;
            }

            let record_no = self.cur_no;
            let fl_idx = self.core.require_field_list(record_no)?;
            self.record.clear();
            self.record.push_str(&self.cur);
            // §13 — the budget is the record line plus its block, and the line
            // is kept first: it carries the inline fields.
            let mut total = self.record.len() + self.cur_dropped;
            self.block.clear();
            self.deferred.clear();
            self.deferred_dropped = 0;
            let mut block_first_no = 0usize;

            // §9.1 — the block runs to the next non-empty line at indent 0.
            loop {
                if !self.advance()? {
                    break;
                }
                if self.cur.trim().is_empty() {
                    // §3.5 — blank lines never terminate a block, but a
                    // trailing run of them is not part of it either, so they
                    // wait here until content proves they were interior.
                    // safety: held only while they still fit the record. A
                    // block followed by an endless run of whitespace lines
                    // grew this buffer without bound — in the reader whose
                    // purpose is bounded memory.
                    if !self.block.is_empty() {
                        let add = 1 + self.cur.len();
                        let held = self.record.len() + self.block.len() + self.deferred.len();
                        if self.deferred_dropped == 0 && held + add <= MAX_SYNXL_RECORD_BYTES {
                            self.deferred.push('\n');
                            self.deferred.push_str(&self.cur);
                        } else {
                            self.deferred_dropped += add + self.cur_dropped;
                        }
                    }
                    continue;
                }
                if self.cur.len() - self.cur.trim_start().len() == 0 {
                    self.push_back();
                    break;
                }
                if block_first_no == 0 {
                    block_first_no = self.cur_no;
                }
                let sep = usize::from(!self.block.is_empty());
                total += self.deferred.len() + self.deferred_dropped + sep + self.cur.len() + self.cur_dropped;
                // Cut where the in-memory readers cut: the record line and the
                // block, blank lines inside it included, share one budget.
                let room = MAX_SYNXL_RECORD_BYTES.saturating_sub(self.record.len() + self.block.len());
                if self.deferred_dropped == 0 && room > self.deferred.len() + sep {
                    let budget = room - self.deferred.len() - sep;
                    self.block.push_str(&self.deferred);
                    if sep == 1 {
                        self.block.push('\n');
                    }
                    let piece_len = truncate_utf8(&self.cur, budget).len();
                    self.block.push_str(&self.cur[..piece_len]);
                }
                self.deferred.clear();
                self.deferred_dropped = 0;
            }

            let truncated_total = if total > MAX_SYNXL_RECORD_BYTES { Some(total) } else { None };
            let frame = RecordFrame {
                line: &self.record,
                line_no: record_no,
                block: &self.block,
                block_first_no,
                truncated_total,
            };
            return self.core.build(fl_idx, frame).map(Some).map_err(Into::into);
        }
    }
}

impl<R: std::io::BufRead> Iterator for SynxlStreamReader<R> {
    type Item = Result<SynxlRecord, SynxlStreamError>;

    fn next(&mut self) -> Option<Self::Item> {
        if self.done {
            return None;
        }
        match self.next_record() {
            Ok(Some(rec)) => Some(Ok(rec)),
            Ok(None) => {
                self.done = true;
                None
            }
            Err(err) => {
                // §11.1 — a hard error ends the document; an I/O failure means
                // there is nothing left to read from either.
                self.done = true;
                Some(Err(err))
            }
        }
    }
}

/// Read one line into `out`, keeping at most `cap` bytes of it.
///
/// The trailing `LF` and a `CR` before it are not stored (§3.2). Returns the
/// number of bytes dropped by the cap, or `None` at end of input — which is
/// what bounds live memory when a hostile document has no newline in it.
fn read_capped_line<R: std::io::BufRead>(
    reader: &mut R,
    out: &mut Vec<u8>,
    cap: usize,
) -> std::io::Result<Option<usize>> {
    out.clear();
    let mut dropped = 0usize;
    let mut saw_any = false;
    loop {
        let (consumed, done) = {
            let available = match reader.fill_buf() {
                Ok(b) => b,
                Err(ref e) if e.kind() == std::io::ErrorKind::Interrupted => continue,
                Err(e) => return Err(e),
            };
            if available.is_empty() {
                break;
            }
            saw_any = true;
            match memchr(b'\n', available) {
                Some(i) => {
                    push_capped(out, &available[..i], cap, &mut dropped);
                    (i + 1, true)
                }
                None => {
                    let len = available.len();
                    push_capped(out, available, cap, &mut dropped);
                    (len, false)
                }
            }
        };
        reader.consume(consumed);
        if done {
            break;
        }
    }
    if !saw_any {
        return Ok(None);
    }
    if out.last() == Some(&b'\r') {
        out.pop();
    }
    Ok(Some(dropped))
}

fn push_capped(out: &mut Vec<u8>, chunk: &[u8], cap: usize, dropped: &mut usize) {
    let room = cap.saturating_sub(out.len());
    let take = room.min(chunk.len());
    out.extend_from_slice(&chunk[..take]);
    *dropped += chunk.len() - take;
}

// ─── Whole-document parse ────────────────────────────────────

/// Parse a whole SYNXL document (§4–§10).
///
/// Hard errors (§11.1) are returned as `Err`; recoverable observations live in
/// [`SynxlDocument::diagnostics`] (§11.2).
pub fn parse_lines(text: &str) -> Result<SynxlDocument, SynxlError> {
    parse_lines_with(text, &SynxlOptions::default())
}

/// [`parse_lines`] with explicit options (§8.4).
pub fn parse_lines_with(text: &str, opts: &SynxlOptions) -> Result<SynxlDocument, SynxlError> {
    let mut reader = SynxlReader::with_options(text, opts.clone())?;
    let mut records = Vec::new();
    let mut record_field_lists = Vec::new();
    let mut record_lines = Vec::new();
    let mut diagnostics = Vec::new();

    loop {
        let item = match reader.next() {
            Some(item) => item,
            None => break,
        };
        let mut rec = item?;
        // §13 — the record cap applies to the in-memory parse only.
        if records.len() >= MAX_SYNXL_RECORDS {
            return Err(SynxlError::new(
                SynxlErrorKind::LimitExceeded,
                rec.line,
                format!("more than {} records in an in-memory parse", MAX_SYNXL_RECORDS),
            ));
        }
        records.push(rec.value);
        record_field_lists.push(rec.field_list);
        record_lines.push(rec.line);
        diagnostics.append(&mut rec.diagnostics);
    }

    // §11.2 — orphan lines after the last record have no record to attach to,
    // but must still be reported.
    diagnostics.extend_from_slice(reader.trailing_diagnostics());

    let version = reader.version();
    Ok(SynxlDocument {
        version,
        records,
        field_lists: reader.into_field_lists(),
        record_field_lists,
        record_lines,
        diagnostics,
    })
}

/// Map each top-level block key to the 1-based source line that declares it.
///
/// §11.2 requires `UnknownBlockKey` / `BlockFieldNotDeclared` to report the
/// line inside the block. The SYNX parser itself records which line put each
/// key at the root, so stack repair, list items and multiline bodies are
/// decided exactly as in the parse. It only runs when a diagnostic is emitted.
///
/// spec: until 3.8.0 a "running minimum indent" stood in for the parser: a
/// deeper line after a key with a value (`7 x` / `<NBSP>name zz`), which the
/// parser lifts to the root, fell back to the record line.
fn block_key_lines(block: &str, first_line_no: usize) -> HashMap<String, usize> {
    let mut map = parser::root_key_lines(block, ParserOptions { directives: false, nondeterministic_hints: false });
    for line in map.values_mut() {
        *line += first_line_no;
    }
    map
}

// ─── §4.1 Prologue ───────────────────────────────────────────

fn parse_prologue(trimmed: &str, line: usize) -> Result<u32, SynxlError> {
    let rest = match trimmed.strip_prefix("!synxl") {
        Some(r) if starts_with_wsp(r) => r,
        _ => {
            return Err(SynxlError::new(
                SynxlErrorKind::MissingPrologue,
                line,
                format!("expected `!synxl <version>`, found `{}`", elide(trimmed)),
            ))
        }
    };
    let version = rest.trim();
    // The grammar is `"!synxl" 1*WSP version LF` — nothing may follow.
    if version.is_empty() || !version.bytes().all(|b| b.is_ascii_digit()) {
        return Err(SynxlError::new(
            SynxlErrorKind::MissingPrologue,
            line,
            format!("prologue version must be a decimal integer, found `{}`", elide(version)),
        ));
    }
    match version.parse::<u32>() {
        Ok(v) if v == SYNXL_VERSION => Ok(v),
        _ => Err(SynxlError::new(
            SynxlErrorKind::UnsupportedVersion,
            line,
            format!("SYNXL version `{}` is not supported (this build implements {})", version, SYNXL_VERSION),
        )),
    }
}

// ─── §5 Field-list parsing ───────────────────────────────────

/// Parse the text following `!fields` into a [`FieldList`] (§5).
///
/// `source` is the whole `!fields` line, kept verbatim for tools that re-emit
/// it (see [`FieldList::source`]).
fn parse_field_list(rest: &str, source: &str, line: usize) -> Result<FieldList, SynxlError> {
    if rest.is_empty() {
        return Err(SynxlError::new(
            SynxlErrorKind::MalformedFieldList,
            line,
            "`!fields` declares no fields",
        ));
    }

    let mut fields: Vec<FieldDecl> = Vec::new();
    // perf: 300 lists of 4 096 fields spent 2.8 s comparing every name with
    // every name before it.
    let mut seen: HashSet<String> = HashSet::new();
    for decl in rest.split(';') {
        let decl = decl.trim();
        if decl.is_empty() {
            return Err(SynxlError::new(
                SynxlErrorKind::MalformedFieldList,
                line,
                "empty field declaration",
            ));
        }
        if fields.len() >= MAX_SYNXL_FIELDS {
            return Err(SynxlError::new(
                SynxlErrorKind::LimitExceeded,
                line,
                format!("more than {} fields in one field list", MAX_SYNXL_FIELDS),
            ));
        }
        let field = parse_field_decl(decl, line)?;
        // §5.1 — duplicates are rejected rather than resolved.
        if !seen.insert(field.name.clone()) {
            return Err(SynxlError::new(
                SynxlErrorKind::DuplicateField,
                line,
                format!("duplicate field name `{}`", field.name),
            ));
        }
        fields.push(field);
    }

    let list = FieldList::new(fields);
    // §5.3.4 — a zero-arity field list has no representation: its record line
    // would be empty, and §3.5 makes empty lines invisible, so records would
    // have no detectable boundary.
    if list.arity() == 0 {
        return Err(SynxlError::new(
            SynxlErrorKind::ZeroArity,
            line,
            "field list has arity 0 — every field is declared [block]; at least one inline field is required",
        ));
    }
    let mut list = list;
    list.line = line;
    list.source = source.to_string();
    Ok(list)
}

/// `name [ "(" type ")" ] [ "[" constraints "]" ]` (§5).
fn parse_field_decl(decl: &str, line: usize) -> Result<FieldDecl, SynxlError> {
    let bytes = decl.as_bytes();
    let len = bytes.len();

    // §5.1 — the name runs until `[`, `(`, `:`, or whitespace.
    let mut pos = 0usize;
    while pos < len {
        let ch = bytes[pos];
        if ch == b' ' || ch == b'\t' || ch == b'[' || ch == b'(' || ch == b':' {
            break;
        }
        pos += 1;
    }
    let name = &decl[..pos];
    if name.is_empty() {
        return Err(SynxlError::new(
            SynxlErrorKind::MalformedFieldList,
            line,
            format!("field declaration `{}` has no name", elide(decl)),
        ));
    }
    if name.len() > MAX_SYNXL_FIELD_NAME_BYTES {
        return Err(SynxlError::new(
            SynxlErrorKind::LimitExceeded,
            line,
            format!(
                "field name is {} bytes, limit is {}",
                name.len(),
                MAX_SYNXL_FIELD_NAME_BYTES
            ),
        ));
    }

    // Optional `(type)`.
    let mut type_hint = None;
    if pos < len && bytes[pos] == b'(' {
        let start = pos + 1;
        match decl[start..].find(')') {
            Some(rel) => {
                type_hint = Some(decl[start..start + rel].trim().to_string());
                pos = start + rel + 1;
            }
            None => {
                return Err(SynxlError::new(
                    SynxlErrorKind::MalformedFieldList,
                    line,
                    format!("unterminated `(` in field declaration `{}`", elide(decl)),
                ))
            }
        }
    }

    // Optional `[constraints]` — balanced scan, so `pattern:^[A-Z]$` survives.
    let mut constraints = Constraints::default();
    let mut block = false;
    if pos < len && bytes[pos] == b'[' {
        let cstart = pos + 1;
        let mut depth = 1usize;
        let mut scan = cstart;
        while scan < len {
            match bytes[scan] {
                b'[' => depth += 1,
                b']' => {
                    depth -= 1;
                    if depth == 0 {
                        break;
                    }
                }
                _ => {}
            }
            scan += 1;
        }
        if depth != 0 {
            return Err(SynxlError::new(
                SynxlErrorKind::MalformedFieldList,
                line,
                format!("unterminated `[` in field declaration `{}`", elide(decl)),
            ));
        }
        let raw = &decl[cstart..scan];
        // §5.2 — reuse the SYNX constraint parser verbatim.
        constraints = parser::parse_constraints(raw);
        // §5.3 — `block` is SYNXL-only, so the SYNX parser drops it as an
        // unrecognised bare flag; pick it up here.
        block = raw
            .split(',')
            .map(|p| p.trim())
            .any(|p| p == "block");
        pos = scan + 1;
    }

    // Nothing but whitespace may follow.
    let tail = decl[pos..].trim();
    if !tail.is_empty() {
        // §5.2 — marker chains are reserved for a future version.
        if tail.starts_with(':') {
            return Err(SynxlError::new(
                SynxlErrorKind::MarkerChain,
                line,
                format!("marker chain `{}` is not allowed in a field declaration", elide(tail)),
            ));
        }
        return Err(SynxlError::new(
            SynxlErrorKind::MalformedFieldList,
            line,
            format!("trailing `{}` in field declaration `{}`", elide(tail), elide(decl)),
        ));
    }

    // §8.3 — a dataset whose parse result varies between reads is not
    // interchangeable, so the non-deterministic hints are rejected outright.
    for hint in [type_hint.as_deref(), constraints.type_name.as_deref()]
        .into_iter()
        .flatten()
    {
        if is_non_deterministic_hint(hint) {
            return Err(SynxlError::new(
                SynxlErrorKind::NonDeterministicHint,
                line,
                format!("non-deterministic type hint `{}` on field `{}`", hint, name),
            ));
        }
    }

    // §5.3.2 — the shape of a block value comes from the embedded document.
    if block && (type_hint.is_some() || constraints.type_name.is_some()) {
        return Err(SynxlError::new(
            SynxlErrorKind::BlockWithType,
            line,
            format!("field `{}` combines `block` with a type", name),
        ));
    }

    Ok(FieldDecl {
        name: name.to_string(),
        type_hint,
        constraints,
        block,
    })
}

fn is_non_deterministic_hint(hint: &str) -> bool {
    matches!(hint, "random" | "random:int" | "random:float" | "random:bool")
}

// ─── §7.1 Record-line splitting ──────────────────────────────

/// One inline part: the text plus whether it came from a quoted run (§7.4).
#[derive(Debug, Clone, Copy, PartialEq)]
struct Part<'a> {
    text: &'a str,
    quoted: bool,
}

/// Splits a record line on `;` while recognising quotes in the same pass (§7.1).
///
/// The algorithm is normative and reproduced literally: skip horizontal
/// whitespace, try a quoted run, and fall back to an unquoted part on any
/// failure — no opening quote, no matching close, or garbage after the close.
struct PartSplitter<'a> {
    s: &'a str,
    b: &'a [u8],
    pos: usize,
    finished: bool,
}

impl<'a> PartSplitter<'a> {
    fn new(s: &'a str) -> Self {
        Self { s, b: s.as_bytes(), pos: 0, finished: false }
    }
}

impl<'a> Iterator for PartSplitter<'a> {
    type Item = Part<'a>;

    fn next(&mut self) -> Option<Part<'a>> {
        if self.finished {
            return None;
        }
        let len = self.b.len();
        let mut i = self.pos;

        // 1. Skip spaces and horizontal tabs.
        while i < len && (self.b[i] == b' ' || self.b[i] == b'\t') {
            i += 1;
        }

        // 2. Quoted candidate.
        if i < len && (self.b[i] == b'"' || self.b[i] == b'\'') {
            let quote = self.b[i];
            if let Some(rel) = memchr(quote, &self.b[i + 1..]) {
                let close = i + 1 + rel;
                let mut j = close + 1;
                while j < len && (self.b[j] == b' ' || self.b[j] == b'\t') {
                    j += 1;
                }
                if j >= len || self.b[j] == b';' {
                    // §7.4 — the value is the text strictly between the quotes,
                    // untrimmed and uninterpreted.
                    let part = Part { text: &self.s[i + 1..close], quoted: true };
                    if j >= len {
                        self.finished = true;
                        self.pos = len;
                    } else {
                        self.pos = j + 1;
                    }
                    return Some(part);
                }
            }
        }

        // 3. Unquoted: up to the next `;` or end of line; quotes inside are
        //    ordinary content. 4. Trimmed of leading/trailing space and tab.
        let end = match memchr(b';', &self.b[i..]) {
            Some(rel) => i + rel,
            None => len,
        };
        let text = trim_wsp(&self.s[i..end]);
        if end >= len {
            self.finished = true;
            self.pos = len;
        } else {
            self.pos = end + 1;
        }
        Some(Part { text, quoted: false })
    }
}

// ─── §8 Casting ──────────────────────────────────────────────

/// Cast one inline part for `field`, recording a diagnostic on failure.
fn cast_part(
    field: &FieldDecl,
    part: Part<'_>,
    record_index: usize,
    line: usize,
    diagnostics: &mut Vec<Diagnostic>,
) -> Value {
    // §7.4 — a quoted part is literal inner text: no casting at all.
    if part.quoted {
        return Value::String(part.text.to_string());
    }
    // §7.2 — an empty unquoted part is null, not an empty string.
    if part.text.is_empty() {
        return Value::Null;
    }
    match field.type_name() {
        // §8.2 — typed casting; a failure nulls the cell but keeps the row.
        Some(hint) => match cast_typed_checked(part.text, hint) {
            Some(v) => v,
            None => {
                diagnostics.push(Diagnostic {
                    record_index,
                    line,
                    kind: DiagnosticKind::CastFailed,
                    message: format!(
                        "field `{}`: `{}` is not a valid {}",
                        field.name,
                        elide(part.text),
                        hint
                    ),
                });
                Value::Null
            }
        },
        // §8.1 — automatic casting.
        None => cast_inline(part.text),
    }
}

/// SYNX §8.3 automatic casting minus quote stripping (§8.1 + §7.1 step 3).
///
/// A part that survived §7.1 as *unquoted* keeps its quote characters as
/// ordinary content, so SYNX's "surrounded by quotes → literal inner text"
/// step must not run a second time; otherwise `"a"b"` would silently lose two
/// characters and break the §14.1 round-trip.
fn cast_inline(raw: &str) -> Value {
    if is_quote_wrapped(raw) {
        return Value::String(raw.to_string());
    }
    parser::cast(raw)
}

/// SYNX §8.3 typed casting with explicit failure (§8.2).
fn cast_typed_checked(raw: &str, hint: &str) -> Option<Value> {
    match hint {
        "int" => raw.parse::<i64>().ok().map(Value::Int),
        // Non-finite floats have no JSON form, so they count as failures
        // rather than becoming a `null` with no diagnostic attached.
        "float" => raw.parse::<f64>().ok().filter(|f| f.is_finite()).map(Value::Float),
        "bool" => match raw {
            "true" => Some(Value::Bool(true)),
            "false" => Some(Value::Bool(false)),
            _ => None,
        },
        "string" => Some(Value::String(raw.to_string())),
        // SYNX §8.3: an unknown hint falls back to automatic casting, which
        // cannot fail.
        _ => Some(cast_inline(raw)),
    }
}

// ─── §8.4 Validation (opt-in) ────────────────────────────────

/// Mirror of the engine's constraint enforcement, reported instead of applied.
fn check_constraints(key: &str, value: &Value, c: &Constraints) -> Option<String> {
    if c.required {
        let empty = matches!(value, Value::Null)
            || matches!(value, Value::String(s) if s.is_empty());
        if empty {
            return Some(format!("`{}` is required", key));
        }
    }
    // An unset optional field is not checked any further.
    if matches!(value, Value::Null) {
        return None;
    }

    if let Some(ref type_name) = c.type_name {
        let ok = match type_name.as_str() {
            "int" => matches!(value, Value::Int(_)),
            "float" => matches!(value, Value::Float(_) | Value::Int(_)),
            "bool" => matches!(value, Value::Bool(_)),
            "string" => matches!(value, Value::String(_)),
            _ => true,
        };
        if !ok {
            return Some(format!("`{}` expected type `{}`", key, type_name));
        }
    }

    if let Some(ref enum_values) = c.enum_values {
        let as_str = match value {
            Value::String(s) => s.clone(),
            Value::Int(n) => n.to_string(),
            Value::Float(f) => f.to_string(),
            Value::Bool(b) => b.to_string(),
            _ => String::new(),
        };
        if !enum_values.contains(&as_str) {
            return Some(format!("`{}` must be one of [{}]", key, enum_values.join("|")));
        }
    }

    // Numbers compare by value, strings by length — same rule as the engine,
    // which counts Unicode scalar values. This counted UTF-8 bytes, so a
    // three-letter `мир` failed `[max:4]` here and passed in TypeScript.
    let num = match value {
        Value::Int(n) => Some(*n as f64),
        Value::Float(f) => Some(*f),
        Value::String(s) if c.min.is_some() || c.max.is_some() => Some(s.chars().count() as f64),
        _ => None,
    };
    if let Some(n) = num {
        if let Some(min) = c.min {
            if n < min {
                return Some(format!("`{}` value {} is below min {}", key, n, min));
            }
        }
        if let Some(max) = c.max {
            if n > max {
                return Some(format!("`{}` value {} exceeds max {}", key, n, max));
            }
        }
    }

    if let Some(ref pattern) = c.pattern {
        if pattern.len() <= 256 {
            if let Value::String(ref s) = value {
                // An invalid or backtracking-prone regex is skipped silently,
                // matching the engine and the TypeScript reader.
                // perf: compiled once per pattern, not once per cell.
                if crate::engine::pattern_rejects(pattern, s) {
                    return Some(format!("`{}` does not match pattern /{}/", key, pattern));
                }
            }
        }
    }

    None
}

// ─── §14 Writer ──────────────────────────────────────────────

/// Serialize a document, emitting a `!fields` line per run of records that
/// share a field list (§14, §4.2).
///
/// Fails with [`SynxlErrorKind::Unwritable`] when a value has no SYNXL
/// rendering (§14.3). That cannot happen for a document obtained by parsing —
/// §14.1 guarantees the round trip — so only a programmatically built value
/// can trigger it.
pub fn write_document(doc: &SynxlDocument) -> Result<String, SynxlError> {
    let mut out = String::with_capacity(doc.records.len() * 64 + 64);
    out.push_str("!synxl 1\n");

    if doc.records.is_empty() {
        // §4.2 — a document still declares its schema even with no rows.
        if let Some(fl) = doc.field_lists.first() {
            write_group(&mut out, fl.fields(), &[])?;
        }
        return Ok(out);
    }

    let mut start = 0usize;
    while start < doc.records.len() {
        let fl_idx = doc.record_field_lists.get(start).copied().unwrap_or(0);
        let mut end = start + 1;
        while end < doc.records.len()
            && doc.record_field_lists.get(end).copied().unwrap_or(0) == fl_idx
        {
            end += 1;
        }
        let empty = FieldList::new(Vec::new());
        let fl = doc.field_lists.get(fl_idx).unwrap_or(&empty);
        write_group(&mut out, fl.fields(), &doc.records[start..end])?;
        start = end;
    }
    Ok(out)
}

/// Serialize a single-schema record set (§14). See [`write_document`] for the
/// failure condition.
pub fn write_lines(fields: &[FieldDecl], records: &[Value]) -> Result<String, SynxlError> {
    let mut out = String::with_capacity(records.len() * 64 + 64);
    out.push_str("!synxl 1\n");
    write_group(&mut out, fields, records)?;
    Ok(out)
}

/// §5.1 / §5.3.4 — reject a field list that would not survive a read back.
///
/// Field names reach this crate straight from caller data (a dict key, a CSV
/// header, a JSON property), so none of §5.1's constraints can be assumed.
/// Writing them out unchecked produces documents that either fail to parse or,
/// worse, parse into a *different* schema: a `;` in a name silently splits one
/// column into two, and a newline splits one record into two.
fn validate_writable_fields(fields: &[FieldDecl]) -> Result<(), SynxlError> {
    if fields.is_empty() {
        return Err(SynxlError::new(
            SynxlErrorKind::Unwritable,
            0,
            "a field list must declare at least one field (§5.3.4); an empty one reads back as a malformed field list",
        ));
    }
    if fields.len() > MAX_SYNXL_FIELDS {
        return Err(SynxlError::new(
            SynxlErrorKind::Unwritable,
            0,
            format!("field list declares {} fields, over the {} limit (§13)", fields.len(), MAX_SYNXL_FIELDS),
        ));
    }
    let mut seen: HashSet<&str> = HashSet::with_capacity(fields.len());
    for field in fields {
        let name = field.name.as_str();
        if name.is_empty() {
            return Err(SynxlError::new(
                SynxlErrorKind::Unwritable,
                0,
                "field name is empty (§5.1.1)",
            ));
        }
        if name.len() > MAX_SYNXL_FIELD_NAME_BYTES {
            return Err(SynxlError::new(
                SynxlErrorKind::Unwritable,
                0,
                format!(
                    "field name `{}` is {} bytes, over the {} byte limit (§13)",
                    elide(name),
                    name.len(),
                    MAX_SYNXL_FIELD_NAME_BYTES
                ),
            ));
        }
        if let Some(bad) = name
            .chars()
            .find(|c| matches!(c, ';' | '[' | '(' | ':') || c.is_whitespace())
        {
            return Err(SynxlError::new(
                SynxlErrorKind::Unwritable,
                0,
                format!(
                    "field name `{}` contains `{}`, which §5.1.1 excludes; it would read back as a different schema",
                    elide(name),
                    bad.escape_debug()
                ),
            ));
        }
        if !seen.insert(name) {
            return Err(SynxlError::new(
                SynxlErrorKind::Unwritable,
                0,
                format!("field name `{}` is declared twice (§5.1.4)", elide(name)),
            ));
        }
        // safety: the hint, the type and the constraint values are written
        // into the `!fields` line as they are. A line break in one starts new
        // lines — a `type` of `int)\n!fields evil\n42\n!fields a(int` wrote a
        // record of its own — and a `;` starts a new field.
        let breaks = |text: &str, also: &[char]| text.chars().any(|c| c.is_control() || c == ';' || also.contains(&c));
        let c = &field.constraints;
        let bad = field.type_hint.as_deref().is_some_and(|t| breaks(t, &[')']))
            || c.type_name.as_deref().is_some_and(|t| breaks(t, &[']', ',']))
            || c.pattern.as_deref().is_some_and(|p| breaks(p, &[]))
            || c.enum_values.iter().flatten().any(|e| breaks(e, &[]));
        if bad {
            return Err(SynxlError::new(
                SynxlErrorKind::Unwritable,
                0,
                format!(
                    "field `{}` has a type or constraint with a line break, `;` or a closing bracket in it; it would read back as a different schema",
                    elide(name)
                ),
            ));
        }
    }
    Ok(())
}

/// §14.3 — a block value that has no rendering: a key that is not a SYNX
/// key, a list item with a line break in it, a list or an empty object
/// directly inside a list, or an item that ends with an empty group and has
/// another after it. Written anyway, each reads back as something else, and a
/// line break puts text at the start of a line — where a reader takes it for
/// the next record.
fn unwritable_in_block(value: &Value, depth: usize) -> Option<&'static str> {
    if depth > MAX_WRITE_DEPTH {
        return None;
    }
    match value {
        Value::Object(map) => {
            for (key, child) in map {
                // spec: SYNXL §9.4 — inside a block a `!…` line is dropped.
                if !key_reads_back(key) || key.starts_with('!') {
                    return Some("a key would not read back as the same key");
                }
                if let Some(why) = unwritable_in_block(child, depth + 1) {
                    return Some(why);
                }
            }
            None
        }
        Value::Array(items) => {
            for (at, item) in items.iter().enumerate() {
                match item {
                    Value::Array(_) => return Some("a list holds a list directly"),
                    // An item is an object by the lines under its dash; a
                    // dash alone is no item, and `[{}, 1]` came back as `[1]`.
                    Value::Object(map) if map.is_empty() => return Some("a list holds an empty object"),
                    // Only an `LF` ends a line (§3.2): `- a\rb` is one item,
                    // and was refused though a document had held it.
                    Value::String(s) if s.contains('\n') => return Some("a list item contains a line break"),
                    Value::Object(_) => {
                        if let Some(why) = unwritable_in_block(item, depth + 1) {
                            return Some(why);
                        }
                        // spec: a key without a value is a list when the next
                        // line is a `- ` line, wherever that line stands
                        // (§8.5.2): `[{"b": {}}, 1]` came back with a list
                        // for `b`.
                        if at + 1 < items.len() && item_ends_open(item, depth + 1) {
                            return Some("a list item ends with an empty group and another item follows");
                        }
                    }
                    _ => {}
                }
            }
            None
        }
        _ => None,
    }
}

/// Whether the last line written for this value is the key of an empty group.
fn ends_open(value: &Value, depth: usize) -> bool {
    if depth > MAX_WRITE_DEPTH {
        return false;
    }
    match value {
        Value::Object(map) => {
            let order = KeyOrder::of(map);
            let last = order.len().checked_sub(1).and_then(|n| order.at(n)).and_then(|at| map.get_index(at));
            last.is_none_or(|(_, last)| ends_open(last, depth + 1))
        }
        Value::Array(items) => items.last().is_some_and(|last| item_ends_open(last, depth + 1)),
        _ => false,
    }
}

/// [`ends_open`] for a list item, whose head key is not where it sorts.
fn item_ends_open(item: &Value, depth: usize) -> bool {
    let Value::Object(map) = item else { return false };
    let order = KeyOrder::of(map);
    let (head, repeat_head) = dash_head(map, &order);
    let last = (0..order.len()).rev().find(|n| *n != head || repeat_head);
    last.and_then(|n| order.at(n)).and_then(|at| map.get_index(at)).is_some_and(|(_, last)| ends_open(last, depth + 1))
}

fn write_group(
    out: &mut String,
    fields: &[FieldDecl],
    records: &[Value],
) -> Result<(), SynxlError> {
    validate_writable_fields(fields)?;

    // perf: which columns become blocks is known only after every record, so
    // the records were gone through once to ask, and again to write. Nearly
    // always none does: the rows are written as declared, and only when a
    // value on the way asks for a block is that thrown away and the columns
    // looked at one by one.
    let declared: Vec<bool> = fields.iter().map(|f| f.block).collect();
    if declared.iter().any(|b| !b) {
        let start = out.len();
        if let Ok(true) = write_rows(out, fields, &declared, records, true) {
            return Ok(());
        }
        out.truncate(start);
    }

    // Does this value ask for a block? (§14.3)
    let at = |r: &'_ Value, i: usize| needs_block(cell(r, i, &fields[i].name), fields[i].type_name());

    // §14.3 — a value that cannot live inline is promoted, which is a property
    // of the whole column: block-ness is declared once, in the field list.
    let mut block = declared;
    let mut bare: Vec<usize> = Vec::new();
    for i in 0..fields.len() {
        if block[i] || !records.iter().any(|r| at(r, i)) {
            continue;
        }
        // A text that holds both quote characters may still be read as it
        // stands; everything else that asks for a block needs one.
        let stands = records.iter().filter(|r| at(r, i)).all(|r| {
            matches!(cell(r, i, &fields[i].name), Value::String(s) if may_stand_bare(s, fields[i].type_name()))
        });
        if stands {
            bare.push(i);
        } else {
            block[i] = true;
        }
    }

    // The columns of one record that stay on its line with `block` as it is.
    let line_of = |r: &'_ Value, block: &[bool]| -> bool {
        let columns: Vec<(&Value, Option<&str>)> = (0..fields.len())
            .filter(|i| !block[*i])
            .map(|i| (cell(r, i, &fields[i].name), fields[i].type_name()))
            .collect();
        line_reads_back(&columns)
    };
    let with = |block: &[bool], columns: &[usize]| -> Vec<bool> {
        let mut out = block.to_vec();
        for i in columns {
            out[*i] = true;
        }
        out
    };

    if !bare.is_empty() {
        // Such a column is promoted, unless a block would lose part of a value
        // (§14.1): then it stays on the line if every line reads back so, with
        // the other such columns in blocks or, failing that, beside it.
        let promoted: Vec<usize> = bare
            .iter()
            .copied()
            .filter(|i| {
                records.iter().all(|r| block_keeps(cell(r, *i, &fields[*i].name)))
            })
            .collect();
        let reads = |block: &[bool]| records.iter().all(|r| line_of(r, block));
        let moved = with(&block, &promoted);
        block = if promoted.len() == bare.len() || reads(&moved) {
            moved
        } else if reads(&block) {
            block
        } else {
            with(&block, &bare)
        };
    }

    // §5.3.4 — arity 0 is a hard error, so promotion must leave one column
    // inline: the first whose every text is read back when it is alone on the
    // line. §7.4 offers no escapes, so there may be none (only for a value
    // built by a program: a parsed one stood on a line already). It has no
    // rendering then, and §14.3 requires rejecting it loudly rather than
    // emitting a document this crate's own parser refuses or reads differently.
    if block.iter().all(|b| *b) {
        let alone = (0..fields.len()).find(|i| {
            !fields[*i].block
                && records.iter().all(|r| {
                    let value = cell(r, *i, &fields[*i].name);
                    let fits = match value {
                        Value::Object(_) | Value::Array(_) => false,
                        Value::String(s) => !s.contains('\n'),
                        _ => true,
                    };
                    // perf: only this column is on the line, so only this one
                    // is looked at. Going through all of them for each cost
                    // fields × fields × records.
                    fits && line_reads_back(&[(value, fields[*i].type_name())])
                })
        });
        match alone {
            Some(i) => block[i] = false,
            None => {
                return Err(SynxlError::new(
                    SynxlErrorKind::Unwritable,
                    0,
                    "every field would have to be promoted to a block, which leaves the field list at arity 0 (§5.3.4); the value has no SYNXL rendering",
                ))
            }
        }
    }

    write_rows(out, fields, &block, records, false).map(|_| ())
}

/// The value a record has for field `i`, null when it has none.
///
/// perf: a record read from SYNXL, or built row by row, has its fields where
/// the list has them. Finding each by its hash was two thirds of the time a
/// large document took to write.
fn cell<'a>(record: &'a Value, i: usize, name: &str) -> &'a Value {
    let Some(map) = record.as_object() else { return &Value::Null };
    match map.get_index(i) {
        Some((key, value)) if key == name => value,
        _ => map.get(name).unwrap_or(&Value::Null),
    }
}

/// The field list and the records, the columns in `block` as blocks. With
/// `judge`, `false` as soon as a value of another column asks for a block.
fn write_rows(
    out: &mut String,
    fields: &[FieldDecl],
    block: &[bool],
    records: &[Value],
    judge: bool,
) -> Result<bool, SynxlError> {
    out.push_str("!fields ");
    for (i, field) in fields.iter().enumerate() {
        if i > 0 {
            out.push_str("; ");
        }
        write_field_decl(out, field, block[i]);
    }
    out.push('\n');

    let hints: Vec<Option<&str>> = fields.iter().map(FieldDecl::type_name).collect();
    let mut cells: Vec<&Value> = Vec::with_capacity(fields.len());
    for record in records {
        cells.clear();
        cells.extend(fields.iter().enumerate().map(|(i, f)| cell(record, i, &f.name)));
        // §7.2 — an all-null record is written as the single token `;`, which
        // is arity-independent and diagnostic-free. Joining empty parts would
        // produce an invisible line at arity 1 and a `MissingFields` at 3.
        if cells.iter().zip(block).all(|(value, block)| *block || writes_as_empty(value)) {
            out.push(';');
        } else {
            let mut first = true;
            for (i, value) in cells.iter().enumerate() {
                if block[i] {
                    continue;
                }
                if judge && needs_block(value, hints[i]) {
                    return Ok(false);
                }
                if !first {
                    out.push_str("; ");
                }
                first = false;
                write_inline(out, value, hints[i]);
            }
            // §3.2 — a `CR` at the end would join the `LF` into a line ending.
            // The reader trims the space that keeps them apart.
            if out.ends_with('\r') {
                out.push(' ');
            }
        }
        out.push('\n');

        for (i, field) in fields.iter().enumerate() {
            let value = cells[i];
            // §9.2 — an absent block field needs no lines at all.
            if !block[i] || value.is_null() {
                continue;
            }
            if let Some(why) = unwritable_in_block(value, 0) {
                return Err(SynxlError::new(
                    SynxlErrorKind::Unwritable,
                    0,
                    format!("field `{}`: {}; the value has no SYNXL rendering (§14.3)", elide(&field.name), why),
                ));
            }
            if !key_reads_back(&field.name) || field.name.starts_with('!') {
                return Err(SynxlError::new(
                    SynxlErrorKind::Unwritable,
                    0,
                    format!("block field `{}` is not a key a block can open with (§9.1)", elide(&field.name)),
                ));
            }
            write_named_entry(out, &field.name, value, 2, 0);
        }
    }
    Ok(true)
}

fn write_field_decl(out: &mut String, field: &FieldDecl, block: bool) {
    out.push_str(&field.name);
    // §5.3.2 — a promoted field drops its type; the block document carries the
    // shape instead.
    if !block {
        if let Some(ref hint) = field.type_hint {
            out.push('(');
            out.push_str(hint);
            out.push(')');
        }
    }

    let c = &field.constraints;
    let mut parts: Vec<String> = Vec::new();
    if !block {
        if let Some(ref t) = c.type_name {
            parts.push(format!("type:{}", t));
        }
    }
    if c.required {
        parts.push("required".to_string());
    }
    if c.readonly {
        parts.push("readonly".to_string());
    }
    if let Some(min) = c.min {
        parts.push(format!("min:{}", trim_float(min)));
    }
    if let Some(max) = c.max {
        parts.push(format!("max:{}", trim_float(max)));
    }
    if let Some(ref p) = c.pattern {
        parts.push(format!("pattern:{}", p));
    }
    if let Some(ref e) = c.enum_values {
        parts.push(format!("enum:{}", e.join("|")));
    }
    if block {
        parts.push("block".to_string());
    }
    if !parts.is_empty() {
        out.push('[');
        out.push_str(&parts.join(", "));
        out.push(']');
    }
}

/// Does this value render as an empty inline part?
///
/// `null` does by §14.2, and so does a non-finite float: it has no SYNX
/// representation, so §14.3 writes it as an empty part that reads back as
/// `null`. Both therefore count towards the §7.2 all-null form — without the
/// second case, a single-column record holding `inf` writes an empty line,
/// which §3.5 makes invisible and the record disappears on the way back in.
fn writes_as_empty(value: &Value) -> bool {
    match value {
        Value::Null => true,
        Value::Float(f) => !f.is_finite(),
        _ => false,
    }
}

/// §14.3 — values that cannot be written as an inline part.
fn needs_block(value: &Value, hint: Option<&str>) -> bool {
    match value {
        // Structure has no inline form at all.
        Value::Object(_) | Value::Array(_) => true,
        // A secret is written as its mask, which is one plain word.
        Value::Secret(_) => false,
        Value::String(s) => {
            s.contains('\n')
                // Quoting has no escapes (§7.4/§16.5), so a value that needs
                // quoting and contains both quote characters — the `;` + quote
                // case of §14.3 among others — has to be promoted.
                || (inline_needs_quote(s, hint) && pick_quote(s).is_none())
        }
        // A block field has no type to cast by (§5.3.2).
        _ => !type_takes(value, hint),
    }
}

/// Does a column of this type read a number or a bool as a value at all?
///
/// §8.2 — what does not cast comes back as null: `1.5` in an `int` column was
/// written there and lost, and so was `7.0`, which is a whole number.
fn type_takes(value: &Value, hint: Option<&str>) -> bool {
    match (value, hint) {
        (Value::Bool(_), Some("int" | "float")) | (Value::Int(_), Some("bool")) => false,
        (Value::Float(f), Some("int")) => !f.is_finite() || whole(*f).is_some(),
        (Value::Float(f), Some("bool")) => !f.is_finite(),
        _ => true,
    }
}

/// The integer this float is, if it is one.
fn whole(f: f64) -> Option<i64> {
    // `i64::MAX as f64` rounds up to 2^63, the first float past the range.
    (f.fract() == 0.0 && f >= i64::MIN as f64 && f < i64::MAX as f64).then_some(f as i64)
}

/// Could this text, which no quoting can hold, stand on a record line as it is?
///
/// §7.1 step 3 reads a quote that does not close its part as an ordinary
/// character. Whether it closes depends on the fields after it — `'x "q"` next
/// to `1'` is one quoted part — so the line itself has the last word: see
/// [`line_reads_back`].
fn may_stand_bare(s: &str, hint: Option<&str>) -> bool {
    !s.contains('\n')
        && !s.contains(';')
        && trim_wsp(s) == s
        && cast_keeps_string(s, hint)
}

/// Is a block field the place for this inline value (§14.3)? Not for a text
/// with whitespace at its edges or a bare `CR` that holds both quotes: a `|+`
/// body drops them, and quotes are the last resort.
fn block_keeps(value: &Value) -> bool {
    match value {
        Value::String(s) => match string_token(s) {
            StringToken::Bare | StringToken::Crowded => true,
            StringToken::Quoted(_) => pick_quote(s).is_some(),
            StringToken::None => body_keeps(s),
        },
        _ => true,
    }
}

/// Is a record line read as exactly these fields?
fn line_reads_back(columns: &[(&Value, Option<&str>)]) -> bool {
    if columns.iter().all(|(value, _)| writes_as_empty(value)) {
        return true; // §7.2 — written as `;`
    }
    let mut line = String::new();
    let mut texts = Vec::with_capacity(columns.len());
    for (i, (value, hint)) in columns.iter().enumerate() {
        if i > 0 {
            line.push_str("; ");
        }
        let from = line.len();
        write_inline(&mut line, value, *hint);
        texts.push(from..line.len());
    }
    // §3.3 an indented line is block content, §3.5 a comment is nothing, §4 `!`
    // is a directive.
    if line.starts_with(char::is_whitespace)
        || line.starts_with('#')
        || line.starts_with("//")
        || line.starts_with('!')
    {
        return false;
    }
    let mut parts = PartSplitter::new(&line);
    columns.iter().zip(texts).all(|((value, hint), text)| {
        parts.next().is_some_and(|part| match value {
            // What stands without quotes is cast by the column's type (§8).
            Value::String(s) => part.text == s.as_str() && (part.quoted || cast_keeps_string(s, *hint)),
            _ => part.text == &line[text] && type_takes(value, *hint),
        })
    }) && parts.next().is_none()
}

/// Would this string be misread if written as a bare inline part? (§14.3)
///
/// `hint` is the effective type of the column it is going into ([`FieldDecl::type_name`]),
/// which decides whether the reader will apply §8.2 typed casting to it.
fn inline_needs_quote(s: &str, hint: Option<&str>) -> bool {
    s.is_empty()
        // Any Unicode whitespace at either edge, not just space and tab: a
        // leading U+00A0 gives the written line a non-zero indent (§3.3), so
        // the reader takes it for block content and the whole record vanishes.
        || s.starts_with(char::is_whitespace)
        || s.ends_with(char::is_whitespace)
        || s.contains(';')
        // A `CR` is ordinary content of an inline part (only `CRLF` ends a
        // line, §3.2) and quotes carry it; a `|+` body cannot hold one.
        || s.contains('\r')
        || s.starts_with('#')
        || s.starts_with("//")
        || s.starts_with('!')
        // A leading quote would make §7.1 step 2 read the part as quoted.
        || s.starts_with('"')
        || s.starts_with('\'')
        // A typed column casts what it reads (§8.2), so an unquoted `N/A`
        // in an `int` column comes back as null with a `CastFailed`. §7.4
        // exempts quoted parts from casting, so quoting is what preserves
        // the string.
        || !cast_keeps_string(s, hint)
}

/// Does the cast an unquoted part gets in a column of this type give back
/// the string `s` itself?
fn cast_keeps_string(s: &str, hint: Option<&str>) -> bool {
    match hint {
        Some(h) => typed_cast_keeps_string(s, h),
        None => auto_cast_keeps_string(s),
    }
}

/// Does `cast_typed_checked(s, hint)` give back the string `s` itself?
///
/// perf: the same decision as comparing the cast against `Value::String`,
/// without the two strings that comparison allocated for every cell.
fn typed_cast_keeps_string(s: &str, hint: &str) -> bool {
    match hint {
        "int" | "float" | "bool" => false,
        "string" => true,
        _ => auto_cast_keeps_string(s),
    }
}

/// Does `cast_inline(s)` give back the string `s` itself? Mirrors
/// `parser::cast`: literals and numbers become other types, everything else
/// (including an integer that overflows i64) stays the string.
fn auto_cast_keeps_string(s: &str) -> bool {
    if is_quote_wrapped(s) {
        return true;
    }
    if matches!(s, "true" | "false" | "null") {
        return false;
    }
    let b = s.as_bytes();
    let start = usize::from(b.first() == Some(&b'-'));
    if b.len() <= start || !b[start].is_ascii_digit() {
        return true;
    }
    let mut dot = None;
    for (j, &c) in b.iter().enumerate().skip(start) {
        if c == b'.' {
            if dot.is_some() {
                return true;
            }
            dot = Some(j);
        } else if !c.is_ascii_digit() {
            return true;
        }
    }
    match dot {
        None => s.parse::<i64>().is_err(),
        Some(dp) => !(dp > start && dp < b.len() - 1 && s.parse::<f64>().is_ok()),
    }
}

/// A quote character that does not occur in `s`, or `None` if both do.
fn pick_quote(s: &str) -> Option<char> {
    if !s.contains('"') {
        Some('"')
    } else if !s.contains('\'') {
        Some('\'')
    } else {
        None
    }
}

/// §14.2 / §14.3 — one inline part.
fn write_inline(out: &mut String, value: &Value, hint: Option<&str>) {
    match value {
        // §14.2 — an unset field is an empty part.
        Value::Null => {}
        Value::Bool(b) => out.push_str(if *b { "true" } else { "false" }),
        Value::Int(n) => {
            let mut buf = itoa::Buffer::new();
            out.push_str(buf.format(*n));
        }
        Value::Float(f) => match whole(*f) {
            Some(n) if hint == Some("int") => out.push_str(itoa::Buffer::new().format(n)),
            _ => write_float(out, *f),
        },
        // safety: masked, as in the block writer and `to_json`. An inline
        // column used to carry the secret itself into the written dataset.
        Value::Secret(_) => {
            let mask = "[SECRET]";
            if inline_needs_quote(mask, hint) {
                out.push('"');
                out.push_str(mask);
                out.push('"');
            } else {
                out.push_str(mask);
            }
        }
        Value::String(s) => {
            if inline_needs_quote(s, hint) {
                match pick_quote(s) {
                    Some(q) => {
                        out.push(q);
                        out.push_str(s);
                        out.push(q);
                    }
                    // Unreachable for a promoted column; emit the raw text
                    // rather than losing the value outright.
                    None => out.push_str(s),
                }
            } else {
                out.push_str(s);
            }
        }
        // Promoted by `needs_block`; nothing sensible to write here.
        Value::Object(_) | Value::Array(_) => {}
    }
}

/// Write a float so that the SYNX cast reads it back as the same float.
///
/// SYNX §8.3 only recognises `-?digits.digits`, so shortest-form output such
/// as `1e300` or `5` would come back as a string or an int. Non-finite values
/// have no JSON form either (`write_json` emits `null` for them), so they are
/// written as an empty part — whose projection is the same `null`.
fn write_float(out: &mut String, f: f64) {
    if !f.is_finite() {
        return;
    }
    // perf: `ryu` gives the same digits several times faster. It writes the
    // very large and the very small with an exponent; those go on below.
    let mut buf = ryu::Buffer::new();
    let short = buf.format_finite(f);
    if !short.as_bytes().contains(&b'e') {
        out.push_str(short);
        return;
    }
    let start = out.len();
    {
        use std::fmt::Write as _;
        let _ = write!(out, "{}", f);
    }
    let written = &out[start..];
    if !written.contains('e') && !written.contains('E') {
        if !written.contains('.') {
            out.push_str(".0");
        }
        return;
    }
    out.truncate(start);
    // Exponent form: spell the value out in full. f64 decimals terminate, so
    // the expansion is exact.
    let expanded = format!("{:.*}", FLOAT_EXPANSION_PRECISION, f);
    let trimmed = expanded.trim_end_matches('0');
    let trimmed = if trimmed.ends_with('.') { &expanded[..trimmed.len() + 1] } else { trimmed };
    out.push_str(trimmed);
}

fn trim_float(f: f64) -> String {
    let s = f.to_string();
    s.strip_suffix(".0").map(|s| s.to_string()).unwrap_or(s)
}

// ─── §14 Block serialization (SYNX subset) ───────────────────

/// Write the entries of one object at `indent` columns, sorted by key.
pub(crate) fn write_synx_object(out: &mut String, map: &Map, indent: usize, depth: usize) {
    let names = KeyNames::of(map);
    let order = KeyOrder::of(map);
    for at in order.positions() {
        if let Some((key, value)) = map.get_index(at) {
            write_named_entry(out, names.name(key), value, indent, depth);
        }
    }
}

/// The positions of an object's keys in the order the writers put them out:
/// sorted by key.
///
/// perf: an object of a few keys — nearly every one — is ordered in place on
/// the stack. Each used to collect its entries into a vector to sort them.
enum KeyOrder {
    Small([u8; KeyOrder::SMALL], usize),
    Large(Vec<usize>),
}

impl KeyOrder {
    const SMALL: usize = 16;

    fn of(map: &Map) -> Self {
        let key = |at: usize| map.get_index(at).map_or("", |(k, _)| k.as_str());
        if map.len() > Self::SMALL {
            let mut order: Vec<usize> = (0..map.len()).collect();
            // Keys are distinct, so any sort gives the one order.
            order.sort_unstable_by(|a, b| key(*a).cmp(key(*b)));
            return KeyOrder::Large(order);
        }
        let mut order = [0u8; Self::SMALL];
        for (at, slot) in order.iter_mut().enumerate().take(map.len()) {
            *slot = at as u8;
        }
        for sorted in 1..map.len() {
            let mut at = sorted;
            while at > 0 && key(order[at - 1] as usize) > key(order[at] as usize) {
                order.swap(at - 1, at);
                at -= 1;
            }
        }
        KeyOrder::Small(order, map.len())
    }

    fn len(&self) -> usize {
        match self {
            KeyOrder::Small(_, len) => *len,
            KeyOrder::Large(order) => order.len(),
        }
    }

    /// The position of the `n`-th key in sorted order.
    fn at(&self, n: usize) -> Option<usize> {
        match self {
            KeyOrder::Small(order, len) => (n < *len).then(|| order[n] as usize),
            KeyOrder::Large(order) => order.get(n).copied(),
        }
    }

    fn positions(&self) -> impl Iterator<Item = usize> + '_ {
        (0..self.len()).filter_map(move |n| self.at(n))
    }
}

/// Write `key value` as SYNX at `indent` columns. `key` is the name as it
/// goes on the line (`KeyNames`).
fn write_named_entry(out: &mut String, key: &str, value: &Value, indent: usize, depth: usize) {
    if depth > MAX_WRITE_DEPTH {
        return;
    }
    match value {
        Value::Object(map) => {
            push_indent(out, indent);
            out.push_str(key);
            out.push('\n');
            write_synx_object(out, map, indent + 2, depth + 1);
        }
        Value::Array(items) => {
            push_indent(out, indent);
            out.push_str(key);
            if items.is_empty() {
                // A bare key parses back as an empty object; the `:join` list
                // marker is the only SYNX surface that yields an empty array.
                out.push_str(":join");
            }
            out.push('\n');
            for item in items {
                write_synx_item(out, item, indent + 2, depth + 1);
            }
        }
        _ => {
            // perf: the value is written where it goes. It used to be built
            // as a string of its own first — one allocation per scalar.
            let line = out.len();
            push_indent(out, indent);
            out.push_str(key);
            out.push(' ');
            if push_scalar(out, value) {
                out.push('\n');
            } else {
                // Not representable as a single SYNX token (a line break, or
                // ` #` / ` //` in it) — fall back to an indent-preserving
                // block, whose body is never comment-stripped nor cast.
                out.truncate(line);
                write_synx_multiline(out, key, value.as_str().unwrap_or_default(), indent);
            }
        }
    }
}

/// Write an `!active` document with the declarations it carries: every key
/// as `key(type)[constraints]:markers value`, in the order the tree has —
/// the order its markers resolve in.
pub(crate) fn write_synx_declared(out: &mut String, root: &Value, metadata: &Map<crate::value::MetaMap>) {
    if let Value::Object(map) = root {
        let mut path = String::new();
        write_declared_object(out, map, metadata, &mut path, false, 0, 0);
    }
}

fn write_declared_object(
    out: &mut String,
    map: &Map,
    metadata: &Map<crate::value::MetaMap>,
    path: &mut String,
    in_item: bool,
    indent: usize,
    depth: usize,
) {
    if depth > MAX_WRITE_DEPTH {
        return;
    }
    // The declarations of this object are looked up once; `path` is reused below.
    let declared: Vec<Option<&crate::value::Meta>> = {
        let mm = metadata.get(path.as_str());
        map.keys().map(|k| mm.and_then(|m| m.get(k.as_str()))).collect()
    };
    let names = KeyNames::of(map);
    for ((key, value), meta) in map.iter().zip(declared) {
        write_declared_entry(out, key, names.name(key), meta, value, metadata, path, in_item, indent, depth);
    }
}

/// `name(type)[constraints]:markers` as the parser reads it back.
fn declared_header(name: &str, meta: Option<&crate::value::Meta>) -> String {
    let mut header = name.to_string();
    let Some(meta) = meta else { return header };
    if let Some(hint) = &meta.type_hint {
        header.push('(');
        header.push_str(hint);
        header.push(')');
    }
    if let Some(c) = &meta.constraints {
        let mut parts: Vec<String> = Vec::new();
        if let Some(t) = &c.type_name {
            parts.push(format!("type:{}", t));
        }
        if c.required {
            parts.push("required".to_string());
        }
        if c.readonly {
            parts.push("readonly".to_string());
        }
        if let Some(min) = c.min {
            parts.push(format!("min:{}", trim_float(min)));
        }
        if let Some(max) = c.max {
            parts.push(format!("max:{}", trim_float(max)));
        }
        if let Some(p) = &c.pattern {
            parts.push(format!("pattern:{}", p));
        }
        if let Some(e) = &c.enum_values {
            parts.push(format!("enum:{}", e.join("|")));
        }
        header.push('[');
        header.push_str(&parts.join(", "));
        header.push(']');
    }
    for marker in &meta.markers {
        header.push(':');
        header.push_str(marker);
    }
    header
}

#[allow(clippy::too_many_arguments)]
fn write_declared_entry(
    out: &mut String,
    key: &str,
    name: &str,
    meta: Option<&crate::value::Meta>,
    value: &Value,
    metadata: &Map<crate::value::MetaMap>,
    path: &mut String,
    in_item: bool,
    indent: usize,
    depth: usize,
) {
    if depth > MAX_WRITE_DEPTH {
        return;
    }
    let header = declared_header(name, meta);
    // `tier:random 90 5 5` and `child:inherit base` keep their arguments on
    // the key line; the parser moved them out of the value.
    let args = meta.map_or(&[][..], |m| m.args.as_slice());
    let empty_list = matches!(value, Value::Array(items) if items.is_empty());
    if meta.is_none() && !empty_list {
        write_declared_body(out, key, &header, args, meta, value, metadata, path, in_item, indent, depth);
        return;
    }
    // spec: a key keeps the declarations of its first line and the value of
    // its last (`x(int)` / `x h` is `"h"` declared `int`). Written as one
    // line, `x(int) h`, the declaration acted on the value again and gave
    // `0`; `b:join` with a group gave a list, `a:inherit` with a text took
    // the text as parents. When the one line does not read back as this
    // value, the declaration goes on a line of its own and the value
    // follows on a plain line, which keeps the declarations.
    let reads_back = match value {
        Value::Object(_) | Value::Array(_) => {
            let mut line = header.clone();
            for arg in args {
                line.push(' ');
                line.push_str(arg);
            }
            declaration_reads_back(&line, name, value)
        }
        _ => {
            let mut chunk = String::new();
            write_declared_body(&mut chunk, key, &header, args, meta, value, metadata, path, in_item, 0, depth);
            declaration_reads_back(&chunk, name, value)
        }
    };
    if reads_back {
        write_declared_body(out, key, &header, args, meta, value, metadata, path, in_item, indent, depth);
        return;
    }
    if meta.is_some() {
        push_indent(out, indent);
        out.push_str(&header);
        for arg in args {
            out.push(' ');
            out.push_str(arg);
        }
        out.push('\n');
    }
    if empty_list {
        // A bare key is an empty list when the next line is a `- ` line that
        // no open list takes (§8.5.2). A list takes a dash that stands deeper
        // than its key, so one at the start of a line is taken by none,
        // however deep the key is. Written for a key at the root only, `d` /
        // `  b` came back with a group for its empty list.
        //
        // spec: readers up to 3.8.0 closed the open list at such a line and
        // lost the items after it, so inside a list item the key stays a
        // group: that is the smaller loss.
        push_indent(out, indent);
        out.push_str(name);
        out.push('\n');
        if !in_item {
            out.push_str("- _\n");
        }
        return;
    }
    match value {
        Value::Object(_) | Value::Array(_) => {
            write_declared_body(out, key, name, &[], None, value, metadata, path, in_item, indent, depth)
        }
        _ => write_named_entry(out, name, value, indent, depth),
    }
}

/// Whether `chunk`, the lines of one root entry, gives `name` this value
/// when read in an `!active` document — for an object or a list, whose
/// lines follow, a container of the same kind with nothing in it yet.
fn declaration_reads_back(chunk: &str, name: &str, value: &Value) -> bool {
    let mut doc = String::with_capacity(chunk.len() + 8);
    doc.push_str("!active\n");
    doc.push_str(chunk);
    let parsed = crate::parser::parse(&doc);
    let got = match &parsed.root {
        Value::Object(map) => map.get(name),
        _ => None,
    };
    match (value, got) {
        (Value::Object(_), Some(Value::Object(m))) => m.is_empty(),
        (Value::Array(_), Some(Value::Array(g))) => g.is_empty(),
        (Value::Array(items), Some(Value::Object(m))) => !items.is_empty() && m.is_empty(),
        (Value::Object(_) | Value::Array(_), _) => false,
        (v, Some(g)) => v == g,
        (_, None) => false,
    }
}

/// The lines of one declared entry, its key line starting with `header`.
#[allow(clippy::too_many_arguments)]
fn write_declared_body(
    out: &mut String,
    key: &str,
    header: &str,
    args: &[String],
    meta: Option<&crate::value::Meta>,
    value: &Value,
    metadata: &Map<crate::value::MetaMap>,
    path: &mut String,
    in_item: bool,
    indent: usize,
    depth: usize,
) {
    let base = path.len();
    match value {
        Value::Object(_) | Value::Array(_) => {
            push_indent(out, indent);
            out.push_str(header);
            for arg in args {
                out.push(' ');
                out.push_str(arg);
            }
            out.push('\n');
            if base > 0 {
                path.push('.');
            }
            crate::engine::push_key_segment(path, key);
            match value {
                Value::Object(map) => write_declared_object(out, map, metadata, path, in_item, indent + 2, depth + 1),
                Value::Array(items) => {
                    let list_len = path.len();
                    for (idx, item) in items.iter().enumerate() {
                        match item {
                            Value::Object(fields) => {
                                crate::engine::push_item_segment(path, idx);
                                write_declared_item(out, fields, metadata, path, indent + 2, depth + 1);
                                path.truncate(list_len);
                            }
                            // An item that reads `token:secret x` and has no
                            // declaration stood in quotes; without them the
                            // reader hides it.
                            Value::String(s) if crate::parser::secret_item(s).is_some() => {
                                crate::engine::push_item_segment(path, idx);
                                let quote = match metadata.get(path.as_str()) {
                                    Some(_) => None,
                                    None => Some(pick_quote(s).unwrap_or(WRAP)),
                                };
                                path.truncate(list_len);
                                match quote.filter(|_| string_token(s) == StringToken::Bare) {
                                    Some(quote) => {
                                        push_indent(out, indent + 2);
                                        out.push_str("- ");
                                        out.push(quote);
                                        out.push_str(s);
                                        out.push(quote);
                                        out.push('\n');
                                    }
                                    None => write_synx_item(out, item, indent + 2, depth + 1),
                                }
                            }
                            other => write_synx_item(out, other, indent + 2, depth + 1),
                        }
                    }
                }
                _ => {}
            }
            path.truncate(base);
        }
        Value::String(s) if s.contains('\n') => write_synx_multiline(out, header, s, indent),
        _ => {
            // spec: `(string)` takes the text as written, quotes included, so
            // it is written bare or — when a bare line cannot carry it — as
            // a block, never quoted.
            let text = match (meta.and_then(|m| m.type_hint.as_deref()), value) {
                (Some("string"), Value::String(s)) => {
                    let bare = !s.is_empty() && s.trim() == s && !s.contains(" #") && !s.contains(" //") && s != "|" && s != "|+";
                    if bare { Some(s.clone()) } else { None }
                }
                _ => synx_scalar(value),
            };
            match text {
                Some(text) => {
                    push_indent(out, indent);
                    out.push_str(header);
                    out.push(' ');
                    out.push_str(&text);
                    out.push('\n');
                }
                None => write_synx_multiline(out, header, value.as_str().unwrap_or_default(), indent),
            }
        }
    }
}

/// One list item that is an object: the first key rides the `- ` line, as it
/// did in the source, and the rest follow in order.
fn write_declared_item(
    out: &mut String,
    fields: &Map,
    metadata: &Map<crate::value::MetaMap>,
    path: &mut String,
    indent: usize,
    depth: usize,
) {
    if depth > MAX_WRITE_DEPTH {
        return;
    }
    push_indent(out, indent);
    let Some((head_key, head_value)) = fields.get_index(0) else {
        out.push_str("-\n");
        return;
    };
    let mm = metadata.get(path.as_str());
    let head_meta = mm.and_then(|m| m.get(head_key.as_str()));
    let names = KeyNames::of(fields);
    out.push_str("- ");
    let head_line = dash_line_safe(head_value).then(|| {
        let mut line = declared_header(names.name(head_key), head_meta);
        if let Some(text) = synx_scalar(head_value).filter(|t| !t.is_empty()) {
            line.push(' ');
            line.push_str(&text);
        }
        line
    });
    // The declaration must not act on the value a second time (B-082).
    let head_line = head_line.filter(|line| {
        head_meta.is_none_or(|m| {
            m.type_hint.as_deref() != Some("string") && declaration_reads_back(line, names.name(head_key), head_value)
        })
    });
    let mut skip_head = false;
    if let Some(line) = head_line {
        out.push_str(&line);
        // An item is an object only when a deeper line follows its `- ` line.
        skip_head = fields.len() > 1;
    } else {
        // The head does not fit the dash line: a bare key opens the item and
        // the entry is written in full below (the later one wins).
        out.push_str(names.name(head_key));
    }
    out.push('\n');
    let declared: Vec<Option<&crate::value::Meta>> =
        fields.keys().map(|k| mm.and_then(|m| m.get(k.as_str()))).collect();
    for (i, ((key, value), meta)) in fields.iter().zip(declared).enumerate() {
        if i == 0 && skip_head {
            continue;
        }
        write_declared_entry(out, key, names.name(key), meta, value, metadata, path, true, indent + 2, depth + 1);
    }
}

/// Whether `key`, written at the start of a line, is read back as that key
/// and nothing else.
fn key_reads_back(key: &str) -> bool {
    let bytes = key.as_bytes();
    let Some(&first) = bytes.first() else { return false };
    if matches!(first, b'-' | b'#' | b'/' | b'[' | b':' | b'(') {
        return false;
    }
    // Lines the parser takes for directives.
    if first == b'!' && matches!(key, "!active" | "!lock" | "!tool" | "!schema" | "!llm" | "!include" | "!use") {
        return false;
    }
    // Keys the parser drops, with everything under them.
    if crate::parser::is_reserved_js_key(key) {
        return false;
    }
    // perf: the usual key is printable ASCII, checked in one pass; every
    // key written goes through here.
    if bytes.iter().all(|&b| b > b' ' && b < 0x7f && !matches!(b, b'[' | b':' | b'(')) {
        return true;
    }
    // Whitespace at an edge is trimmed away with the line; inside, only a
    // space or a tab ends a key (U+00A0 is a letter like any other).
    key.trim() == key && !key.chars().any(|c| c.is_control() || matches!(c, ' ' | '[' | ':' | '('))
}

/// `key` as the writers put it on a line.
///
/// safety: SYNX has no quoting for keys, and a key was written as it came.
/// `port:env` gave the next reader a marker, `!active` on a line of its own
/// switched the document to active mode, a line break began new lines — a
/// map with caller-chosen keys, saved and loaded, could read the server's
/// environment. A character that would end the key or start something else
/// is written as `_`; a key that reads back as itself is untouched.
fn writable_key(key: &str) -> std::borrow::Cow<'_, str> {
    if key_reads_back(key) {
        return std::borrow::Cow::Borrowed(key);
    }
    let mut out = String::with_capacity(key.len().max(1));
    let last = key.chars().count().saturating_sub(1);
    for (i, c) in key.chars().enumerate() {
        let breaks = c.is_control()
            || matches!(c, ' ' | '[' | ':' | '(')
            || ((i == 0 || i == last) && c.is_whitespace())
            || (i == 0 && matches!(c, '-' | '#' | '/' | '!'));
        out.push(if breaks { '_' } else { c });
    }
    if out.is_empty() {
        out.push('_');
    }
    // safety: `constructor`, `prototype` and `__proto__` are keys the reader
    // refuses — it drops the line and what hangs under it, so a value saved
    // under one was gone on the next load. Such a key gets a `_` after it.
    if crate::parser::is_reserved_js_key(&out) {
        out.push('_');
    }
    std::borrow::Cow::Owned(out)
}

/// The names the keys of one object are written under.
///
/// safety: a key that reads back as itself is written as it is; one that
/// does not is renamed (`writable_key`), and two keys must not end up under
/// one name — `a b`, `a:b` and `a_b` were all written as `a_b`, and the
/// reader kept the last of the three. A name already taken in the object
/// gets a number: `a_b`, `a_b_2`, `a_b_3`, in the order of the object's keys.
struct KeyNames<'a> {
    renamed: Option<HashMap<&'a str, String>>,
}

impl<'a> KeyNames<'a> {
    fn of(map: &'a Map) -> Self {
        // perf: the usual object renames nothing and allocates nothing.
        if map.keys().all(|k| key_reads_back(k)) {
            return KeyNames { renamed: None };
        }
        let mut renamed: HashMap<&str, String> = HashMap::new();
        let mut taken: HashSet<String> = HashSet::new();
        // perf: the number to try next for a name, so that many keys with
        // one name do not each count up from 2.
        let mut next: HashMap<String, usize> = HashMap::new();
        for key in map.keys() {
            if key_reads_back(key) {
                continue;
            }
            let base = writable_key(key).into_owned();
            let mut name = base.clone();
            while map.contains_key(name.as_str()) || taken.contains(name.as_str()) {
                let n = next.entry(base.clone()).or_insert(2);
                name = format!("{}_{}", base, n);
                *n += 1;
            }
            taken.insert(name.clone());
            renamed.insert(key.as_str(), name);
        }
        KeyNames { renamed: Some(renamed) }
    }

    fn name<'b>(&'b self, key: &'b str) -> &'b str {
        match &self.renamed {
            Some(renamed) => renamed.get(key).map_or(key, String::as_str),
            None => key,
        }
    }
}

/// The key that goes on the `- ` line of an item, by its place in `order`, and
/// whether it is written again below.
fn dash_head(map: &Map, order: &KeyOrder) -> (usize, bool) {
    // The `- ` line has to carry a key whose value fits on it; SYNX
    // attaches everything deeper to the *item*, not to that key.
    let safe = (0..order.len())
        .find(|n| order.at(*n).and_then(|at| map.get_index(at)).is_some_and(|(_, v)| dash_line_safe(v)));
    // §14.1 — an item is an object only when a deeper line follows its
    // `- ` line. A one-key item (`- item x` / `item y`) had none and
    // came back as the string "item y"; an item whose every value is
    // too big for the `- ` line lost the head value outright. Writing
    // the head again in full below covers both: a repeated key is
    // legal, the last one wins, and the line makes the item an object.
    (safe.unwrap_or(0), safe.is_none() || order.len() == 1)
}

/// Write one `- item` list entry.
fn write_synx_item(out: &mut String, item: &Value, indent: usize, depth: usize) {
    if depth > MAX_WRITE_DEPTH {
        return;
    }
    match item {
        Value::Object(map) => {
            let names = KeyNames::of(map);
            // perf: the fields are reached by position; each was looked up by
            // its key three times over.
            let order = KeyOrder::of(map);
            let field = |n: usize| order.at(n).and_then(|at| map.get_index(at));
            let (head, repeat_head) = dash_head(map, &order);
            // An empty object in a list has no key to hang on the `- ` line.
            // SYNX writes it as a bare dash, which is how it parsed in the
            // first place; indexing the keys here would panic instead.
            let Some((head_key, head_value)) = field(head) else {
                push_indent(out, indent);
                out.push_str("-\n");
                return;
            };
            push_indent(out, indent);
            out.push_str("- ");
            out.push_str(names.name(head_key));
            // An empty object is written as a bare key, which is exactly how
            // SYNX produced it in the first place; so is a value no token
            // carries, which follows in full below.
            let key_end = out.len();
            out.push(' ');
            let value_start = out.len();
            if !push_scalar(out, head_value) || out.len() == value_start {
                out.truncate(key_end);
            }
            out.push('\n');
            for n in 0..order.len() {
                if n == head && !repeat_head {
                    continue;
                }
                if let Some((key, value)) = field(n) {
                    write_named_entry(out, names.name(key), value, indent + 2, depth + 1);
                }
            }
        }
        _ => {
            push_indent(out, indent);
            out.push_str("- ");
            if !push_scalar(out, item) {
                // safety: a list item is one line and SYNX has no block form
                // for it, so a line break is written as a space. Written
                // as it was, the rest of the text became lines of its own:
                // keys in a `.synx`, forged records in a SYNXL block.
                if let Value::String(s) = item {
                    if string_token(s) == StringToken::Crowded {
                        out.push(WRAP);
                        out.push_str(s);
                        out.push(WRAP);
                    } else {
                        out.push_str(&s.replace(['\n', '\r'], " "));
                    }
                }
            }
            out.push('\n');
        }
    }
}

/// May this value share the `- ` line of a list item?
fn dash_line_safe(value: &Value) -> bool {
    match value {
        Value::Object(map) => map.is_empty(),
        Value::Array(_) => false,
        // safety: on the `- ` line the key and its value are one text, cut at
        // the first ` #` or ` //` — so a value that *begins* with `#` or `//`
        // is a comment there (`- b //` read back as `b` with nothing), though
        // on a key line of its own it is a value.
        Value::String(s) => {
            !s.is_empty()
                && !s.starts_with('#')
                && !s.starts_with("//")
                && !matches!(string_token(s), StringToken::Crowded | StringToken::None)
        }
        _ => true,
    }
}

/// `key |+` plus an indented body (§14.3).
fn write_synx_multiline(out: &mut String, key: &str, body: &str, indent: usize) {
    push_indent(out, indent);
    out.push_str(key);
    out.push_str(" |+\n");
    for line in body.split('\n') {
        push_indent(out, indent + 2);
        out.push_str(line);
        out.push('\n');
    }
}

/// Render a scalar as a SYNX value token, or `None` when no token can carry it.
///
/// A SYNX value is comment-stripped at ` #` / ` //` *before* casting, so a
/// value containing either sequence cannot be rescued by quoting.
fn synx_scalar(value: &Value) -> Option<String> {
    let mut token = String::new();
    push_scalar(&mut token, value).then_some(token)
}

/// [`synx_scalar`] written straight onto `out`; `false`, with nothing
/// written, when no token can carry the value.
fn push_scalar(out: &mut String, value: &Value) -> bool {
    match value {
        Value::Null => out.push_str("null"),
        Value::Bool(b) => out.push_str(if *b { "true" } else { "false" }),
        Value::Int(n) => {
            let mut buf = itoa::Buffer::new();
            out.push_str(buf.format(*n));
        }
        Value::Float(f) => {
            // A non-finite float has no JSON form either — `write_json` emits
            // `null` for it, so `null` is the projection-preserving token.
            if f.is_finite() {
                write_float(out, *f);
            } else {
                out.push_str("null");
            }
        }
        // safety: a secret is written as its mask, never as the plaintext —
        // `Synx::stringify` and `decompile` write through here.
        Value::Secret(_) => out.push_str("[SECRET]"),
        Value::String(s) => match string_token(s) {
            StringToken::Bare => out.push_str(s),
            StringToken::Quoted(quote) => {
                out.push(quote);
                out.push_str(s);
                out.push(quote);
            }
            StringToken::Crowded | StringToken::None => return false,
        },
        Value::Object(_) | Value::Array(_) => return false,
    }
    true
}

/// How a string goes on a line as one value token.
#[derive(Clone, Copy, PartialEq)]
enum StringToken {
    /// As it is.
    Bare,
    /// Wrapped in this quote.
    Quoted(char),
    /// It needs quotes and holds both kinds, and a `|+` body holds it too:
    /// that is how it is written where a block may stand. Where none may, in
    /// a list, [`WRAP`] goes around it.
    Crowded,
    /// Not at all: it has a line break, ` #` or ` //` in it.
    None,
}

/// The quote around a text that holds both kinds.
///
/// spec: SYNX takes the quotes off a value whose first and last characters
/// are the same quote and looks at nothing between them, so any one-line text
/// may stand in them. Such a text was written as it is in a list, where
/// `'a"b'` came back as `a"b`, and in a `|+` body on a key, which drops
/// whitespace at the edges and a `CR`.
const WRAP: char = '"';

/// Does a `|+` body give this one-line text back?
fn body_keeps(s: &str) -> bool {
    !s.contains('\r') && s.trim() == s
}

/// perf: one scan for what rules a token out — a line break, or a `#` or
/// `//` with a space before it. It used to be three searches of the string.
fn string_token(s: &str) -> StringToken {
    let bytes = s.as_bytes();
    let mut from = 0;
    while let Some(rel) = memchr::memchr3(b'\n', b'#', b'/', &bytes[from..]) {
        let at = from + rel;
        let after_space = at > 0 && bytes[at - 1] == b' ';
        match bytes[at] {
            b'\n' => return StringToken::None,
            b'#' if after_space => return StringToken::None,
            b'/' if after_space && bytes.get(at + 1) == Some(&b'/') => return StringToken::None,
            _ => {}
        }
        from = at + 1;
    }
    if !synx_value_needs_quote(s) {
        return StringToken::Bare;
    }
    match pick_quote(s) {
        Some(quote) => StringToken::Quoted(quote),
        None if body_keeps(s) => StringToken::Crowded,
        None => StringToken::Quoted(WRAP),
    }
}

/// Would this string be misread as a bare SYNX value?
fn synx_value_needs_quote(s: &str) -> bool {
    s.is_empty()
        || s != s.trim()
        || s == "|"
        || s == "|+"
        || is_quote_wrapped(s)
        // perf: the cast decision without the cast — `parser::cast` built a
        // String for every value just to compare it.
        || !auto_cast_keeps_string(s)
}

// ─── Small helpers ───────────────────────────────────────────

#[inline]
fn starts_with_wsp(s: &str) -> bool {
    s.starts_with(' ') || s.starts_with('\t')
}

#[inline]
fn trim_wsp(s: &str) -> &str {
    s.trim_matches(|c| c == ' ' || c == '\t')
}

/// Does `s` both start and end with the same ASCII quote, length ≥ 2?
fn is_quote_wrapped(s: &str) -> bool {
    let b = s.as_bytes();
    b.len() >= 2
        && ((b[0] == b'"' && b[b.len() - 1] == b'"') || (b[0] == b'\'' && b[b.len() - 1] == b'\''))
}

fn push_indent(out: &mut String, n: usize) {
    for _ in 0..n {
        out.push(' ');
    }
}

/// Truncate to at most `max` bytes at a valid UTF-8 boundary (§13).
fn truncate_utf8(s: &str, max: usize) -> &str {
    if s.len() <= max {
        return s;
    }
    let mut end = max;
    while end > 0 && !s.is_char_boundary(end) {
        end -= 1;
    }
    &s[..end]
}

/// Shorten a fragment for an error message.
fn elide(s: &str) -> String {
    const MAX: usize = 48;
    if s.len() <= MAX {
        return s.to_string();
    }
    let cut = truncate_utf8(s, MAX);
    format!("{}…", cut)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn doc(src: &str) -> SynxlDocument {
        parse_lines(src).expect("expected a successful parse")
    }

    fn kinds(d: &SynxlDocument) -> Vec<DiagnosticKind> {
        d.diagnostics.iter().map(|x| x.kind).collect()
    }

    // ── §4 document structure ───────────────────────────────

    // Validation counts a string in Unicode scalar values, like the engine and
    // the TypeScript reader; it used to count UTF-8 bytes here.
    #[test]
    fn validate_string_length_counts_characters() {
        let src = "!synxl 1\n!fields w[max:3] ; e[min:2, max:2]\n\u{043c}\u{0438}\u{0440} ; \u{1f600}\u{1f600}\n";
        let doc = parse_lines_with(src, &SynxlOptions { validate: true }).unwrap();
        assert!(doc.diagnostics.is_empty(), "{:?}", doc.diagnostics);
    }

    #[test]
    fn parses_prologue_and_simple_records() {
        let d = doc("!synxl 1\n!fields id[type:int] ; name\n1 ; Wario\n2 ; Mario\n");
        assert_eq!(d.version, 1);
        assert_eq!(d.len(), 2);
        assert_eq!(d.to_json(), r#"[{"id":1,"name":"Wario"},{"id":2,"name":"Mario"}]"#);
        assert!(d.diagnostics.is_empty());
    }

    #[test]
    fn bom_and_crlf_are_tolerated() {
        let d = doc("\u{feff}!synxl 1\r\n!fields a ; b\r\n1 ; 2\r\n");
        assert_eq!(d.to_json(), r#"[{"a":1,"b":2}]"#);
    }

    #[test]
    fn comments_and_blank_lines_before_prologue() {
        let d = doc("# hi\n\n// there\n###\n!synxl 999\n###\n!synxl 1\n!fields a\nx\n");
        assert_eq!(d.to_json(), r#"[{"a":"x"}]"#);
    }

    #[test]
    fn missing_prologue_is_a_hard_error() {
        let e = parse_lines("!fields a\nx\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::MissingPrologue);
        let e = parse_lines("").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::MissingPrologue);
        let e = parse_lines("!synxl\n!fields a\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::MissingPrologue);
        // Trailing garbage after the version is not a prologue.
        let e = parse_lines("!synxl 1 extra\n!fields a\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::MissingPrologue);
    }

    #[test]
    fn unsupported_version_is_a_hard_error() {
        let e = parse_lines("!synxl 2\n!fields a\nx\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::UnsupportedVersion);
        let e = parse_lines("!synxl 99999999999999999999\n!fields a\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::UnsupportedVersion);
    }

    #[test]
    fn record_without_field_list_is_a_hard_error() {
        let e = parse_lines("!synxl 1\nrogue record\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::NoFieldList);
        assert_eq!(e.line, 2);
    }

    #[test]
    fn field_list_can_be_redeclared_mid_document() {
        // §4.2 / §10 — records keep the schema they were parsed under.
        let src = "!synxl 1\n\
                   !fields id[type:int] ; score[type:float]\n\
                   1 ; 0.91\n\
                   # schema evolution\n\
                   !fields id[type:int] ; score[type:float] ; lang\n\
                   3 ; 0.55 ; ru\n";
        let d = doc(src);
        assert_eq!(
            d.to_json(),
            r#"[{"id":1,"score":0.91},{"id":3,"lang":"ru","score":0.55}]"#
        );
        assert_eq!(d.field_lists.len(), 2);
        assert_eq!(d.record_field_lists, vec![0, 1]);
        assert_eq!(d.field_list_for(1).unwrap().arity(), 3);
    }

    // ── §5 field list ───────────────────────────────────────

    #[test]
    fn duplicate_field_name_is_a_hard_error() {
        let e = parse_lines("!synxl 1\n!fields a ; b ; a\nx ; y ; z\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::DuplicateField);
    }

    #[test]
    fn marker_chain_is_a_hard_error() {
        let e = parse_lines("!synxl 1\n!fields port:env:default:3000\n1\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::MarkerChain);
        let e = parse_lines("!synxl 1\n!fields id[required]:env\n1\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::MarkerChain);
        // §5.2 — a single marker run is forbidden too, not just a chain.
        let e = parse_lines("!synxl 1\n!fields id:custom\n1\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::MarkerChain);
    }

    #[test]
    fn non_deterministic_hint_is_a_hard_error() {
        for src in [
            "!synxl 1\n!fields id(random)\n1\n",
            "!synxl 1\n!fields id(random:float)\n1\n",
            "!synxl 1\n!fields id[type:random:bool]\n1\n",
        ] {
            let e = parse_lines(src).unwrap_err();
            assert_eq!(e.kind, SynxlErrorKind::NonDeterministicHint, "{src}");
        }
    }

    #[test]
    fn block_with_type_is_a_hard_error() {
        let e = parse_lines("!synxl 1\n!fields m(int)[block]\n\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::BlockWithType);
        let e = parse_lines("!synxl 1\n!fields m[block, type:int]\n\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::BlockWithType);
    }

    #[test]
    fn malformed_field_lists_are_hard_errors() {
        for src in [
            "!synxl 1\n!fields\nx\n",
            "!synxl 1\n!fields a ; ; b\nx\n",
            "!synxl 1\n!fields a[required\nx\n",
            "!synxl 1\n!fields a(int\nx\n",
        ] {
            let e = parse_lines(src).unwrap_err();
            assert_eq!(e.kind, SynxlErrorKind::MalformedFieldList, "{src}");
        }
    }

    #[test]
    fn field_name_length_limit() {
        let long = "n".repeat(MAX_SYNXL_FIELD_NAME_BYTES + 1);
        let e = parse_lines(&format!("!synxl 1\n!fields {long}\nx\n")).unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::LimitExceeded);
    }

    #[test]
    fn field_count_limit() {
        let mut src = String::from("!synxl 1\n!fields ");
        for i in 0..(MAX_SYNXL_FIELDS + 1) {
            if i > 0 {
                src.push_str(" ; ");
            }
            src.push_str(&format!("f{i}"));
        }
        src.push('\n');
        let e = parse_lines(&src).unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::LimitExceeded);
    }

    #[test]
    fn unrecognised_constraint_parts_are_tolerated() {
        // §5.2 — a version-1 parser stays readable for later producers.
        let d = doc("!synxl 1\n!fields a[required, futureflag, future:thing]\n5\n");
        assert_eq!(d.to_json(), r#"[{"a":5}]"#);
        assert!(d.field_lists[0].get("a").unwrap().constraints.required);
    }

    #[test]
    fn arity_ignores_block_fields() {
        let d = doc("!synxl 1\n!fields a ; b ; m[block]\n1 ; 2\n");
        assert_eq!(d.field_lists[0].arity(), 2);
        assert!(d.diagnostics.is_empty());
        assert_eq!(d.to_json(), r#"[{"a":1,"b":2,"m":null}]"#);
    }

    // ── §6 record lines ─────────────────────────────────────

    #[test]
    fn synx_first_character_filter_does_not_apply() {
        let src = "!synxl 1\n!fields v\n-5\n/var/log/app\n@kaiserberg\n[unparsed]\n:marker\n(paren)\n";
        let d = doc(src);
        assert_eq!(
            d.to_json(),
            r#"[{"v":-5},{"v":"/var/log/app"},{"v":"@kaiserberg"},{"v":"[unparsed]"},{"v":":marker"},{"v":"(paren)"}]"#
        );
    }

    #[test]
    fn reserved_prefixes_at_indent_zero() {
        // `//` is a comment, a single `/` is data, `#` is a comment, and a
        // record meant to start with a reserved prefix must quote it.
        let d = doc("!synxl 1\n!fields v\n//comment\n/data\n# comment\n\"!bang\"\n'#quoted'\n");
        assert_eq!(d.to_json(), r##"[{"v":"/data"},{"v":"!bang"},{"v":"#quoted"}]"##);
    }

    #[test]
    fn unknown_bang_line_is_a_hard_error() {
        // §4.1 — the `!filds` typo must not silently leave the old schema in
        // effect; SYNX directives are rejected for the same reason.
        for src in [
            "!synxl 1\n!fields a\n1\n!filds a ; b\n2 ; 3\n",
            "!synxl 1\n!active\n!fields a\n1\n",
            "!synxl 1\n!fields a\n!include /etc/passwd\n1\n",
            "!synxl 1\n!fieldsx a\n1\n",
        ] {
            let e = parse_lines(src).unwrap_err();
            assert_eq!(e.kind, SynxlErrorKind::UnknownDirective, "{src}");
        }
    }

    #[test]
    fn repeated_prologue() {
        // §4.1 — shards are concatenable when the version matches.
        let d = doc("!synxl 1\n!fields a\n1\n!synxl 1\n!fields a\n2\n");
        assert_eq!(d.to_json(), r#"[{"a":1},{"a":2}]"#);
        let e = parse_lines("!synxl 1\n!fields a\n1\n!synxl 2\n!fields a\n2\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::UnsupportedVersion);
        assert_eq!(e.line, 4);
    }

    #[test]
    fn zero_arity_field_list_is_a_hard_error() {
        // §5.3.4 — an all-block field list has no record line to write.
        let e = parse_lines("!synxl 1\n!fields m[block]\n\n  m\n    k v\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::ZeroArity);
        let e = parse_lines("!synxl 1\n!fields a[block] ; b[block]\n").unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::ZeroArity);
    }

    // ── §7 inline fields ────────────────────────────────────

    #[test]
    fn quoting_and_the_unquoted_fallback() {
        let d = doc(
            "!synxl 1\n!fields a ; b ; c\n\
             \"has ; semi\" ; 'single' ; \"a\"b\" \n",
        );
        let rec = d.records[0].as_object().unwrap();
        assert_eq!(rec["a"], Value::String("has ; semi".into()));
        assert_eq!(rec["b"], Value::String("single".into()));
        // §7.1 step 3: trailing garbage after the close quote ⇒ unquoted, and
        // §8.1 must not strip the quotes a second time.
        assert_eq!(rec["c"], Value::String("\"a\"b\"".into()));
    }

    #[test]
    fn unterminated_quote_falls_back_to_unquoted() {
        let d = doc("!synxl 1\n!fields a ; b\n\"open ; still\n");
        let rec = d.records[0].as_object().unwrap();
        assert_eq!(rec["a"], Value::String("\"open".into()));
        assert_eq!(rec["b"], Value::String("still".into()));
    }

    #[test]
    fn quoted_values_bypass_casting() {
        let d = doc("!synxl 1\n!fields a ; b ; c\n\"42\" ; \"true\" ; \"null\"\n");
        assert_eq!(d.to_json(), r#"[{"a":"42","b":"true","c":"null"}]"#);
    }

    #[test]
    fn null_versus_empty_string() {
        // §7.2 — the ambiguity CSV never resolved. Note the record line cannot
        // start with a space: indent > 0 would make it block content (§3.4).
        let d = doc("!synxl 1\n!fields a ; b ; c\n; \"\" ; x\n");
        assert_eq!(d.to_json(), r#"[{"a":null,"b":"","c":"x"}]"#);
    }

    #[test]
    fn quoted_part_keeps_interior_whitespace() {
        let d = doc("!synxl 1\n!fields a ; b\n\"  padded  \"  ;   bare  \n");
        let rec = d.records[0].as_object().unwrap();
        assert_eq!(rec["a"], Value::String("  padded  ".into()));
        assert_eq!(rec["b"], Value::String("bare".into()));
    }

    #[test]
    fn only_spaces_and_tabs_are_trimmed_from_a_part() {
        // §7.1 step 4 — Unicode whitespace is content, not padding. The NBSP
        // must not lead the *line*, though: §3.3 counts it as indentation
        // (SYNX §4 ltrims Unicode whitespace), which would make the line block
        // content rather than a record.
        let d = doc("!synxl 1\n!fields a ; b\nx ; \u{a0}hello\u{a0}\n");
        assert_eq!(
            d.records[0].as_object().unwrap()["b"],
            Value::String("\u{a0}hello\u{a0}".into())
        );
        // A leading NBSP is indentation, so this line is not a record at all.
        let d = doc("!synxl 1\n!fields a\n\u{a0}hello\n");
        assert_eq!(d.to_json(), "[]");
        assert_eq!(kinds(&d), vec![DiagnosticKind::OrphanBlockLine]);
    }

    #[test]
    fn arity_mismatch_in_both_directions() {
        let d = doc("!synxl 1\n!fields a ; b ; c\n1 ; 2\n1 ; 2 ; 3 ; 4 ; 5\n");
        assert_eq!(kinds(&d), vec![DiagnosticKind::MissingFields, DiagnosticKind::ExtraFields]);
        assert_eq!(d.diagnostics[0].record_index, 0);
        assert_eq!(d.diagnostics[0].line, 3);
        assert_eq!(d.diagnostics[1].record_index, 1);
        assert_eq!(d.diagnostics[1].line, 4);
        assert_eq!(d.to_json(), r#"[{"a":1,"b":2,"c":null},{"a":1,"b":2,"c":3}]"#);
    }

    #[test]
    fn all_null_record() {
        // §7.2 — `;` sets every inline field to null at any arity, silently.
        let d = doc("!synxl 1\n!fields a\n;\n");
        assert_eq!(d.to_json(), r#"[{"a":null}]"#);
        assert!(d.diagnostics.is_empty());

        let d = doc("!synxl 1\n!fields a ; b\n;\n");
        assert_eq!(d.to_json(), r#"[{"a":null,"b":null}]"#);
        assert!(d.diagnostics.is_empty());

        // Arity 3 would otherwise raise a spurious `MissingFields`.
        let d = doc("!synxl 1\n!fields a ; b ; c\n;\t\n");
        assert_eq!(d.to_json(), r#"[{"a":null,"b":null,"c":null}]"#);
        assert!(d.diagnostics.is_empty());

        // Block fields are unaffected — the block is still parsed.
        let d = doc("!synxl 1\n!fields a ; m[block]\n;\n  m\n    k v\n");
        assert_eq!(d.to_json(), r#"[{"a":null,"m":{"k":"v"}}]"#);
        assert!(d.diagnostics.is_empty());

        // Only the exact `;` form is special: `;;` is an ordinary line of three
        // empty parts and keeps the §7.1 / §7.3 treatment.
        let d = doc("!synxl 1\n!fields a ; b\n;;\n");
        assert_eq!(d.to_json(), r#"[{"a":null,"b":null}]"#);
        assert_eq!(kinds(&d), vec![DiagnosticKind::ExtraFields]);
    }

    #[test]
    fn all_null_record_round_trips_at_every_arity() {
        // §7.2 — the writer MUST emit this form; §14.1 then holds at arity 1,
        // where no other representation exists.
        for fields in ["a", "a ; b", "a ; b ; c", "a ; b ; m[block]"] {
            let src = format!("!synxl 1\n!fields {fields}\n;\n");
            let a = doc(&src);
            let written = a.to_synxl().unwrap();
            assert!(
                written.lines().any(|l| l == ";"),
                "expected an all-null record line for `{fields}`:\n{written}"
            );
            assert_eq!(a.to_json(), doc(&written).to_json(), "{written}");
            assert!(doc(&written).diagnostics.is_empty(), "{written}");
        }
    }

    #[test]
    fn trailing_semicolon_yields_a_part() {
        let d = doc("!synxl 1\n!fields a ; b\n1 ;\n");
        assert_eq!(d.to_json(), r#"[{"a":1,"b":null}]"#);
        assert!(d.diagnostics.is_empty());
    }

    #[test]
    fn inline_comments_are_not_stripped() {
        // §7.5 — `#` and `//` are content in a dataset.
        let d = doc("!synxl 1\n!fields text\nsee https://x.dev #hashtag // not a comment\n");
        assert_eq!(
            d.records[0].as_object().unwrap()["text"],
            Value::String("see https://x.dev #hashtag // not a comment".into())
        );
    }

    // ── §8 casting ──────────────────────────────────────────

    #[test]
    fn automatic_casting() {
        let d = doc("!synxl 1\n!fields a ; b ; c ; d ; e ; f\n1 ; -2.5 ; true ; false ; null ; text\n");
        assert_eq!(
            d.to_json(),
            r#"[{"a":1,"b":-2.5,"c":true,"d":false,"e":null,"f":"text"}]"#
        );
    }

    #[test]
    fn typed_cast_failure_nulls_the_cell_only() {
        let d = doc("!synxl 1\n!fields id[type:int] ; score(float)\nnope ; 0.5\n7 ; nope\n");
        assert_eq!(kinds(&d), vec![DiagnosticKind::CastFailed, DiagnosticKind::CastFailed]);
        assert_eq!(d.to_json(), r#"[{"id":null,"score":0.5},{"id":7,"score":null}]"#);
    }

    #[test]
    fn typed_bool_and_string() {
        let d = doc("!synxl 1\n!fields a[type:bool] ; b(string) ; c[type:bool]\ntrue ; 42 ; yes\n");
        assert_eq!(d.to_json(), r#"[{"a":true,"b":"42","c":null}]"#);
        assert_eq!(kinds(&d), vec![DiagnosticKind::CastFailed]);
    }

    #[test]
    fn validation_is_opt_in() {
        let src = "!synxl 1\n!fields id[type:int, min:10] ; name[required]\n5 ; \n";
        let d = doc(src);
        assert!(d.diagnostics.is_empty());

        let d = parse_lines_with(src, &SynxlOptions { validate: true }).unwrap();
        assert_eq!(
            kinds(&d),
            vec![DiagnosticKind::ConstraintViolation, DiagnosticKind::ConstraintViolation]
        );
    }

    // ── §9 blocks ───────────────────────────────────────────

    #[test]
    fn worked_example_from_the_spec() {
        // NB: a plain (non-continued) literal — a `\` line continuation would
        // strip the leading whitespace that makes these lines a block.
        let src = "!synxl 1
!fields id[type:int, required] ; score[type:float] ; messages[block]

1 ; 0.91
  messages
    - role system
      content You are a helpful assistant.
    - role user
      content |+
          def f(x):
              return x + 1

2 ; 0.74
  messages
    - role user
      content Привет
";
        let d = doc(src);
        assert_eq!(d.len(), 2);
        assert!(d.diagnostics.is_empty());
        let mut expected = String::from(
            r#"{"id":1,"messages":[{"content":"You are a helpful assistant.","role":"system"},"#,
        );
        expected.push_str(r#"{"content":"def f(x):\n    return x + 1","role":"user"}],"score":0.91}"#);
        let mut json = String::new();
        crate::write_json(&mut json, &d.records[0]);
        assert_eq!(json, expected);
        assert_eq!(
            d.to_ndjson().lines().count(),
            2,
            "NDJSON projection is one object per line"
        );
    }

    #[test]
    fn empty_block_yields_null_block_fields() {
        let d = doc("!synxl 1\n!fields a ; m[block]\n1\n\n2\n");
        assert_eq!(d.to_json(), r#"[{"a":1,"m":null},{"a":2,"m":null}]"#);
    }

    #[test]
    fn blank_lines_do_not_terminate_a_block() {
        let d = doc("!synxl 1\n!fields a ; m[block]\n1\n\n  m\n    x 1\n\n2\n");
        assert_eq!(d.to_json(), r#"[{"a":1,"m":{"x":1}},{"a":2,"m":null}]"#);
    }

    #[test]
    fn block_key_diagnostics() {
        let d = doc("!synxl 1\n!fields a ; m[block]\n1\n  bogus 1\n  a 99\n");
        // §9.3 — sorted key order keeps this deterministic despite the HashMap.
        assert_eq!(
            kinds(&d),
            vec![DiagnosticKind::BlockFieldNotDeclared, DiagnosticKind::UnknownBlockKey]
        );
        // §11.2 — these two report the *block* line carrying the key, not the
        // record line: `a` is on line 5, `bogus` on line 4.
        assert_eq!(d.diagnostics[0].line, 5);
        assert_eq!(d.diagnostics[1].line, 4);
        assert!(d.diagnostics.iter().all(|x| x.record_index == 0));
        // The inline value stays authoritative.
        assert_eq!(d.to_json(), r#"[{"a":1,"m":null}]"#);
    }

    #[test]
    fn block_diagnostic_line_survives_nesting_and_multiline() {
        let src = "!synxl 1
!fields id ; m[block]
1
  m
    - role user
      content |+
        text
  zzz here
";
        let d = doc(src);
        assert_eq!(kinds(&d), vec![DiagnosticKind::UnknownBlockKey]);
        // `zzz` is the only unmatched top-level key, on line 8.
        assert_eq!(d.diagnostics[0].line, 8);
    }

    #[test]
    fn type_hints_inside_a_cell_are_not_interpreted() {
        // §8.3 — casting is driven exclusively by the field list.
        let d = doc("!synxl 1\n!fields a ; b\n(random) ; (int)5\n");
        assert_eq!(d.to_json(), r#"[{"a":"(random)","b":"(int)5"}]"#);
    }

    #[test]
    fn directives_inside_a_block_are_ignored() {
        // §9.4 — outside a multiline block a `!` line is discarded entirely.
        let src = "!synxl 1\n!fields a ; m[block]\n1\n  m\n    !include /etc/passwd\n    k v\n";
        let d = doc(src);
        assert_eq!(d.to_json(), r#"[{"a":1,"m":{"k":"v"}}]"#);
    }

    #[test]
    fn directives_inside_a_multiline_body_are_preserved() {
        // §9.4 — inside `|+` the very same line is data.
        let src = "!synxl 1\n!fields a ; m[block]\n1\n  m |+\n    !include /etc/passwd\n    !active\n";
        let d = doc(src);
        assert_eq!(
            d.records[0].as_object().unwrap()["m"],
            Value::String("!include /etc/passwd\n!active".into())
        );
    }

    #[test]
    fn active_mode_cannot_be_switched_on_from_a_block() {
        // §9.5 — no metadata surface, no marker resolution.
        let src = "!synxl 1\n!fields a ; m[block]\n1\n  !active\n  m\n    tax:calc 2 * 2\n";
        let d = doc(src);
        assert_eq!(d.to_json(), r#"[{"a":1,"m":{"tax":"2 * 2"}}]"#);
    }

    #[test]
    fn orphan_block_lines_are_reported_against_the_next_record() {
        // §11.2 — discarded, but never silently.
        let d = doc("!synxl 1\n!fields a\n  stray one\n5\n!fields a\n  stray two\n");
        assert_eq!(d.to_json(), r#"[{"a":5}]"#);
        assert_eq!(
            kinds(&d),
            vec![DiagnosticKind::OrphanBlockLine, DiagnosticKind::OrphanBlockLine]
        );
        // Line 3 belongs to record 0, which has not been read yet; line 6 has
        // no following record and is attached to the index one past the end.
        assert_eq!((d.diagnostics[0].record_index, d.diagnostics[0].line), (0, 3));
        assert_eq!((d.diagnostics[1].record_index, d.diagnostics[1].line), (1, 6));
    }

    // ── §13 limits ──────────────────────────────────────────

    #[test]
    fn oversized_record_is_truncated_not_rejected() {
        let mut src = String::from("!synxl 1\n!fields a ; b\n");
        src.push_str("head ; ");
        src.push_str(&"x".repeat(MAX_SYNXL_RECORD_BYTES + 16));
        src.push_str("\ntail ; ok\n");
        let d = doc(&src);
        assert_eq!(d.len(), 2, "the following record still parses");
        assert_eq!(kinds(&d), vec![DiagnosticKind::RecordTruncated]);
        assert_eq!(d.diagnostics[0].record_index, 0);
        let b = d.records[0].as_object().unwrap()["b"].as_str().unwrap();
        assert!(b.len() < MAX_SYNXL_RECORD_BYTES);
        assert_eq!(d.records[1].as_object().unwrap()["a"], Value::String("tail".into()));
    }

    #[test]
    fn field_list_count_limit() {
        let mut src = String::from("!synxl 1\n");
        for _ in 0..(MAX_SYNXL_FIELD_LISTS + 1) {
            src.push_str("!fields a\n");
        }
        let e = parse_lines(&src).unwrap_err();
        assert_eq!(e.kind, SynxlErrorKind::LimitExceeded);
    }

    #[test]
    fn truncation_respects_utf8_boundaries() {
        // §13 — "truncated at a valid UTF-8 boundary".
        let s = "aя";
        assert_eq!(truncate_utf8(s, 2), "a");
        assert_eq!(truncate_utf8(s, 3), "aя");
        assert_eq!(truncate_utf8(s, 99), "aя");
        assert_eq!(truncate_utf8("😀", 3), "");
    }

    #[test]
    fn streaming_and_whole_document_agree() {
        let src = "!synxl 1
!fields id[type:int] ; note ; m[block]
1 ; ok
  m
    k v
2 ; oops ; surplus
!fields id[type:int] ; note
3
";
        let whole = doc(src);
        let mut records = Vec::new();
        let mut diagnostics = Vec::new();
        for item in SynxlReader::new(src).unwrap() {
            let mut rec = item.unwrap();
            records.push(rec.value);
            diagnostics.append(&mut rec.diagnostics);
        }
        assert_eq!(whole.to_json(), records_to_json_array(&records));
        assert_eq!(whole.diagnostics, diagnostics);
        assert_eq!(
            kinds(&whole),
            vec![DiagnosticKind::ExtraFields, DiagnosticKind::MissingFields]
        );
    }

    #[test]
    fn a_document_may_exceed_the_synx_input_cap() {
        // §13 — the SYNX 16 MiB whole-input cap MUST NOT apply to SYNXL.
        let mut src = String::from("!synxl 1\n!fields a ; b\n");
        let row = "0123456789 ; abcdefghij\n";
        let rows = (17 * 1024 * 1024) / row.len() + 1;
        src.reserve(rows * row.len());
        for _ in 0..rows {
            src.push_str(row);
        }
        assert!(src.len() > 16 * 1024 * 1024);
        let d = doc(&src);
        assert_eq!(d.len(), rows);
        assert!(d.diagnostics.is_empty());
    }

    // ── §15.1 streaming ─────────────────────────────────────

    #[test]
    fn streaming_reader_yields_records_incrementally() {
        let src = "!synxl 1\n!fields a ; m[block]\n1\n  m\n    k v\n2 ; ignored\n";
        let mut reader = SynxlReader::new(src).unwrap();
        let first = reader.next().unwrap().unwrap();
        assert_eq!(first.index, 0);
        assert_eq!(first.line, 3);
        assert!(first.diagnostics.is_empty());
        let second = reader.next().unwrap().unwrap();
        assert_eq!(second.index, 1);
        assert_eq!(second.line, 6);
        assert_eq!(second.diagnostics.len(), 1);
        assert_eq!(second.diagnostics[0].kind, DiagnosticKind::ExtraFields);
        assert!(reader.next().is_none());
    }

    #[test]
    fn owned_reader_matches_the_borrowing_one() {
        let src = "\u{feff}!synxl 1\r\n!fields id[type:int] ; note ; m[block]\r\n1 ; ok\r\n  m\r\n    k v\r\n2 ; oops ; surplus\r\n  bogus 1\r\n";

        let borrowed: Vec<SynxlRecord> = SynxlReader::new(src)
            .unwrap()
            .map(Result::unwrap)
            .collect();

        // The reader owns the text, so it can outlive the value it was built
        // from — no `unsafe`, no keeping the source alive by hand.
        let mut owned = {
            let moved = String::from(src);
            SynxlReaderOwned::new(moved).unwrap()
        };
        assert_eq!(owned.version(), 1);
        let mut collected = Vec::new();
        for item in owned.by_ref() {
            collected.push(item.unwrap());
        }

        assert_eq!(collected, borrowed);
        assert_eq!(collected.len(), 2);
        assert_eq!(collected[1].line, 6, "BOM and CRLF must not shift line numbers");
        assert_eq!(owned.field_lists().len(), 1);
        assert_eq!(owned.text(), src);
    }

    #[test]
    fn owned_reader_is_returnable_from_a_function() {
        fn open(src: &str) -> SynxlReaderOwned {
            SynxlReaderOwned::with_options(src.to_string(), SynxlOptions { validate: true })
                .unwrap()
        }
        let mut reader = open("!synxl 1\n!fields a[required]\n;\n");
        let rec = reader.next().unwrap().unwrap();
        assert_eq!(rec.diagnostics.len(), 1);
        assert_eq!(rec.diagnostics[0].kind, DiagnosticKind::ConstraintViolation);
        assert!(reader.next().is_none());
        assert_eq!(reader.into_text().lines().count(), 3);
    }

    #[test]
    fn owned_reader_reports_the_prologue_error_eagerly() {
        let err = SynxlReaderOwned::new("nope\n".to_string()).unwrap_err();
        assert_eq!(err.kind, SynxlErrorKind::MissingPrologue);
    }

    // ── §15.1 streaming from io::BufRead ────────────────────

    /// Read a document three ways — borrowed, owned, and off a `BufRead` — and
    /// require identical records and diagnostics from all three.
    fn all_three_agree(src: &str) -> Vec<SynxlRecord> {
        let borrowed: Vec<SynxlRecord> =
            SynxlReader::new(src).unwrap().map(Result::unwrap).collect();
        let owned: Vec<SynxlRecord> = SynxlReaderOwned::new(src.to_string())
            .unwrap()
            .map(Result::unwrap)
            .collect();
        let streamed: Vec<SynxlRecord> = SynxlStreamReader::new(std::io::Cursor::new(src))
            .unwrap()
            .map(Result::unwrap)
            .collect();
        assert_eq!(owned, borrowed, "owned reader diverged");
        assert_eq!(streamed, borrowed, "io reader diverged");
        borrowed
    }

    #[test]
    fn io_streaming_matches_the_in_memory_readers() {
        let recs = all_three_agree(
            "\u{feff}!synxl 1\r
!fields id[type:int] ; note ; m[block]\r
\r
1 ; ok\r
  m\r
    - role user\r
      content |+\r
        line one\r
\r
        line two\r
2 ; oops ; surplus\r
  bogus 1\r
!fields id[type:int]\r
  orphan\r
;\r
",
        );
        assert_eq!(recs.len(), 3);
        assert_eq!(recs[0].line, 4, "BOM and CRLF must not shift line numbers");
        assert_eq!(recs[1].diagnostics.len(), 2);
        assert_eq!(recs[2].value.as_object().unwrap()["id"], Value::Null);
    }

    #[test]
    fn io_streaming_agrees_on_blocks_comments_and_diagnostics() {
        all_three_agree(
            "!synxl 1
###
!fields hidden
###
!fields a ; b ; m[block]
# comment
1 ; 2
  m
    k v

    j w
//comment
3 ; 4 ; 5
  m
    !include /etc/passwd
    q |+
      !active
;
",
        );
    }

    #[test]
    fn io_streaming_bounds_memory_on_an_oversized_record() {
        // §13 — the per-record cap is the real memory bound for a stream, and
        // it must cut at the same offset the in-memory readers cut at.
        let mut src = String::from("!synxl 1\n!fields a ; b\n");
        src.push_str("head ; ");
        src.push_str(&"x".repeat(MAX_SYNXL_RECORD_BYTES + 4096));
        src.push_str("\ntail ; ok\n");

        let streamed: Vec<SynxlRecord> = SynxlStreamReader::new(std::io::Cursor::new(&src))
            .unwrap()
            .map(Result::unwrap)
            .collect();
        let borrowed: Vec<SynxlRecord> =
            SynxlReader::new(&src).unwrap().map(Result::unwrap).collect();

        assert_eq!(streamed.len(), 2, "the record after the oversized one survives");
        assert_eq!(streamed[0].diagnostics[0].kind, DiagnosticKind::RecordTruncated);
        assert_eq!(
            streamed[0].value.as_object().unwrap()["b"],
            borrowed[0].value.as_object().unwrap()["b"],
            "both readers must cut at the same byte"
        );
        assert_eq!(streamed[1].value, borrowed[1].value);
    }

    #[test]
    fn io_streaming_bounds_memory_on_an_oversized_block() {
        let mut src = String::from("!synxl 1\n!fields a ; m[block]\n1\n  m |+\n");
        let line = format!("    {}\n", "y".repeat(4095));
        for _ in 0..((MAX_SYNXL_RECORD_BYTES / line.len()) + 2) {
            src.push_str(&line);
        }
        src.push_str("2\n");

        let streamed: Vec<SynxlRecord> = SynxlStreamReader::new(std::io::Cursor::new(&src))
            .unwrap()
            .map(Result::unwrap)
            .collect();
        let borrowed: Vec<SynxlRecord> =
            SynxlReader::new(&src).unwrap().map(Result::unwrap).collect();

        assert_eq!(streamed.len(), 2);
        assert_eq!(streamed[0].diagnostics[0].kind, DiagnosticKind::RecordTruncated);
        assert_eq!(streamed[0].value, borrowed[0].value);
        assert_eq!(streamed[1].value, borrowed[1].value);
    }

    #[test]
    fn io_streaming_survives_a_line_without_a_newline() {
        // A hostile document with no `LF` at all cannot be allowed to grow the
        // line buffer without bound; the cap applies to a single line too.
        let mut src = String::from("!synxl 1\n!fields a\n");
        src.push_str(&"z".repeat(MAX_SYNXL_RECORD_BYTES + 1024));
        let recs: Vec<SynxlRecord> = SynxlStreamReader::new(std::io::Cursor::new(&src))
            .unwrap()
            .map(Result::unwrap)
            .collect();
        assert_eq!(recs.len(), 1);
        assert_eq!(recs[0].diagnostics[0].kind, DiagnosticKind::RecordTruncated);
        let a = recs[0].value.as_object().unwrap()["a"].as_str().unwrap();
        assert_eq!(a.len(), MAX_SYNXL_RECORD_BYTES);
    }

    #[test]
    fn io_streaming_separates_format_errors_from_io_errors() {
        // Format condition.
        let err = SynxlStreamReader::new(std::io::Cursor::new("nope\n")).unwrap_err();
        assert_eq!(err.as_format().unwrap().kind, SynxlErrorKind::MissingPrologue);
        assert!(err.as_io().is_none());

        let mut reader =
            SynxlStreamReader::new(std::io::Cursor::new("!synxl 1\n!fields a\n1\n!filds a\n2\n"))
                .unwrap();
        assert!(reader.next().unwrap().is_ok());
        let err = reader.next().unwrap().unwrap_err();
        assert_eq!(err.as_format().unwrap().kind, SynxlErrorKind::UnknownDirective);
        assert!(reader.next().is_none(), "iteration stops after a hard error");

        // I/O condition — invalid UTF-8 is not a format verdict (§3.1).
        let bad = [b'!', b's', b'y', b'n', b'x', b'l', b' ', b'1', b'\n', 0xff, 0xfe, b'\n'];
        let mut reader = SynxlStreamReader::new(std::io::Cursor::new(&bad[..])).unwrap();
        let err = reader.next().unwrap().unwrap_err();
        assert!(err.as_format().is_none());
        assert_eq!(err.as_io().unwrap().kind(), std::io::ErrorKind::InvalidData);
    }

    #[test]
    fn io_streaming_reports_a_failing_source() {
        #[derive(Debug)]
        struct Boom;
        impl std::io::Read for Boom {
            fn read(&mut self, _: &mut [u8]) -> std::io::Result<usize> {
                Err(std::io::Error::new(std::io::ErrorKind::BrokenPipe, "boom"))
            }
        }
        let err = SynxlStreamReader::new(std::io::BufReader::new(Boom)).unwrap_err();
        assert_eq!(err.as_io().unwrap().kind(), std::io::ErrorKind::BrokenPipe);
    }

    // ── §15.3 field-list source ─────────────────────────────

    #[test]
    fn field_list_keeps_its_source_line() {
        // A splitting tool must re-emit the field list in effect verbatim.
        let d = doc("!synxl 1\n!fields  id[type:int]  ;  name \n1 ; x\n!fields a\n2\n");
        assert_eq!(d.field_lists[0].source(), "!fields  id[type:int]  ;  name");
        assert_eq!(d.field_lists[0].line, 2);
        assert_eq!(d.field_lists[1].source(), "!fields a");
        assert_eq!(d.field_lists[1].line, 4);
        // Programmatically built lists have none.
        assert_eq!(FieldList::new(vec![FieldDecl::new("a")]).source(), "");

        // The same text reaches a streaming consumer, which is where §15.3
        // shard emission actually happens.
        let mut reader = SynxlReader::new("!synxl 1\n!fields  a ; b\n1 ; 2\n").unwrap();
        reader.next();
        assert_eq!(reader.field_list().unwrap().source(), "!fields  a ; b");
    }

    #[test]
    fn streaming_reader_reports_a_mid_document_hard_error_once() {
        let src = "!synxl 1\n!fields a\n1\n!fields a ; a\n2\n";
        let mut reader = SynxlReader::new(src).unwrap();
        assert!(reader.next().unwrap().is_ok());
        let err = reader.next().unwrap().unwrap_err();
        assert_eq!(err.kind, SynxlErrorKind::DuplicateField);
        assert!(reader.next().is_none(), "iteration stops after a hard error");
    }

    // ── §14 writer ──────────────────────────────────────────

    fn round_trip(src: &str) {
        let a = doc(src);
        let written = a.to_synxl().unwrap();
        let b = doc(&written);
        assert_eq!(
            a.to_json(),
            b.to_json(),
            "round-trip mismatch\n--- written ---\n{written}"
        );
    }

    #[test]
    fn round_trip_scalars_and_quoting() {
        round_trip(
            "!synxl 1\n!fields a ; b ; c ; d ; e ; f ; g\n\
             1 ; \"42\" ; \"has ; semi\" ; ; \"\" ; -2.5 ; true\n",
        );
    }

    #[test]
    fn round_trip_reserved_prefixes_and_padding() {
        round_trip(
            "!synxl 1\n!fields a ; b ; c ; d\n\
             \"#tag\" ; \"//path\" ; \"!bang\" ; \"  padded  \"\n",
        );
    }

    #[test]
    fn round_trip_blocks_and_schema_evolution() {
        round_trip(
            "!synxl 1
!fields id[type:int, required] ; score[type:float] ; messages[block]
1 ; 0.91
  messages
    - role system
      content You are a helpful assistant.
    - role user
      content |+
          def f(x):
              return x + 1
!fields id[type:int] ; lang ; messages[block]
3 ; ru
  messages
    - role user
      content Как дела?
",
        );
    }

    #[test]
    fn writer_promotes_multiline_values_to_a_block() {
        // §14.3 — an LF forces promotion even though the field is inline.
        let fields = vec![FieldDecl::new("id"), FieldDecl::new("text")];
        let mut rec = Map::default();
        rec.insert("id".to_string(), Value::Int(1));
        rec.insert("text".to_string(), Value::String("line one\n  line two".into()));
        let records = vec![Value::Object(rec)];
        let out = write_lines(&fields, &records).unwrap();
        assert!(out.contains("text[block]"), "{out}");
        assert!(out.contains("|+"), "{out}");
        let back = doc(&out);
        assert_eq!(back.to_json(), records_to_json_array(&records));
    }

    #[test]
    fn writer_promotes_values_that_cannot_be_quoted() {
        // A value with a `;` and both quote characters has no inline form.
        let fields = vec![FieldDecl::new("id"), FieldDecl::new("a")];
        let mut rec = Map::default();
        rec.insert("id".to_string(), Value::Int(1));
        rec.insert("a".to_string(), Value::String("mix \" and ' and ; here".into()));
        let records = vec![Value::Object(rec)];
        let out = write_lines(&fields, &records).unwrap();
        assert!(out.contains("a[block]"), "{out}");
        let back = doc(&out);
        assert_eq!(back.to_json(), records_to_json_array(&records));
    }

    #[test]
    fn writer_rejects_an_unwritable_value() {
        // §14.3 — the value needs quoting, holds both quote characters (so no
        // quoting is available) and a `;` (so it cannot fall back to a bare
        // part either). Promoting it is the only option, and promoting the one
        // and only column would leave arity 0 — which §5.3.4 rejects. The
        // writer must say so, not emit a document its own parser refuses.
        let fields = vec![FieldDecl::new("a")];
        let mut rec = Map::default();
        rec.insert("a".to_string(), Value::String("mix \" and ' and ; here".into()));
        let records = vec![Value::Object(rec)];

        let err = write_lines(&fields, &records).unwrap_err();
        assert_eq!(err.kind, SynxlErrorKind::Unwritable);

        // Same value through a document.
        let doc = SynxlDocument {
            version: 1,
            records,
            field_lists: vec![FieldList::new(fields)],
            record_field_lists: vec![0],
            record_lines: vec![3],
            diagnostics: Vec::new(),
        };
        assert_eq!(doc.to_synxl().unwrap_err().kind, SynxlErrorKind::Unwritable);
    }

    #[test]
    fn writer_keeps_one_column_inline_instead_of_zero_arity() {
        // §5.3.4 — promoting every column would produce an unparsable document,
        // so the last inline column stays inline even when it wants quoting.
        let fields = vec![FieldDecl::new("a")];
        let mut rec = Map::default();
        rec.insert("a".to_string(), Value::String("'x\"y".into()));
        let records = vec![Value::Object(rec)];
        let out = write_lines(&fields, &records).unwrap();
        assert!(!out.contains("[block]"), "{out}");
        let back = doc(&out);
        assert_eq!(back.to_json(), records_to_json_array(&records));
    }

    #[test]
    fn writer_refuses_a_lone_text_that_reads_back_as_something_else() {
        // `'"'` alone on its line is a quoted `"`; `#'"` is a comment.
        for text in ["'\"'", "#'\"", "!'\"", "//'\""] {
            let mut rec = Map::default();
            rec.insert("a".to_string(), Value::String(text.into()));
            let err = write_lines(&[FieldDecl::new("a")], &[Value::Object(rec)]).unwrap_err();
            assert_eq!(err.kind, SynxlErrorKind::Unwritable, "{text}");
        }
    }

    #[test]
    fn writer_keeps_both_quotes_and_the_edges_a_block_would_lose() {
        // §14.1 — a `|+` body drops whitespace at its edges and a bare `CR`, so
        // these stay on the line, where the reader took them from.
        for body in [
            "a ; b\n'x' \"y\"\u{a0} ; 2\n",
            "a ; b\n1 ; \u{a0}'x' \"y\"\n",
            "a ; b\n'x\r\"y\" ; 2\n",
            "a ; b\n1 ; 'x' \"y\"\r ;\n",
            "a ; b\n'x' \"y\" ; \u{a0}'x' \"y\"\n",
            "a\n'x' \"y\"\u{a0}\n",
            "a\nx\ry\n",
        ] {
            let d = doc(&format!("!synxl 1\n!fields {body}"));
            let out = d.to_synxl().unwrap();
            assert_eq!(doc(&out).to_json(), d.to_json(), "{out:?}");
        }
        // A quote that would find its pair in the next field still moves out.
        let d = doc("!synxl 1\n!fields a ; b\n'x \"q\" ; \"1'\"\n");
        assert_eq!(d.to_synxl().unwrap(), "!synxl 1\n!fields a[block]; b\n1'\n  a 'x \"q\"\n");
    }

    #[test]
    fn writer_output_is_a_valid_document_without_records() {
        let d = doc("!synxl 1\n!fields a ; b\n");
        assert_eq!(d.to_synxl().unwrap(), "!synxl 1\n!fields a; b\n");
        assert_eq!(doc(&d.to_synxl().unwrap()).to_json(), "[]");
    }

    #[test]
    fn write_lines_emits_the_canonical_shape() {
        let d = doc("!synxl 1\n!fields id[type:int] ; name\n1 ; Wario\n");
        let out = d.to_synxl().unwrap();
        assert_eq!(out, "!synxl 1\n!fields id[type:int]; name\n1; Wario\n");
    }

    #[test]
    fn float_round_trips_through_exponent_form() {
        let fields = vec![FieldDecl::new("a"), FieldDecl::new("b"), FieldDecl::new("c")];
        let mut rec = Map::default();
        rec.insert("a".to_string(), Value::Float(1e300));
        rec.insert("b".to_string(), Value::Float(5.0));
        rec.insert("c".to_string(), Value::Float(f64::NAN));
        let records = vec![Value::Object(rec)];
        let out = write_lines(&fields, &records).unwrap();
        let back = doc(&out);
        assert_eq!(back.to_json(), records_to_json_array(&records));
    }

    // ── §12 projections ─────────────────────────────────────

    #[test]
    fn ndjson_projection() {
        let d = doc("!synxl 1\n!fields a ; b\n1 ; x\n2 ; y\n");
        assert_eq!(d.to_ndjson(), "{\"a\":1,\"b\":\"x\"}\n{\"a\":2,\"b\":\"y\"}\n");
    }

    #[test]
    fn keys_are_sorted_in_the_projection() {
        let d = doc("!synxl 1\n!fields z ; a ; m\n1 ; 2 ; 3\n");
        assert_eq!(d.to_json(), r#"[{"a":2,"m":3,"z":1}]"#);
    }

    // ── splitter unit coverage ──────────────────────────────

    #[test]
    fn splitter_edge_cases() {
        let parts: Vec<Part> = PartSplitter::new("a;b").collect();
        assert_eq!(parts.len(), 3 - 1);
        let parts: Vec<Part> = PartSplitter::new("").collect();
        assert_eq!(parts, vec![Part { text: "", quoted: false }]);
        let parts: Vec<Part> = PartSplitter::new("'x' ; \"y\"").collect();
        assert_eq!(
            parts,
            vec![
                Part { text: "x", quoted: true },
                Part { text: "y", quoted: true }
            ]
        );
        // Close quote followed by garbage ⇒ unquoted, garbage included.
        let parts: Vec<Part> = PartSplitter::new("'x'y ; z").collect();
        assert_eq!(parts[0], Part { text: "'x'y", quoted: false });
        // A `;` inside quotes is not a delimiter.
        let parts: Vec<Part> = PartSplitter::new("\"a;b\"").collect();
        assert_eq!(parts, vec![Part { text: "a;b", quoted: true }]);
    }
}

#[cfg(test)]
mod hardening_tests {
    use super::*;
    use crate::{parse, Synx};

    fn obj(pairs: Vec<(&str, Value)>) -> Value {
        Value::Object(pairs.into_iter().map(|(k, v)| (k.to_string(), v)).collect())
    }

    // S4-15: a type or a constraint is written into the `!fields` line as it is.
    #[test]
    fn field_declarations_cannot_carry_lines_or_fields() {
        let rec = vec![obj(vec![("a", Value::Int(1))])];
        let mut hint = FieldDecl::new("a");
        hint.type_hint = Some("int)\n!fields evil\n42\n!fields a(int".to_string());
        assert_eq!(write_lines(&[hint], &rec).unwrap_err().kind, SynxlErrorKind::Unwritable);

        for (set, name) in [
            (Box::new(|f: &mut FieldDecl| f.type_hint = Some("a;b".into())) as Box<dyn Fn(&mut FieldDecl)>, "hint ;"),
            (Box::new(|f: &mut FieldDecl| f.type_hint = Some("a)b".into())), "hint )"),
            (Box::new(|f: &mut FieldDecl| f.constraints.type_name = Some("int]\n!fields x".into())), "type"),
            (Box::new(|f: &mut FieldDecl| f.constraints.pattern = Some("^a;b$".into())), "pattern ;"),
            (Box::new(|f: &mut FieldDecl| f.constraints.enum_values = Some(vec!["x".into(), "y\n1".into()])), "enum"),
        ] {
            let mut f = FieldDecl::new("a");
            set(&mut f);
            assert_eq!(write_lines(&[f], &rec).unwrap_err().kind, SynxlErrorKind::Unwritable, "{}", name);
        }
        // What a reader accepts is still written.
        let mut ok = FieldDecl::new("a");
        ok.type_hint = Some("date-time".into());
        ok.constraints.pattern = Some("^[a-z]{1,3}$".into());
        let out = write_lines(&[ok], &rec).unwrap();
        assert!(out.contains("!fields a(date-time)[pattern:^[a-z]{1,3}$]"), "{}", out);
    }

    // S1-10: a block value that has no rendering is refused, not rewritten.
    #[test]
    fn a_block_value_without_a_rendering_is_refused() {
        let fields = [FieldDecl::new("id"), FieldDecl::new_block("m")];
        let forged = vec![obj(vec![("id", Value::Int(1)), ("m", Value::Array(vec![Value::String("a\n2; FORGED".into())]))])];
        assert_eq!(write_lines(&fields, &forged).unwrap_err().kind, SynxlErrorKind::Unwritable);
        let matrix = vec![obj(vec![("id", Value::Int(1)), ("m", Value::Array(vec![Value::Array(vec![Value::Int(1)])]))])];
        assert_eq!(write_lines(&fields, &matrix).unwrap_err().kind, SynxlErrorKind::Unwritable);
        let key = vec![obj(vec![("id", Value::Int(1)), ("m", obj(vec![("a\n9", Value::Int(1))]))])];
        assert_eq!(write_lines(&fields, &key).unwrap_err().kind, SynxlErrorKind::Unwritable);
        let marker = vec![obj(vec![("id", Value::Int(1)), ("m", obj(vec![("port:env", Value::Int(1))]))])];
        assert_eq!(write_lines(&fields, &marker).unwrap_err().kind, SynxlErrorKind::Unwritable);
        // A multi-line string under a key is a `|+` block, as before.
        let text = vec![obj(vec![("id", Value::Int(1)), ("m", obj(vec![("k", Value::String("a\nb".into()))]))])];
        let out = write_lines(&fields, &text).unwrap();
        assert_eq!(parse_lines(&out).unwrap().to_json(), records_to_json_array(&text));
    }

    // S1-06: a secret in an inline column is its mask.
    #[test]
    fn an_inline_secret_is_written_as_its_mask() {
        let rec = vec![obj(vec![("id", Value::Int(1)), ("token", Value::Secret("hunter2".into()))])];
        let out = write_lines(&[FieldDecl::new("id"), FieldDecl::new("token")], &rec).unwrap();
        assert!(!out.contains("hunter2"), "{}", out);
        assert_eq!(out, "!synxl 1\n!fields id; token\n1; [SECRET]\n");
        let mut typed = FieldDecl::new("token");
        typed.type_hint = Some("int".into());
        let out = write_lines(&[FieldDecl::new("id"), typed], &rec).unwrap();
        assert!(out.ends_with("1; \"[SECRET]\"\n"), "{}", out);
    }

    // B-082: a key declared on one line and given its value on another comes
    // back from `.synxb` with the same value and the same declarations.
    #[test]
    fn decompile_keeps_a_value_given_after_its_declaration() {
        let docs = [
            "!active\nx(int)\nx h\n",
            "!active\nb:join\nb\n",
            "!active\na:inherit\na x\n",
            "!active\nb(int)|\n",
            "!active\nt:\n- 2\n",
            "!active\nt\n- 2\n",
            "!active\nl\n  - x(int)\n    x h\n    y 1\n",
            "!active\ng\n  x(int)\n  x h\n  b:join\n  b\n    c 1\n",
            // Lines that already read back stay one line each.
            "!active\nport:env:default:8080 PORT\nn(int) 5\nr:random 90 10\n  - a\n  - b\n",
        ];
        for doc in docs {
            let before = parse(doc);
            let text = Synx::decompile(&Synx::compile(doc, false)).unwrap();
            let after = parse(&text);
            assert_eq!(crate::to_json(&after.root), crate::to_json(&before.root), "{doc:?} → {text:?}");
            assert!(after.metadata == before.metadata, "{doc:?} → {text:?}");
            assert_eq!(after.mode, before.mode, "{doc:?} → {text:?}");
        }
        let text = Synx::decompile(&Synx::compile("!active\nport:env:default:8080 PORT\nn(int) 5\n", false)).unwrap();
        assert_eq!(text, "!active\n\nport:env:default:8080 PORT\nn(int) 5\n");
    }

    // B-021 / S5-06: what `stringify` writes has the lines it was given, no more.
    #[test]
    fn stringify_keeps_keys_and_items_on_their_lines() {
        let value = obj(vec![
            ("a\n!active\nleak:env PATH", Value::Int(1)),
            ("list", Value::Array(vec![Value::String("x\n!include ../../secret.synx s".into()), Value::String("ok".into())])),
            ("!active", obj(vec![])),
            ("!include", Value::String("x.synx s".into())),
            ("#!mode:active", obj(vec![])),
            ("port:env", Value::String("HOME".into())),
            ("my key", Value::Int(2)),
            ("x[min:1]", Value::Int(3)),
            ("e(int)", Value::String("z".into())),
            ("- d", Value::Int(4)),
            ("", Value::Int(5)),
            ("fine_key", Value::Int(6)),
            ("кл\u{a0}юч", Value::Int(7)),
        ]);
        let text = Synx::stringify(&value);
        let back = parse(&text);
        assert_eq!(back.mode, crate::Mode::Static, "{}", text);
        assert!(back.includes.is_empty() && back.uses.is_empty(), "{}", text);
        let root = back.root.as_object().unwrap();
        // Thirteen keys in, thirteen keys out — each on one line, none a marker.
        assert_eq!(root.len(), 13, "{}", text);
        assert_eq!(root["fine_key"], Value::Int(6));
        assert_eq!(root["кл\u{a0}юч"], Value::Int(7));
        assert_eq!(root["port_env"], Value::String("HOME".into()));
        assert_eq!(root["my_key"], Value::Int(2));
        assert_eq!(root["_active"], Value::Object(Default::default()));
        assert_eq!(root["list"].as_array().unwrap().len(), 2);
        assert_eq!(text.lines().filter(|l| !l.starts_with(' ')).count(), 13);
        // The same text resolved as an active document reads nothing.
        let mut active = parse(&format!("!active\n{}", text));
        crate::resolve(&mut active, &crate::Options { env: Some([("HOME".to_string(), "/h".to_string()), ("PATH".to_string(), "/p".to_string())].into_iter().collect()), ..Default::default() });
        let json = crate::to_json(&active.root);
        assert!(!json.contains("/h") && !json.contains("/p"), "{}", json);
    }

    // B-021: keys that are renamed on the way out never share a name.
    #[test]
    fn renamed_keys_do_not_collide() {
        let value = obj(vec![
            ("a b", Value::Int(1)),
            ("a_b", Value::Int(2)),
            ("a:b", Value::Int(3)),
            ("a_b_2", Value::Int(4)),
            ("a(b", Value::Int(5)),
            ("items", Value::Array(vec![obj(vec![("x y", Value::Int(6)), ("x:y", Value::Int(7)), ("x_y", Value::Int(8))])])),
        ]);
        let check = |text: &str| {
            let back = parse(text);
            let root = back.root.as_object().unwrap();
            assert_eq!(root.len(), 6, "{}", text);
            assert_eq!(root["a_b"], Value::Int(2));
            assert_eq!(root["a_b_2"], Value::Int(4));
            // In the order of the object's keys: `a b`, then `a:b`, then `a(b`.
            assert_eq!(root["a_b_3"], Value::Int(1));
            assert_eq!(root["a_b_4"], Value::Int(3));
            assert_eq!(root["a_b_5"], Value::Int(5));
            let item = root["items"].as_array().unwrap()[0].as_object().unwrap();
            assert_eq!(item.len(), 3, "{}", text);
            assert_eq!((&item["x_y"], &item["x_y_2"], &item["x_y_3"]), (&Value::Int(8), &Value::Int(6), &Value::Int(7)));
        };
        check(&Synx::stringify(&value));
        // The writer of documents with declarations (`decompile`) names keys the same way.
        let mut declared = String::new();
        write_synx_declared(&mut declared, &value, &Map::default());
        check(&declared);

        // Every key of one name gets a number of its own.
        let mut many = Map::default();
        for i in 0..4096u32 {
            let key: String = (0..12).map(|bit| if i >> bit & 1 == 1 { ':' } else { '[' }).collect();
            many.insert(format!("k{}", key), Value::Int(i as i64));
        }
        let back = parse(&Synx::stringify(&Value::Object(many)));
        assert_eq!(back.root.as_object().unwrap().len(), 4096);
    }

    // B-021.5: a key the reader refuses is renamed like any key it would
    // misread — the value under it is not lost with it.
    #[test]
    fn keys_the_reader_refuses_are_renamed() {
        let value = obj(vec![
            ("constructor", Value::Int(1)),
            ("prototype", Value::Int(2)),
            ("a", obj(vec![("__proto__", Value::Int(3)), ("kept", Value::Int(4))])),
            ("items", Value::Array(vec![obj(vec![("constructor", Value::Int(5)), ("x", Value::Int(6))])])),
            // The plain name is taken, so the renamed key moves on.
            ("constructor_", Value::Int(7)),
        ]);
        let check = |text: &str| {
            let back = parse(text);
            let root = back.root.as_object().unwrap();
            assert_eq!(root.len(), 5, "{}", text);
            assert_eq!(root["constructor_"], Value::Int(7));
            assert_eq!(root["constructor__2"], Value::Int(1));
            assert_eq!(root["prototype_"], Value::Int(2));
            let a = root["a"].as_object().unwrap();
            assert_eq!((&a["__proto___"], &a["kept"]), (&Value::Int(3), &Value::Int(4)));
            let item = root["items"].as_array().unwrap()[0].as_object().unwrap();
            assert_eq!((&item["constructor_"], &item["x"]), (&Value::Int(5), &Value::Int(6)));
        };
        check(&Synx::stringify(&value));
        let mut declared = String::new();
        write_synx_declared(&mut declared, &value, &Map::default());
        check(&declared);
    }

    // B-021 (returned): on the `- ` line the key and the value are cut as one
    // text, so a value that begins with `#` or `//` is not written there.
    #[test]
    fn a_comment_like_value_does_not_ride_the_dash_line() {
        for head in ["//", "#", "#c", "// note", "//x"] {
            let value = obj(vec![("l", Value::Array(vec![obj(vec![("b", Value::String(head.into())), ("t", Value::Int(1))])]))]);
            let text = Synx::stringify(&value);
            assert_eq!(parse(&text).root, value, "{:?} via {}", head, text);
            let one = obj(vec![("l", Value::Array(vec![obj(vec![("only", Value::String(head.into()))])]))]);
            let text = Synx::stringify(&one);
            assert_eq!(parse(&text).root, one, "{:?} via {}", head, text);
            let mut declared = String::new();
            write_synx_declared(&mut declared, &value, &Map::default());
            assert_eq!(parse(&declared).root, value, "{:?} via {}", head, declared);
        }
    }

    // A block field opens its block with its own name: that name is a SYNX key.
    #[test]
    fn a_block_field_name_is_a_synx_key() {
        let value = obj(vec![("k", Value::Int(1))]);
        for name in ["-m", "#m", "/m", "!m"] {
            let rec = vec![obj(vec![("id", Value::Int(1)), (name, value.clone())])];
            let err = write_lines(&[FieldDecl::new("id"), FieldDecl::new_block(name)], &rec).unwrap_err();
            assert_eq!(err.kind, SynxlErrorKind::Unwritable, "{}", name);
        }
        let rec = vec![obj(vec![("id", Value::Int(1)), ("m", obj(vec![("!k", Value::Int(1))]))])];
        let err = write_lines(&[FieldDecl::new("id"), FieldDecl::new_block("m")], &rec).unwrap_err();
        assert_eq!(err.kind, SynxlErrorKind::Unwritable);
    }

    // A long field list is looked up by index; a short one by scan. Same answers.
    #[test]
    fn field_lookup_by_name() {
        let many: Vec<FieldDecl> = (0..200).map(|i| FieldDecl::new(format!("f{}", i))).collect();
        let list = FieldList::new(many);
        assert_eq!(list.get("f0").unwrap().name, "f0");
        assert_eq!(list.get("f199").unwrap().name, "f199");
        assert!(list.get("f200").is_none());
        let few = FieldList::new(vec![FieldDecl::new("a"), FieldDecl::new_block("b")]);
        assert!(few.get("b").unwrap().block);
        assert!(few.get("c").is_none());
        // Parsed lists still reject a repeated name, long or short.
        let mut src = String::from("!synxl 1\n!fields ");
        for i in 0..100 {
            src.push_str(&format!("f{};", i));
        }
        src.push_str("f7\n1\n");
        assert_eq!(parse_lines(&src).unwrap_err().kind, SynxlErrorKind::DuplicateField);
    }

    // The stream reader holds one record: blank lines inside a block count.
    #[test]
    fn stream_reader_and_memory_reader_agree_past_blank_lines() {
        let mut src = String::from("!synxl 1\n!fields a ; m[block]\n1\n  m |+\n    first\n");
        for _ in 0..2000 {
            src.push_str("          \n");
        }
        src.push_str("    last\n2\n  m\n    k v\n\n\n3\n");
        let streamed: Vec<SynxlRecord> =
            SynxlStreamReader::new(std::io::Cursor::new(&src)).unwrap().map(Result::unwrap).collect();
        let borrowed: Vec<SynxlRecord> = SynxlReader::new(&src).unwrap().map(Result::unwrap).collect();
        assert_eq!(streamed, borrowed);
        assert_eq!(streamed.len(), 3);
        assert_eq!(streamed[0].value.as_object().unwrap()["m"], Value::String("first\nlast".into()));
    }

    // SYNX takes a value's outer quotes off without looking between them, so
    // a text with both kinds may stand in quotes too. In a list it was written
    // as it is and lost its own; on a key the `|+` body lost its edges.
    #[test]
    fn a_text_with_both_quotes_is_written_so_that_it_reads_back() {
        let texts = ["'a\"b'", "\"it's\"", "'\"", " it's \"so\"", "it's \"so\"\u{a0}", "'\"\r", "'\" # ' \"", "say \"it's\""];
        for text in texts {
            let v = || Value::String(text.into());
            // The comment ` #` starts has no form on a list's line (B-021.6).
            if !text.contains(" #") {
                let list = obj(vec![("l", Value::Array(vec![v(), Value::Int(1)]))]);
                assert_eq!(parse(&Synx::stringify(&list)).root, list, "{}", Synx::stringify(&list));
            }
            for tree in [
                obj(vec![("k", v())]),
                obj(vec![("l", Value::Array(vec![obj(vec![("k", v()), ("m", v())])]))]),
                obj(vec![("l", Value::Array(vec![obj(vec![("k", v())])]))]),
            ] {
                if text == "'\" # ' \"" {
                    continue;
                }
                let written = Synx::stringify(&tree);
                assert_eq!(parse(&written).root, tree, "{}", written);
            }
            // In a block field of its own.
            let fields = [FieldDecl::new("id"), FieldDecl::new_block("m")];
            let rec = vec![obj(vec![("id", Value::Int(1)), ("m", v())])];
            let written = write_lines(&fields, &rec).unwrap();
            assert_eq!(parse_lines(&written).unwrap().records, rec, "{}", written);
        }
        // What a `|+` body holds is written in one, as before.
        assert_eq!(Synx::stringify(&obj(vec![("k", Value::String("'a\"b'".into()))])), "k |+\n  'a\"b'\n");
    }

    // Only an `LF` ends a line: an item with a bare `CR` in it is one line.
    #[test]
    fn a_carriage_return_in_a_list_item_is_written() {
        let src = "!synxl 1\n!fields a; m[block]\n1\n  m\n    - x\ry\n    - \"z\r\"\n";
        let doc = parse_lines(src).unwrap();
        let items = doc.records[0].as_object().unwrap()["m"].as_array().unwrap().clone();
        assert_eq!(items, [Value::String("x\ry".into()), Value::String("z\r".into())]);
        let written = write_document(&doc).unwrap();
        assert_eq!(parse_lines(&written).unwrap().records, doc.records);
        // A masked value is written as its mask, whatever it holds.
        let secret = vec![obj(vec![("a", Value::Int(1)), ("m", Value::Array(vec![Value::Secret("x\ny".into())]))])];
        assert!(write_lines(doc.field_lists[0].fields(), &secret).unwrap().contains("- [SECRET]\n"));
    }

    // A value alone on its line because every column asked for a block was
    // compared as text; the column's type then turned it into null.
    #[test]
    fn the_last_inline_column_is_not_one_that_casts_its_text_away() {
        let field = |hint: &str| {
            let doc = parse_lines(&format!("!synxl 1\n!fields a({})\n", hint)).unwrap();
            doc.field_lists[0].fields().to_vec()
        };
        let rec = vec![obj(vec![("a", Value::String("'\"".into()))])];
        for hint in ["int", "float", "bool"] {
            assert_eq!(write_lines(&field(hint), &rec).unwrap_err().kind, SynxlErrorKind::Unwritable, "{}", hint);
        }
        // The same after a record that has no value there.
        let rows = vec![obj(vec![("a", Value::Null)]), obj(vec![("a", Value::String("'#\"".into()))])];
        assert_eq!(write_lines(&field("bool"), &rows).unwrap_err().kind, SynxlErrorKind::Unwritable);
        for hint in ["string", "text"] {
            let written = write_lines(&field(hint), &rec).unwrap();
            assert_eq!(parse_lines(&written).unwrap().records, rec, "{}", written);
        }
    }

    // A number or a bool of another type than the column's was written there
    // and came back as null.
    #[test]
    fn a_value_the_column_type_does_not_take_is_not_lost() {
        let fields = parse_lines("!synxl 1\n!fields i(int); f(float); b(bool); s(string); x\n").unwrap();
        let fields = fields.field_lists[0].fields().to_vec();
        let row = |i: Value, f: Value, b: Value| {
            obj(vec![("i", i), ("f", f), ("b", b), ("s", Value::String("t".into())), ("x", Value::Int(1))])
        };
        let back = |rows: &[Value]| parse_lines(&write_lines(&fields, rows).unwrap()).unwrap();
        // A whole float is an integer in an integer column, which stays one.
        let doc = back(&[row(Value::Float(7.0), Value::Int(7), Value::Bool(true))]);
        assert!(doc.diagnostics.is_empty());
        assert!(!doc.field_lists[0].fields()[0].block);
        assert_eq!(doc.records[0], row(Value::Int(7), Value::Float(7.0), Value::Bool(true)));
        for (i, f, b) in [
            (Value::Float(1.5), Value::Float(0.5), Value::Bool(false)),
            (Value::Float(1e19), Value::Bool(true), Value::Int(1)),
            (Value::Bool(true), Value::Null, Value::Float(0.5)),
        ] {
            let rows = [row(i, f, b), row(Value::Int(1), Value::Float(2.5), Value::Bool(true))];
            let doc = back(&rows);
            assert!(doc.diagnostics.is_empty(), "{:?}", doc.diagnostics);
            assert_eq!(doc.records, rows);
        }
        // Not a number is null in every column.
        assert_eq!(back(&[row(Value::Float(f64::NAN), Value::Null, Value::Null)]).records[0].as_object().unwrap()["i"], Value::Null);
        // With no other column there is nowhere to put it.
        let alone = write_lines(&fields[..1], &[obj(vec![("i", Value::Float(1.5))])]).unwrap_err();
        assert_eq!(alone.kind, SynxlErrorKind::Unwritable);
    }

    // Floats are written with `ryu`: as short as `{}` writes them, and read
    // back as the same number. Of two shortest texts equally near `{}` takes
    // the upper and `ryu` the even one, as JSON and JavaScript do.
    #[test]
    fn floats_are_written_in_their_shortest_form() {
        let mut bits = 0x9e37_79b9_7f4a_7c15u64;
        let check = |f: f64| {
            if !f.is_finite() {
                return;
            }
            let mut written = String::new();
            write_float(&mut written, f);
            let mut shown = format!("{}", f);
            if !shown.contains('.') {
                shown.push_str(".0");
            }
            assert_eq!(written.len(), shown.len(), "{} {}", written, shown);
            assert_eq!(written.parse::<f64>().map(f64::to_bits), Ok(f.to_bits()), "{}", written);
        };
        for f in [0.0, -0.0, 1e15, 1e16, 1.5e16, 1e17, 1e-4, 1e-5, 1.25e-5, 1e-6, 1e300, 5e-324, f64::MAX, f64::MIN_POSITIVE, 0.1 + 0.2] {
            check(f);
            check(-f);
        }
        for _ in 0..100_000 {
            bits ^= bits << 13;
            bits ^= bits >> 7;
            bits ^= bits << 17;
            check(f64::from_bits(bits));
            check((bits >> 40) as f64 / 1000.0);
            check((bits >> 20) as f64 / 7.0);
        }
        let mut written = String::new();
        write_float(&mut written, 6632827120354249.0 / 4.0);
        assert_eq!(written, "1658206780088562.2");
    }

    // The rows are written in one go when no value asks for a block; one that
    // does, wherever it stands, gives the document its columns first.
    #[test]
    fn a_late_value_that_needs_a_block_changes_the_whole_column() {
        let fields = [FieldDecl::new("a"), FieldDecl::new("b"), FieldDecl::new_block("c")];
        let row = |b: Value, c: Value| obj(vec![("c", c), ("b", b), ("a", Value::Int(1))]);
        let mut rows = vec![row(Value::Int(2), Value::Null); 5];
        let plain = write_lines(&fields, &rows).unwrap();
        assert_eq!(plain, format!("!synxl 1\n!fields a; b; c[block]\n{}", "1; 2\n".repeat(5)));
        rows.push(row(Value::String("two\nlines".into()), Value::Int(3)));
        let blocks = write_lines(&fields, &rows).unwrap();
        assert!(blocks.starts_with("!synxl 1\n!fields a; b[block]; c[block]\n1\n  b 2\n"), "{}", blocks);
        assert!(blocks.ends_with("1\n  b |+\n    two\n    lines\n  c 3\n"), "{}", blocks);
        // An error on the way does not leave rows behind, and is the one the
        // columns give when they are looked at first.
        rows[0] = row(Value::Int(2), Value::Array(vec![Value::Array(vec![])]));
        assert_eq!(write_lines(&fields, &rows).unwrap_err().kind, SynxlErrorKind::Unwritable);
    }

    // Looking for the one column that may stay on its line went through every
    // column again for each of them.
    #[test]
    fn a_wide_group_without_a_rendering_is_refused_at_once() {
        const FIELDS: usize = 4000;
        let fields: Vec<FieldDecl> = (0..FIELDS).map(|i| FieldDecl::new(format!("f{}", i))).collect();
        let row = |v: Value| obj(fields.iter().map(|f| (f.name.as_str(), v.clone())).collect());
        // Every text is read back when it is alone on its line, but for the last.
        let mut rows = vec![row(Value::String("'\"x".into())); 40];
        rows.push(row(Value::Array(vec![])));
        let started = std::time::Instant::now();
        assert_eq!(write_lines(&fields, &rows).unwrap_err().kind, SynxlErrorKind::Unwritable);
        let spent = started.elapsed();
        assert!(spent.as_secs() < 4, "{:?}", spent);
    }

    #[test]
    fn an_empty_group_before_the_next_item_is_refused() {
        let empty = || obj(vec![]);
        let one = || Value::Int(1);
        let write = |list: &[Value]| {
            let rec = vec![obj(vec![("id", one()), ("m", Value::Array(list.to_vec()))])];
            write_lines(&[FieldDecl::new("id"), FieldDecl::new_block("m")], &rec).map(|text| (text, rec))
        };
        let refused = [
            vec![obj(vec![("b", empty())]), one()],
            vec![obj(vec![("a", one()), ("b", empty())]), obj(vec![("a", one())])],
            // The head goes to the dash line, so the group is last.
            vec![obj(vec![("a", obj(vec![("x", empty())])), ("b", one())]), one()],
            vec![obj(vec![("a", one()), ("c", obj(vec![("d", empty())]))]), one()],
            vec![obj(vec![("a", one()), ("l", Value::Array(vec![one(), obj(vec![("z", empty())])]))]), one()],
            vec![obj(vec![]), one()],
            vec![one(), obj(vec![])],
        ];
        for list in refused {
            let err = write(&list).unwrap_err();
            assert_eq!(err.kind, SynxlErrorKind::Unwritable, "{:?}", list);
            // Refused because it is so: the same text does not read back.
            let tree = obj(vec![("m", Value::Array(list))]);
            assert_ne!(parse(&Synx::stringify(&tree)).root, tree);
        }
        let written = [
            vec![one(), obj(vec![("b", empty())])],
            vec![obj(vec![("b", empty()), ("c", obj(vec![("x", one())]))]), one()],
            vec![obj(vec![("a", empty()), ("b", one())]), one()],
            vec![obj(vec![("a", one()), ("l", Value::Array(vec![]))]), one()],
            vec![obj(vec![("a", obj(vec![("x", empty()), ("y", one())])), ("b", one())]), one()],
        ];
        for list in written {
            let (text, rec) = write(&list).unwrap();
            assert_eq!(parse_lines(&text).unwrap().records, rec, "{}", text);
        }
    }

    #[test]
    fn decompile_keeps_an_empty_list_below_the_root() {
        for doc in [
            "!active\nd\n  b\n- _\n  c 1\nz 2\n",
            "d\n  l:join\n!active",
            "!active\na\n  b\n    c\n- _\n    d:env HOME\n",
            "!active\nl\n  - a 1\nd.x\n  k.#0\n- _\n  c 1\n",
        ] {
            let was = parse(doc);
            let text = Synx::decompile(&Synx::compile(doc, false)).unwrap();
            let back = parse(&text);
            assert_eq!((back.root, back.metadata), (was.root, was.metadata), "{}", text);
        }
        // Inside a list item nothing is added: a reader of 3.8.0 would lose
        // the items after it.
        let doc = "!active\nl\n  - a 1\n    b\n- _\n    c 2\n  - 5\n  - in\n    in\n      e\n- _\n      f 3\nz 2\n";
        let text = Synx::decompile(&Synx::compile(doc, false)).unwrap();
        assert!(!text.contains("- _"), "{}", text);
        assert_eq!(parse(&text).root["l"].as_array().unwrap().len(), 3, "{}", text);
    }
}
