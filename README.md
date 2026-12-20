# CocoaInput ReForged

Client-side IME support for Minecraft 1.21.1 (NeoForge) on **Windows**, **Linux (X11/XIM)**, and **macOS**.
Supports Japanese, Chinese, and Korean input methods, including Microsoft IME, Meltype, Google Japanese Input, Fcitx 5, IBus, and macOS IM.

## Highlights

- **Clean in-place preedit rendering** without injecting `§` formatting codes into live widget strings (prevents `"Illegal characters in chat"` server kicks and text corruption, while preserving command syntax highlighting).
- **Chat, Sign, Book, EditBox, and EMI search support** with composing-mode key guards (Enter, Tab, Esc, Up/Down, page flip, line switch), pixel-width and `maxLength` enforcement, resize/close cleanup, and hanging-sign alignment.
- **Windows native bridge (`libwincocoainput.dll`)** handling live-conversion IMEs such as Meltype (`GCS_RESULTSTR` before `GCS_COMPSTR`), candidate window positioning (`ImmSetCompositionWindow` + `CFS_EXCLUDE`), focus/HIMC preservation, and clean buffer freeing.
- **Linux/X11 (`libx11cocoainput.so`) & macOS improvements** with incremental XIM preedit patching, safe main-thread FIFO event dispatch, and non-destructive screen transitions.
- **Client-only safe** (`Dist.CLIENT` entrypoint and `"client"` mixin list): safe even if accidentally placed in a dedicated server `mods/` folder.

## Installation

Place `CocoaInput-1.21.1-neoforge-<version>.jar` into your client's `mods/` directory. Remove any older CocoaInput jars first.

## Building from Source

Requires **JDK 21**, **GCC**, and **libX11 development headers** on Linux x86-64:

```sh
./gradlew build
```

The output jar is written to `build/libs/CocoaInput-1.21.1-neoforge-<version>.jar` (with `META-INF/LICENSE` bundled; full source is available in this repository and release archives).

### Native Libraries

- **Linux (X11)**: built automatically by `./gradlew build` (`buildX11` task).
- **Windows (x86-64 DLL)**: cross-compile into a staging directory (so `.lib`/`.pdb` stay out of resources) and copy only the DLL:
  ```sh
  mkdir -p build/win
  zig cc -target x86_64-windows-gnu -shared -O2 -Wall -g0 \
    -o build/win/libwincocoainput.dll \
    libcocoainput/win/libwincocoainput.c libcocoainput/win/logger.c \
    -limm32 -luser32
  cp build/win/libwincocoainput.dll src/main/resources/win/libwincocoainput.dll
  ```
  `libcocoainput/win/Makefile` also supports MinGW-w64 (`x86_64-w64-mingw32-gcc`) or `CC="zig cc -target x86_64-windows-gnu"`.
- **macOS (`.dylib`)**: build on macOS via `libcocoainput/darwin/libcocoainput/Makefile` (requires Xcode/clang and Foundation/Cocoa frameworks). The prebuilt `src/main/resources/darwin/libcocoainput.dylib` is retained in this repository.

## Testing

`./gradlew check` (included in `./gradlew build`) runs:

- `testX11`: native regression test simulating a final `PreeditDraw` across 10,000 focus cycles.
- `testComposition`: pure-Java assertion probe covering sanitization, XIM incremental patching, and preedit state transitions.

For a live XIM smoke test (disposable X session only, requires `libXtst` headers and Fcitx 5 On The Spot + Ctrl+Shift+U Unicode input):

```sh
gcc tests/live-x11.c build/native/x11/libx11cocoainput.so -lX11 -lXtst -o build/live
timeout 10 build/live
```

## Technical Notes

- XIM servers can dispatch a final `PreeditDraw` inside `XUnsetICFocus`. Candidate window coordinates are updated on focus acquisition only; re-entering XIM from inside the callback can block rendering.
- GLFW keyboard callbacks are not replaced on blur. If no usable X11 input context is available, the client cleanly falls back to standard Minecraft keyboard input.
- The X11 bridge matches the GLFW layout shipped with Minecraft 1.21.1.

## Credits & License

Original mod by **Axeryok**. NeoForge 1.21.1 maintenance by **Slaviaaa2**.
Uses Java Native Access (Apache License 2.0).
Licensed under **MMPL_J 1.0.1** — see [LICENSE](LICENSE).
