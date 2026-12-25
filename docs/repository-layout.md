# Repository layout



Single monorepo: **parsers & grammars**, **integrations** (extensions / LSP), **bindings**, **docs**, **tests**, **benchmarks**.



```

synx-format/

├── Cargo.toml                 # Rust workspace root

├── parsers/                   # Native ports (no FFI)

│   ├── cpp/  dart/  go/  java/  swift/

│   └── dotnet/                # C# library (project Synx.Core; NuGet ID APERTURESyndicate.Synx) + FuzzReplay

├── crates/

│   ├── synx-core/             # Parser, engine, stringify, diff, .synxb — canonical Rust

│   │   └── src/synxl.rs       # SYNXL (.synxl) reference implementation: readers, writer, JSON/NDJSON

│   ├── synx-format/           # Meta crate re-exporting synx-core

│   ├── synx-cli/              # CLI binary (`synx`)

│   │   └── src/synxl.rs       # `synx synxl parse|validate|convert|split` (streaming)

│   ├── synx-lsp/              # Language Server (`synx-lsp`) — LSP over stdio

│   └── as-cli/                # `as` — APERTURESyndicate unified CLI

├── bindings/

│   ├── c-header/              # C ABI + `synx.h` (Rust `synx-c`)

│   ├── mojo/                  # Mojo wrappers → CPython `synx_native` (same engine as Rust)

│   ├── kotlin/                # JVM: Gradle `synx-kotlin` + JNA → `synx-c`

│   ├── node/                  # N-API package for Node.js

│   ├── python/                # PyO3 / PyPI build (`src/synxl.rs` — SYNXL surface of `synx_native`)

│   └── wasm/                  # WebAssembly build

├── integrations/

│   ├── README.md              # Editors, LSP, MCP, Claude

│   ├── mcp/synx-mcp/          # MCP server (Claude Desktop, agents)

│   ├── ai/synx-adapter/       # LangChain / LlamaIndex / JS — SYNX in prompts vs JSON

│   ├── godot/synx-gdscript/   # Pure-GDScript engine (Godot 4 addon)

│   ├── artifacts/             # synx-visualizer for Claude Artifacts

│   ├── vscode/synx-vscode/    # VS Code extension

│   ├── sublime-text/Synx/     # Sublime syntax + LSP docs

│   ├── neovim/synx.nvim/      # Neovim ftdetect

│   └── visualstudio/synx-visualstudio/  # Visual Studio extension

├── packages/

│   └── synx-js/               # Pure TypeScript parser + library (@aperturesyndicate/synx-format)

│       └── src/synxl.ts       # SYNXL (.synxl) reader, streaming reader, writer, JSON/NDJSON

├── scripts/

│   ├── verify-release-quality.ps1  # Rust + .NET + FuzzReplay checks

│   └── verify-release-quality.sh

├── docs/

│   ├── README.md              # Index of documentation

│   └── SYNX_AT_A_GLANCE.md    # One-page repo map

│   ├── repository-layout.md   # This file

│   ├── anthropic/             # Claude / MCP notes and prompts

│   ├── guides/                # Long-form guide (EN)


│   └── spec/                  # Normative specs: SYNX-3.6 (frozen), SYNX-3.7 (`|+`), SYNXL-1 (`.synxl`), EN/RU guides

├── tests/

│   ├── conformance/           # Canonical SYNX test cases (.synx + .expected.json) + runner

│   ├── conformance-synxl/     # Canonical SYNXL cases (.synxl + .expected.json / .expected.error / .expected.diagnostics)

│   └── adversarial/           # Hostile-input, differential and regression harness

├── fuzz/                      # Worker binary for tests/adversarial

├── synx_packages/             # WASM marker packages (`synx install`)

├── examples/                  # Sample .synx files and small demos

├── benchmarks/

│   ├── rust/                  # Criterion workspace member (`synx-bench`)

│   ├── llm-tests/             # LLM benchmark suite + GUIDE.md

│   ├── bench_node.js / bench_python.py / config.*

│   └── README.md

├── tree-sitter-synx/          # Tree-sitter grammar + highlights

├── .github/

│   ├── workflows/             # CI (bindings smoke, Python wheels, …)

│   └── actions/synx/          # Composite Action: validate .synx in CI

└── README.md                  # Entry point for contributors and users

```



## What is *not* committed



- `target/`, `node_modules/`, `dist/`, `.venv/` — build artifacts (see root `.gitignore`).

- Local VS / VS Code build outputs under `integrations/visualstudio/**/bin/` and `**/obj/`.

- `*.bat` — local Windows helpers; ignored by `.gitignore` where applicable.



## Naming



| Area | Crate / package name | Role |

|------|----------------------|------|

| Rust library | `synx-core` | Canonical parser + engine |

| Rust CLI | `synx-cli` (binary: `synx`) | `crates/synx-cli/` |

| Rust LSP | `synx-lsp` (binary: `synx-lsp`) | `crates/synx-lsp/` |

| Rust bench | `synx-bench` | `benchmarks/rust/` |

| npm (TS) | `@aperturesyndicate/synx-format` | `packages/synx-js/` |

| VS Code | publisher `APERTURESyndicate`, id `synx-vscode` | `integrations/vscode/synx-vscode/` |


