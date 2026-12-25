//! WASM Marker Runtime — loads and executes custom markers from .wasm modules.
//!
//! ## Guest ABI v1
//!
//! WASM marker modules must export:
//! - `memory`: linear memory
//! - `synx_alloc(size: i32) -> i32`: allocate bytes, return pointer
//! - `synx_markers() -> i64`: return packed (ptr << 32 | len) to JSON array of marker names
//! - `synx_apply(in_ptr: i32, in_len: i32) -> i64`: process marker, return packed (ptr << 32 | len)
//!
//! Input to `synx_apply` (JSON bytes):
//!   `{"marker":"name","value":"some value","args":["arg1","arg2"]}`
//!
//! Output from `synx_apply` (JSON bytes):
//!   `{"value":"result"}` or `{"error":"message"}`

use crate::value::Value;
use std::collections::HashMap;

/// Maximum WASM module file size (2 MiB).
const MAX_WASM_MODULE_SIZE: usize = 2 * 1024 * 1024;
/// Maximum execution fuel (instruction count limit to prevent infinite loops).
const MAX_FUEL: u64 = 10_000_000;
/// Maximum combined input + output size for a single marker call.
const MAX_IO_SIZE: usize = 256 * 1024;
/// Most linear memory a module may have.
///
/// safety: the memory is filled with zeros for every key the marker is on,
/// before the first instruction runs, and a module says how much it starts
/// with: one of two hundred bytes asked for 4 GiB.
const MAX_MEMORY: usize = 64 * 1024 * 1024;
/// Most elements a module's table may have.
const MAX_TABLE_ELEMENTS: usize = 1 << 20;
/// Bytes of memory whose zeroing takes about as long as one unit of fuel.
const MEMORY_BYTES_PER_FUEL: usize = 4;
/// Units of fuel that take about as long as compiling one byte of a module.
const FUEL_PER_MODULE_BYTE: u64 = 16;

/// Capability flags — what a WASM marker module is allowed to do.
#[derive(Debug, Clone, Default)]
pub struct WasmCapabilities {
    /// Allow reading environment variables (via host import).
    pub env_read: bool,
    /// Allow file system reads (sandboxed to package dir).
    pub fs_read: bool,
    /// Allow network requests (currently always false, reserved for future).
    pub network: bool,
    /// Custom fuel limit (overrides MAX_FUEL if set).
    pub fuel_limit: Option<u64>,
}

impl WasmCapabilities {
    /// Parse capabilities from a manifest `permissions` field.
    /// Format: `permissions env_read, fs_read`
    pub fn from_manifest_line(line: &str) -> Self {
        let mut caps = WasmCapabilities::default();
        for part in line.split(',') {
            match part.trim() {
                "env_read" => caps.env_read = true,
                "fs_read" => caps.fs_read = true,
                "network" => caps.network = true,
                _ => {}
            }
        }
        caps
    }
}

/// A loaded WASM marker module.
pub struct WasmMarkerModule {
    engine: wasmi::Engine,
    module: wasmi::Module,
    /// Marker names this module provides (e.g., ["rate", "cache", "retry"]).
    markers: Vec<String>,
    /// Capability permissions for this module.
    pub capabilities: WasmCapabilities,
}

/// Runtime that manages loaded WASM marker modules.
pub struct WasmMarkerRuntime {
    modules: Vec<WasmMarkerModule>,
    /// marker_name → index into modules
    dispatch: HashMap<String, usize>,
}

impl std::fmt::Debug for WasmMarkerRuntime {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        f.debug_struct("WasmMarkerRuntime")
            .field("markers", &self.dispatch.keys().collect::<Vec<_>>())
            .finish()
    }
}

/// Unpack a packed i64 (ptr << 32 | len) into (ptr, len).
fn unpack_ptr_len(packed: i64) -> (u32, u32) {
    let ptr = ((packed >> 32) & 0xFFFF_FFFF) as u32;
    let len = (packed & 0xFFFF_FFFF) as u32;
    (ptr, len)
}

