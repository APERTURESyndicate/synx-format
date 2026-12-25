use std::fs;
use std::path::{Path, PathBuf};
use std::process;

use clap::{Parser, Subcommand};
use synx_core::{
    metadata_to_json_schema, validate_serde_json, validate_with_json_schema, Synx, Value, Options,
    Mode,
};

mod pkg;
mod pkg_guard;
mod synxl;

#[derive(Parser)]
#[command(
    name = "synx",
    version,
    about = "SYNX CLI — The Active Data Format",
    long_about = "Parse, validate, convert, diff, query, and compile .synx files.\nSYNXL datasets (.synxl) are handled by the `synx synxl` subcommands.\nhttps://github.com/APERTURESyndicate/synx-format",
    after_help = "Exit codes: 0 = ok, 1 = the command failed, 2 = bad arguments\n(`synx synxl`: 2 = I/O failure as well)."
)]
struct Cli {
    #[command(subcommand)]
    command: Commands,
}

#[derive(Subcommand)]
enum Commands {
    /// Parse a .synx file and output JSON
    Parse {
        file: PathBuf,
        /// Kept for compatibility: an `!active` document is always resolved
        #[arg(long)]
        active: bool,
    },

    /// Validate a .synx file (exit 0 = ok, exit 1 = error)
    Validate {
        file: PathBuf,
        /// Also fail on marker errors in the resolved values (INCLUDE_ERR:, CALC_ERR:, …)
        #[arg(long)]
        strict: bool,
        /// After parsing, validate the data tree against this JSON Schema file
        #[arg(long, value_name = "FILE")]
        json_schema: Option<PathBuf>,
        /// Build JSON Schema from this file's own !active constraints and validate the tree
        #[arg(long)]
        self_schema: bool,
    },

    /// Print JSON Schema (draft 2020-12) inferred from !active [constraints] in a .synx file
    Schema {
        file: PathBuf,
    },

    /// Validate a JSON instance file against a JSON Schema file (out-of-the-box JSON Schema check)
    JsonValidate {
        instance: PathBuf,
        schema: PathBuf,
    },

    /// Convert between formats (synx→json, json→synx)
    Convert {
        file: PathBuf,
        /// Output format: json or synx
        #[arg(short, long, default_value = "json")]
        format: String,
        /// Write output to file instead of stdout
        #[arg(short, long)]
        output: Option<PathBuf>,
        /// Resolve !active markers before converting
        #[arg(long)]
        active: bool,
    },

    /// Parse a !tool SYNX file and output the tool call as JSON
    Tool {
        file: PathBuf,
    },

    /// Compile .synx to binary .synxb
    Compile {
        file: PathBuf,
        /// Write output to file (default: <input>.synxb)
        #[arg(short, long)]
        output: Option<PathBuf>,
        /// Resolve all markers before compiling
        #[arg(long)]
        resolved: bool,
    },

    /// Decompile .synxb back to .synx text
    Decompile {
        file: PathBuf,
        /// Write output to file (default: stdout)
        #[arg(short, long)]
        output: Option<PathBuf>,
    },

    /// Structural diff between two .synx files (`!active` documents are resolved)
    Diff {
        file_a: PathBuf,
        file_b: PathBuf,
    },

    /// Query a value by dot-path (e.g. server.host, items.0)
    Query {
        /// Dot-separated path (e.g. server.host, inventory.0)
        path: String,
        file: PathBuf,
        /// Resolve !active markers before querying
        #[arg(long)]
        active: bool,
    },

    /// SYNXL datasets (.synxl) — parse, validate, convert, split
    #[command(long_about = "SYNXL datasets (.synxl) — parse, validate, convert, split.\n\
Datasets are read as a stream: memory stays at one record, whatever the file size.\n\
\n\
Exit codes: 0 = ok, 1 = the document violates the SYNXL specification, 2 = I/O failure.")]
    Synxl {
        #[command(subcommand)]
        command: synxl::SynxlCommand,
    },

