// Parity with synx-core after 3.8.1; expected texts are the reference's.
#include "test_helpers.hpp"
#include "synx/synx.hpp"

#include <cstdlib>
#include <filesystem>
#include <fstream>
#include <sstream>
#include <string>
#include <system_error>

#if defined(_WIN32)
#  ifndef WIN32_LEAN_AND_MEAN
#    define WIN32_LEAN_AND_MEAN
#  endif
#  ifndef NOMINMAX
#    define NOMINMAX
#  endif
#  include <windows.h>
#endif

using namespace synx;

namespace {

std::string run_json(const std::string& text, const Options& options = Options{}) {
    ParseResult r = parse(text);
    if (r.mode == Mode::Active) resolve(r, options);
    return to_json(r.root);
}

namespace fs = std::filesystem;

// A fresh directory with its own `base` and `outside`.
struct Tree {
    fs::path root, base, outside;
    explicit Tree(const char* name) : root(fs::temp_directory_path() / (std::string("synx-cpp-382-") + name)) {
        std::error_code ec;
        fs::remove_all(root, ec);
        base = root / "base";
        outside = root / "outside";
        fs::create_directories(base);
        fs::create_directories(outside);
    }
    ~Tree() {
        std::error_code ec;
        fs::remove_all(root, ec);
    }
};

void put(const fs::path& p, const std::string& text) {
    fs::create_directories(p.parent_path());
    std::ofstream(p, std::ios::binary) << text;
}

std::string slurp(const fs::path& p) {
    std::ostringstream ss;
    ss << std::ifstream(p, std::ios::binary).rdbuf();
    return ss.str();
}

// `std::filesystem` makes no links with mingw.
bool hard_link(const fs::path& target, const fs::path& name) {
#if defined(_WIN32)
    return CreateHardLinkW(name.c_str(), target.c_str(), nullptr) != 0;
#else
    std::error_code ec;
    fs::create_hard_link(target, name, ec);
    return !ec;
#endif
}

bool file_symlink(const fs::path& target, const fs::path& name) {
#if defined(_WIN32)
    return CreateSymbolicLinkW(name.c_str(), target.c_str(), 2 /* unprivileged */) != 0;
#else
    std::error_code ec;
    fs::create_symlink(target, name, ec);
    return !ec;
#endif
}

// A junction on Windows (no privilege needed), a symlink elsewhere.
bool dir_link(const fs::path& target, const fs::path& name) {
#if defined(_WIN32)
    const std::string cmd = "mklink /J \"" + name.string() + "\" \"" + target.string() + "\" >NUL";
    return std::system(cmd.c_str()) == 0;
#else
    std::error_code ec;
    fs::create_directory_symlink(target, name, ec);
    return !ec;
#endif
}

Options at(const fs::path& base) {
    Options o;
    o.base_path = base.string();
    return o;
}

} // namespace

SYNX_TEST(v382_inherit_from_a_secret_group_stays_secret) {
    EXPECT_EQ(run_json("!active\nchild:inherit base\nbase:secret\n  p hunter2\n  n 7\nleak:alias child.p\nshown {child.p}\n"),
              std::string("{\"base\":{\"n\":\"[SECRET]\",\"p\":\"[SECRET]\"},\"child\":{\"n\":\"[SECRET]\",\"p\":\"[SECRET]\"},"
                          "\"leak\":\"[SECRET]\",\"shown\":\"[SECRET]\"}"));
    EXPECT_EQ(run_json("!active\nk:secret:include\n  - hunter2\nn:include:secret 7731\n"),
              std::string("{\"k\":[\"[SECRET]\"],\"n\":\"[SECRET]\"}"));
}

SYNX_TEST(v382_spam_error_does_not_quote_a_secret) {
    const std::string doc = "!active\nv382_spam:spam:1:60:secret hunter2\n";
    run_json(doc);
    EXPECT_EQ(run_json(doc), std::string("{\"v382_spam\":\"SPAM_ERR: '[SECRET]' exceeded 1 calls per 60s\"}"));
}

SYNX_TEST(v382_metadata_paths_are_capped) {
    const std::string head = "!active\n" + std::string(1 << 20, 'k') + "\n";
    std::string doc = head;
    for (int i = 0; i < 100; ++i) doc += "  g" + std::to_string(i) + "\n    v:env X\n";
    const ParseResult r = parse(doc);
    EXPECT_TRUE(r.truncated);
    EXPECT_TRUE(r.metadata.size() <= 64);
    std::string items = head + "  l\n";
    for (int i = 0; i < 100; ++i) items += "    - a:env X\n      b 1\n";
    EXPECT_TRUE(parse(items).truncated);
}

