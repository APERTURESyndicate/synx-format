> Main SYNX site: https://synx.aperturesyndicate.com/

# SYNX Kotlin/JVM (`synx-kotlin`)

**Version:** 3.8.2 — **`SynxEngine`** wraps **`synx-c`** via [**JNA**](https://github.com/java-native-access/jna) (the Rust **`synx-core`** engine itself). Not a pure-Kotlin grammar implementation.

**SYNXL (`.synxl`) is not available here.** The record-stream format ([`SYNXL-1-NORMATIVE.md`](../../docs/spec/SYNXL-1-NORMATIVE.md), new in 3.7.0) has no C ABI surface in `synx-c`, so `SynxEngine` cannot reach it. SYNX 3.7 itself — including the `|+` multiline opener — works as usual. For SYNXL, use the Rust core, the CLI (`synx synxl`), `@aperturesyndicate/synx-format`, or `synx_native` (Python).

## Prerequisites

- **JDK 17+** (for `gradlew`; Kotlin compiles against toolchain **17** in `build.gradle.kts`).
- Built **`synx_c`** shared library from the repo root:

```bash
cargo build -p synx-c --release
```

Artifacts: `target/release/libsynx_c.so`, `libsynx_c.dylib`, or `synx_c.dll`.

## Build & test

From **`bindings/kotlin`**:

```bash
export SYNX_LIB_DIR=/absolute/path/to/synx-format/target/release   # Unix
# PowerShell: $env:SYNX_LIB_DIR = "A:\path\to\synx-format\target\release"

./gradlew test
```

On Windows use **`gradlew.bat`** if **`./gradlew`** is not available.

`SYNX_LIB_DIR` is passed to the JVM for **`jna.library.path`** before `libsynx_c` loads. If unset, Gradle sets it to **`../../target/release`** (tests only).

## Dependency

**Maven Central:** not published from this monorepo yet. Install locally:

```bash
./gradlew publishToMavenLocal
```

Then:

```kotlin
repositories { mavenLocal() }
dependencies {
    implementation("com.aperturesyndicate:synx-kotlin:3.8.2")
    implementation("net.java.dev.jna:jna:5.15.0")
}
```

Or add the **`jar`** from `build/libs/` plus **`jna-5.15.0.jar`** to your classpath (runtime still needs **`synx_c`** on `jna.library.path`).

## API

`SynxEngine` mirrors [`bindings/c-header/include/synx.h`](../c-header/include/synx.h):

| Kotlin | C |
|--------|---|
| `parse` | `synx_parse` |
| `parseActive` | `synx_parse_active` |
| `parseActive(text, env, basePath)` | `synx_parse_active_ex` |
| `stringify` | `synx_stringify` |
| `format` | `synx_format` |
| `parseTool` | `synx_parse_tool` |
| `parseTool(text, env, basePath)` | `synx_parse_tool_ex` |
| `diff` | `synx_diff` |
| `compile` | `synx_compile` |
| `decompile` | `synx_decompile` |
| `isSynxb` | `synx_is_synxb` |

Returns are **`String`** or **`ByteArray`**; failures throw **`SynxEngineError`**. Text that contains U+0000 throws `IllegalArgumentException`: a C string ends there, and the rest of the document would otherwise be lost silently.

## Android

Ship **`libsynx_c.so`** per ABI (or static `.a`) and set **`jna.library.path`** / unpack natives as your app does for other JNA `.so` assets. This folder does not automate NDK packaging.

## Swift

Swift does not go through `synx-c`: it has a native parser, see [`parsers/swift`](../../parsers/swift/README.md).