/// The bytes a guest's pointer and length name, if they lie in its memory.
///
/// safety: both are the guest's word. Their sum does not fit a 32-bit
/// `usize`: it wrapped, passed the bounds check and panicked in the slice.
fn guest_bytes(memory: &[u8], ptr: u32, len: u32) -> Option<&[u8]> {
    memory.get(ptr as usize..)?.get(..len as usize)
}

/// Instantiate `module`, let `call` use it, and say what it all cost in fuel.
fn run<T>(
    engine: &wasmi::Engine,
    module: &wasmi::Module,
    fuel: u64,
    call: impl FnOnce(&mut wasmi::Store<wasmi::StoreLimits>, wasmi::Instance, wasmi::Memory) -> Result<T, String>,
) -> (Result<T, String>, u64) {
    // Asked of the module before it runs: the memory it exports is the only
    // one it may have, so the cost below misses nothing.
    let initial = module.get_export("memory").and_then(|export| export.memory().map(|ty| ty.minimum()));
    let Some(initial) = initial else {
        return (Err("WASM module missing memory export".to_string()), 0);
    };
    let limits = wasmi::StoreLimitsBuilder::new()
        .memory_size(MAX_MEMORY)
        .memories(1)
        .table_elements(MAX_TABLE_ELEMENTS)
        .tables(1)
        .build();
    let mut store = wasmi::Store::new(engine, limits);
    store.limiter(|limits| limits);
    if let Err(e) = store.set_fuel(fuel) {
        return (Err(format!("fuel error: {}", e)), 0);
    }

    let linker = wasmi::Linker::new(engine);
    let instance = linker.instantiate_and_start(&mut store, module);
    let mut memory_bytes = usize::try_from(initial.saturating_mul(65536)).unwrap_or(MAX_MEMORY).min(MAX_MEMORY);
    let result = match instance {
        Err(e) => Err(format!("WASM instantiation error: {}", e)),
        Ok(instance) => match instance.get_memory(&store, "memory") {
            None => Err("WASM module missing memory export".to_string()),
            Some(memory) => {
                let result = call(&mut store, instance, memory);
                memory_bytes = memory.data_size(&store);
                result
            }
        },
    };
    let burnt = fuel.saturating_sub(store.get_fuel().unwrap_or(0));
    (result, burnt.saturating_add((memory_bytes / MEMORY_BYTES_PER_FUEL) as u64))
}

impl WasmMarkerModule {
    /// Load a WASM marker module from bytes.
    pub fn from_bytes(wasm_bytes: &[u8], capabilities: WasmCapabilities) -> Result<Self, String> {
        Self::metered_from_bytes(wasm_bytes, capabilities, u64::MAX).0
    }

    /// Load a module on at most `fuel`; also says how much that took.
    fn metered_from_bytes(wasm_bytes: &[u8], capabilities: WasmCapabilities, fuel: u64) -> (Result<Self, String>, u64) {
        if wasm_bytes.len() > MAX_WASM_MODULE_SIZE {
            let e = format!("WASM module too large ({} bytes, max {})", wasm_bytes.len(), MAX_WASM_MODULE_SIZE);
            return (Err(e), 0);
        }

        let mut config = wasmi::Config::default();
        config.consume_fuel(true);
        let engine = wasmi::Engine::new(&config);

        let compiled = wasm_bytes.len() as u64 * FUEL_PER_MODULE_BYTE;
        let module = match wasmi::Module::new(&engine, wasm_bytes) {
            Ok(module) => module,
            Err(e) => return (Err(format!("WASM compile error: {}", e)), compiled),
        };

        // Discover markers by instantiating and calling synx_markers()
        let (markers, spent) = Self::discover_markers(&engine, &module, fuel.min(MAX_FUEL));
        let loaded = markers.map(|markers| WasmMarkerModule { engine, module, markers, capabilities });
        (loaded, compiled.saturating_add(spent))
    }

