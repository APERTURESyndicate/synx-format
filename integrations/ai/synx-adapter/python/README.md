# synx-adapter

Turns dicts and tool context into **SYNX** text for LLM prompts, often shorter than the same JSON.

```bash
pip install "synx-adapter @ git+https://github.com/APERTURESyndicate/synx-format.git#subdirectory=integrations/ai/synx-adapter/python"
```

```python
from synx_adapter import pack_for_llm, estimate_vs_json

ctx = {"server": {"host": "0.0.0.0", "port": 8080}, "debug": False}
print(pack_for_llm(ctx, label="Runtime config", anchor_index=True, section_anchors=True))
print(estimate_vs_json(ctx))
```

The `synx-context` command does the same for JSON on stdin:

```bash
synx-context --label "Logs" --stats < payload.json
```

LangChain and LlamaIndex helpers, XML wrapping and the Node.js package are described in the
[adapter documentation](https://github.com/APERTURESyndicate/synx-format/tree/main/integrations/ai/synx-adapter).

MIT licence.