SYNX_TEST(v382_a_comment_like_value_stays_off_the_dash_line) {
    for (const char* text : {"#x", "//y"}) {
        Object item;
        item.push_back(Pair{"b", Value::make_string(text)});
        Object root;
        Array list;
        list.push_back(Value::make_object(std::move(item)));
        root.push_back(Pair{"l", Value::make_array(std::move(list))});
        const Value v = Value::make_object(std::move(root));
        EXPECT_EQ(to_json(parse(stringify(v)).root), to_json(v));
    }
}

SYNX_TEST(v382_decompile_of_a_resolved_file_is_static) {
#if defined(SYNX_HAVE_ZLIB)
    auto bytes = Synx::compile("!active\na 1\nb:env V382_UNSET\n", true);
    EXPECT_TRUE(bytes.ok());
    auto text = Synx::decompile(bytes.value());
    EXPECT_TRUE(text.ok() && text.value().find("!active") == std::string::npos);
#endif
}

SYNX_TEST(v382_once_leaves_a_linked_lock_alone) {
    for (auto* link : {&hard_link, &file_symlink}) {
        Tree t(link == &hard_link ? "hard" : "sym");
        const fs::path victim = t.outside / "victim";
        put(victim, "token stolen\n");
        // why: symlinks need a privilege some Windows accounts lack.
        if (!link(victim, t.base / ".synx.lock")) continue;
        const std::string got = run_json("!active\ntoken:once\nother:once\n", at(t.base));
        EXPECT_TRUE(got.find("stolen") == std::string::npos);
        EXPECT_EQ(slurp(victim), std::string("token stolen\n"));
    }
}

SYNX_TEST(v382_links_do_not_lead_out_of_the_base) {
    Tree t("links");
    put(t.outside / "main.synx", "token outside\n");
    EXPECT_TRUE(dir_link(t.outside, t.base / "b"));
    EXPECT_EQ(run_json("!active\ni:include b/main.synx\nw:watch b/main.synx\n", at(t.base)),
              std::string("{\"i\":\"INCLUDE_ERR: SECURITY: path escapes base directory: 'b/main.synx'\","
                          "\"w\":\"WATCH_ERR: SECURITY: path escapes base directory: 'b/main.synx'\"}"));
    fs::create_directories(t.base / "synx_packages" / "@x" / "y");
    EXPECT_TRUE(dir_link(t.outside, t.base / "synx_packages" / "@x" / "y" / "src"));
    const std::string doc = "!active\n!use @x/y as p\nv 1\n";
    EXPECT_EQ(run_json(doc, at(t.base)),
              std::string("{\"p\":\"INCLUDE_ERR: SECURITY: package path escapes base directory: '@x/y'\",\"v\":1}"));
    // A packages path the host names is its own responsibility.
    Options named = at(t.base);
    named.packages_path = "synx_packages";
    EXPECT_EQ(run_json(doc, named), std::string("{\"p\":{\"token\":\"outside\"},\"v\":1}"));
}

SYNX_TEST(v382_constraints_after_secret_do_not_unhide_it) {
    const std::string doc = "!active\na:secret[enum:x] hunter2\nb:secret[required] hunter2\nc:env:secret[min:3, max:9] V\n"
                            "d:secret(int) 7731\ne:secret[required]:env V\nf:secret[x\n  user hunter2\n"
                            "h:alias a\ni {b} {c}\nj:secretary hunter3\n";
    Options options;
    options.env = std::unordered_map<std::string, std::string>{{"V", "hunter2"}};
    const std::string got = run_json(doc, options);
    EXPECT_TRUE(got.find("hunter2") == std::string::npos);
    EXPECT_TRUE(got.find("7731") == std::string::npos);
    EXPECT_TRUE(got.find("\"j\":\"hunter3\"") != std::string::npos);
}

