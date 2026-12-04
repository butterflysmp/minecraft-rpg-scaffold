#!/usr/bin/env bash
#
# Re-read every pinned-jar fact the code cites, on the OLD jars and the NEW ones.
#
#   ./scripts/reread-jar-facts.sh <new-server-jar> <new-api-jar> [<new-client-jar>]
#
# The facts are scripts/jar-facts.txt (format and kinds: scripts/JarFacts.java's javadoc).
# OLD is what the facts were READ on; NEW is what the update moves to. Writes
# target/jar-facts/table.md and, for each line not SAME, <id>.old.txt / <id>.new.txt to diff.
#
# Written for 26.1.2 -> 26.3 (2026-12-04). For the NEXT update: first set OLD_* below to the
# jars of the line being left (today's NEW), then re-run. A NEW jar not given (the client,
# when nobody has it) makes its lines UNVERIFIED, never SAME.
#
# The NEW server jar is the PATCHED one: run Paperclip with -Dpaperclip.patchonly=true in an
# empty folder (it exits after patching and opens no world), and pass versions/<mc>/paper-<mc>.jar.
#
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$REPO_ROOT"

# The jars the facts were READ on.
OLD_SERVER="run/versions/26.1.2/paper-26.1.2.jar"
OLD_API="$HOME/.m2/repository/io/papermc/paper/paper-api/26.1.2.build.74-stable/paper-api-26.1.2.build.74-stable.jar"
OLD_CLIENT="${APPDATA:-$HOME/AppData/Roaming}/.minecraft/versions/26.1.2/26.1.2.jar"

if [ "$#" -lt 2 ] || [ "$#" -gt 3 ]; then
  sed -n '2,17p' "$0" | sed 's/^# \{0,1\}//'
  exit 2
fi
NEW_SERVER="$1"
NEW_API="$2"
NEW_CLIENT="${3:--}"

# javap and the source launcher need a JDK, not a JRE. Prefer JAVA_HOME, then ~/.jdks (where this
# machine keeps them; javap is not on PATH here), then PATH.
JAVA=""
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javap" ]; then
  JAVA="$JAVA_HOME/bin/java"
else
  for d in "$HOME"/.jdks/*/bin; do
    if [ -x "$d/javap" ] || [ -x "$d/javap.exe" ]; then JAVA="$d/java"; fi
  done
fi
if [ -z "$JAVA" ]; then JAVA="$(command -v java || true)"; fi
if [ -z "$JAVA" ]; then echo "no JDK found (set JAVA_HOME)" >&2; exit 2; fi

missing=0
for j in "$OLD_SERVER" "$OLD_API" "$NEW_SERVER" "$NEW_API"; do
  if [ ! -f "$j" ]; then echo "missing jar: $j" >&2; missing=1; fi
done
if [ "$NEW_CLIENT" != "-" ] && [ ! -f "$NEW_CLIENT" ]; then echo "missing jar: $NEW_CLIENT" >&2; missing=1; fi
if [ "$missing" -ne 0 ]; then exit 2; fi
if [ ! -f "$OLD_CLIENT" ]; then
  echo "note: no OLD client jar at $OLD_CLIENT; client lines will read NOT-ON-OLD" >&2
  OLD_CLIENT_ARG="$OLD_SERVER"
else
  OLD_CLIENT_ARG="$OLD_CLIENT"
fi

OUT="target/jar-facts"
rm -rf "$OUT"
"$JAVA" scripts/JarFacts.java scripts/jar-facts.txt "$OUT" \
  "$OLD_SERVER" "$NEW_SERVER" "$OLD_API" "$NEW_API" "$OLD_CLIENT_ARG" "$NEW_CLIENT"
echo "table: $OUT/table.md"