    /// Reformat a .synx file into canonical form
    Format {
        file: PathBuf,
        /// Write result back to the file (in-place)
        #[arg(short, long)]
        write: bool,
        /// Change nothing; exit 1 if the file is not in canonical form
        #[arg(long, conflicts_with = "write")]
        check: bool,
    },

    // ─── Package management ───────────────────────────────

    /// Install a package from the registry
    Install {
        /// Package name (@scope/name) or @scope/name@version
        package: Option<String>,
        /// Specific version to install
        #[arg(long)]
        version: Option<String>,
        /// Install from a local directory instead of registry
        #[arg(long)]
        path: Option<PathBuf>,
    },

    /// Remove an installed package
    Uninstall {
        /// Package name (@scope/name)
        package: String,
    },

    /// Update installed packages to latest compatible versions
    Update {
        /// Package name (omit to update all)
        package: Option<String>,
    },

    /// List installed packages
    List,

    /// Create a .tar.gz package archive without publishing
    Pack {
        /// Package directory (default: current dir)
        #[arg(default_value = ".")]
        dir: PathBuf,
    },

    /// Publish a package to the registry
    Publish {
        /// Package directory (default: current dir)
        #[arg(default_value = ".")]
        dir: PathBuf,
        /// Publish even if a packed .synx file holds a literal :secret value
        #[arg(long)]
        allow_secret_literals: bool,
    },

    /// Search the package registry
    Search {
        /// Search query
        query: String,
    },

    /// Show package metadata, or account info if no package given
    Info {
        /// Package name (@scope/name) — omit to show account info
        package: Option<String>,
    },

    /// Log in to the package registry
    Login,

    /// Log out from the package registry
    Logout,

    /// Show the current logged-in user
    Whoami,

    /// Generate a new Ed25519 signing key pair
    Keygen,

    /// Show your public signing key
    PublicKey,

    /// Yank a published version (mark as unavailable without deleting)
    Yank {
        /// Package name (@scope/name)
        package: String,
        /// Version to yank
        version: String,
    },

    /// Undo a yank — make a version available again
    Unyank {
        /// Package name (@scope/name)
        package: String,
        /// Version to unyank
        version: String,
    },

    /// Soft-delete a package from the registry (author only, 30-day grace period)
    Delete {
        /// Package name (@scope/name)
        package: String,
    },

    /// Restore a soft-deleted package (within 30-day grace period)
    Restore {
        /// Package name (@scope/name)
        package: String,
    },

    /// Scaffold a new SYNX package interactively
    Create,
}

fn read_file(path: &PathBuf) -> String {
    let fail = |why: String| -> ! {
        eprintln!("error: cannot read {}: {}", path.display(), why);
        process::exit(1);
    };
    // Windows reports a directory as "access denied".
    if path.is_dir() {
        fail("it is a directory".into());
    }
    let bytes = fs::read(path).unwrap_or_else(|e| fail(e.to_string()));
    String::from_utf8(bytes).unwrap_or_else(|e| {
        let valid = &e.as_bytes()[..e.utf8_error().valid_up_to()];
        let line = valid.iter().filter(|&&b| b == b'\n').count() + 1;
        let start = valid.iter().rposition(|&b| b == b'\n').map_or(0, |at| at + 1);
        // Characters, not bytes: a continuation byte adds none.
        let column = valid[start..].iter().filter(|&&b| b & 0xC0 != 0x80).count() + 1;
        fail(format!("not UTF-8 at line {line}, column {column}"))
    })
}

/// The directory `:include`, `:watch` and `!use` of `file` resolve in and are
/// jailed to.
///
/// safety: the parent of a bare file name is `""`. An empty base does not
/// canonicalize, and every path `starts_with("")`, so `synx parse app.synx`
/// read `../../outside.synx` while `synx parse ./app.synx` refused it.
fn base_dir(file: &Path) -> Option<String> {
    let dir = file
        .parent()
        .filter(|p| !p.as_os_str().is_empty())
        .unwrap_or_else(|| Path::new("."));
    Some(dir.to_string_lossy().into_owned())
}

