#!/usr/bin/env bash
# Compiles the project into out/ and starts it.
#   ./run.sh              opens the window
#   ./run.sh --console    runs the text version
#   ./run.sh --console --delay 500   same, waiting 500 ms after each step
set -e

# Work from the folder of this script, wherever it is called from.
cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1; then
    echo "Error: javac was not found. Install a JDK, version 25 or later, and try again." >&2
    exit 1
fi

# "javac 25.0.1" -> 25 ; an old "javac 1.8.0_x" gives 1
JAVA_MAJOR=$(javac -version 2>&1 | sed -n 's/^javac \([0-9]*\).*/\1/p')
if [ -z "$JAVA_MAJOR" ] || [ "$JAVA_MAJOR" -lt 25 ]; then
    echo "Error: JDK 25 or later is required (found: $(javac -version 2>&1))." >&2
    exit 1
fi

mkdir -p out
find src -name "*.java" > out/sources.txt
javac -d out @out/sources.txt
rm -f out/sources.txt

java -cp out Main "$@"