    /// Instantiate the module and call synx_markers() to discover available markers.
    fn discover_markers(engine: &wasmi::Engine, module: &wasmi::Module, fuel: u64) -> (Result<Vec<String>, String>, u64) {
        run(engine, module, fuel, |store, instance, memory| {
            let synx_markers = instance
                .get_typed_func::<(), i64>(&*store, "synx_markers")
                .map_err(|e| format!("missing synx_markers export: {}", e))?;

            let packed = synx_markers
                .call(&mut *store, ())
                .map_err(|e| format!("synx_markers() call failed: {}", e))?;

            let (ptr, len) = unpack_ptr_len(packed);

            if len == 0 || len as usize > MAX_IO_SIZE {
                return Err("synx_markers() returned invalid length".to_string());
            }

            let json_bytes = guest_bytes(memory.data(&*store), ptr, len)
                .ok_or_else(|| "synx_markers() returned out-of-bounds pointer".to_string())?;
            let json_str = std::str::from_utf8(json_bytes)
                .map_err(|_| "synx_markers() returned invalid UTF-8".to_string())?;

            let names: Vec<String> = serde_json::from_str(json_str)
                .map_err(|e| format!("synx_markers() returned invalid JSON: {}", e))?;

            if names.is_empty() {
                return Err("synx_markers() returned empty list".to_string());
            }

            Ok(names)
        })
    }

    /// Apply a marker by calling synx_apply() in the WASM module.
    pub fn apply(&self, marker: &str, value: &Value, args: &[String]) -> Result<Value, String> {
        self.metered_apply(marker, value, args, u64::MAX).0
    }

    /// Apply a marker on at most `fuel`; also says how much that took.
    fn metered_apply(&self, marker: &str, value: &Value, args: &[String], fuel: u64) -> (Result<Value, String>, u64) {
        // Serialize input
        let Some(value_json) = value_to_json_string(value) else {
            return (Err("marker input too large".to_string()), 0);
        };
        let input = serde_json::json!({
            "marker": marker,
            "value": value_json,
            "args": args,
        });
        let input_bytes = input.to_string().into_bytes();

        if input_bytes.len() > MAX_IO_SIZE {
            return (Err("marker input too large".to_string()), 0);
        }

        let fuel = fuel.min(self.capabilities.fuel_limit.unwrap_or(MAX_FUEL));
        run(&self.engine, &self.module, fuel, |store, instance, memory| {
            // Get exports
            let synx_alloc = instance
                .get_typed_func::<i32, i32>(&*store, "synx_alloc")
                .map_err(|e| format!("missing synx_alloc export: {}", e))?;

            let synx_apply = instance
                .get_typed_func::<(i32, i32), i64>(&*store, "synx_apply")
                .map_err(|e| format!("missing synx_apply export: {}", e))?;

            // Allocate and write input into WASM memory
            let in_ptr = synx_alloc
                .call(&mut *store, input_bytes.len() as i32)
                .map_err(|e| format!("synx_alloc failed: {}", e))?;

            // An address is unsigned, whatever the type of the export says.
            memory
                .write(&mut *store, in_ptr as u32 as usize, &input_bytes)
                .map_err(|e| format!("memory write failed: {}", e))?;

            // Call synx_apply
            let packed = synx_apply
                .call(&mut *store, (in_ptr, input_bytes.len() as i32))
                .map_err(|e| format!("synx_apply failed: {}", e))?;

            let (out_ptr, out_len) = unpack_ptr_len(packed);

            if out_len == 0 || out_len as usize > MAX_IO_SIZE {
                return Err("synx_apply returned invalid length".to_string());
            }

            // Read output from WASM memory
            let out_bytes = guest_bytes(memory.data(&*store), out_ptr, out_len)
                .ok_or_else(|| "synx_apply returned out-of-bounds pointer".to_string())?;
            let out_str = std::str::from_utf8(out_bytes)
                .map_err(|_| "synx_apply returned invalid UTF-8".to_string())?;

            // Parse output JSON
            let output: serde_json::Value = serde_json::from_str(out_str)
                .map_err(|e| format!("synx_apply returned invalid JSON: {}", e))?;

            if let Some(err) = output.get("error").and_then(|v| v.as_str()) {
                return Err(format!("WASM marker '{}' error: {}", marker, err));
            }

            match output.get("value") {
                Some(v) => Ok(json_to_value(v)),
                None => Err("synx_apply output missing 'value' field".to_string()),
            }
        })
    }
}

