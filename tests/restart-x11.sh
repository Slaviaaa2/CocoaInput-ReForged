#!/bin/sh
# Restarts a private Fcitx 5 on a private X server under a program that uses the X11 library. Needs Xvfb, Fcitx 5 and libXtst.
# tests/restart-x11.sh [library]
set -e
cd "$(dirname "$0")/.."
lib=${1:-build/native/x11/libx11cocoainput.so}
export STEPS=$(mktemp -d) XMODIFIERS=@im=fcitx DISPLAY=:177
export HOME=$STEPS/home XDG_CONFIG_HOME=$STEPS/config XDG_DATA_HOME=$STEPS/data XDG_CACHE_HOME=$STEPS/cache XDG_RUNTIME_DIR=$STEPS/run
unset WAYLAND_DISPLAY DBUS_SESSION_BUS_ADDRESS
mkdir -p "$HOME" "$XDG_CONFIG_HOME/fcitx5/conf" "$XDG_RUNTIME_DIR"; chmod 700 "$XDG_RUNTIME_DIR"
echo 'UseOnTheSpot=True' > "$XDG_CONFIG_HOME/fcitx5/conf/xim.conf"
gcc tests/restart-x11.c "$lib" -lX11 -lXtst -o "$STEPS/restart"
Xvfb $DISPLAY -screen 0 640x480x24 >/dev/null 2>&1 & server=$!
trap 'kill $server 2>/dev/null; rm -rf "$STEPS"' EXIT
sleep 1
export lib
LD_LIBRARY_PATH=$(dirname "$lib") timeout 50 dbus-run-session -- sh -c '
  up() { fcitx5 >/dev/null 2>&1 & method=$!; sleep 3; }
  up
  "$STEPS/restart" & program=$!
  for step in stop start; do
    while [ ! -e "$STEPS/$step" ]; do kill -0 $program 2>/dev/null || break 2; sleep 0.1; done
    if [ $step = stop ]; then kill $method; wait $method; else up; fi
    touch "$STEPS/$step.done"
  done
  wait $program; result=$?
  kill $method 2>/dev/null
  echo "exit $result"; exit $result'
