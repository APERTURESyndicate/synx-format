// Unity TU — pulls every SYNX parser source into the UE5 module compile.
//
// UE5's build system only autodiscovers .cpp files inside the module folder.
// Rather than copy or symlink the parser sources, we use a single unity file
// that includes them. Each TU still gets full -fno-exceptions / -fno-rtti.
#include "value.cpp"          // NOLINT
#include "unicode.cpp"        // NOLINT
#include "numfmt.cpp"         // NOLINT
#include "rng.cpp"            // NOLINT
#include "parser.cpp"         // NOLINT
#include "engine.cpp"         // NOLINT
#include "engine_markers.cpp" // NOLINT
#include "json_read.cpp"      // NOLINT
#include "calc.cpp"           // NOLINT
#include "json.cpp"           // NOLINT
#include "synx_writer.cpp"    // NOLINT
#include "stringify.cpp"      // NOLINT
#include "formatter.cpp"      // NOLINT
#include "diff.cpp"           // NOLINT
#include "binary.cpp"         // NOLINT
#include "synx.cpp"           // NOLINT
#include "pattern.cpp"        // NOLINT
// why: the one file that reaches for <windows.h>; UE5 wants it fenced.
#if PLATFORM_WINDOWS
#include "Windows/AllowWindowsPlatformTypes.h"
#endif
#include "fs_links.cpp"       // NOLINT
#if PLATFORM_WINDOWS
#include "Windows/HideWindowsPlatformTypes.h"
#endif