fn parse_file(file: &Path, text: &str, active: bool, base_path: Option<String>) -> Value {
    let mut result = synx_core::parse(text);
    if result.truncated {
        eprintln!(
            "warning: {}: the document exceeds the parser limits; input past them was dropped",
            file.display()
        );
    }
    if active && result.mode == Mode::Active {
        let opts = Options {
            base_path,
            ..Default::default()
        };
        synx_core::resolve(&mut result, &opts);
    }
    result.root
}

/// Prefixes of the error strings the engine leaves in place of a value.
const RUNTIME_ERROR_PREFIXES: &[&str] = &[
    "INCLUDE_ERR:", "WATCH_ERR:", "CALC_ERR:", "SPAM_ERR:", "CONSTRAINT_ERR:", "ALIAS_ERR:",
    "NESTING_ERR:", "TYPE_ERR:", "WASM_ERR:",
];

/// Collects every engine error in the tree as `path: message`.
///
/// why: only the root keys were looked at, so `server.port[max:10] 99` passed
/// `validate --strict` — and configs are nested.
fn collect_runtime_errors(val: &Value, path: &str, out: &mut Vec<String>) {
    match val {
        Value::Object(map) => {
            for (key, child) in map {
                let child_path = if path.is_empty() { key.clone() } else { format!("{}.{}", path, key) };
                collect_runtime_errors(child, &child_path, out);
            }
        }
        Value::Array(items) => {
            for (i, child) in items.iter().enumerate() {
                collect_runtime_errors(child, &format!("{}.{}", path, i), out);
            }
        }
        Value::String(s) if RUNTIME_ERROR_PREFIXES.iter().any(|p| s.starts_with(p)) => {
            out.push(format!("{}: {}", path, s));
        }
        _ => {}
    }
}

/// Why writing `formatted` over `text` would lose something, if it would.
///
/// safety: the formatter works on lines and the parser on the result; where
/// they disagree (a list of objects, a uniformly indented file) the rewrite
/// reads back as different data, and `format -w` put it on disk.
fn format_loss(text: &str, formatted: &str) -> Option<&'static str> {
    let before = synx_core::parse(text);
    if before.truncated {
        return Some("the document exceeds the parser limits");
    }
    let after = synx_core::parse(formatted);
    let is_same_tree = before.root == after.root
        && before.mode == after.mode
        && before.locked == after.locked
        && before.tool == after.tool
        && before.schema == after.schema
        && before.llm == after.llm
        && before.metadata == after.metadata;
    let is_same_includes = before.includes.len() == after.includes.len()
        && before.includes.iter().zip(&after.includes).all(|(a, b)| a.path == b.path && a.alias == b.alias);
    let is_same_uses = before.uses.len() == after.uses.len()
        && before.uses.iter().zip(&after.uses).all(|(a, b)| a.package == b.package && a.alias == b.alias);
    if is_same_tree && is_same_includes && is_same_uses {
        None
    } else {
        Some("the formatted text does not read back as the same data")
    }
}

/// Replaces `target` with `text` through a sibling temporary file.
///
/// why: `fs::write` empties the file first; a full disk or a killed process
/// then leaves an empty config. A link is followed to the file it names, and
/// where the swap is refused (the file is open elsewhere on Windows) the
/// plain write is used as before.
fn write_replacing(target: &Path, text: &str) -> std::io::Result<()> {
    let real = fs::canonicalize(target)?;
    let name = real.file_name().unwrap_or_default().to_string_lossy().into_owned();
    let temp = real.with_file_name(format!(".{}.{}.tmp", name, process::id()));
    let swapped = (|| {
        fs::write(&temp, text)?;
        fs::set_permissions(&temp, fs::metadata(&real)?.permissions())?;
        fs::rename(&temp, &real)
    })();
    if swapped.is_err() {
        let _ = fs::remove_file(&temp);
        return fs::write(&real, text);
    }
    Ok(())
}

fn parse_to_map(file: &Path, text: &str, active: bool, base_path: Option<String>) -> synx_core::Map {
    match parse_file(file, text, active, base_path) {
        Value::Object(map) => map,
        _ => synx_core::Map::default(),
    }
}

fn value_to_json(val: &Value) -> String {
    synx_core::to_json(val)
}

