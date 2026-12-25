// Answers synx-core gives that this port did not.
import Foundation
import XCTest
@testable import Synx

final class SynxParityTests: XCTestCase {
    private func run(_ text: String, _ env: [String: String] = [:], base: URL? = nil) -> String {
        Synx.toJSON(Synx.parseActive(text, options: SynxOptions(env: env, basePath: base?.path)))
    }

    /// A fresh directory under the system temp dir.
    private func tempTree(_ name: String) throws -> URL {
        let root = FileManager.default.temporaryDirectory.appendingPathComponent(name)
        try? FileManager.default.removeItem(at: root)
        try FileManager.default.createDirectory(at: root, withIntermediateDirectories: true)
        addTeardownBlock { try? FileManager.default.removeItem(at: root) }
        return root
    }

    private func put(_ root: URL, _ rel: String, _ text: String) throws {
        let url = root.appendingPathComponent(rel)
        try FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
        try Data(text.utf8).write(to: url)
    }

    func test_a_field_inherited_from_a_secret_group_stays_secret() {
        let got = run("!active\ncreds:secret\n  pass hunter2\nc:inherit creds\nleak:alias c.pass\n")
        XCTAssertFalse(got.contains("hunter2"), got)
    }

    func test_spam_error_does_not_quote_a_secret() {
        let doc = "!active\nk:secret:spam:1:60 hunter2-spam\n"
        _ = run(doc)
        XCTAssertEqual(run(doc), "{\"k\":\"SPAM_ERR: '[SECRET]' exceeded 1 calls per 60s\"}")
    }

    func test_metadata_paths_are_capped() {
        let head = "!active\n" + String(repeating: "k", count: 1 << 20) + "\n"
        var doc = head
        for i in 0..<100 { doc += "  g\(i)\n    v:env X\n" }
        let r = SynxParser.parse(doc)
        XCTAssertTrue(r.truncated)
        XCTAssertLessThanOrEqual(r.metadata.count, 64)
        var items = head + "  l\n"
        for _ in 0..<100 { items += "    - a:env X\n      b 1\n" }
        XCTAssertTrue(SynxParser.parse(items).truncated)
    }

    func test_a_comment_like_value_stays_off_the_dash_line() {
        for text in ["#x", "//y"] {
            let value = SynxValue.object(SynxObject([("l", .array([.object(SynxObject([("b", .string(text))]))]))]))
            XCTAssertEqual(Synx.toJSON(Synx.parse(Synx.stringify(value))), Synx.toJSON(value))
        }
    }

    func test_decompile_of_a_resolved_file_is_static() throws {
        var file = SynxParseResult(root: .object(SynxObject([("k", .string("v"))])))
        file.mode = .active
        XCTAssertTrue(try Synx.text(of: file, resolved: false).get().contains("!active"))
        XCTAssertFalse(try Synx.text(of: file, resolved: true).get().contains("!active"))
    }

    func test_decompile_refuses_a_root_that_is_not_an_object() {
        let file = SynxParseResult(root: .int(1))
        guard case .failure = Synx.text(of: file, resolved: false) else { return XCTFail("a scalar root decompiled") }
    }

    func test_once_leaves_a_linked_lock_alone() throws {
        for symbolic in [false, true] {
            let t = try tempTree("synx-swift-once-\(symbolic)")
            let victim = t.appendingPathComponent("victim")
            let base = t.appendingPathComponent("base")
            try put(t, "victim", "token stolen\n")
            try FileManager.default.createDirectory(at: base, withIntermediateDirectories: true)
            let lock = base.appendingPathComponent(".synx.lock")
            if symbolic {
                // why: symlinks need a privilege some Windows accounts lack.
                do { try FileManager.default.createSymbolicLink(at: lock, withDestinationURL: victim) } catch { continue }
            } else {
                try FileManager.default.linkItem(at: victim, to: lock)
            }
            let got = run("!active\ntoken:once\nother:once\n", base: base)
            XCTAssertFalse(got.contains("stolen"), got)
            XCTAssertEqual(try String(contentsOf: victim, encoding: .utf8), "token stolen\n")
        }
    }

    private func directoryLink(_ target: URL, _ name: URL) throws {
        #if os(Windows)
        // A junction: unlike a symlink it needs no privilege.
        let p = Process()
        p.executableURL = URL(fileURLWithPath: "C:\\Windows\\System32\\cmd.exe")
        p.arguments = ["/c", "mklink", "/J", name.path.replacingOccurrences(of: "/", with: "\\"),
                       target.path.replacingOccurrences(of: "/", with: "\\")]
        p.standardOutput = FileHandle.nullDevice
        try p.run()
        p.waitUntilExit()
        XCTAssertEqual(p.terminationStatus, 0)
        #else
        try FileManager.default.createSymbolicLink(at: name, withDestinationURL: target)
        #endif
    }

