using System.Globalization;
using System.Text;

namespace Synx;

/// <summary>
/// The writer of an unresolved document: each key with the declarations filed for it, in the
/// order of the tree — synx-core <c>synxl::write_synx_declared</c>.
/// </summary>
internal static partial class SynxStringify
{
    internal static string SerializeDeclared(
        Dictionary<string, SynxValue> root, Dictionary<string, Dictionary<string, SynxMeta>> metadata)
    {
        var o = new StringBuilder();
        new DeclaredWriter(o, metadata).Object(root, "", 0, 0);
        return o.ToString();
    }

    private readonly struct DeclaredWriter(StringBuilder o, Dictionary<string, Dictionary<string, SynxMeta>> metadata)
    {
        public void Object(Dictionary<string, SynxValue> map, string path, int indent, int depth)
        {
            if (depth > MaxWriteDepth) return;
            metadata.TryGetValue(path, out var declared);
            var names = new KeyNames(map);
            foreach (var (key, value) in map)
                Entry(key, names.Of(key), declared?.GetValueOrDefault(key), value, path, indent, depth);
        }

        /// <summary><c>name(type)[constraints]:markers</c> as the parser reads it back.</summary>
        private static string Header(string name, SynxMeta? meta)
        {
            if (meta == null) return name;
            var h = new StringBuilder(name);
            if (meta.TypeHint is { } hint) h.Append('(').Append(hint).Append(')');
            if (meta.Constraints is { } c)
            {
                var parts = new List<string>();
                if (c.TypeName is { } t) parts.Add("type:" + t);
                if (c.Required) parts.Add("required");
                if (c.Readonly) parts.Add("readonly");
                if (c.Min is { } min) parts.Add("min:" + SynxNum.Display(min));
                if (c.Max is { } max) parts.Add("max:" + SynxNum.Display(max));
                if (c.Pattern is { } p) parts.Add("pattern:" + p);
                if (c.EnumValues is { } e) parts.Add("enum:" + string.Join("|", e));
                h.Append('[').Append(string.Join(", ", parts)).Append(']');
            }
            foreach (var marker in meta.Markers) h.Append(':').Append(marker);
            return h.ToString();
        }

        private void Entry(string key, string name, SynxMeta? meta, SynxValue value, string path, int indent, int depth)
        {
            if (depth > MaxWriteDepth) return;
            var header = Header(name, meta);
            // `tier:random 90 5 5` keeps its arguments on the key line.
            var args = meta?.Args ?? [];
            var emptyList = value is SynxValue.Arr { Items.Count: 0 };
            if (meta == null && !emptyList)
            {
                Body(o, key, header, args, meta, value, path, indent, depth);
                return;
            }
            // spec: a key keeps the declarations of its first line and the value of its last.
            // When one line does not read back as this value, the declaration goes on a line
            // of its own and the value follows on a plain one.
            bool readsBack;
            if (value is SynxValue.Obj or SynxValue.Arr)
                readsBack = ReadsBack(WithArgs(header, args), name, value);
            else
            {
                var chunk = new StringBuilder();
                Body(chunk, key, header, args, meta, value, path, 0, depth);
                readsBack = ReadsBack(chunk.ToString(), name, value);
            }
            if (readsBack)
            {
                Body(o, key, header, args, meta, value, path, indent, depth);
                return;
            }
            if (meta != null)
                o.Append(' ', indent).Append(WithArgs(header, args)).Append('\n');
            if (emptyList)
            {
                // A bare key is an empty list when a `- ` line that no open list takes follows
                // (§8.5.2); at the start of a line it is taken by none.
                o.Append(' ', indent).Append(name).Append('\n');
                // spec: readers up to 3.8.0 closed the open list at such a line and lost the
                // items after it, so inside a list item the key stays a group.
                if (path.Length == 0 || !SynxParserCore.MetaPathSegments(path).Any(s => s.StartsWith('#')))
                    o.Append("- _\n");
                return;
            }
            if (value is SynxValue.Obj or SynxValue.Arr)
                Body(o, key, name, [], null, value, path, indent, depth);
            else
                WriteEntry(o, name, value, indent, depth);
        }

        private static string WithArgs(string header, List<string> args) =>
            args.Count == 0 ? header : header + " " + string.Join(" ", args);

        /// <summary>
        /// Whether <paramref name="chunk"/> gives <paramref name="name"/> this value in an
        /// <c>!active</c> document; for an object or a list, a container with nothing in it yet.
        /// </summary>
        private static bool ReadsBack(string chunk, string name, SynxValue value)
        {
            var parsed = SynxParserCore.Parse("!active\n" + chunk);
            if (parsed.Root is not SynxValue.Obj root || !root.Map.TryGetValue(name, out var got)) return false;
            return (value, got) switch
            {
                (SynxValue.Obj, SynxValue.Obj m) => m.Map.Count == 0,
                (SynxValue.Arr, SynxValue.Arr g) => g.Items.Count == 0,
                (SynxValue.Arr a, SynxValue.Obj m) => a.Items.Count > 0 && m.Map.Count == 0,
                (SynxValue.Obj or SynxValue.Arr, _) => false,
                _ => value.Equals(got),
            };
        }

        /// <summary>The lines of one entry, its key line starting with <paramref name="header"/>.</summary>
        private void Body(StringBuilder to, string key, string header, List<string> args, SynxMeta? meta,
            SynxValue value, string path, int indent, int depth)
        {
            if (value is SynxValue.Obj or SynxValue.Arr)
            {
                to.Append(' ', indent).Append(WithArgs(header, args)).Append('\n');
                var below = path.Length == 0
                    ? SynxParserCore.KeySegment(key)
                    : path + "." + SynxParserCore.KeySegment(key);
                if (value is SynxValue.Obj obj)
                {
                    Object(obj.Map, below, indent + 2, depth + 1);
                    return;
                }
                var items = ((SynxValue.Arr)value).Items;
                for (var i = 0; i < items.Count; i++)
                {
                    var at = below + ".#" + i.ToString(CultureInfo.InvariantCulture);
                    if (items[i] is SynxValue.Obj fields)
                        Item(fields.Map, at, indent + 2, depth + 1);
                    // An item that reads `token:secret x` and has no declaration stood in
                    // quotes; without them the reader hides it.
                    else if (items[i] is SynxValue.Str s && SynxParserCore.SecretItem(s.Value) != null
                             && !metadata.ContainsKey(at) && Scalar(s) == s.Value)
                    {
                        var quote = s.Value.Contains('"') && !s.Value.Contains('\'') ? '\'' : '"';
                        o.Append(' ', indent + 2).Append("- ").Append(quote).Append(s.Value).Append(quote).Append('\n');
                    }
                    else
                        WriteItem(o, items[i], indent + 2, depth + 1);
                }
            }
            else if (value is SynxValue.Str str && str.Value.Contains('\n'))
                WriteMultiline(to, header, str.Value, indent);
            else
            {
                // spec: `(string)` takes the text as written, quotes included, so it is
                // written bare or, when a bare line cannot carry it, as a block.
                string? text;
                if (meta?.TypeHint == "string" && value is SynxValue.Str t)
                {
                    var v = t.Value;
                    var bare = v.Length > 0 && !SynxParserCore.IsWs(v[0]) && !SynxParserCore.IsWs(v[^1])
                               && !v.Contains(" #", StringComparison.Ordinal)
                               && !v.Contains(" //", StringComparison.Ordinal) && v is not ("|" or "|+");
                    text = bare ? v : null;
                }
                else
                    text = Scalar(value);
                if (text != null)
                    to.Append(' ', indent).Append(header).Append(' ').Append(text).Append('\n');
                else
                    WriteMultiline(to, header, value.AsString() ?? "", indent);
            }
        }

        /// <summary>One list item that is an object: the first key rides the <c>- </c> line.</summary>
        private void Item(Dictionary<string, SynxValue> fields, string path, int indent, int depth)
        {
            if (depth > MaxWriteDepth) return;
            o.Append(' ', indent);
            if (fields.Count == 0)
            {
                o.Append("-\n");
                return;
            }
            var (headKey, headValue) = fields.First();
            metadata.TryGetValue(path, out var declared);
            var headMeta = declared?.GetValueOrDefault(headKey);
            var names = new KeyNames(fields);
            var headName = names.Of(headKey);
            o.Append("- ");
            string? headLine = null;
            if (DashLineSafe(headValue))
            {
                headLine = Header(headName, headMeta);
                if (Scalar(headValue) is { Length: > 0 } text) headLine += " " + text;
                // The declaration must not act on the value a second time.
                if (headMeta != null && (headMeta.TypeHint == "string" || !ReadsBack(headLine, headName, headValue)))
                    headLine = null;
            }
            // An item is an object only when a deeper line follows its `- ` line.
            var skipHead = headLine != null && fields.Count > 1;
            // A head that does not fit: a bare key opens the item, the entry follows in full.
            o.Append(headLine ?? headName).Append('\n');
            var first = true;
            foreach (var (key, value) in fields)
            {
                if (!(first && skipHead))
                    Entry(key, names.Of(key), declared?.GetValueOrDefault(key), value, path, indent + 2, depth + 1);
                first = false;
            }
        }
    }
}
