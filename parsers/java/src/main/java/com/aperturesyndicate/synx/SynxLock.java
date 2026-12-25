package com.aperturesyndicate.synx;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.HashMap;
import java.util.Map;

/**
 * A {@code .synx.lock} as one top-level resolve has seen it. It is read and written only while it
 * is an ordinary file with one name; otherwise the values of this resolve live in memory.
 *
 * <p>safety: the file is shared by every process that resolves a document in the directory, and
 * none of them may undo another: a line is only ever appended, and the first line for a key is its
 * value for everyone.
 *
 * <p>safety: a cloned repository can ship the lock as a link to any file of the user's.
 * {@code :once} then appended lines whose key the document chooses to that file, and read that
 * file's lines back as config values.
 */
final class SynxLock implements AutoCloseable {

    /** Most bytes of a lock one resolve reads. */
    private static final long MAX_BYTES = 16L * 1024 * 1024;

    /** Locks examined so far; an examination starts a process on Windows. */
    static final AtomicInteger checks = new AtomicInteger();

    private final Path path;
    private final Map<String, String> values = new HashMap<>();
    /** How much of the file {@link #values} covers, and whether that ends inside a line. */
    private long seen;
    private boolean openLine;
    private FileChannel reader, writer;
    /** The path is not a plain file of its own: it is left alone. */
    private boolean foreign;

    SynxLock(Path path) {
        this.path = path;
        // An absent file is no verdict: the opening that writes looks again.
        if (isAbsent()) return;
        if (!isOwn()) {
            foreign = true;
            return;
        }
        try {
            reader = FileChannel.open(path, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
            readNew();
        } catch (IOException | RuntimeException ignored) {
            // Held by someone for now; `record` opens it again.
        }
    }

    /** The value the file gives {@code key}, else {@code generate}d and recorded. */
    String value(String key, Supplier<String> generate) {
        String known = values.get(key);
        if (known != null) return known;
        String made = generate.get();
        if (!foreign) record(key, made);
        return values.computeIfAbsent(key, k -> made);
    }

    private void record(String key, String value) {
        try {
            if (writer == null && !openWriter()) return;
            // What others appended since the last read comes first.
            readNew();
            if (values.containsKey(key)) return;
            String line = (openLine ? "\n" : "") + key + " " + value + "\n";
            // One write: lines of two processes never interleave.
            writer.write(ByteBuffer.wrap(line.getBytes(StandardCharsets.UTF_8)));
            // Whoever appended between that read and this write is ahead of us.
            readNew();
        } catch (IOException | RuntimeException ignored) {
            // The reference ignores a failed write too.
        }
    }

    /** Judged again: this is another opening of the path, and the one that writes. */
    private boolean openWriter() throws IOException {
        if (isAbsent()) {
            // CREATE_NEW never follows a link, not even one made just now.
            writer = FileChannel.open(path, StandardOpenOption.CREATE_NEW, StandardOpenOption.APPEND);
        } else if (isOwn()) {
            writer = FileChannel.open(path, StandardOpenOption.APPEND, LinkOption.NOFOLLOW_LINKS);
        } else {
            foreign = true;
            return false;
        }
        if (reader == null) reader = FileChannel.open(path, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
        return true;
    }

    /** Takes in what the file has gained since it was last read. */
    private void readNew() throws IOException {
        if (reader == null) return;
        long length = Math.min(reader.size(), MAX_BYTES) - seen;
        if (length <= 0) return;
        ByteBuffer bytes = ByteBuffer.allocate((int) length);
        while (bytes.hasRemaining() && reader.read(bytes, seen + bytes.position()) >= 0) { }
        if (bytes.position() == 0) return;
        seen += bytes.position();
        openLine = bytes.get(bytes.position() - 1) != '\n';
        for (String line : SynxEngine.rustLines(new String(bytes.array(), 0, bytes.position(), StandardCharsets.UTF_8))) {
            int space = line.indexOf(' ');
            if (space >= 0) values.putIfAbsent(line.substring(0, space), SynxParser.trimStart(line.substring(space + 1)));
        }
    }

    @Override
    public void close() {
        for (FileChannel channel : new FileChannel[] { reader, writer }) {
            try {
                if (channel != null) channel.close();
            } catch (IOException ignored) {
                // Every line is already written.
            }
        }
    }

    private boolean isAbsent() {
        try {
            Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            return false;
        } catch (NoSuchFileException e) {
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    private boolean isOwn() {
        checks.incrementAndGet();
        try {
            return Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS).isRegularFile()
                && linkCount(path) == 1;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** The number of names the file has. */
    private static int linkCount(Path file) {
        try {
            return (Integer) Files.getAttribute(file, "unix:nlink", LinkOption.NOFOLLOW_LINKS);
        } catch (UnsupportedOperationException e) {
            return windowsLinkCount(file);
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    /**
     * why: the JDK has no attribute for the link count on Windows, and reaching
     * {@code GetFileInformationByHandle} needs Java 22 or a native dependency; the system's
     * {@code fsutil}, which needs no rights, prints one line per name.
     *
     * <p>safety: 0, "cannot tell", for every failure. {@code fsutil} fails on a path past its
     * limit, and reading that as one name let a long base directory open a linked lock.
     */
    private static int windowsLinkCount(Path file) {
        try {
            // These volumes have no second names, and fsutil cannot list them.
            String type = Files.getFileStore(file).type();
            if (type.equalsIgnoreCase("FAT") || type.equalsIgnoreCase("FAT32") || type.equalsIgnoreCase("exFAT")) return 1;
            String windows = System.getenv("SystemRoot");
            if (windows == null) return 0;
            String full = file.toAbsolutePath().normalize().toString();
            String extended = full.startsWith("\\\\") ? "\\\\?\\UNC\\" + full.substring(2) : "\\\\?\\" + full;
            Process p = new ProcessBuilder(windows + "\\System32\\fsutil.exe", "hardlink", "list", extended)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
            p.getOutputStream().close();
            // why: waited for before reading, or the timeout never applies. A list too long
            // for the pipe belongs to a file with many names, which times out as unusable.
            if (!p.waitFor(10, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                return 0;
            }
            if (p.exitValue() != 0) return 0;
            // Names come in the console code page; only the line count matters.
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.ISO_8859_1);
            return (int) out.lines().filter(line -> !line.isBlank()).count();
        } catch (IOException | RuntimeException e) {
            return 0;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return 0;
        }
    }
}
