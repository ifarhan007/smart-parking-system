#!/bin/bash
# Double-click to start. If macOS blocks it: right-click > Open > Open.
cd "$(dirname "$0")" || exit 1
if ! command -v java >/dev/null 2>&1; then
  echo "Java was not found. Install Java 8 or newer from https://adoptium.net and try again."
  read -r -p "Press Enter to close..."
  exit 1
fi
java -jar SmartParking.jar
