//! SYNX WebAssembly binding — parse SYNX in the browser.
//! Returns JSON strings by default (most efficient across WASM boundary).
//! Also provides parse_object for direct JsValue output via serde_wasm_bindgen.

use wasm_bindgen::prelude::*;
use serde::ser::{Serialize, Serializer};
use synx_core::{self, Mode, Options, Value};

/// Largest integer a JS number holds exactly (2^53 - 1).
const MAX_SAFE_INTEGER: u64 = 9_007_199_254_740_991;

/// A tree as it is handed to JS: an integer a `number` holds exactly goes as
/// one, a larger one stays an integer and becomes a `bigint`.
struct JsTree<'a>(&'a Value);

impl Serialize for JsTree<'_> {
    fn serialize<S: Serializer>(&self, serializer: S) -> Result<S::Ok, S::Error> {
        match self.0 {
            Value::Int(n) if n.unsigned_abs() <= MAX_SAFE_INTEGER => serializer.serialize_f64(*n as f64),
            Value::Array(items) => serializer.collect_seq(items.iter().map(JsTree)),
            Value::Object(map) => serializer.collect_map(map.iter().map(|(key, value)| (key, JsTree(value)))),
            other => other.serialize(serializer),
        }
    }
}

/// `value` as a plain JS value.
///
/// why: the default serializer made every object a `Map`, so `result.name` was
/// `undefined`, and one integer beyond 2^53 turned the whole document into
/// `null`.
fn to_js(value: &Value) -> JsValue {
    let serializer = serde_wasm_bindgen::Serializer::json_compatible().serialize_large_number_types_as_bigints(true);
    JsTree(value).serialize(&serializer).unwrap_or(JsValue::NULL)
}

/// Parse a SYNX string and return a JSON string.
#[wasm_bindgen]
pub fn parse(text: &str) -> String {
    let result = synx_core::parse(text);
    synx_core::to_json(&result.root)
}

/// Parse a SYNX string and return a JS object directly (no JSON.parse needed).
#[wasm_bindgen]
pub fn parse_object(text: &str) -> JsValue {
    let result = synx_core::parse(text);
    to_js(&result.root)
}

/// Parse a SYNX string with engine resolution and return a JSON string.
/// Note: :include and :env markers have limited support in the browser.
#[wasm_bindgen]
pub fn parse_active(text: &str) -> String {
    let mut result = synx_core::parse(text);
    if result.mode == Mode::Active {
        synx_core::resolve(&mut result, &Options::default());
    }
    synx_core::to_json(&result.root)
}

/// Parse with engine resolution and return a JS object directly.
#[wasm_bindgen]
pub fn parse_active_object(text: &str) -> JsValue {
    let mut result = synx_core::parse(text);
    if result.mode == Mode::Active {
        synx_core::resolve(&mut result, &Options::default());
    }
    to_js(&result.root)
}

/// Parse a `!tool` SYNX string and return a JSON string.
/// Returns `{ "tool": "name", "params": { ... } }` for calls,
/// or `{ "tools": [ { "name": ..., "params": ... } ] }` for schema definitions.
#[wasm_bindgen]
pub fn parse_tool(text: &str) -> String {
    let mut result = synx_core::parse(text);
    if result.mode == Mode::Active {
        synx_core::resolve(&mut result, &Options::default());
    }
    let shaped = synx_core::reshape_tool_output(&result.root, result.schema);
    synx_core::to_json(&shaped)
}

/// Parse a `!tool` SYNX string and return a JS object directly.
#[wasm_bindgen]
pub fn parse_tool_object(text: &str) -> JsValue {
    let mut result = synx_core::parse(text);
    if result.mode == Mode::Active {
        synx_core::resolve(&mut result, &Options::default());
    }
    let shaped = synx_core::reshape_tool_output(&result.root, result.schema);
    to_js(&shaped)
}

