//go:build unix

package synx

import (
	"os"
	"syscall"
)

// linkCount is the number of names the file has; 0 when it cannot be told.
func linkCount(_ string, info os.FileInfo) uint64 {
	if st, ok := info.Sys().(*syscall.Stat_t); ok {
		return uint64(st.Nlink)
	}
	return 0
}