fn write_output(data: &str, output: &Option<PathBuf>) {
    match output {
        Some(path) => {
            fs::write(path, data).unwrap_or_else(|e| {
                eprintln!("error: cannot write {}: {}", path.display(), e);
                process::exit(1);
            });
        }
        None => print!("{}", data),
    }
}

fn query_value<'a>(root: &'a Value, path: &str) -> Option<&'a Value> {
    let mut current = root;
    for segment in path.split('.') {
        match current {
            Value::Object(map) => {
                current = map.get(segment)?;
            }
            Value::Array(arr) => {
                let idx: usize = segment.parse().ok()?;
                current = arr.get(idx)?;
            }
            _ => return None,
        }
    }
    Some(current)
}

/// Ends quietly when the reader of stdout has gone (`synx parse x | head`):
/// `print!` panics there.
fn exit_on_closed_stdout() {
    let report = std::panic::take_hook();
    std::panic::set_hook(Box::new(move |info| {
        // EPIPE, and ERROR_BROKEN_PIPE / ERROR_NO_DATA on Windows. The words
        // around the number are localized.
        let is_closed_pipe = info.payload().downcast_ref::<String>().is_some_and(|message| {
            let codes: &[&str] = if cfg!(windows) { &["(os error 109)", "(os error 232)"] } else { &["(os error 32)"] };
            message.starts_with("failed printing to stdout") && codes.iter().any(|c| message.ends_with(c))
        });
        if is_closed_pipe {
            process::exit(0);
        }
        report(info);
    }));
}

