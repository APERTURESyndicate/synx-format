namespace Synx;

/// <summary>Constraint list from <c>key[min:3, required, …]</c>.</summary>
public sealed class SynxConstraints
{
    public double? Min { get; set; }
    public double? Max { get; set; }
    public string? TypeName { get; set; }
    public bool Required { get; set; }
    public bool Readonly { get; set; }
    public string? Pattern { get; set; }
    public List<string>? EnumValues { get; set; }
}

/// <summary>Per-key metadata in <c>!active</c> mode.</summary>
public sealed class SynxMeta
{
    public List<string> Markers { get; set; } = [];
    public List<string> Args { get; set; } = [];
    public string? TypeHint { get; set; }
    public SynxConstraints? Constraints { get; set; }

    /// <summary>Every text of the declaration, as it goes on the key's line.</summary>
    internal IEnumerable<string> Texts()
    {
        var single = new[] { TypeHint, Constraints?.TypeName, Constraints?.Pattern }.OfType<string>();
        return Markers.Concat(Args).Concat(Constraints?.EnumValues ?? []).Concat(single);
    }

    /// <summary>Whether the key asks for its value to be hidden.</summary>
    internal bool IsSecret
    {
        get
        {
            foreach (var m in Markers)
                if (NamesSecret(m)) return true;
            return false;
        }
    }

    /// <summary><c>:secret</c> and nothing else, a misplaced <c>[…]</c> aside: the chain gives the key no value of its own.</summary>
    internal bool IsOnlySecret => Markers.Count switch
    {
        0 => false,
        1 => NamesSecret(Markers[0]),
        // The segments after `secret[enum` are pieces of the brackets.
        _ => Markers[0] != "secret" && NamesSecret(Markers[0]),
    };

    /// <summary>
    /// Whether a marker of a chain is <c>:secret</c>.
    /// safety: a chain runs to the first space, so in <c>key:secret[required] v</c> it is
    /// <c>secret[required]</c> — a marker nothing knows — and the value was printed.
    /// </summary>
    internal static bool NamesSecret(string marker) =>
        marker.StartsWith("secret", StringComparison.Ordinal) && (marker.Length == 6 || marker[6] is '[' or '(');
}

/// <summary>Options for <see cref="SynxEngine.Resolve"/> (env, paths, locale, WASM).</summary>
public sealed class SynxOptions
{
    public Dictionary<string, string>? Env { get; set; }
    public string? Region { get; set; }
    public string? Lang { get; set; }
    public string? BasePath { get; set; }
    public int? MaxIncludeDepth { get; set; }
    public int IncludeDepth { get; set; }
    /// <summary>Base directory for <c>!use</c> package lookups (default: <c>./synx_packages</c>).</summary>
    public string? PackagesPath { get; set; }
    /// <summary>Pre-loaded WASM runtime. If null, the engine creates one automatically for <c>!use</c> marker packages.</summary>
    public SynxWasmRuntime? WasmRuntime { get; set; }
}

public sealed class SynxIncludeDirective
{
    public required string Path { get; init; }
    public required string Alias { get; init; }
}

/// <summary>Parsed <c>!use @scope/name [as alias]</c> directive.</summary>
public sealed class SynxUseDirective
{
    public required string Package { get; init; }
    public required string Alias { get; init; }
}