impl Default for WasmMarkerRuntime {
    fn default() -> Self {
        Self::new()
    }
}

impl WasmMarkerRuntime {
    /// Create a new empty runtime.
    pub fn new() -> Self {
        WasmMarkerRuntime {
            modules: Vec::new(),
            dispatch: HashMap::new(),
        }
    }

    /// Load a WASM marker module and register its markers.
    pub fn load_module(&mut self, wasm_bytes: &[u8], capabilities: WasmCapabilities) -> Result<Vec<String>, String> {
        self.metered_load(wasm_bytes, capabilities, u64::MAX).0
    }

    /// [`load_module`](Self::load_module) on at most `fuel`; also says how much that took.
    pub(crate) fn metered_load(
        &mut self,
        wasm_bytes: &[u8],
        capabilities: WasmCapabilities,
        fuel: u64,
    ) -> (Result<Vec<String>, String>, u64) {
        let (module, spent) = WasmMarkerModule::metered_from_bytes(wasm_bytes, capabilities, fuel);
        (module.and_then(|module| self.register(module)), spent)
    }

    fn register(&mut self, module: WasmMarkerModule) -> Result<Vec<String>, String> {
        let idx = self.modules.len();
        let names = module.markers.clone();

        // safety: a refused module registers nothing. Its markers used to be
        // registered up to the one that was taken, under the index of a module
        // that was never added: the first key to use one panicked, or ran the
        // module loaded next.
        for (i, name) in names.iter().enumerate() {
            if self.dispatch.contains_key(name) {
                return Err(format!("marker '{}' already registered by another module", name));
            }
            if names[..i].contains(name) {
                return Err(format!("marker '{}' listed twice", name));
            }
        }
        self.dispatch.extend(names.iter().map(|name| (name.clone(), idx)));
        self.modules.push(module);
        Ok(names)
    }

    /// Check if a marker name is handled by a WASM module.
    pub fn has_marker(&self, name: &str) -> bool {
        self.dispatch.contains_key(name)
    }

    /// Apply a custom WASM marker.
    pub fn apply_marker(&self, marker: &str, value: &Value, args: &[String]) -> Result<Value, String> {
        self.metered_apply(marker, value, args, u64::MAX).0
    }

    /// [`apply_marker`](Self::apply_marker) on at most `fuel`; also says how much that took.
    pub(crate) fn metered_apply(
        &self,
        marker: &str,
        value: &Value,
        args: &[String],
        fuel: u64,
    ) -> (Result<Value, String>, u64) {
        match self.dispatch.get(marker) {
            Some(&idx) => self.modules[idx].metered_apply(marker, value, args, fuel),
            None => (Err(format!("no WASM module provides marker '{}'", marker)), 0),
        }
    }

    /// List all registered WASM marker names.
    pub fn marker_names(&self) -> Vec<&str> {
        self.dispatch.keys().map(|s| s.as_str()).collect()
    }
}

/// Convert a SYNX Value to the `value` payload for WASM: a top-level string
/// passes through bare, anything nested is proper JSON. Secrets are masked —
/// a plugin is less trusted than the core and must never see the raw value.
///
/// `None` when it would be longer than a marker may be given.
fn value_to_json_string(value: &Value) -> Option<String> {
    let text = match value {
        Value::String(s) if s.len() <= MAX_IO_SIZE => s.clone(),
        Value::String(_) => return None,
        Value::Secret(_) => "[SECRET]".to_string(),
        other => {
            let mut json = String::new();
            write_json(other, &mut json);
            json
        }
    };
    (text.len() <= MAX_IO_SIZE).then_some(text)
}

