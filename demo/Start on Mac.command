#!/bin/sh
# Double-click to start the demo on a Mac. On Linux, run it in a terminal.
cd "$(dirname "$0")" || exit 1
home=$(/usr/libexec/java_home -v 21+ 2>/dev/null)
java="${home:-$JAVA_HOME}/bin/java"
[ -x "$java" ] || java=$(command -v java)
if [ -z "$java" ] || ! "$java" -jar demo-files/start-demo.jar demo-files; then
  echo
  echo "If nothing opened: this demo needs Java 21 or newer. It is free at https://adoptium.net"
  echo "Install it, then double-click this file again."
fi
