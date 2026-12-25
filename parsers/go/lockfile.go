package synx

import (
	"os"
	"strings"
	"unicode/utf8"
)

// ─── :once lock file ────────────────────────────────────────────────────────

// lockUsable reports whether `.synx.lock` may be read and written: it is
// absent, or an ordinary file with one name.
//
// safety: a cloned repository can ship the lock as a link to any file of the
// user's. `:once` then appended lines whose key the document chooses to that
// file, and read that file's lines back as config values.
func lockUsable(path string) bool {
	info, err := os.Lstat(path)
	if err != nil {
		return os.IsNotExist(err)
	}
	return info.Mode().IsRegular() && linkCount(path, info) == 1
}

func readLockValue(lockPath, key string) (string, bool) {
	content, err := os.ReadFile(lockPath)
	if err != nil || !utf8.Valid(content) {
		return "", false
	}
	for _, line := range rustLines(string(content)) {
		if rest, ok := strings.CutPrefix(line, key); ok && strings.HasPrefix(rest, " ") {
			return strings.TrimLeftFunc(rest, isSpaceRune), true
		}
	}
	return "", false
}

func writeLockValue(lockPath, key, value string) {
	var lines []string
	if content, err := os.ReadFile(lockPath); err == nil && utf8.Valid(content) {
		lines = rustLines(string(content))
	}
	newLine := key + " " + value
	found := false
	for i, line := range lines {
		if strings.HasPrefix(line, key) && strings.HasPrefix(line[len(key):], " ") {
			lines[i] = newLine
			found = true
			break
		}
	}
	if !found {
		lines = append(lines, newLine)
	}
	_ = os.WriteFile(lockPath, []byte(strings.Join(lines, "\n")+"\n"), 0o644)
}

// onceValue is the value `:once` gives `key`: the one the lock file holds, else
// a new one, saved there. With a lock that may not be touched the values live
// only as long as the resolve.
func (r *resolver) onceValue(lockPath, key, genType string) string {
	if !lockUsable(lockPath) {
		shared := r.opts.shared
		name := lockPath + "\x00" + key
		if v, ok := shared.unsaved[name]; ok {
			return v
		}
		if shared.unsaved == nil {
			shared.unsaved = map[string]string{}
		}
		v := r.generateOnce(genType)
		shared.unsaved[name] = v
		return v
	}
	if v, ok := readLockValue(lockPath, key); ok {
		return v
	}
	v := r.generateOnce(genType)
	writeLockValue(lockPath, key, v)
	return v
}
