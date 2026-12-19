# CocoaInput ReForged

Minecraft 1.21.1 / NeoForge client IME support for Japanese, Chinese and Korean.
This branch maintains the OhMyTech port of Axeryok's CocoaInput under MMPL_J 1.0.1.

Build with JDK 21 on Linux x86-64 with GCC and libX11 headers.

```sh
./gradlew build
```

Install the single jar from `build/libs` in the client mods directory. Remove older
CocoaInput jars first. Windows and macOS libraries are retained from the port.
See [PORT.md](PORT.md) for provenance and the regression tests.
