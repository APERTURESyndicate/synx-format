# synx-cli

Command-line tool for **SYNX** (`.synx`): parse, validate, convert, diff, query and compile.

## Install

```bash
cargo install synx-cli --locked
```

The binary is called `synx`.

## Use

```bash
# Parse → JSON (add --active to resolve !active markers)
synx parse config.synx

# Validate (exit 1 on errors)
synx validate config.synx --strict

# Convert JSON → SYNX
synx convert data.json --format synx

# Parse a !tool call
synx tool call.synx

# Compile / decompile binary .synxb
synx compile config.synx
synx decompile config.synxb

# Structural diff
synx diff old.synx new.synx

# Query by dot-path (supports array indices)
synx query server.host config.synx

# Canonical formatting
synx format config.synx --write

# SYNXL datasets (.synxl), streamed: memory stays at one record
synx synxl parse chat.synxl --format ndjson
synx synxl validate chat.synxl --strict
synx synxl convert chat.synxl --to jsonl
synx synxl split chat.synxl -n 10000 --output-dir shards/
```

`synx --help` lists every command, including the package ones (`install`, `publish`, …).

`synx format --check app.synx` changes nothing and exits 1 if the file is not in canonical form.
Exit codes: 0 ok, 1 the command failed, 2 bad arguments (`synx synxl`: also an I/O failure).

Source and format specification: <https://github.com/APERTURESyndicate/synx-format>

MIT licence.
