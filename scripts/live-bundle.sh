#!/usr/bin/env bash
#
# Assemble live-bundle/: everything a live server needs, from a CLEAN tree only.
#
#   ./scripts/live-bundle.sh
#
# A live jar is a commit, so a tree with any change, tracked or untracked, is refused.
# live-bundle/ is ignored by git and rebuilt from nothing on every run. Read
# docs/LIVE-SERVER.md for what to do with it.
#
# What it holds (L5, the seat's Playtest part 2, 2026-12-11):
#   custom.jar                       the pinned Paper build, from run/paper.jar (see below)
#   plugins/rpg-*.jar                the plugin, built as dev-server.sh builds it, check-jar run
#   plugins/packetevents-*.jar       the pinned PacketEvents, from run/plugins/
#   pack/rpg-pack.zip, .sha1         the pack, by PackBytes in the plugin jar: no server needed
#   BUNDLE.txt                       the commit, and each file's SHA-256
#   SERVER-SETTINGS.txt              the server.properties lines for the pack, the whitelist, the throttle
#
# WHERE PAPER AND PACKETEVENTS COME FROM. dev-server.sh downloads neither: it requires
# run/paper.jar and run/plugins/packetevents*.jar to be there, and stops if they are not
# (its preflight). This takes them from the same place, and checks each against pom.xml's
# pins by its own bytes rather than its name:
#   Paper: run/paper.jar is a paperclip; its META-INF/versions.list names the SHA-256 of the
#          server jar it patches to. That jar, run/versions/<v>/paper-<v>.jar, must have that
#          hash, and its manifest's Specification-Version must equal paper.version.
#   PacketEvents: exactly one jar, and its plugin.yml's version must equal packetevents.version.
#
# Run from Git Bash, like dev-server.sh.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$REPO_ROOT"

OUT="live-bundle"
RUN_DIR="run"

fail() { echo "live-bundle: $*" >&2; exit 1; }

# --- A clean tree, or nothing ------------------------------------------------
dirty="$(git status --porcelain)"
if [ -n "$dirty" ]; then
  echo "$dirty" >&2
  fail "the tree is not clean (above). A live jar is a commit: commit or stash first."
fi
COMMIT="$(git rev-parse --short HEAD)"
FULL_COMMIT="$(git rev-parse HEAD)"

# --- The pins, read from pom.xml ---------------------------------------------
PAPER_VERSION="$(sed -n 's:.*<paper.version>\(.*\)</paper.version>.*:\1:p' pom.xml)"
PE_VERSION="$(sed -n 's:.*<packetevents.version>\(.*\)</packetevents.version>.*:\1:p' pom.xml)"
[ -n "$PAPER_VERSION" ] || fail "no paper.version in pom.xml"
[ -n "$PE_VERSION" ] || fail "no packetevents.version in pom.xml"

# --- Paper: run/paper.jar, checked by its bytes ------------------------------
[ -f "$RUN_DIR/paper.jar" ] || fail "missing $RUN_DIR/paper.jar (dev-server.sh's preflight says how to get it)"
versions_list="$(unzip -p "$RUN_DIR/paper.jar" META-INF/versions.list | tr -d '\r')"
[ "$(printf '%s\n' "$versions_list" | grep -c .)" = "1" ] || fail "run/paper.jar's versions.list does not name exactly one jar"
patched_sha="$(printf '%s\n' "$versions_list" | awk '{print $1}')"
patched_path="$RUN_DIR/versions/$(printf '%s\n' "$versions_list" | awk '{print $3}')"
[ -f "$patched_path" ] || fail "missing $patched_path: boot the dev server once so paperclip patches it"
[ "$(sha256sum "$patched_path" | awk '{print $1}')" = "$patched_sha" ] \
  || fail "$patched_path is not the jar run/paper.jar patches to"
spec="$(unzip -p "$patched_path" META-INF/MANIFEST.MF | tr -d '\r' | sed -n 's/^Specification-Version: //p')"
[ "$spec" = "$PAPER_VERSION" ] || fail "run/paper.jar is Paper $spec, and pom.xml pins $PAPER_VERSION"