/// Append `value` as JSON; stops soon after the text is too long to be used.
fn write_json(value: &Value, out: &mut String) {
    if out.len() > MAX_IO_SIZE {
        return;
    }
    match value {
        Value::Null => out.push_str("null"),
        Value::Bool(b) => out.push_str(if *b { "true" } else { "false" }),
        Value::Int(i) => out.push_str(itoa::Buffer::new().format(*i)),
        Value::Float(f) if f.is_finite() => out.push_str(ryu::Buffer::new().format(*f)),
        Value::Float(_) => out.push_str("null"),
        Value::String(s) => write_json_string(s, out),
        Value::Secret(_) => out.push_str("\"[SECRET]\""),
        Value::Array(items) => {
            out.push('[');
            for (i, item) in items.iter().enumerate() {
                if i > 0 {
                    out.push(',');
                }
                write_json(item, out);
            }
            out.push(']');
        }
        Value::Object(map) => {
            out.push('{');
            for (i, (key, item)) in map.iter().enumerate() {
                if i > 0 {
                    out.push(',');
                }
                write_json_string(key, out);
                out.push(':');
                write_json(item, out);
            }
            out.push('}');
        }
    }
}

fn write_json_string(s: &str, out: &mut String) {
    out.push_str(&serde_json::Value::from(s).to_string());
}

/// Convert a serde_json::Value back to a SYNX Value.
fn json_to_value(v: &serde_json::Value) -> Value {
    match v {
        serde_json::Value::Null => Value::Null,
        serde_json::Value::Bool(b) => Value::Bool(*b),
        serde_json::Value::Number(n) => {
            if let Some(i) = n.as_i64() {
                Value::Int(i)
            } else if let Some(f) = n.as_f64() {
                Value::Float(f)
            } else {
                Value::String(n.to_string())
            }
        }
        // WASM module output strings are preserved as-is, no auto-casting.
        // The module explicitly chose the type — e.g. ":pad" returns "000042" as a string.
        serde_json::Value::String(s) => Value::String(s.clone()),
        serde_json::Value::Array(arr) => {
            Value::Array(arr.iter().map(json_to_value).collect())
        }
        serde_json::Value::Object(map) => {
            let mut m = crate::Map::default();
            for (k, val) in map {
                m.insert(k.clone(), json_to_value(val));
            }
            Value::Object(m)
        }
    }
}

/// The built-in marker names; a module that lists one of them does not get it.
pub const BUILTIN_MARKERS: &[&str] = &[
    "spam", "include", "import", "env", "random", "ref", "i18n", "calc",
    "alias", "secret", "unique", "geo", "template", "split", "join",
    "default", "clamp", "round", "map", "format", "fallback", "once",
    "version", "watch", "prompt", "vision", "audio", "inherit", "replace",
    "sort", "sum",
];

/// Marker modules put together byte by byte, so that the tests need no file
/// built elsewhere.
#[cfg(test)]
pub(crate) mod assembled {
    /// What `synx_apply` does.
    pub(crate) enum Apply<'a> {
        /// Answers with the request itself as the value.
        Echo,
        /// Answers with these bytes.
        Answer(&'a str),
        /// Answers with a pointer and a length of its own making.
        Point(u32, u32),
        /// Never answers.
        Spin,
    }

    const PREFIX: &str = "{\"value\":";
    const PREFIX_AT: u32 = 4096;
    const INPUT_AT: u32 = PREFIX_AT + PREFIX.len() as u32;
    /// Past the longest request.
    const ANSWER_AT: u32 = 6 * 65536;

    fn leb(mut n: i64, out: &mut Vec<u8>) {
        loop {
            let byte = (n & 0x7f) as u8;
            n >>= 7;
            if (n == 0 && byte & 0x40 == 0) || (n == -1 && byte & 0x40 != 0) {
                return out.push(byte);
            }
            out.push(byte | 0x80);
        }
    }

    fn uleb(mut n: usize, out: &mut Vec<u8>) {
        while n > 0x7f {
            out.push(n as u8 | 0x80);
            n >>= 7;
        }
        out.push(n as u8);
    }