    func test_links_do_not_lead_out_of_the_base() throws {
        let t = try tempTree("synx-swift-links")
        let base = t.appendingPathComponent("base")
        let outside = t.appendingPathComponent("outside")
        try put(t, "outside/main.synx", "token outside\n")
        let pkg = base.appendingPathComponent("synx_packages/@x/y")
        try FileManager.default.createDirectory(at: pkg, withIntermediateDirectories: true)
        try directoryLink(outside, base.appendingPathComponent("b"))
        XCTAssertEqual(run("!active\ni:include b/main.synx\nw:watch b/main.synx\n", base: base),
                       "{\"i\":\"INCLUDE_ERR: SECURITY: path escapes base directory: 'b/main.synx'\","
                       + "\"w\":\"WATCH_ERR: SECURITY: path escapes base directory: 'b/main.synx'\"}")
        try directoryLink(outside, pkg.appendingPathComponent("src"))
        let doc = "!active\n!use @x/y as p\nv 1\n"
        XCTAssertEqual(run(doc, base: base),
                       "{\"p\":\"INCLUDE_ERR: SECURITY: package path escapes base directory: '@x/y'\",\"v\":1}")
        // A packages path the host names is its own responsibility.
        let named = SynxOptions(env: [:], basePath: base.path, packagesPath: "synx_packages")
        XCTAssertEqual(Synx.toJSON(Synx.parseActive(doc, options: named)), "{\"p\":{\"token\":\"outside\"},\"v\":1}")
    }

    func test_constraints_after_secret_do_not_unhide_it() {
        let doc = "!active\na:secret[enum:x] hunter2\nb:secret[required] hunter2\nc:env:secret[min:3, max:9] V\n"
            + "d:secret(int) 7731\ne:secret[required]:env V\nf:secret[x\n  user hunter2\n"
            + "h:alias a\ni {b} {c}\nj:secretary hunter3\n"
        let got = run(doc, ["V": "hunter2"])
        XCTAssertFalse(got.contains("hunter2"), got)
        XCTAssertFalse(got.contains("7731"), got)
        XCTAssertTrue(got.contains("\"j\":\"hunter3\""), got)
    }

    func test_no_error_quotes_a_secret() {
        let env = ["V": "../hunter2", "F": "hunter2", "N": "12.34.56", "Q": "2 + '", "G": "7 7"]
        let doc = "!active\nup:secret:env:watch V\nfile:secret:env:watch F\nnumber:secret:env:calc N\n"
            + "word:secret:env:calc F\nquote:secret:env:calc Q\ntwo:secret:env:calc G\ngroup:secret\n"
            + "  file:env:watch F\n  word:env:calc F\n  sum:calc 12.34.56\n  pin[min:1000] 777\n"
            + "  top[max:1000] 7777\n  spam:spam:1:60 hunter2\n  deep\n    word:env:calc F\n"
        _ = run(doc, env)
        let got = run(doc, env)
        for quoted in ["hunter2", "12.34", "777"] { XCTAssertFalse(got.contains(quoted), got) }
        XCTAssertEqual(run("!active\nx:env:watch F\nn:calc 1.2.3\n", env),
                       "{\"n\":\"CALC_ERR: SYNX :calc \u{2014} invalid number: '1.2.3'\",\"x\":\"WATCH_ERR: file not found: hunter2\"}")
    }

