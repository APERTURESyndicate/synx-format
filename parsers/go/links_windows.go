//go:build windows

package synx

import (
	"os"
	"syscall"
)

// linkCount is the number of names the file has; 0 when it cannot be told.
// `os.FileInfo` does not carry it on Windows, so the file is asked.
func linkCount(path string, _ os.FileInfo) uint64 {
	f, err := os.Open(path)
	if err != nil {
		return 0
	}
	defer f.Close()
	var d syscall.ByHandleFileInformation
	if syscall.GetFileInformationByHandle(syscall.Handle(f.Fd()), &d) != nil {
		return 0
	}
	return uint64(d.NumberOfLinks)
}