# --- PacketEvents: the one jar in run/plugins, checked by its descriptor -----
pe_jars=("$RUN_DIR"/plugins/packetevents*.jar)
[ "${#pe_jars[@]}" = "1" ] && [ -f "${pe_jars[0]}" ] || fail "expected exactly one $RUN_DIR/plugins/packetevents*.jar"
pe_version="$(unzip -p "${pe_jars[0]}" plugin.yml | tr -d '\r' | sed -n 's/^version: *//p')"
[ "$pe_version" = "$PE_VERSION" ] || fail "${pe_jars[0]} is PacketEvents $pe_version, and pom.xml pins $PE_VERSION"

# --- The plugin, built as dev-server.sh builds it ----------------------------
echo "==> Building $COMMIT"
./mvnw -q clean package "-Dbuild.commit=$COMMIT"
JAR="$(./scripts/check-jar.sh --print-jar)"
built_id="$(unzip -p "$JAR" build-id.properties | tr -d '\r' | sed -n 's/^commit=//p')"
[ "$built_id" = "$COMMIT" ] || fail "the jar says build $built_id, not $COMMIT"
[ -z "$(git status --porcelain)" ] || fail "the build changed the tree; refusing to bundle it"

# --- Assemble ----------------------------------------------------------------
rm -rf "$OUT"
mkdir -p "$OUT/plugins" "$OUT/pack"
cp "$RUN_DIR/paper.jar" "$OUT/custom.jar"
cp "$JAR" "$OUT/plugins/"
cp "${pe_jars[0]}" "$OUT/plugins/"

# The pack, by the plugin's own code in the plugin's own jar (PackBytes.main): the same
# bytes the plugin writes to plugins/Rpg/pack/ at every enable. No server is started.
java -cp "$JAR" io.github.butterflysmp.rpg.paper.mining.PackBytes "$OUT/pack"
PACK_SHA1="$(tr -d '\r\n' < "$OUT/pack/rpg-pack.sha1")"
[ "$(sha1sum "$OUT/pack/rpg-pack.zip" | awk '{print $1}')" = "$PACK_SHA1" ] \
  || fail "the pack's sha1 file does not match its zip"

# --- SERVER-SETTINGS.txt -----------------------------------------------------
# EVERY KEY NAME BELOW IS READ from the pinned server jar (javap on
# net.minecraft.server.dedicated.DedicatedServerProperties, Paper 26.3 build 273), never remembered:
#   resource-pack           <init> offset 944, default ""
#   resource-pack-sha1      <init> offset 953, default ""
#   resource-pack-id        <init> offset 935, default "" (absent: the server warns and makes one from the url,
#                           getServerPackInfo offsets 124-156)
#   require-resource-pack   <init> offset 969, default false
#   white-list              <init> offset 770, default TRUE (getMutable("white-list", true))
#   enforce-whitelist       <init> offset 110, default false
#   command-spam-threshold-seconds  <init> offset 499, default 10 (M6: 0 turns the throttle off)
# The pack id is the one MiningPack offers in dev: UUID.nameUUIDFromBytes("rpg-project-pack").
PACK_ID="$(java -cp "$JAR" io.github.butterflysmp.rpg.paper.mining.PackBytes --id)"
cat > "$OUT/SERVER-SETTINGS.txt" <<EOF
# server.properties lines for build $COMMIT. On a panel host: Config Files, Server Settings
# (docs/LIVE-SERVER.md). Replace the one <...> with the address where you uploaded
# pack/rpg-pack.zip. Every key name here was READ from the Paper $PAPER_VERSION server jar.
resource-pack=<the address of your uploaded rpg-pack.zip>
resource-pack-sha1=$PACK_SHA1
resource-pack-id=$PACK_ID
require-resource-pack=true
white-list=true
enforce-whitelist=true
command-spam-threshold-seconds=10
EOF

# --- BUNDLE.txt --------------------------------------------------------------
{
  echo "commit=$FULL_COMMIT"
  echo "build=$COMMIT"
  echo "paper=$PAPER_VERSION"
  echo "packetevents=$PE_VERSION"
  echo "pack_sha1=$PACK_SHA1"
  echo "# sha256  file"
  (cd "$OUT" && find . -type f ! -name BUNDLE.txt | sed 's|^\./||' | LC_ALL=C sort | while read -r f; do
     printf '%s  %s\n' "$(sha256sum "$f" | awk '{print $1}')" "$f"
   done)
} > "$OUT/BUNDLE.txt"

echo "==> $OUT/ for $COMMIT"
cat "$OUT/BUNDLE.txt"