    func test_no_error_quotes_a_path_under_secret() throws {
        let t = try tempTree("synx-swift-secret-path")
        try put(t, "hunter2dir/x", "")
        try Data([0xFF, 0xFE]).write(to: t.appendingPathComponent("hunter2.bin"))
        try put(t, "creds.synx", "!active\nfile:include hunter2\ntext:watch hunter2\npin:calc 12.34.56\ntop[max:10] 7777\n"
            + "in\n  deep:watch hunter2\nmore:include more.synx\n")
        try put(t, "more.synx", "!active\npin:calc 12.34.56\n")
        try put(t, "hunter2loop.synx", "!active\nx:secret:include hunter2loop.synx\n")
        var doc = "!active\n"
        let paths = ["hunter2", "hunter2'", "'hunter2", "it's hunter2", "../hunter2", "/hunter2", "\\hunter2",
                     "C:/hunter2", "hunter2dir", "hunter2.bin", "hunter2|x"]
        for (i, path) in paths.enumerated() {
            for m in ["include", "import", "watch"] {
                let n = "\(i)\(m)"
                doc += "a\(n):secret:\(m) \(path)\nb\(n):\(m):secret \(path)\ng\(n):secret\n  x:\(m) \(path)\n"
                    + "  l\n    - y:\(m) \(path)\n      z 1\n"
            }
        }
        doc += "db:secret:include creds.synx\nfrom {pin:db} {file:db}\nin:secret\n  db:include creds.synx\n"
            + "loop:include hunter2loop.synx\ng:include:secret[required] hunter2\n"
        let got = run(doc, base: t)
        for quoted in ["hunter2", "12.34", "7777"] { XCTAssertFalse(got.contains(quoted), got) }
        for said in ["\"a0include\":\"INCLUDE_ERR: file not found: [SECRET]\"", "\"a1watch\":\"WATCH_ERR: file not found: [SECRET]\"",
                     "\"a4include\":\"INCLUDE_ERR: SECURITY: path traversal detected: '[SECRET]'\"",
                     "\"a5watch\":\"WATCH_ERR: SECURITY: rooted paths are not allowed: '[SECRET]'\"",
                     "\"a8watch\":\"WATCH_ERR: not a file: [SECRET]\"", "\"a9include\":\"INCLUDE_ERR: file is not valid UTF-8: [SECRET]\"",
                     "INCLUDE_ERR: circular include: '[SECRET]'"] {
            XCTAssertTrue(got.contains(said), said)
        }
    }

    func test_a_custom_marker_sees_no_secret_of_a_group() {
        final class Seen: @unchecked Sendable { var text = "" }
        let seen = Seen()
        let spy: SynxMarkerFn = { _, args, value in
            seen.text += args.joined(separator: " ") + Synx.toJSON(value)
            return value
        }
        _ = Synx.parseActive("!active\ng:secret\n  k:spy:default:hunter2 hunter2\n",
                             options: SynxOptions(env: [:], markerFns: ["spy": spy]))
        XCTAssertFalse(seen.text.isEmpty)
        XCTAssertFalse(seen.text.contains("hunter2"), seen.text)
    }

    func test_a_secret_on_a_dash_line_is_hidden() {
        let doc = "!active\none\n  - token:secret hunter2\n  - plain text\n  - token:secret:default:hunter2\n"
            + "  - token:secret[required] hunter2\n  - 'quoted:secret text'\n  - admin:secret\n  - read:org:secret\n"
            + "in\n  many\n    - token:env:secret hunter2\ndb\n  - db:secret\n    pass hunter2\n    from:env V\n    deep\n"
            + "      key hunter2\n    list\n      - hunter2\n  - db:secret[required]\n    pass hunter2\n"
            + "  - id:secret:default:7\n    name Ann\n  - name Bob\n    db:secret\n    age 5\n"
            + "copy:alias one\ntext:join\n  - token:secret hunter2\n  - b\n"
        let got = run(doc, ["V": "hunter2"])
        XCTAssertFalse(got.contains("hunter2"), got)
        for said in ["\"plain text\"", "\"quoted:secret text\",\"admin:secret\",\"read:org:secret\"",
                     "\"name\":\"Ann\"", "\"age\":5", "\"text\":\"[SECRET],b\""] {
            XCTAssertTrue(got.contains(said), said)
        }
        // The tree the parser gives is as it was; without `!active` nothing is filed.
        XCTAssertTrue(Synx.toJSON(Synx.parse(doc)).contains("\"token:secret hunter2\""))
        XCTAssertTrue(SynxParser.parse("l\n  - token:secret x\n").metadata.isEmpty)
    }

    func test_a_constraint_by_field_name_does_not_quote_an_included_secret() throws {
        let t = try tempTree("synx-swift-secret-by-name")
        try put(t, "inc.synx", "!active\n!include deep.synx deep\na\n  port[max:5] 1\nb\n  port 7731\nc\n  n hunter2\nd {port:deep}\n")
        try put(t, "deep.synx", "!active\nx[max:5] 1\nport[max:5] 7733\ny:calc 7.7.3.3\n")
        let got = run("!active\nk:secret:include inc.synx\ng:secret\n  k:include inc.synx\nh {d:k}\n", base: t)
        for quoted in ["773", "hunter2", "7.7"] { XCTAssertFalse(got.contains(quoted), got) }
        XCTAssertTrue(got.contains("'port' value [SECRET] exceeds max 5"), got)
    }

    func test_a_typed_head_without_a_value_hides_its_item_too() {
        for head in ["db(object)", "db(string)", "db(int)", "db(bool)", "db(float)", "db(nosuch)"] {
            let got = run("!active\nl\n  - \(head):secret\n    pass hunter2\n    in\n      deep hunter2\n")
            XCTAssertFalse(got.contains("hunter2"), head + got)
        }
        XCTAssertTrue(run("!active\nl\n  - id(int):secret 7\n    name Ann\n").contains("\"Ann\""))
    }

