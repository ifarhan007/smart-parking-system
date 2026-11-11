#!/bin/sh
# Compiles the source code into the "out" folder, then runs it (macOS / Linux).
cd "$(dirname "$0")" || exit 1
mkdir -p out
javac -encoding UTF-8 -d out -sourcepath src src/parking/Main.java && java -cp out parking.Main "$@"
