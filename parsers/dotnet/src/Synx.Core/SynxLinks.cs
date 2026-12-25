namespace Synx;

/// <summary>
/// Canonicalization of a path: every link in it followed, those inside a link's target too.
/// safety: asking the system for a link's final target only follows the last component. With
/// <c>a -> b/x</c> and <c>b</c> a link out of the base, <c>base/b/x</c> still looked contained.
/// </summary>
internal static class SynxLinks
{
    /// <summary>The most links one path may run through, as Linux counts them.</summary>
    private const int MaxHops = 40;

    /// <param name="full">A fully qualified path.</param>
    /// <param name="readLink">The target of the link at a path, or null where there is no link.</param>
    internal static string Resolve(string full, Func<string, string?> readLink)
    {
        var root = Path.GetPathRoot(full) ?? "";
        var current = root;
        var pending = new Stack<string>();
        Push(full[root.Length..]);
        var hops = 0;
        while (pending.TryPop(out var segment))
        {
            if (segment == ".") continue;
            // What is behind has no links left, so its parent is the real one.
            if (segment == "..")
            {
                current = Path.GetDirectoryName(current) ?? current;
                continue;
            }
            var next = Path.Combine(current, segment);
            if (readLink(next) is not { } target)
            {
                current = next;
                continue;
            }
            if (++hops > MaxHops)
                throw new InvalidOperationException("SECURITY: too many levels of links");
            // The target is walked from its own start: it may run through links itself.
            var targetRoot = Path.GetPathRoot(target) ?? "";
            if (Path.IsPathFullyQualified(target)) current = targetRoot;
            else if (targetRoot.Length > 0) current = Path.GetPathRoot(current) ?? current;
            Push(target[targetRoot.Length..]);
        }
        return current;

        void Push(string rest)
        {
            var parts = rest.Split([Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar],
                StringSplitOptions.RemoveEmptyEntries);
            for (var i = parts.Length - 1; i >= 0; i--) pending.Push(parts[i]);
        }
    }
}
