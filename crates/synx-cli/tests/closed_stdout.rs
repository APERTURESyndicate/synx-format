//! `synx parse big.synx | head` must end without a panic.

use std::io::Read;
use std::process::{Command, Stdio};

#[test]
fn a_reader_that_leaves_early_is_not_an_error() {
    let file = std::env::temp_dir().join(format!("synx-closed-stdout-{}.synx", std::process::id()));
    let text: String = (0..50_000).map(|i| format!("k{i} value\n")).collect();
    std::fs::write(&file, text).unwrap();
    for command in ["parse", "format"] {
        let mut child = Command::new(env!("CARGO_BIN_EXE_synx"))
            .arg(command)
            .arg(&file)
            .stdout(Stdio::piped())
            .stderr(Stdio::piped())
            .spawn()
            .unwrap();
        // More than a pipe holds is still to come when the reader closes.
        let mut first = [0u8; 4];
        let mut stdout = child.stdout.take().unwrap();
        stdout.read_exact(&mut first).unwrap();
        drop(stdout);
        let out = child.wait_with_output().unwrap();
        assert!(out.status.success(), "{command}: {:?}", out.status);
        assert_eq!(String::from_utf8_lossy(&out.stderr), "", "{command}");
    }
    let _ = std::fs::remove_file(&file);
}
