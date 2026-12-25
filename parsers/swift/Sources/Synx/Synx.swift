// SYNX top-level facade. Mirrors the Rust `Synx` struct in synx-core/src/lib.rs.
import Foundation

public enum Synx {

    /// The SYNX release this port implements.
    public static let version = "3.8.2"

    /// Parse SYNX text and return its top-level object (static mode only).
    public static func parse(_ text: String) -> SynxObject {
        let r = SynxParser.parse(text)
        if case .object(let o) = r.root { return o }
        return SynxObject()
    }

    /// Parse and resolve `!active` markers. Returns top-level object.
    public static func parseActive(_ text: String, options: SynxOptions = SynxOptions()) -> SynxObject {
        let (root, parsed) = SynxParser.parseTree(text)
        var r = parsed
        if r.mode == .active { SynxEngine.resolveTree(root, &r, options: options) }
        return root.toObject()
    }

    /// Parse and return the full ParseResult (mode, metadata, includes, …).
    public static func parseFull(_ text: String) -> SynxParseResult {
        return SynxParser.parse(text)
    }

    /// Parse, resolve, and return the full ParseResult.
    public static func parseFullActive(_ text: String,
                                        options: SynxOptions = SynxOptions()) -> SynxParseResult {
        let (root, parsed) = SynxParser.parseTree(text)
        var r = parsed
        if r.mode == .active { SynxEngine.resolveTree(root, &r, options: options) }
        r.root = .object(root.toObject())
        return r
    }

    /// Parse a `!tool` envelope into `{ tool, params }` or `{ tools: [...] }`.
    public static func parseTool(_ text: String,
                                  options: SynxOptions = SynxOptions()) -> SynxObject {
        let r = parseFullActive(text, options: options)
        let shaped = SynxParser.reshapeToolOutput(r.root, schema: r.schema)
        if case .object(let o) = shaped { return o }
        return SynxObject()
    }

    /// Canonical JSON.
    public static func toJSON(_ value: SynxValue) -> String { SynxJSON.encode(value) }
    public static func toJSON(_ object: SynxObject) -> String { SynxJSON.encode(.object(object)) }

    /// SYNX text serialiser.
    public static func stringify(_ value: SynxValue) -> String { SynxStringify.stringify(value) }
    public static func stringify(_ object: SynxObject) -> String { SynxStringify.stringify(.object(object)) }

    /// Canonical reformatter.
    public static func format(_ text: String) -> String { SynxFormatter.format(text) }

    /// Compile `.synx` text to `.synxb` bytes. Same semantics as Rust `Synx::compile`.
    public static func compile(_ text: String, resolved: Bool = false) -> Result<Data, SynxBinaryError> {
        var r = SynxParser.parse(text)
        if resolved && r.mode == .active {
            SynxEngine.resolve(&r, options: SynxOptions())
        }
        return SynxBinary.compile(r, resolved: resolved)
    }

    /// Decompile `.synxb` bytes back into a SYNX text string with directives.
    public static func decompile(_ data: Data) -> Result<String, SynxBinaryError> {
        switch SynxBinary.decompile(data) {
        case .failure(let e): return .failure(e)
        case .success(let pr):
            let resolved = (data[data.index(data.startIndex, offsetBy: 6)] & SynxBinary.flagResolved) != 0
            return text(of: pr, resolved: resolved)
        }
    }

    /// The SYNX text of a decoded `.synxb` file. Apart from `decompile` so that
    /// it is tested where there is no decoder.
    static func text(of pr: SynxParseResult, resolved: Bool) -> Result<String, SynxBinaryError> {
        // safety: SYNX text is a map of keys. Stringify of a bare scalar or list
        // gave text that reads back as something else.
        guard case .object = pr.root else {
            return .failure(.malformed("the root of this .synxb file is not an object; it has no text form"))
        }
        var out = ""
        if pr.tool   { out += "!tool\n" }
        if pr.schema { out += "!schema\n" }
        if pr.llm    { out += "!llm\n" }
        // A resolved file holds results: under `!active` its strings would be
        // resolved a second time, as markers of a document nobody wrote.
        if pr.mode == .active && !resolved { out += "!active\n" }
        if pr.locked { out += "!lock\n" }
        for inc in pr.includes { out += "!include \(inc.path) \(inc.alias)\n" }
        // safety: a path and an alias are strings of the file's author. A line
        // break in one started a line of its own — `!active`, a key with a
        // marker — in the text of a file flagged static.
        if !pr.includes.isEmpty && SynxParser.parse(out).includes != pr.includes {
            return .failure(.malformed("an !include line of this .synxb file has no text form"))
        }
        if !out.isEmpty { out += "\n" }
        // A document still to be resolved is read in the order of its keys.
        out += SynxStringify.stringify(pr.root, inOrder: pr.mode == .active && !resolved)
        return .success(out)
    }

    /// True if `data` starts with the `.synxb` magic.
    public static func isSynxb(_ data: Data) -> Bool { SynxBinary.isSynxb(data) }

    /// Structural diff between two top-level objects.
    public static func diff(_ a: SynxObject, _ b: SynxObject) -> SynxDiffResult {
        SynxDiff.diff(a, b)
    }

    public static func diffToValue(_ d: SynxDiffResult) -> SynxValue {
        SynxDiff.toValue(d)
    }
}