/// Convert a JSON string (representing a SYNX data structure) back to SYNX format.
#[wasm_bindgen]
pub fn stringify(json: &str) -> String {
    match serde_json::from_str::<synx_core::Value>(json) {
        Ok(val) => synx_core::Synx::stringify(&val),
        Err(_) => String::new(),
    }
}

// why: `JsError` cannot be built outside wasm, so the native test stops here.
fn from_json(json: &str) -> Result<String, String> {
    let val = serde_json::from_str::<synx_core::Value>(json).map_err(|e| e.to_string())?;
    Ok(synx_core::Synx::stringify(&val))
}

/// Like `stringify`, but throws an `Error` on invalid JSON instead of
/// returning `""`, which is also what an empty object gives.
#[wasm_bindgen]
pub fn stringify_strict(json: &str) -> Result<String, JsError> {
    from_json(json).map_err(|e| JsError::new(&e))
}

/// Reformat a SYNX string into canonical form (sorted keys, normalized indentation).
#[wasm_bindgen]
pub fn format(text: &str) -> String {
    synx_core::Synx::format(text)
}

/// Compile a SYNX string into compact binary .synxb format.
/// Returns a Uint8Array in JS.
#[wasm_bindgen]
pub fn compile(text: &str, resolved: bool) -> Vec<u8> {
    synx_core::Synx::compile(text, resolved)
}

/// Decompile a .synxb binary (Uint8Array) back into a SYNX string.
#[wasm_bindgen]
pub fn decompile(data: &[u8]) -> Result<String, JsError> {
    synx_core::Synx::decompile(data)
        .map_err(|e| JsError::new(&e))
}

/// Check whether bytes start with the .synxb magic header.
#[wasm_bindgen]
pub fn is_synxb(data: &[u8]) -> bool {
    synx_core::Synx::is_synxb(data)
}

/// Structural diff between two SYNX strings. Returns JSON.
#[wasm_bindgen]
pub fn diff(text_a: &str, text_b: &str) -> String {
    let map_a = synx_core::Synx::parse(text_a);
    let map_b = synx_core::Synx::parse(text_b);
    let result = synx_core::Synx::diff(&map_a, &map_b);
    let val = synx_core::diff_to_value(&result);
    synx_core::to_json(&val)
}

/// Structural diff between two SYNX strings. Returns a JS object.
#[wasm_bindgen]
pub fn diff_object(text_a: &str, text_b: &str) -> JsValue {
    let map_a = synx_core::Synx::parse(text_a);
    let map_b = synx_core::Synx::parse(text_b);
    let result = synx_core::Synx::diff(&map_a, &map_b);
    let val = synx_core::diff_to_value(&result);
    to_js(&val)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn smoke_parse_and_parse_active() {
        let json = parse("name John\nage 25\n");
        assert!(json.contains("\"name\":\"John\""));

        let active = parse_active("!active\nname John\n");
        assert!(active.contains("\"name\":\"John\""));
    }

    #[test]
    fn integers_beyond_two_to_the_53_stay_integers() {
        let tree = synx_core::parse("small 5\nbig 9007199254740993\nlist\n  - -7\n").root;
        let shown = serde_json::to_string(&JsTree(&tree)).unwrap();
        for part in [r#""small":5.0"#, r#""big":9007199254740993"#, r#""list":[-7.0]"#] {
            assert!(shown.contains(part), "{}", shown);
        }
    }

    #[test]
    fn invalid_json_is_an_error_and_an_empty_object_is_not() {
        assert!(from_json("{oops").is_err());
        assert_eq!(from_json("{}").unwrap(), "");
        assert_eq!(stringify("{oops"), "");
    }

    #[test]
    fn smoke_stringify_and_format() {
        let synx = stringify("{\"name\":\"John\",\"age\":25}");
        assert!(synx.contains("name John"));
        assert!(synx.contains("age 25"));

        let formatted = format("b 2\na 1\n");
        assert!(formatted.contains("a 1"));
        assert!(formatted.contains("b 2"));
    }
}
