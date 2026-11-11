#!/bin/sh
# Compiles, then runs the 102 automatic checks in the terminal.
cd "$(dirname "$0")" || exit 1
mkdir -p out
javac -encoding UTF-8 -d out -sourcepath src src/parking/Main.java && java -cp out parking.Main --test
