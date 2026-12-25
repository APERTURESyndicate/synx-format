//go:build !unix && !windows

package synx

import "os"

// linkCount: these platforms have no hard links to speak of.
func linkCount(string, os.FileInfo) uint64 { return 1 }