    func test_a_quoted_name_before_secret_is_hidden() {
        let got = run("!active\nl\n  - 'token':secret 'hunter2'\n  - \"token\":secret:default:x \"hunter2\"\n"
            + "  - 'quoted:secret text'\n  - 'a' is 'b:secret c'\n"
            + "  - 'token'(string):secret 'hunter2'\n  - 'token'[required]:secret 'hunter2'\n")
        XCTAssertFalse(got.contains("hunter2"), got)
        XCTAssertTrue(got.contains("\"quoted:secret text\",\"a' is 'b:secret c\""), got)
    }

    func test_a_key_line_under_a_secret_list_is_hidden_where_it_lands() {
        let doc = "!active\ngeo:secret:geo\n  US hunter2\n  DE:env V\n  deep\n    key hunter2\nlist:secret\n  - hunter2\n"
            + "  after hunter2\nin\n  one:join:secret\n    a[max:3] 7731\n  open 1\nplain:join\n  shown 2\nfree 3\n"
        let got = run(doc, ["V": "hunter2"])
        XCTAssertFalse(got.contains("hunter2"), got)
        XCTAssertFalse(got.contains("7731"), got)
        for said in ["\"US\":\"[SECRET]\"", "\"open\":1", "\"shown\":2", "\"free\":3"] {
            XCTAssertTrue(got.contains(said), said)
        }
        XCTAssertTrue(Synx.toJSON(Synx.parse(doc)).contains("\"US\":\"hunter2\""))
    }

    func test_decompile_keeps_include_lines_and_key_order() throws {
        let doc = "!active\n!include base.synx b\nz {x:b}\na 2\n"
        let file = SynxParser.parse(doc)
        let payload = SynxBinary.encodePayload(file, resolved: false)
        let back = try SynxBinary.decodePayload(flags: SynxBinary.flags(file, resolved: false), payload).get()
        let text = try Synx.text(of: back, resolved: false).get()
        XCTAssertEqual(SynxParser.parse(text).includes, file.includes, text)
        let z = try XCTUnwrap(text.range(of: "z {x:b}"), text)
        XCTAssertLessThan(z.lowerBound, try XCTUnwrap(text.range(of: "a 2")).lowerBound, text)
    }

    func test_an_include_line_that_would_not_read_back_is_refused() {
        var file = SynxParser.parse("!active\nk 1\n")
        for (path, alias) in [("a\npw:env HOME", "a"), ("a", "a\n!lock"), ("a", "b\r\nc 1"), ("a b", "c"), ("", "a"),
                              ("a", " b"), ("dir/a.synx", "")] {
            file.includes = [SynxIncludeDirective(path: path, alias: alias)]
            guard case .failure = Synx.text(of: file, resolved: false) else { XCTFail("\(path) \(alias)"); continue }
        }
    }

    func test_copies_of_a_variable_stop_at_the_budget() {
        let big = String(repeating: "x,", count: 4096)
        let env = ["V": big, "W": String(repeating: big, count: 8)]
        for line in [":env W", ":env:split V", ":ref:split big", ":alias:split big", ":spam:99999:60:split big"] {
            var doc = "!active\nbig \(big)\n"
            for i in 0..<2000 { doc += "k\(i)\(line)\n" }
            let r = Synx.parseActive(doc, options: SynxOptions(env: env))
            XCTAssertNotEqual(r["k0"], .string("LIMIT_ERR: resolution budget exceeded"), line)
            XCTAssertEqual(r["k1999"], .string("LIMIT_ERR: resolution budget exceeded"), line)
        }
        // A text of the document itself is split whatever its size.
        let own = "!active\nk:split " + String(repeating: "x,", count: 700_000) + "\n"
        XCTAssertEqual(Synx.parseActive(own, options: SynxOptions(env: env))["k"]?.arrayValue?.count, 700_000)
    }

    func test_once_looks_at_the_lock_again_before_it_writes() throws {
        let t = try tempTree("synx-swift-lock-swapped")
        try put(t, "victim", "kept\n")
        let victim = t.appendingPathComponent("victim")
        let lock = t.appendingPathComponent(".synx.lock")
        // The lock is replaced by a second name of another file in mid-resolve.
        let swap: SynxMarkerFn = { _, _, value in
            try? FileManager.default.removeItem(at: lock)
            try? FileManager.default.linkItem(at: victim, to: lock)
            return value
        }
        _ = Synx.parseActive("!active\na:once\nb:swaplock x\nc:once\n",
                             options: SynxOptions(env: [:], basePath: t.path, markerFns: ["swaplock": swap]))
        XCTAssertEqual(try String(contentsOf: victim, encoding: .utf8), "kept\n")
    }
}
