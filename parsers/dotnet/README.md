> Main SYNX site: https://synx.aperturesyndicate.com/

# SYNX for .NET

C# parser and JSON emitter aligned with [`synx-core`](https://github.com/APERTURESyndicate/synx-format/tree/main/crates/synx-core/): same tree rules as `parser::parse`, deterministic JSON as `to_json` (sorted object keys, matching escapes and float formatting via `Utf8JsonWriter`).

## Quick start (new project)

1. Install [.NET 8 SDK](https://dotnet.microsoft.com/download/dotnet/8.0).
2. Create a console app and add the package:

```bash
dotnet new console -n MySynxApp -f net8.0
cd MySynxApp
dotnet add package APERTURESyndicate.Synx
```

3. Replace `Program.cs`:

```csharp
using Synx;

var text = """
    server
      host 127.0.0.1
      port 8080
    """;

// Static parse only (no !active — :env / :calc are NOT executed)
var data = SynxFormat.Parse(text);
Console.WriteLine(SynxFormat.ToJson(data));

// With !active — markers resolve (:env, :calc, includes, etc.)
var activeText = """
    !active
    port:env:default:7777 PORT
    """;

var env = new Dictionary<string, string>(StringComparer.Ordinal) { ["PORT"] = "3000" };
var resolved = SynxFormat.ParseActive(activeText, new SynxOptions { Env = env });
Console.WriteLine(SynxFormat.ToJson(resolved));
```

4. Run: `dotnet run`

**Package name:** `APERTURESyndicate.Synx` (not `Synx.Core` — that ID is taken on nuget.org). **Namespace:** `Synx`. **Types:** `SynxFormat` (entry points), `SynxValue` (tree: `SynxValue.Obj`, `.Str`, `.Int`, …).

**If the package is not on nuget.org yet:** clone this repo, then either:

```bash
dotnet add reference /absolute/path/to/synx-format/parsers/dotnet/src/Synx.Core/Synx.Core.csproj
```

or build a local package from the repository root and add it from there:

```bash
dotnet pack parsers/dotnet/src/Synx.Core -c Release -o artifacts/nuget
# in your project
dotnet add package APERTURESyndicate.Synx --source /absolute/path/to/synx-format/artifacts/nuget
```

## Requirements

- [.NET SDK 8.0](https://dotnet.microsoft.com/download/dotnet/8.0) or later (for local development you can bump `<TargetFramework>` in the `.csproj` files if you only have a newer runtime).

## Layout

| Path | Purpose |
|------|---------|
| `Synx.sln` | Solution |
| `src/Synx.Core/` | Library: `SynxFormat.Parse`, `SynxFormat.ParseTool`, `SynxFormat.ToJson`, `SynxValue` |
| `tests/Synx.Core.Tests/` | xUnit — runs repo root `tests/conformance/cases/*.synx` + `.expected.json` (same as Rust `synx-core` conformance test) |
| `tools/Synx.FuzzReplay/` | Console tool: replay **arbitrary files** through `Parse` + `ToJson` (strict UTF-8 only — matches Rust `fuzz_parse` filter). Use alongside [`crates/synx-core/fuzz/`](https://github.com/APERTURESyndicate/synx-format/tree/main/crates/synx-core/fuzz/) artifacts. |

## Commands

```bash
cd parsers/dotnet
dotnet test
dotnet build -c Release

# Replay fuzz corpora / minimized inputs on the C# parser (must be valid UTF-8)
dotnet run -c Release --project tools/Synx.FuzzReplay -- path/to/fuzz/artifacts/fuzz_parse/minimized-from-*
# Optional timing (parse + ToJson per file)
dotnet run -c Release --project tools/Synx.FuzzReplay -- --bench tests/conformance/cases/*.synx
```

## API (preview)

- **`SynxFormat.Parse(string)`** — static parse → `Dictionary<string, SynxValue>` (no `!active` engine: markers are not resolved).
- **`SynxFormat.ParseActive(string, SynxOptions?)`** — parse + resolve (`:calc`, `:env`, `:ref`, `:alias`, constraints, includes, interpolation, …) — targets parity with `synx-core::engine::resolve`.
- **`SynxFormat.ParseFull` / `ParseFullActive`** — full `SynxParseResult` including `Metadata` and `Includes`.
- **`SynxFormat.ParseTool(string, SynxOptions?)`** — parse (resolving an `!active` document first) + `reshape_tool_output`, as Rust `Synx::parse_tool`.
- **`SynxFormat.Stringify` / `Format` / `Compile` / `Decompile` / `Diff`** — the synx-core writers: stringify round-trips data (SYNXL §14.1 block writer), `.synxb` carries metadata unless resolved.
- **`SynxFormat.ToJson`** — canonical JSON string for a value or root map.
- **`SynxFormat.Deserialize<T>(string, JsonSerializerOptions?)`** — parse then deserialize directly into `T` via `System.Text.Json`. Replaces `JsonSerializer.Deserialize<T>(SynxFormat.ToJson(SynxFormat.Parse(text)))`.
- **`SynxFormat.DeserializeActive<T>(string, SynxOptions?, JsonSerializerOptions?)`** — parse + engine resolve then deserialize into `T`.

### SynxValue helpers

`SynxValue` provides accessor methods mirroring Rust's `Value::as_*()`:

```csharp
var data = SynxFormat.Parse("name Alice\nage 30\nactive true\nserver\n  port 8080");

// The root is a Dictionary<string, SynxValue>: a missing key throws (use TryGetValue)
SynxValue name = data["name"];

// Type-safe unwrapping (returns null if wrong type)
string? s  = data["name"].AsString();   // "Alice"
long?   n  = data["age"].AsInt();       // 30
double? f  = data["age"].AsFloat();     // 30.0
bool?   b  = data["active"].AsBool();   // true
bool isNul = data["server"]["missing"].IsNull();  // true: SynxValue's own indexer returns Null

// Nested access via SynxValue indexers
var port = data["server"]["port"].AsInt();

// ToString() for display
Console.WriteLine(data["name"]); // Alice
Console.WriteLine(data["age"]);  // 30
```

### Consume from NuGet (after publish)

Package ID: **[`APERTURESyndicate.Synx`](https://www.nuget.org/packages/APERTURESyndicate.Synx)** (the ID **`Synx.Core`** is already used by another package on nuget.org). **Project folder** in this repo remains **`Synx.Core`**; **namespaces** are **`Synx`**.

```bash
dotnet add package APERTURESyndicate.Synx
```

**Prerelease / local build:** add a project reference into your solution, or pack a feed:

```bash
# from the repository root: produces artifacts/nuget/APERTURESyndicate.Synx.*.nupkg
dotnet pack parsers/dotnet/src/Synx.Core -c Release -o artifacts/nuget

# in your project

dotnet add package APERTURESyndicate.Synx --source /absolute/path/to/synx-format/artifacts/nuget
```

### Publish to nuget.org (maintainers)

1. Bump **`Version`** in `src/Synx.Core/Synx.Core.csproj`.
2. Create an [API key](https://www.nuget.org/account/apikeys) whose **glob** includes `APERTURESyndicate.Synx` or `*`.
3. **PowerShell:** `$env:NUGET_API_KEY = '…token only…'` — **do not** wrap the key in `<` `>`.
4. From the repository root, with an empty `artifacts/nuget`:

```powershell
dotnet pack parsers/dotnet/src/Synx.Core -c Release -o artifacts/nuget
dotnet nuget push artifacts/nuget/APERTURESyndicate.Synx.*.nupkg --source https://api.nuget.org/v3/index.json --api-key $env:NUGET_API_KEY
```

**Tests:** library targets **.NET 8**; test project and **`Synx.FuzzReplay`** may target **.NET 10** on machines where only a newer runtime is installed — adjust `<TargetFramework>` in the respective `.csproj` files if `dotnet run` fails with a framework error.