    fn sized(bytes: &[u8], out: &mut Vec<u8>) {
        uleb(bytes.len(), out);
        out.extend_from_slice(bytes);
    }

    fn section(id: u8, items: &[Vec<u8>], out: &mut Vec<u8>) {
        let mut body = Vec::new();
        uleb(items.len(), &mut body);
        body.extend(items.concat());
        out.push(id);
        sized(&body, out);
    }

    /// `i32.const` or `i64.const`.
    fn constant(opcode: u8, n: i64) -> Vec<u8> {
        let mut out = vec![opcode];
        leb(n, &mut out);
        out
    }

    fn packed(ptr: u32, len: u32) -> Vec<u8> {
        constant(0x42, ((u64::from(ptr) << 32) | u64::from(len)) as i64)
    }

    /// A module whose `synx_markers` answers `names` and whose memory starts
    /// at `pages` pages, or as many as it needs.
    pub(crate) fn module(names: &str, pages: usize, apply: Apply) -> Vec<u8> {
        let answer = if let Apply::Answer(text) = apply { text } else { "" };
        let needed = (ANSWER_AT as usize + answer.len()) / 65536 + 1;
        let body = |code: Vec<u8>| {
            let mut out = Vec::new();
            sized(&[&[0x00], &code[..], &[0x0b]].concat(), &mut out);
            out
        };
        let data = |at: u32, text: &str| {
            let mut out = vec![0x00];
            out.extend(constant(0x41, i64::from(at)));
            out.push(0x0b);
            sized(text.as_bytes(), &mut out);
            out
        };
        let export = |name: &str, kind: u8, index: u8| {
            let mut out = Vec::new();
            sized(name.as_bytes(), &mut out);
            out.extend([kind, index]);
            out
        };
        let applied = match apply {
            // memory[input + len] = '}'; (PREFIX_AT << 32) + len + 10
            Apply::Echo => [
                vec![0x20, 0, 0x20, 1, 0x6a],
                constant(0x41, i64::from(b'}')),
                vec![0x3a, 0, 0, 0x20, 1, 0xad],
                packed(PREFIX_AT, PREFIX.len() as u32 + 1),
                vec![0x7c],
            ]
            .concat(),
            Apply::Answer(text) => packed(ANSWER_AT, text.len() as u32),
            Apply::Point(ptr, len) => packed(ptr, len),
            // loop; br 0; end
            Apply::Spin => [vec![0x03, 0x40, 0x0c, 0, 0x0b], packed(0, 0)].concat(),
        };
        let mut memory = vec![0x00];
        uleb(pages.max(needed), &mut memory);

        let mut out = b"\0asm\x01\0\0\0".to_vec();
        let types: [&[u8]; 3] = [&[0x60, 1, 0x7f, 1, 0x7f], &[0x60, 0, 1, 0x7e], &[0x60, 2, 0x7f, 0x7f, 1, 0x7e]];
        section(1, &types.map(<[u8]>::to_vec), &mut out);
        section(3, &[vec![0], vec![1], vec![2]], &mut out);
        section(5, &[memory], &mut out);
        let exports =
            [export("memory", 2, 0), export("synx_alloc", 0, 0), export("synx_markers", 0, 1), export("synx_apply", 0, 2)];
        section(7, &exports, &mut out);
        let codes =
            [body(constant(0x41, i64::from(INPUT_AT))), body(packed(0, names.len() as u32)), body(applied)];
        section(10, &codes, &mut out);
        section(11, &[data(0, names), data(PREFIX_AT, PREFIX), data(ANSWER_AT, answer)], &mut out);
        out
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    use super::assembled::{module, Apply};

    fn load(bytes: &[u8]) -> Result<WasmMarkerModule, String> {
        WasmMarkerModule::from_bytes(bytes, WasmCapabilities::default())
    }

    #[test]
    fn a_module_says_its_markers_and_answers_for_them() {
        let echo = load(&module(r#"["echo","again"]"#, 0, Apply::Echo)).unwrap();
        assert_eq!(echo.markers, ["echo", "again"]);
        let heard = echo.apply("echo", &Value::Int(5), &["a".to_string(), "b:c".to_string()]).unwrap();
        let heard = heard.as_object().unwrap();
        assert_eq!(heard["marker"], Value::String("echo".into()));
        assert_eq!(heard["value"], Value::String("5".into()));
        assert_eq!(heard["args"], Value::Array(vec![Value::String("a".into()), Value::String("b:c".into())]));

        let fixed = |answer: &str| load(&module(r#"["m"]"#, 0, Apply::Answer(answer))).unwrap().apply("m", &Value::Null, &[]);
        assert_eq!(fixed(r#"{"value":"042"}"#), Ok(Value::String("042".into())));
        assert_eq!(fixed(r#"{"value":[1,2.5,null]}"#), Ok(Value::Array(vec![Value::Int(1), Value::Float(2.5), Value::Null])));
        assert_eq!(fixed(r#"{"error":"no such zone"}"#), Err("WASM marker 'm' error: no such zone".into()));
        assert_eq!(fixed("{}"), Err("synx_apply output missing 'value' field".into()));
        assert!(fixed("{").unwrap_err().starts_with("synx_apply returned invalid JSON"));
        assert_eq!(fixed(""), Err("synx_apply returned invalid length".into()));
    }

    #[test]
    fn a_module_that_never_answers_runs_out_of_fuel() {
        let spin = load(&module(r#"["spin"]"#, 0, Apply::Spin)).unwrap();
        assert!(spin.apply("spin", &Value::Null, &[]).unwrap_err().starts_with("synx_apply failed"));
    }

    #[test]
    fn a_pointer_outside_the_memory_is_an_error() {
        for (ptr, len) in [(u32::MAX, 2), (u32::MAX - 3, 100), (8 * 65536, 1), (65536 * 7 - 1, 2)] {
            let wild = load(&module(r#"["wild"]"#, 0, Apply::Point(ptr, len))).unwrap();
            let e = wild.apply("wild", &Value::Null, &[]).unwrap_err();
            assert_eq!(e, "synx_apply returned out-of-bounds pointer", "{} {}", ptr, len);
        }
        // The sum of the two does not fit a 32-bit `usize`.
        assert_eq!(guest_bytes(b"memory", u32::MAX, 2), None);
        assert_eq!(guest_bytes(b"memory", 2, u32::MAX), None);
        assert_eq!(guest_bytes(b"memory", 2, 4), Some(&b"mory"[..]));
    }

    // The markers of a module refused for one of them stayed registered under
    // a module that was never added: using one was an index out of bounds.
    #[test]
    fn a_refused_module_registers_nothing() {
        let mut runtime = WasmMarkerRuntime::new();
        let mut add = |names: &str, answer: &str| {
            runtime.load_module(&module(names, 0, Apply::Answer(answer)), WasmCapabilities::default())
        };
        add(r#"["a"]"#, r#"{"value":"first"}"#).unwrap();
        assert_eq!(add(r#"["b","a"]"#, r#"{"value":"second"}"#).unwrap_err(), "marker 'a' already registered by another module");
        assert_eq!(add(r#"["c","c"]"#, r#"{"value":"third"}"#).unwrap_err(), "marker 'c' listed twice");
        add(r#"["d"]"#, r#"{"value":"fourth"}"#).unwrap();
        for (marker, answer) in [("a", Some("first")), ("b", None), ("c", None), ("d", Some("fourth"))] {
            assert_eq!(runtime.has_marker(marker), answer.is_some(), "{}", marker);
            let got = runtime.apply_marker(marker, &Value::Null, &[]).ok();
            assert_eq!(got, answer.map(|a| Value::String(a.into())), "{}", marker);
        }
    }

    #[test]
    fn test_wasm_module_too_large() {
        let big = vec![0u8; MAX_WASM_MODULE_SIZE + 1];
        let result = WasmMarkerModule::from_bytes(&big, WasmCapabilities::default());
        assert!(result.is_err());
        let err = result.err().unwrap();
        assert!(err.contains("too large"));
    }

    #[test]
    fn test_wasm_invalid_module() {
        let garbage = b"not a wasm module";
        let result = WasmMarkerModule::from_bytes(garbage, WasmCapabilities::default());
        assert!(result.is_err());
    }

    #[test]
    fn test_builtin_markers_complete() {
        for name in ["env", "calc", "audio", "inherit", "replace", "sort", "sum"] {
            assert!(BUILTIN_MARKERS.contains(&name), "{}", name);
        }
        assert!(!BUILTIN_MARKERS.contains(&"upper"));
    }

    #[test]
    fn test_capabilities_from_manifest() {
        let caps = WasmCapabilities::from_manifest_line("env_read, fs_read");
        assert!(caps.env_read);
        assert!(caps.fs_read);
        assert!(!caps.network);

        let empty = WasmCapabilities::from_manifest_line("");
        assert!(!empty.env_read);
        assert!(!empty.fs_read);
    }

    #[test]
    fn test_capabilities_default() {
        let caps = WasmCapabilities::default();
        assert!(!caps.env_read);
        assert!(!caps.fs_read);
        assert!(!caps.network);
        assert!(caps.fuel_limit.is_none());
    }

    #[test]
    fn test_value_to_json() {
        let json = |value: &Value| value_to_json_string(value).unwrap();
        assert_eq!(json(&Value::Null), "null");
        assert_eq!(json(&Value::Bool(true)), "true");
        assert_eq!(json(&Value::Int(42)), "42");
        assert_eq!(json(&Value::Float(1.0)), "1.0");
        assert_eq!(json(&Value::Float(f64::NAN)), "null");
        assert_eq!(json(&Value::String("hi".into())), "hi");
        assert_eq!(json(&Value::Secret("k".into())), "[SECRET]");
        let mut m = crate::Map::default();
        m.insert("a\"b".to_string(), Value::Array(vec![Value::String("x\"y".into()), Value::Secret("k".into())]));
        m.insert("n".to_string(), Value::Array(vec![]));
        let json = json(&Value::Object(m));
        assert_eq!(serde_json::from_str::<serde_json::Value>(&json).unwrap(), serde_json::json!({"a\"b": ["x\"y", "[SECRET]"], "n": []}));
        // Too long to hand over is said before all of it is written.
        assert_eq!(value_to_json_string(&Value::String("x".repeat(MAX_IO_SIZE + 1))), None);
        assert_eq!(value_to_json_string(&Value::Array(vec![Value::Null; MAX_IO_SIZE])), None);
    }

    #[test]
    fn a_module_has_no_more_memory_than_a_marker_needs() {
        let of = |pages: usize| load(&module(r#"["m"]"#, pages, Apply::Answer(r#"{"value":1}"#)));
        assert_eq!(of(1024).unwrap().apply("m", &Value::Null, &[]), Ok(Value::Int(1)));
        for pages in [1025, 65536] {
            let e = of(pages).err().unwrap();
            assert!(e.starts_with("WASM instantiation error"), "{}", e);
        }
    }

    #[test]
    fn what_a_marker_cost_is_told() {
        let m = load(&module(r#"["m"]"#, 1024, Apply::Answer(r#"{"value":1}"#))).unwrap();
        // The memory it starts with is most of it.
        let (_, spent) = m.metered_apply("m", &Value::Null, &[], u64::MAX);
        assert!((16 << 20..17 << 20).contains(&spent), "{}", spent);
        let m = load(&module(r#"["m"]"#, 0, Apply::Spin)).unwrap();
        let (_, spent) = m.metered_apply("m", &Value::Null, &[], u64::MAX);
        assert!((MAX_FUEL..MAX_FUEL + (1 << 20)).contains(&spent), "{}", spent);
        let (result, spent) = m.metered_apply("m", &Value::Null, &[], 1000);
        assert!(result.is_err() && spent < 1 << 20, "{}", spent);
    }
}