SYNX_TEST(v382_no_error_quotes_a_secret) {
    Options options;
    options.env = std::unordered_map<std::string, std::string>{
        {"V", "../hunter2"}, {"F", "hunter2"}, {"N", "12.34.56"}, {"Q", "2 + '"}, {"G", "7 7"}};
    const std::string doc = "!active\nup:secret:env:watch V\nfile:secret:env:watch F\nnumber:secret:env:calc N\n"
                            "word:secret:env:calc F\nquote:secret:env:calc Q\ntwo:secret:env:calc G\ngroup:secret\n"
                            "  file:env:watch F\n  word:env:calc F\n  sum:calc 12.34.56\n  pin[min:1000] 777\n"
                            "  top[max:1000] 7777\n  spam:spam:1:60 hunter2\n  deep\n    word:env:calc F\n";
    run_json(doc, options);
    const std::string got = run_json(doc, options);
    for (const char* quoted : {"hunter2", "12.34", "777"}) EXPECT_TRUE(got.find(quoted) == std::string::npos);
    EXPECT_EQ(run_json("!active\nx:env:watch F\nn:calc 1.2.3\n", options),
              std::string("{\"n\":\"CALC_ERR: SYNX :calc \xE2\x80\x94 invalid number: '1.2.3'\","
                          "\"x\":\"WATCH_ERR: file not found: hunter2\"}"));
}

SYNX_TEST(v382_no_error_quotes_a_path_under_secret) {
    Tree t("secret-path");
    fs::create_directories(t.base / "hunter2dir");
    put(t.base / "hunter2.bin", "\xff\xfe");
    put(t.base / "creds.synx", "!active\nfile:include hunter2\ntext:watch hunter2\npin:calc 12.34.56\ntop[max:10] 7777\n"
                               "in\n  deep:watch hunter2\nmore:include more.synx\n");
    put(t.base / "more.synx", "!active\npin:calc 12.34.56\n");
    put(t.base / "hunter2loop.synx", "!active\nx:secret:include hunter2loop.synx\n");
    std::string doc = "!active\n";
    int i = 0;
    for (const char* path : {"hunter2", "hunter2'", "'hunter2", "it's hunter2", "../hunter2", "/hunter2", "\\hunter2",
                             "C:/hunter2", "hunter2dir", "hunter2.bin", "hunter2|x"}) {
        for (const char* m : {"include", "import", "watch"}) {
            const std::string n = std::to_string(i) + m;
            doc += "a" + n + ":secret:" + m + " " + path + "\nb" + n + ":" + m + ":secret " + path + "\ng" + n
                 + ":secret\n  x:" + m + " " + path + "\n  l\n    - y:" + m + " " + path + "\n      z 1\n";
        }
        ++i;
    }
    doc += "db:secret:include creds.synx\nfrom {pin:db} {file:db}\nin:secret\n  db:include creds.synx\n"
           "loop:include hunter2loop.synx\ng:include:secret[required] hunter2\n";
    const std::string got = run_json(doc, at(t.base));
    for (const char* quoted : {"hunter2", "12.34", "7777"}) EXPECT_TRUE(got.find(quoted) == std::string::npos);
    for (const char* said : {"\"a0include\":\"INCLUDE_ERR: file not found: [SECRET]\"",
                             "\"a1watch\":\"WATCH_ERR: file not found: [SECRET]\"",
                             "\"a4include\":\"INCLUDE_ERR: SECURITY: path traversal detected: '[SECRET]'\"",
                             "\"a5watch\":\"WATCH_ERR: SECURITY: rooted paths are not allowed: '[SECRET]'\"",
                             "\"a8watch\":\"WATCH_ERR: not a file: [SECRET]\"",
                             "\"a9include\":\"INCLUDE_ERR: file is not valid UTF-8: [SECRET]\"",
                             "INCLUDE_ERR: circular include: '[SECRET]'"}) {
        EXPECT_TRUE(got.find(said) != std::string::npos);
    }
}

SYNX_TEST(v382_a_secret_on_a_dash_line_is_hidden) {
    const std::string doc =
        "!active\none\n  - token:secret hunter2\n  - plain text\n  - token:secret:default:hunter2\n"
        "  - token:secret[required] hunter2\n  - 'quoted:secret text'\n  - admin:secret\n  - read:org:secret\n"
        "in\n  many\n    - token:env:secret hunter2\ndb\n  - db:secret\n    pass hunter2\n    from:env V\n    deep\n"
        "      key hunter2\n    list\n      - hunter2\n  - db:secret[required]\n    pass hunter2\n"
        "  - id:secret:default:7\n    name Ann\n  - name Bob\n    db:secret\n    age 5\n"
        "copy:alias one\ntext:join\n  - token:secret hunter2\n  - b\n";
    Options options;
    options.env = std::unordered_map<std::string, std::string>{{"V", "hunter2"}};
    const std::string got = run_json(doc, options);
    EXPECT_TRUE(got.find("hunter2") == std::string::npos);
    for (const char* said : {"\"plain text\"", "\"quoted:secret text\",\"admin:secret\",\"read:org:secret\"",
                             "\"name\":\"Ann\"", "\"age\":5", "\"text\":\"[SECRET],b\""}) {
        EXPECT_TRUE(got.find(said) != std::string::npos);
    }
    // The tree the parser gives is as it was; without `!active` nothing is filed.
    EXPECT_TRUE(to_json(parse(doc).root).find("\"token:secret hunter2\"") != std::string::npos);
    EXPECT_TRUE(parse("l\n  - token:secret x\n").metadata.empty());
}