fn main() {
    exit_on_closed_stdout();
    let cli = Cli::parse();

    match cli.command {
        Commands::Parse { file, active } => {
            let text = read_file(&file);
            let base = base_dir(&file);
            // An `!active` document is always resolved; `--active` is kept for
            // compatibility. The parser's own mode flag decides — a hand-rolled
            // line scan here missed `!active` behind a BOM (`str::trim` keeps
            // U+FEFF) and printed the document unresolved.
            let _ = active;
            let root = parse_file(&file, &text, true, base);
            println!("{}", value_to_json(&root));
        }

        Commands::Validate {
            file,
            strict,
            json_schema,
            self_schema,
        } => {
            let text = read_file(&file);
            let base = base_dir(&file);
            let mut result = synx_core::parse(&text);

            let has_active = result.mode == Mode::Active;
            let mut errors: Vec<String> = Vec::new();

            if result.truncated {
                errors.push("the document exceeds the parser limits; input past them was dropped".into());
            }

            // spec: a tab is refused in indentation only; the parser reads
            // one inside a value as part of the value.
            for (i, line) in text.lines().enumerate() {
                let indent = &line[..line.len() - line.trim_start().len()];
                if indent.contains('\t') {
                    let column = indent.chars().take_while(|&c| c != '\t').count() + 1;
                    errors.push(format!("line {}, column {column}: tab in indentation (SYNX uses spaces)", i + 1));
                }
            }

            if has_active {
                let opts = Options {
                    base_path: base,
                    ..Default::default()
                };
                synx_core::resolve(&mut result, &opts);
                if strict {
                    collect_runtime_errors(&result.root, "", &mut errors);
                }
            }

            if self_schema {
                if !has_active {
                    errors.push("--self-schema requires !active with [constraints] in the file".into());
                } else {
                    let sch = metadata_to_json_schema(&result.metadata);
                    match validate_with_json_schema(&result.root, &sch) {
                        Ok(()) => {}
                        Err(e) => errors.extend(e),
                    }
                }
            }

            if let Some(ref schema_path) = json_schema {
                let sch_raw = read_file(schema_path);
                match serde_json::from_str::<serde_json::Value>(&sch_raw) {
                    Ok(sch) => match validate_with_json_schema(&result.root, &sch) {
                        Ok(()) => {}
                        Err(e) => errors.extend(e),
                    },
                    Err(e) => errors.push(format!("{}: {}", schema_path.display(), e)),
                }
            }

            if errors.is_empty() {
                println!("ok: {}", file.display());
            } else {
                for e in &errors {
                    eprintln!("error: {}: {}", file.display(), e);
                }
                process::exit(1);
            }
        }

        Commands::Schema { file } => {
            let text = read_file(&file);
            let result = synx_core::parse(&text);
            let sch = metadata_to_json_schema(&result.metadata);
            println!("{}", serde_json::to_string_pretty(&sch).unwrap_or_else(|e| {
                eprintln!("error: {}", e);
                process::exit(1);
            }));
        }

        Commands::JsonValidate { instance, schema } => {
            let inst_raw = read_file(&instance);
            let sch_raw = read_file(&schema);
            let inst: serde_json::Value = match serde_json::from_str(&inst_raw) {
                Ok(v) => v,
                Err(e) => {
                    eprintln!("error: invalid JSON {}: {}", instance.display(), e);
                    process::exit(1);
                }
            };
            let sch: serde_json::Value = match serde_json::from_str(&sch_raw) {
                Ok(v) => v,
                Err(e) => {
                    eprintln!("error: invalid JSON Schema file {}: {}", schema.display(), e);
                    process::exit(1);
                }
            };
            match validate_serde_json(&inst, &sch) {
                Ok(()) => println!("ok: {} against {}", instance.display(), schema.display()),
                Err(errs) => {
                    for e in errs {
                        eprintln!("error: {}", e);
                    }
                    process::exit(1);
                }
            }
        }

        Commands::Convert { file, format, output, active } => {
            let text = read_file(&file);
            let base = base_dir(&file);

            match format.as_str() {
                "json" => {
                    let root = parse_file(&file, &text, active, base);
                    let json = value_to_json(&root);
                    write_output(&json, &output);
                }
                "synx" => {
                    let val: Value = match serde_json::from_str(&text) {
                        Ok(v) => v,
                        Err(e) => {
                            eprintln!("error: {}: invalid JSON: {}", file.display(), e);
                            process::exit(1);
                        }
                    };
                    let synx_text = Synx::stringify(&val);
                    write_output(&synx_text, &output);
                }
                other => {
                    eprintln!("error: unsupported format '{}' (use json or synx)", other);
                    process::exit(1);
                }
            }
        }

        Commands::Tool { file } => {
            let text = read_file(&file);
            let base = base_dir(&file);
            let opts = Options { base_path: base, ..Default::default() };
            let map = Synx::parse_tool(&text, &opts);
            let val = Value::Object(map);
            println!("{}", value_to_json(&val));
        }

        Commands::Compile { file, output, resolved } => {
            let text = read_file(&file);
            if synx_core::parse(&text).truncated {
                eprintln!("error: {}: the document exceeds the parser limits; nothing was written", file.display());
                process::exit(1);
            }
            let data = Synx::compile(&text, resolved);
            let out_path = output.unwrap_or_else(|| file.with_extension("synxb"));
            fs::write(&out_path, &data).unwrap_or_else(|e| {
                eprintln!("error: cannot write {}: {}", out_path.display(), e);
                process::exit(1);
            });
            println!("{} ({} bytes)", out_path.display(), data.len());
        }

        Commands::Decompile { file, output } => {
            let data = fs::read(&file).unwrap_or_else(|e| {
                eprintln!("error: cannot read {}: {}", file.display(), e);
                process::exit(1);
            });
            match Synx::decompile(&data) {
                Ok(text) => write_output(&text, &output),
                Err(e) => {
                    eprintln!("error: {}", e);
                    process::exit(1);
                }
            }
        }

        Commands::Diff { file_a, file_b } => {
            let text_a = read_file(&file_a);
            let text_b = read_file(&file_b);
            let map_a = parse_to_map(&file_a, &text_a, true, base_dir(&file_a));
            let map_b = parse_to_map(&file_b, &text_b, true, base_dir(&file_b));
            let result = Synx::diff(&map_a, &map_b);
            let val = synx_core::diff_to_value(&result);
            println!("{}", value_to_json(&val));
        }

        Commands::Query { path, file, active } => {
            let text = read_file(&file);
            let base = base_dir(&file);
            let root = parse_file(&file, &text, active, base);
            match query_value(&root, &path) {
                Some(val) => println!("{}", value_to_json(val)),
                None => {
                    eprintln!("error: path '{}' not found", path);
                    process::exit(1);
                }
            }
        }

        Commands::Synxl { command } => {
            synxl::run(command);
        }

        Commands::Format { file, write, check } => {
            let text = read_file(&file);
            let formatted = Synx::format(&text);
            if let Some(why) = format_loss(&text, &formatted) {
                eprintln!("error: {}: {}; nothing was written", file.display(), why);
                process::exit(1);
            }
            if check {
                // A checkout may turn the line ends into CRLF; that is not a format change.
                if formatted != text.replace("\r\n", "\n") {
                    eprintln!("error: {}: not formatted (synx format --write)", file.display());
                    process::exit(1);
                }
            } else if write {
                write_replacing(&file, &formatted).unwrap_or_else(|e| {
                    eprintln!("error: cannot write {}: {}", file.display(), e);
                    process::exit(1);
                });
            } else {
                print!("{}", formatted);
            }
        }

        // ─── Package management ───────────────────────────

        Commands::Install { package, version, path } => {
            let project_root = std::env::current_dir().unwrap_or_else(|_| PathBuf::from("."));
            let result = if let Some(local_path) = path {
                pkg::install_local(&project_root, &local_path)
            } else if let Some(package) = package {
                pkg::install(&project_root, &package, version.as_deref())
            } else {
                eprintln!("error: package name required (e.g. synx install @scope/name)");
                process::exit(1);
            };
            if let Err(e) = result {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }

        Commands::Uninstall { package } => {
            let project_root = std::env::current_dir().unwrap_or_else(|_| PathBuf::from("."));
            if let Err(e) = pkg::uninstall(&project_root, &package) {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }

        Commands::Update { package } => {
            let project_root = std::env::current_dir().unwrap_or_else(|_| PathBuf::from("."));
            if let Err(e) = pkg::update(&project_root, package.as_deref()) {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }

        Commands::List => {
            let project_root = std::env::current_dir().unwrap_or_else(|_| PathBuf::from("."));
            if let Err(e) = pkg::list_installed(&project_root) {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }

        Commands::Pack { dir } => {
            match pkg::pack_report(&dir) {
                Ok(report) => {
                    pkg::print_pack_report(&report);
                    println!("{} ({})", report.tarball.display(), report.integrity);
                }
                Err(e) => {
                    eprintln!("error: {}", e);
                    process::exit(1);
                }
            }
        }

        Commands::Publish { dir, allow_secret_literals } => {
            if let Err(e) = pkg::publish(&dir, allow_secret_literals) {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }

        Commands::Search { query } => {
            if let Err(e) = pkg::search(&query) {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }

        Commands::Info { package } => {
            match package {
                Some(pkg) => {
                    if let Err(e) = pkg::info(&pkg) {
                        eprintln!("error: {}", e);
                        process::exit(1);
                    }
                }
                None => {
                    if let Err(e) = pkg::account_info() {
                        eprintln!("error: {}", e);
                        process::exit(1);
                    }
                }
            }
        }

        Commands::Login => {
            if let Err(e) = pkg::login() {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }

        Commands::Logout => {
            if let Err(e) = pkg::logout() {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }

        Commands::Whoami => {
            if let Err(e) = pkg::whoami() {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }
        Commands::Keygen => {
            if let Err(e) = pkg::keygen() {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }
        Commands::PublicKey => {
            if let Err(e) = pkg::show_public_key() {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }
        Commands::Yank { package, version } => {
            if let Err(e) = pkg::yank(&package, &version) {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }
        Commands::Unyank { package, version } => {
            if let Err(e) = pkg::unyank(&package, &version) {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }
        Commands::Delete { package } => {
            if let Err(e) = pkg::delete_package(&package) {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }
        Commands::Restore { package } => {
            if let Err(e) = pkg::restore_package(&package) {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }
        Commands::Create => {
            if let Err(e) = pkg::create_package() {
                eprintln!("error: {}", e);
                process::exit(1);
            }
        }
    }
}
