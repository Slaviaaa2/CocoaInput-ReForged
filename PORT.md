# CocoaInput ReForged for NeoForge 1.21.1

Base Slaviaaa2/CocoaInput-ReForged 7496681b1a851c5a25e0a6a0759f291526ec0051.
The 1.21.1 sources, including the existing Windows and macOS libraries, came from
META-INF/cocoainput-source.zip in CocoaInput-1.21.1-neoforge-4.0.10-omt.1.jar
(SHA-256 1f488df8d475a6c8e2011f436b39b1b1ce39f4aaa771f743b7446a5571d02697).
Original author Axeryok. See LICENSE.

Use JDK 21, Linux x86-64, GCC and libX11 development headers. Run
`./gradlew build` to compile the client, bundle the sources and run both tests.
The X11 bridge requires the GLFW layout shipped with Minecraft 1.21.1.
Without a usable input context the client retains Minecraft keyboard handling.

The XIM server can dispatch a final PreeditDraw inside XUnsetICFocus. Set the
candidate position on focus acquisition only. Re-entering XIM from the callback
can block rendering. Do not replace GLFW keyboard callbacks on blur. Test in EMI
and chat by cancelling, committing and switching screens during composition.
The native regression test simulates a final draw during 10,000 focus cycles.

For a live XIM smoke test install libXtst headers and enable Fcitx 5 On The Spot
and Unicode input (Ctrl+Shift+U). Run only in a disposable X session. This test
moves focus and generates key events.

```sh
gcc tests/live-x11.c build/native/x11/libx11cocoainput.so -lX11 -lXtst -o build/live
timeout 10 build/live
```