SYNX_TEST(v382_a_constraint_by_field_name_does_not_quote_an_included_secret) {
    Tree t("secret-by-name");
    put(t.base / "inc.synx", "!active\n!include deep.synx deep\na\n  port[max:5] 1\nb\n  port 7731\nc\n  n hunter2\nd {port:deep}\n");
    put(t.base / "deep.synx", "!active\nx[max:5] 1\nport[max:5] 7733\ny:calc 7.7.3.3\n");
    const std::string got = run_json("!active\nk:secret:include inc.synx\ng:secret\n  k:include inc.synx\nh {d:k}\n", at(t.base));
    for (const char* quoted : {"773", "hunter2", "7.7"}) EXPECT_TRUE(got.find(quoted) == std::string::npos);
    EXPECT_TRUE(got.find("'port' value [SECRET] exceeds max 5") != std::string::npos);
}

SYNX_TEST(v382_a_typed_head_without_a_value_hides_its_item_too) {
    for (const char* head : {"db(object)", "db(string)", "db(int)", "db(bool)", "db(float)", "db(nosuch)"}) {
        const std::string got = run_json("!active\nl\n  - " + std::string(head) + ":secret\n    pass hunter2\n    in\n      deep hunter2\n");
        EXPECT_TRUE(got.find("hunter2") == std::string::npos);
    }
    EXPECT_TRUE(run_json("!active\nl\n  - id(int):secret 7\n    name Ann\n").find("\"Ann\"") != std::string::npos);
}

SYNX_TEST(v382_a_quoted_name_before_secret_is_hidden) {
    const std::string got = run_json("!active\nl\n  - 'token':secret 'hunter2'\n  - \"token\":secret:default:x \"hunter2\"\n"
                                     "  - 'quoted:secret text'\n  - 'a' is 'b:secret c'\n"
                                     "  - 'token'(string):secret 'hunter2'\n  - 'token'[required]:secret 'hunter2'\n");
    EXPECT_TRUE(got.find("hunter2") == std::string::npos);
    EXPECT_TRUE(got.find("\"quoted:secret text\",\"a' is 'b:secret c\"") != std::string::npos);
}

SYNX_TEST(v382_a_key_line_under_a_secret_list_is_hidden_where_it_lands) {
    const std::string doc = "!active\ngeo:secret:geo\n  US hunter2\n  DE:env V\n  deep\n    key hunter2\nlist:secret\n  - hunter2\n"
                            "  after hunter2\nin\n  one:join:secret\n    a[max:3] 7731\n  open 1\nplain:join\n  shown 2\nfree 3\n";
    Options options;
    options.env = std::unordered_map<std::string, std::string>{{"V", "hunter2"}};
    const std::string got = run_json(doc, options);
    EXPECT_TRUE(got.find("hunter2") == std::string::npos);
    EXPECT_TRUE(got.find("7731") == std::string::npos);
    for (const char* said : {"\"US\":\"[SECRET]\"", "\"open\":1", "\"shown\":2", "\"free\":3"}) {
        EXPECT_TRUE(got.find(said) != std::string::npos);
    }
    EXPECT_TRUE(to_json(parse(doc).root).find("\"US\":\"hunter2\"") != std::string::npos);
}

SYNX_TEST(v382_decompile_keeps_include_lines_and_key_order) {
#if defined(SYNX_HAVE_ZLIB)
    const std::string doc = "!active\n!include base.synx b\nz {x:b}\na 2\n";
    auto bytes = Synx::compile(doc, false);
    EXPECT_TRUE(bytes.ok());
    auto text = Synx::decompile(bytes.value());
    EXPECT_TRUE(text.ok());
    const ParseResult back = parse(text.value());
    EXPECT_EQ(back.includes.size(), size_t{1});
    EXPECT_TRUE(!back.includes.empty() && back.includes[0].path == "base.synx" && back.includes[0].alias == "b");
    EXPECT_TRUE(text.value().find("z {x:b}") < text.value().find("a 2"));
#endif
}

