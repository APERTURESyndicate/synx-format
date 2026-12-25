"""``load_active`` takes the environment ``:env`` reads, as ``parse_active`` does."""

import pytest

synx = pytest.importorskip("synx_native")


def test_load_active_reads_the_given_env(tmp_path, monkeypatch):
    monkeypatch.setenv("SYNX_TEST_PORT", "1")
    path = tmp_path / "app.synx"
    path.write_text("!active\nport:env SYNX_TEST_PORT\n", encoding="utf-8")

    assert synx.load_active(str(path)) == {"port": 1}
    assert synx.load_active(str(path), env={"SYNX_TEST_PORT": "2"}) == {"port": 2}