SYNX_TEST(v382_an_include_line_that_would_not_read_back_is_refused) {
#if defined(SYNX_HAVE_ZLIB)
    const std::pair<const char*, const char*> bad[] = {{"a\npw:env HOME", "a"}, {"a", "a\n!lock"}, {"a", "b\r\nc 1"},
                                                       {"a b", "c"},           {"", "a"},          {"a", " b"},
                                                       {"dir/a.synx", ""}};
    for (const auto& [path, alias] : bad) {
        ParseResult doc = parse("!active\nk 1\n");
        doc.includes = {IncludeDirective{path, alias}};
        auto bytes = compile(doc, false);
        EXPECT_TRUE(bytes.ok());
        auto text = Synx::decompile(bytes.value());
        EXPECT_TRUE(!text.ok() && text.error().message.find("!include") != std::string::npos);
    }
#endif
}

// synx-core stops at the same child in each of these.
SYNX_TEST(v382_inherited_split_is_charged) {
    std::string many, semi;
    for (int i = 0; i < 50000; ++i) {
        many += "a,";
        semi += "a;";
    }
    Options options;
    options.env = std::unordered_map<std::string, std::string>{};
    for (const std::string& body : {"  l:split " + many + "\n", "  g\n    l:split " + many + "\n",
                                    "  l:random:split\n    - " + many + "\n    - " + many + "\n",
                                    "  l:split:semi:default:" + semi + " x\n"}) {
        std::string doc = "!active\nbase\n" + body;
        for (int i = 0; i < 30; ++i) doc += "c" + std::to_string(i) + ":inherit:base\n  n 1\n";
        ParseResult r = parse(doc);
        resolve(r, options);
        int refused = 0;
        for (int i = 0; i < 30; ++i) {
            const Value* child = r.root.get("c" + std::to_string(i));
            refused += child && child->as_string() && *child->as_string() == "LIMIT_ERR: resolution budget exceeded";
        }
        EXPECT_EQ(refused, 20);
    }
}

SYNX_TEST(v382_copies_of_a_variable_stop_at_the_budget) {
    Options options;
    std::string big;
    for (int i = 0; i < 4096; ++i) big += "x,";
    std::string large;
    for (int i = 0; i < 8; ++i) large += big;
    options.env = std::unordered_map<std::string, std::string>{{"V", big}, {"W", large}};
    for (const char* line : {":env W", ":env:split V", ":ref:split big", ":alias:split big", ":spam:99999:60:split big"}) {
        std::string doc = "!active\nbig " + big + "\n";
        for (int i = 0; i < 2000; ++i) doc += "k" + std::to_string(i) + line + "\n";
        ParseResult r = parse(doc);
        resolve(r, options);
        const Value* first = r.root.get("k0");
        const Value* last = r.root.get("k1999");
        EXPECT_TRUE(first && (!first->as_string() || first->as_string()->rfind("LIMIT_ERR", 0) != 0));
        EXPECT_TRUE(last && last->as_string() && *last->as_string() == "LIMIT_ERR: resolution budget exceeded");
    }
    // A text of the document itself is split whatever its size.
    std::string own = "!active\nk:split ";
    for (int i = 0; i < 700000; ++i) own += "x,";
    ParseResult r = parse(own + "\n");
    resolve(r, options);
    const Value* k = r.root.get("k");
    EXPECT_TRUE(k && k->as_array() && k->as_array()->size() == 700000);
}

SYNX_TEST(v382_once_looks_at_the_lock_again_before_it_writes) {
    Tree t("lock-swapped");
    const fs::path victim = t.outside / "victim";
    put(victim, "kept\n");
    Options options = at(t.base);
    // The lock is replaced by a second name of another file in mid-resolve.
    options.marker_fns["swaplock"] = [&](const std::string&, const std::vector<std::string>&, const Value& v) {
        fs::remove(t.base / ".synx.lock");
        hard_link(victim, t.base / ".synx.lock");
        return v;
    };
    run_json("!active\na:once\nb:swaplock x\nc:once\n", options);
    EXPECT_EQ(slurp(victim), std::string("kept\n"));
}
