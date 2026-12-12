# GATE — THE PLAYTEST STACK: THE LIVE FOLDER REHEARSED, THE TIMED SAVE, ONE ATTACKER'S MELEE WINDOW (2026-12-11)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one gate
of the playtest stack (the seat's brief, Playtest part 2, 2026-12-11). **Every prediction below was written before any
boot.** No boot without the seat's approval from origin and Ben's own "ready".

**THE STACK** (each on the one above): `master` `5e3893fb`; #523 `docs/wolf-enchants-notes`; #524 `docs/playtest-reads`;
#525 `play/a-melee-window` (FULL, list 1: `RpgListeners.java`); #526 `play/b-autosave` (FULL, list 1:
`paper/**/profile/**`); #527 `play/c-live` (FULL, reason 5: the plugin deletes files in its own data folder); this branch,
**`play/d-gate`**. It adds no main source: this document, its R0d script, its scenario and index line, two tests, and the
shared tests' counts.

The scenario is `paper/src/main/resources/selftest/GATE-playtest.yml`. Two tests hold it:
- `GatePlaytestCommandTest`: the queue, the lint, the setup, MW1's one body (its AI kept, harmless, placed by G1 and probed
  after), the turn one tick before each attack, nothing aimed at him and no ask, and the parse table.
- `GatePlaytestNumbersTest`: MW1's ticks, EXECUTED from the file's own waits (attacks at 0, 5 and 12; turns at -1, 4 and
  11; the x probes at -1 and 10), and the shipped `MeleeHits` fed those ticks.

**THE SEAT'S G1 TO G5 (`GATE-wolf-enchants.md`, its section THE FIVE CORRECTIONS) APPLY.** G1: MW1's one body is placed
on its exact point one tick after its summon and read by `probe_at` after the placing. G2: the first probe binds only
what a number needs (its x). G3: no line MW1 binds carries a `tick=`; its clock is the file's own waits, and its order is
the log's (THE CLOCK). G4 does not arise (no bite). G5: no clause is restated from another gate.

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** Each clause names its writer.

**GAME MODE.** PART A: no player, no game mode. PART B: SURVIVAL. AS1 is Ben standing still. MW1 is AUTO, a reading of
the server, never of the client. **No real-hands row and no ask. SAFETY: 0.000.**

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

- **Two attackers on one mob** (#525 W1 to W3): Ben has one account. Held by
  `MeleeHitsTest.twoAttackersOnOneVictimEachLandAndEachIsRefusedOnlyByHisOwnClaim` (the attackers at ticks 0 and 3; the
  first's re-hit at 5 refused, his at 10 landing) and `MeleeWindowWiringTest`.
- **The flash inside vanilla's window** (#525 W4): MW1's third hit at 12 is outside it (`GatePlaytestNumbersTest.
  mw1_theThirdHitIsOutsideVanillasWindowSoNoFlashIsAdded`), and the refused hit at 5 claims nothing. Held by
  `MeleeFlashTest` and `MeleeHits.insideVanillaWindow`'s tests.
- **A crash after a flush** (#526 S1): held by
  `ProfileFlushTest.aFlushThenACrashReadsBackHisExperienceSoulsQuiverHealthAndMana`.
- **A real panel host**: the two Apex facts in `docs/LIVE-SERVER.md` are the seat's, unverified on Ben's panel.
- **OWED, recorded:** a witness of the two-attacker case at the first session with a second player.

## THE CLOCK (READ)

- **MW1's ticks are the file's own waits**, counted from the first `attack` (tick 0): `aim` at -1, `attack` at 0; `aim` at
  4, `attack` at 5; `probe_at` at 10; `aim` at 11, `attack` at 12 (`GatePlaytestNumbersTest`, executed). Every wait is a
  real wait on his own scheduler (`SelfTestRun`'s class javadoc).
- **`PLAYERHIT` carries no tick.** READ, `TracedHit.line`: `PLAYERHIT caster=… source=… target=<uuid> <type>
  element=… sent=… crit=… triggerScore=…`. So "at 0" and "at 12" mean **in the log between that attack's `DRIVE attack`
  line and the next `DRIVE attack` line** (or the row's `DONE`). **Its order is the log's.**
- **A refused claim writes no line.** READ, `MeleeHits.claimWindow` returns false and logs nothing. So "none at 5" is a
  NAMED ABSENCE: no `PLAYERHIT … source=iron_sword/left_click` between the second `DRIVE attack` and the third. Its control
  is the `DRIVE attack` line itself: the attack was driven (`SelfTestDrivers.attack`).
- **AS1's saves carry `tick=`; his join does not.** READ: `HEALTH SAVE … tick=<t>` and `MANA SAVE … tick=<t>`
  (`HealthArrivals.saveLine`, `manaSaveLine`); `PROFILE LOADED` is logged on the I/O thread with no tick
  (`ProfileService`, its H3 comment); `joined the game` is vanilla's, with the log's second. **So AS1's bound is the
  log's wall clock, to the second, and the tick is reported, not bound.**

## WHAT BEN TYPES

**PART A needs nothing from Ben.**

**PART B: nothing, until "R0 PASSED".** Then:
1. **He logs in and stands still for one minute** (1200 ticks), anywhere, doing nothing. He does not log out. CC tells him
   when the minute has passed.
2. **Then he types ONE command:** **`/rpg selftest playtest`**. Its setup takes him to the pad. He watches MW1: one zombie,
   three sword hits. Nothing hits him.
3. Then `/stop`, and nothing else.

What the row changes, and what the run puts back: an Iron Sword at score 100 with no enchants; night, clear weather,
difficulty normal; the run's restore puts each back. No row builds a block. **Nothing aims a hit at him** (SAFETY).

**What appears on the pad:** one zombie, with its AI, attack damage 0 and movement speed 0. It cannot move or hurt him.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

### PART A: THE LIVE-FOLDER REHEARSAL (0 players, NO dev flag; before PART B)

A1. The seat's approval of this gate from origin; Ben's own "ready" (one "ready" covers both parts).
A2. **The heads:** `git ls-remote --heads origin` for master, #523 to #527 and `play/d-gate`, each EQUAL to what the seat
    diffed; CI green on each by its head commit. `git status --porcelain` prints nothing; `git rev-parse HEAD` equals
    `play/d-gate`'s.
A3. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted.
A4. **No JVM:** the `java.exe` count is 0.
A5. **The dev run folder, BEFORE:** `find run -type f | wc -l` and the SHA-256 of `run/plugins/Rpg/config.yml` and of
    `run/server.properties`, recorded.
A6. **The bundle:** `./scripts/live-bundle.sh` on the checked-out head. `BUNDLE.txt` quoted whole; its `build=` is
    `play/d-gate`'s head, shortened.
A7. **THE REHEARSAL FOLDER IS NEW:** `C:\Users\Neb91\rpg-rehearsal\<date>-playtest`, outside the repo and outside `run\`.
    Before it is made, `ls` reports it absent. Into it: `live-bundle/custom.jar`, `live-bundle/plugins/` (both jars), and
    `run/eula.txt` (Ben's existing acceptance, `eula=true`: CC'S CALL). Nothing else. Its file count is 4.
A8. **START 1, its console fed from a file** in the scratchpad: `tail -n +1 -f <feed> | java -Xms2G -Xmx2G -jar
    custom.jar --nogui`, its working directory the rehearsal folder. **No `-Drpg.dev`.** The feed file is the start
    mark; `logs/latest.log`'s first-line time is after it. Paperclip patches on this first start: it may fetch the
    vanilla jar over the network (UNVERIFIED offline; a panel host does the same).
A9. START 1's readings (R1 below). Then `rpg selftest` and `rpg selftest playtest` appended to the feed, the replies
    read, then `stop` appended; the clean-stop lines read.
A10. **BETWEEN THE STARTS, by CC, each change listed with the command that made it and a read-back:**
    1. one shipped content file edited: `plugins/Rpg/content/weapons/boltor.yml`, one line `# rehearsal edit` appended;
       its SHA-256 before and after recorded.
    2. one unknown file added: `plugins/Rpg/content/rehearsal-unknown.yml` (one line `# not ours`).
    3. one extra path added to the manifest and created on disk: `weapons/rehearsal-extra.yml` appended to
       `plugins/Rpg/content/.shipped` (keeping the sorted body is NOT required: the old manifest is only read), and the
       file `plugins/Rpg/content/weapons/rehearsal-extra.yml` created (one line `# listed`).
    4. the manifest's build id set to `older` (its first line).
    5. `server.properties`: `resource-pack=http://127.0.0.1:1/rpg-pack.zip` (a placeholder), `resource-pack-sha1=<BUNDLE.txt's
       pack_sha1>`, `resource-pack-id=<SERVER-SETTINGS.txt's>`, `require-resource-pack=true`.
    `.shipped`'s first two lines and its line count before and after, recorded.
A11. **START 2**, the same command and a new feed file. Its readings (R2 below). Then `stop`; the clean-stop lines.
A12. **AFTER:** `java.exe` 0; the feeder stopped and counted 0 (booting.md step 9a); the dev run folder's file count and
    both hashes EQUAL to A5's. The rehearsal folder is left in place and named in the report.

### PART B: THE DEV BOOT (booting.md, Ben logged in)

B1. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
    named for the boot's date and `-pre-playtest`, with file and copy counts. His profile file's bytes, SHA-256 and
    `lastSeenEpochMillis`; his `run\world\playerdata\<uuid>.dat`'s modified time, to the second. `run\logs\latest.log`
    copied to the scratchpad, its `[Rpg] Build:` line quoted (R0e's reference).
B2. The world's saved difficulty, time and weather, before and after.
B3. Config `dev-pack-on-join` read and quoted; no `run\rpgfight`.
B4. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
B5. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed jar's
    mtime must be NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
B6. R0 read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is read**;
    his first `joined the game` time beside it.
B7. **AS1** (below): he stands; CC reads the two save lines and the two files; then CC tells him to type the command.
B8. **Ben types `/rpg selftest playtest`, once.** Then `/stop`.
B9. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile file and the world read again against the backup; every field that moved
    is named.

## PART A — THE LIVE-FOLDER REHEARSAL

### R1 — START 1, FRESH. Bound

- **R1a, THE BUILD:** `[Rpg] Build: <BUNDLE.txt's build=>`. Not `-dirty`, not `unknown`.
- **R1b, THE LOADED LINES, EQUAL TO L4's TEST FIELD BY FIELD** (`LiveLoadedLinesTest.LIVE_LINES`, executed on the shipped
  content with the flag off; the `[Rpg]` prefix and timestamps stripped). The last is the one a live server differs on:
  `Loaded 13 abilities, 67 visuals, 5 statuses, 7 elements, 43 enchants, 4 pools, 8 fragments, 7 aspects, 32 weapons, 1
  shields, 32 armor, 29 tools, 4 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes` (**4
  accessories**, against 10 on a dev server: `theDevFlagMovesTheAccessoryCountBySix`). The other seven: `Loaded 3
  summon(s)`; `Loaded 8 ammo type(s) covering 23 item(s)`; the enchant candidates, the loot `'cascade'`, the fight
  `'dragon'`, the world damage and the smithing lines, each as the test holds it. And `Custom recipes: 10 registered, 0
  replaced, 0 refused, of 10 authored (10 minting gear)`: its `authored` and `minting` are executed by
  `theRegistrarsAuthoredAndMintingFiguresAreMeasured`; **`registered`, `replaced` and `refused` need a server and are
  PREDICTED, not executed** (on a fresh server nothing is there to replace or refuse).
- **R1c, THE PACK FILE:** `[Rpg] PACK file=pack/rpg-pack.zip sha1=<BUNDLE.txt's pack_sha1> bytes=19822` (19822 and
  `a4d838ebdb29f0891f7148d9a87bac192154e96c` executed by `PackBytes.main` on `dfd52f5c`'s jar; no pack file changes on this
  branch). The file `plugins/Rpg/pack/rpg-pack.zip`'s SHA-256 equals BUNDLE.txt's `pack/rpg-pack.zip` line.
- **R1d, NO SERVER PACK:** `[Rpg] PACK server=none required=false hash=absent`, and exactly ONE `[Rpg]` WARNING beginning
  `PACK the server sends no resource pack` (`ServerPackCheck.report`), naming the five and `docs/LIVE-SERVER.md`.
- **R1e, CONTENT FOLLOWS THE JAR:** `[Rpg] CONTENT follow-jar from=none to=<build> written=253 removed=0 kept=0` (253:
  the jar's `content/*.yml` entries, counted from the built jar's listing; `ContentFollowJar.shippedPaths`). **0** `CONTENT
  kept unknown=` lines; **0** `CONTENT refused` lines. The manifest's first line is `<build>` and it has 254 lines.
- **R1f, THE CONSOLE'S SELFTEST:** `rpg selftest` typed at the console is refused with vanilla's reply,
  `Unknown or incomplete command. See below for error`, then `rpg selftest<--[HERE]` (en_us.json
  `command.unknown.command` and `command.context.here`, READ). `rpg selftest playtest` replies `Players only.`
  (`SelfTestCommand.reply`). **NOT BINDABLE AS INTENDED:** neither reply is the dev flag's refusal. The selftest node
  needs only the DEV permission, which the console has (`SelfTestCommand`, its `requires`), and the console is refused
  before `SelfTestGuard` is asked. **The flag's absence is witnessed by R1b's 4 accessories.**
- **R1g, NAMED ABSENCES:** **0** lines at SEVERE; **0** stack traces; **0** `[Rpg]` WARNING but R1d's one; **0** each of
  `Refusing`, `Skipping`; **0** `Selftest: dev server` lines.
- **R1h, THE CLEAN STOP:** `Stopping server`, `[Rpg] Disabling Rpg v0.1.0-SNAPSHOT`, `Saving players`, `Saving worlds`.
  The command exits 0.

### R2 — START 2, AFTER A10's FIVE CHANGES. Bound

- **R2a:** `[Rpg] CONTENT follow-jar from=older to=<build> written=253 removed=1 kept=1`, and exactly one `[Rpg] CONTENT
  kept unknown=rehearsal-unknown.yml`.
- **R2b:** `weapons/boltor.yml`'s SHA-256 is the jar's again (`unzip -p` of `content/weapons/boltor.yml` from the plugin
  jar, piped to `sha256sum`), not A10.1's edited hash.
- **R2c:** `weapons/rehearsal-extra.yml` is gone; `rehearsal-unknown.yml` is still there, its one line unchanged.
- **R2d:** `[Rpg] PACK server=set required=true hash=match` and **0** `[Rpg]` WARNING lines beginning `PACK`.
- **R2e:** every Loaded line equal to R1b's, field by field.
- **R2f:** the manifest's first line is `<build>` again, 254 lines, and no `.shipped.tmp` is left.
- **R2g:** R1g's absences again, with **0** `[Rpg]` WARNING of any kind. The server's own warnings about the pack's url
  are reported, not bound (the placeholder is unreachable, and no player asks for it).
- **R2h:** the clean stop.

## PART B — THE DEV BOOT

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`.
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`.
- **R0c:** `[Rpg] Build: <sha>`, `play/d-gate`'s head, shortened, and the tree it was built from named. Not `-dirty`,
  not `unknown`.
- **R0d, THE JAR'S BYTES:** `powershell -File docs/gates/GATE-playtest-r0b.ps1` on the DEPLOYED jar. **PREDICTED: 12
  `PRESENT`, 0 `ABSENT`; then 1 `ABSENT`, 0 `PRESENT`; then 2 `PRESENT`; 17 lines.** The absent needle's control is the
  third block's first line: the slingshot model's path, PRESENT in `PackBytes.class`. Run on this branch's local build.
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and
  `Catalogue:` line, timestamps stripped and sorted, `diff`ed against the log of B1. **PREDICTED: NO LINE MOVES.** `git
  diff --stat 5e3893fb HEAD -- paper/src/main/resources/content` prints nothing (executed on `dfd52f5c`). On the dev
  server the Loaded line reads **10 accessories**.
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 826 scenarios across 95 gates […,
  wolf-enchants, playtest]`: 825 across 94 before it, plus this gate's 1 row
  (`SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`, executed: 921 keys less 95 setups).
- **R0g, THE PACK ON A DEV SERVER:** `[Rpg] PACK file=pack/rpg-pack.zip sha1=a4d838ebdb29f0891f7148d9a87bac192154e96c
  bytes=19822`; `[Rpg] PACK server=none required=false hash=absent` (`run/server.properties` has `resource-pack=`,
  READ); **0** `[Rpg]` WARNING lines beginning `PACK` (L2: none on a dev server).
- **R0h, CONTENT ON A DEV SERVER:** **0** `CONTENT ` lines (`content.follow-jar` is absent from `run`'s config, so false on
  a dev server: today's copy, no line), and no `plugins/Rpg/content/.shipped` after the boot.
- **R0i, NAMED ABSENCES, read before his join:** **0** `[Rpg]` lines at WARN or above; **0** stack traces naming our
  package; **0** each of `Refusing`, `Skipping`; **0** `HEALTH SAVE`, `MANA SAVE`, `PLAYERHIT` lines.
- **R0j:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT ONLY**: every command of the table below fed to the
  console as written there, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (14
  console lines between the brackets). **PREDICTED, by COUNT:** 2 `[Server]` lines; **exactly 1 parse reply** after
  `Done`, the control's (`Expected double`); the 3 `rpg` rows reply as refusals of the console, **0** of them a parse
  error. **New to any boot:** the placing line with `tag=m1` and the `kill @e[tag=m1,distance=..16]` (each a parsed form
  with a new tag); the summon (SG2's form with the tag `m1`).
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (13), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-playtest.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 13 (10 vanilla, 3 `rpg`;
`GatePlaytestCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 13).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 2 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=m1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=m1,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 3 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 4 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 5 | `kill @e[tag=m1,distance=..16]` | `execute if entity @s run kill @e[tag=m1,distance=..16]` |
| 6 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 7 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 8 | `rpg enchant clear` | `rpg enchant clear` (a refusal of the console, never a parse error) |
| 9 | `rpg gearscore set 100` | `rpg gearscore set 100` (a refusal of the console, never a parse error) |
| 10 | `rpg give iron_sword` | `rpg give iron_sword` (a refusal of the console, never a parse error) |
| 11 | `summon zombie ~2 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` |
| 12 | `time set 18000` | `execute if entity @s run time set 18000` |
| 13 | `weather clear` | `execute if entity @s run weather clear` |
<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

The pad's preflighted box is `-2 -4 6 4` (dx from -2 to 6, dz from -4 to 4; the setup's `preflight`). F is his stand
after `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`.

| what | where | inside the box and the pad interior |
|---|---|---|
| his stand | F | yes |
| m1, placed by G1 | F + (2, 0, 0) (`~2.5 ~ ~0.5` from his block's corner) | yes |
| m1 after the two pushes | F + (2 to about 4, 0, 0): it moves away from him along +x | yes; the pad's barrier rim stops it inside the box |

No reach ACTS by radius: the two `kill` cleanups are bounded to the row's tag (`m1`, `distance=..16`) or to `selftest`.

## SAFETY — 0.000

Nothing aims a hit at him: no `damage @s`, no `rpg damage`, no `kill @s` (`GatePlaytestCommandTest.
safety_nothingAimsAtHim_noAsk`). m1 has attack damage 0 and movement speed 0 (the pad rule for a body that keeps its AI).

### AS1 — THE TIMED SAVE, BEFORE THE SELFTEST (a run idles the timer: #526 S6). BEN STANDING, SURVIVAL

**Why before:** `ProfileAutosave.run` returns at once while a selftest run is in progress (`selftestRunning`, S6), so a
save read during the run would read nothing.

**Ben:** after "R0 PASSED" he logs in and stands still. No quit. CC reads; then CC tells him, in its own message, to type
`/rpg selftest playtest`.

**Writers (READ):** `ProfileAutosave.start` at his join schedules `RepeatingTask.start(target, PERIOD_TICKS = 1200, …)`;
its run calls his `saveData` (S3: his playerdata), then `ProfileService.flush` (S1), which writes `HEALTH SAVE` then `MANA
SAVE` through `HealthArrivals.liveFields`.

**Bound:**
- **AS1a:** exactly one `HEALTH SAVE player=<his uuid> state=live current=<c> writes=<c> tick=<t>` and one `MANA SAVE
  player=<his uuid> state=live current=<m> writes=<m> tick=<t>`, **the same `<t>`**, timestamped **60 to 61 seconds after
  his `joined the game` line** (1200 ticks at 20 per second; the log's second on each side). **No `left the game` line
  between.** No `HEALTH SAVE` for him between his join and these.
- **AS1b:** his profile file `run/plugins/Rpg/players/<uuid>.json` (READ: `RpgPlugin` builds `FilePlayerRepository` on `players`, which
  names a file `<uuid>.json`): its
  `lastSeenEpochMillis`, read as a time, and its modified time both fall **within AS1a's second**; each moved from B1's
  value.
- **AS1c:** `run/world/playerdata/<uuid>.dat`'s modified time falls **within AS1a's second**, and moved from B1's.
- **Reported, not bound:** `<t>`, `<c>`, `<m>`; any `[Rpg]` WARNING (`The timed save of … failed`: S4) is a finding.
- **VOID if:** he quit before AS1a's second, or a selftest ran before it.

### MW1 — ONE ATTACKER'S MELEE WINDOW ON ONE MOB (#525 W1 TO W3). AUTO, SURVIVAL

**Staging:** clear inventory and state; an Iron Sword at score 100 with no enchants; his stand F, facing +x; m1 summoned
at F + (2, 0, 0), placed by G1 one tick later; 40 ticks to settle (his charge is full: the Iron Sword's 12.5-tick charge is
inside it). `probe: m1`, `probe_at: m1` (tick -1). Then `aim` one tick before each of three `attack`s at ticks 0, 5 and
12, a `probe_at` at tick 10, and at the end `probe` and `probe_at` 20 ticks after the third.

**Writers (READ):** `SelfTestDrivers.attack` (`DRIVE attack Player#attack target=<uuid> zombie d=… charge=…
attack_damage=…`), then `Player#attack`; our melee hit (`RpgListeners.onPlayerMeleeAttack`), whose claim is
`MeleeHits.claimWindow(attacker, victim)` and whose landed hit writes `PLAYERHIT` (`PaperCombatWorld.traceHit`, trace on
from the setup); `onCombatKnockback` lets the push stand by `MeleeHits.pushStands(<the event's getHitBy, as a player>,
victim)`; `probe_at` writes `AT tag=m1 <uuid> x=… y=… z=…` (`SelfTestBeam.atLine`).

**Bound:**
- **MW1a:** exactly **3** `DRIVE attack Player#attack target=<m1's uuid> zombie` lines, each with `attack_damage` above 0
  (no `NO_DAMAGE_EVENT` line).
- **MW1b:** exactly **2** `PLAYERHIT … source=iron_sword/left_click target=<m1's uuid> zombie` lines in the row: one between
  the first and the second `DRIVE attack`, one between the third and `DONE`. **None between the second and the third**
  (the claim at 0 refuses his own at 5: `GatePlaytestNumbersTest.mw1_theShippedWindowLandsAt0_refusesAt5_landsAt12`,
  executed on the shipped `MeleeHits`).
- **MW1c, THE PUSH FOLLOWS THE ATTACKER:** `AT tag=m1`'s `x` at tick 10 is **greater** than its `x` at tick -1 (he faces
  +x; the event names him, and he landed at 0). Its size is reported, not bound.
- **Reported, not bound:** each `sent=` and `crit=` (the first hit's charge is full; the third's is the time since the
  refused hit reset it at 5, about 7 of 12.5 ticks: `DRIVE attack`'s `charge=`); the last `AT`'s x; m1's `customHP`.
- **What it reads if the rule is deleted:** with the window keyed on the victim alone, one player alone reads THE SAME
  (W6): MW1 is the one-attacker regression, and W1's change is held by the unit tests (UNREAD HERE). With
  `pushStands` reading any attacker, one player reads the same: likewise. **MW1 witnesses that the window and the push
  still work for one player on a running server, after #525's rewiring.**

## SEAT PLACEHOLDERS AND CC'S CALLS IN THIS GATE

- **CC'S CALL:** "each after its turn" read as `aim: m1` one tick before each `attack` (the pad rule's turn before a
  press). The alternative: no aim, his yaw held by the G1 stand alone.
- **CC'S CALL:** the rehearsal's `eula.txt` copied from `run/` (Ben's existing acceptance). The alternative: Ben writes it.
- **CC'S CALL:** the rehearsal folder lives under `C:\Users\Neb91\rpg-rehearsal\`, outside the repo and `run\`, and is left
  in place after.
- **CC'S CALL:** R1f feeds both `rpg selftest` and `rpg selftest playtest`, because neither reaches the dev flag's refusal.
- **CC'S CALL:** AS1 is bound by the log's second, because no line at his join carries a tick.
- **CC'S CALL:** the edited shipped file in A10.1 is `weapons/boltor.yml`, a weapon the gate does not use.

## READINGS — 2026-12-11, play/d-gate at 4655422b (tree 5d156683). APPENDED; NOTHING ABOVE IS EDITED

**Booted by CC on the seat's approval of 2026-12-11 and Ben's own "ready".** Every clause below is marked as it read:
SAME, DIFFERENT, NOT READ or VOID. **CC rules no DIFFERENT, VOID or NOT READ clause. The seat does.**

### THE SEAT'S NOTES, MADE AT APPROVAL (verbatim)

NA. AS1a's WINDOW IS 55 TO 75 SECONDS after his "joined the game" line, not 60 to 61. The timer counts ticks, and a
    server that stalls at a join and then catches up moves the wall clock either way. AS1b's two times and AS1c's
    time fall within AS1a's second or the two seconds after it: the disk write runs on its own thread.
NB. MW1's coordinate table says m1 ends "about 4" from F. By the seat's arithmetic each fresh hit pushes it about 2
    (GATE-strength SG3 (a) read +1.99), so about 6 after the hits at 0 and 12. That figure is reported, not bound;
    MW1c binds only that its x at tick 10 is greater than at tick -1.
NC. If Ben connects during PART A, that start is VOID and is run again; say so, kindly. The rehearsal server
    listens where the dev server does.

### PART A — THE CHECKLIST

- **A1:** the seat's approval (2026-12-11); Ben's "ready", typed in this context before anything started.
- **A2:** `git ls-remote` at 20:32:05: master `5e3893fbc9e8452ad5f2e8fe2276443e8b3c6b4c`, docs/wolf-enchants-notes
  `dc1054908ade20954dde8ea935c992f2b00b147b`, docs/playtest-reads `2bb65ffaf15dfd7d4ad5146e8ebeb0e299a7d10e`,
  play/a-melee-window `4296c82987e5a7858be6a06ec3e50ed9864596c4`, play/b-autosave
  `03c7fb72bfe784952b7724f832b151b91b08a8e2`, play/c-live `dfd52f5c8ca2fa4c055368a1ddef11464e595e9b`, play/d-gate
  `4655422b996b61b56358ce098a6a837ec7c04dc6`: each EQUAL to the seat's list. CI (`gh run list --branch`): `build`
  completed success, two runs, on each head (dc105490, 2bb65ffa, 4296c829, 03c7fb72, dfd52f5c, 4655422b).
  `git status --porcelain` printed nothing; `git rev-parse HEAD` = `4655422b996b61b56358ce098a6a837ec7c04dc6`.
- **A3:** `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still
  flagged; the sweep is not blind`; `swept 2541 files … 76 LF, 2465 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is
  mixed.` (exit 0).
- **A4:** `java.exe` 0; `tail` 0.
- **A5:** `find run -type f | wc -l` = 1127; `run/plugins/Rpg/config.yml`
  `98c113b4bf2d8166e6ab04974b668b58025f18dc93cfde1dc60e1f0393baac2c`; `run/server.properties`
  `9567ba6e534b203dc11328921566153b1b10d6854f9bb88585b2d27ca29c09ae`.
- **A6:** `./scripts/live-bundle.sh`, exit 0. BUNDLE.txt whole:
  ```
  commit=4655422b996b61b56358ce098a6a837ec7c04dc6
  build=4655422b
  paper=26.3.build.273-stable
  packetevents=2.14.0
  pack_sha1=a4d838ebdb29f0891f7148d9a87bac192154e96c
  # sha256  file
  38e37b526befc1ae4c1aab57d133f1f13e1c7e5b63ac08df260a090ceeadba7f  SERVER-SETTINGS.txt
  2279e4e07120679c8847eee24565b37494b8189b7fd9f33767a3757f2f041364  custom.jar
  3285f891dc1fa72cb7922fde9a233e82361249cabdbfb5a86bf65c1e3ac3cd19  pack/rpg-pack.sha1
  3f6d655a971943aef3f7a576b55d1cfcdf9f3a7a3a373dde2407645019b7bfc9  pack/rpg-pack.zip
  060087c58ec268eae7dd0eb1f17ac3bea1eaadda1693414141ff64e506091bd7  plugins/packetevents-spigot-2.14.0.jar
  41e2d15a97251daa1c38df65360680b06babde5fab90e6ad10bd28fefa14c1a7  plugins/rpg-0.1.0-SNAPSHOT.jar
  ```
  `build=` is play/d-gate's head, shortened. SERVER-SETTINGS.txt's `resource-pack-id=5a3fa794-13ad-3c91-a58c-46c03f7537ef`.
  `git status --porcelain` after the bundle: nothing.
- **A7:** `ls` of `C:\Users\Neb91\rpg-rehearsal\2026-12-11-playtest` before: `No such file or directory`. Into it:
  `custom.jar`, `plugins/packetevents-spigot-2.14.0.jar`, `plugins/rpg-0.1.0-SNAPSHOT.jar`, `eula.txt` (from `run/`,
  `eula=true`). Count 4. The three jars' SHA-256 equal BUNDLE.txt's lines.
- **A8:** start 1, `tail -n +1 -f <feedA1> | java -Xms2G -Xmx2G -jar custom.jar --nogui`, cwd the rehearsal folder, no
  `-Drpg.dev`. Start mark (the feed file) 20:37:16; `logs/latest.log`'s first line `[20:37:21] [ServerMain/INFO]:
  [bootstrap] Running Java 26 …`; `Done (8.430s)!` at 20:37:29. **0 `joined the game` lines (NC: Ben did not connect).**
- **A9:** R1 below; `rpg selftest` and `rpg selftest playtest` appended to the feed (20:37:43, 20:37:46); `stop`
  appended; the clean-stop lines read (R1h). Java exited; the feeder was then stopped (step 9a) and `java exit=0` written.
- **A10:** each change, its command and its read-back:
  1. `printf '# rehearsal edit\r\n' >> plugins/Rpg/content/weapons/boltor.yml` (the file is CRLF; the line matches
     it). SHA-256 before `5924a7331d1e3fb4de3a8de91f5a4bd87fda88ea43bab84f8b7f756cc37146ee`, after
     `3e9cbc82152417c4cf5e7c30ef91613d41cfd198dd610d084091b80184bfcf39`; `diff` against the scratchpad copy: `391a392 >
     # rehearsal edit`.
  2. `plugins/Rpg/content/rehearsal-unknown.yml` written by `printf '# not ours\n'`; read back `# not ours`.
  3. `weapons/rehearsal-extra.yml` appended to `.shipped`; `plugins/Rpg/content/weapons/rehearsal-extra.yml` written
     (`# listed`). Read back: `.shipped`'s last line `weapons/rehearsal-extra.yml`; the file `# listed`.
  4. `perl -i -pe 's/^4655422b$/older/ if $.==1' .shipped`. `diff` against the copy: `1c1 < 4655422b --- > older` and
     `254a255 > weapons/rehearsal-extra.yml`.
  5. `perl -i -pe` on `server.properties` (CRLF kept). `diff` against the copy: `require-resource-pack=false` ->
     `=true`; `resource-pack=` -> `resource-pack=http://127.0.0.1:1/rpg-pack.zip`; `resource-pack-id=` ->
     `resource-pack-id=5a3fa794-13ad-3c91-a58c-46c03f7537ef`; `resource-pack-sha1=` ->
     `resource-pack-sha1=a4d838ebdb29f0891f7148d9a87bac192154e96c`. 72 lines and 72 CRs before and after.
  `.shipped` before: first two lines `4655422b`, `abilities/active_placeholder_melee.yml`, 254 lines. After: `older`,
  `abilities/active_placeholder_melee.yml`, 255 lines.
- **A11:** start 2, a new feed file. Start mark 20:41:33; first line `[20:41:34]`; `Done (7.104s)!` at 20:41:40. 0
  `joined the game`. R2 below; `stop`; the clean-stop lines; feeder stopped; `java exit=0`.
- **A12:** `java.exe` 0; feeder stopped, `tail` count 0; `find run -type f | wc -l` = 1127; config.yml
  `98c113b4…baac2c`, server.properties `9567ba6e…29c09ae`: **EQUAL to A5.** `git status --porcelain`: nothing. The
  rehearsal folder is left in place: `C:\Users\Neb91\rpg-rehearsal\2026-12-11-playtest`.

### R1 — START 1 (log copied to the scratchpad, 17261 bytes)

- **R1a: SAME.** `[20:37:28] [Server thread/INFO]: [Rpg] Build: 4655422b`.
- **R1b: SAME.** The 8 `Loaded` lines and the `Custom recipes:` line, prefix and timestamps stripped, `diff`ed against
  `LiveLoadedLinesTest.LIVE_LINES` and `CUSTOM_RECIPES` (lines 168 to 176 of the test): 9 lines each, **0 differ**.
  Control: the same diff with `4 accessories` replaced by `10 accessories` differs. Read: `Loaded 13 abilities, 67
  visuals, 5 statuses, 7 elements, 43 enchants, 4 pools, 8 fragments, 7 aspects, 32 weapons, 1 shields, 32 armor, 29
  tools, 4 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`; `Custom recipes: 10 registered, 0
  replaced, 0 refused, of 10 authored (10 minting gear)` (the predicted `registered`, `replaced`, `refused`: as
  predicted).
- **R1c: SAME.** `[Rpg] PACK file=pack/rpg-pack.zip sha1=a4d838ebdb29f0891f7148d9a87bac192154e96c bytes=19822`.
  `plugins/Rpg/pack/rpg-pack.zip` SHA-256 `3f6d655a971943aef3f7a576b55d1cfcdf9f3a7a3a373dde2407645019b7bfc9` = BUNDLE.txt's
  `pack/rpg-pack.zip` line.
- **R1d: SAME.** `[Rpg] PACK server=none required=false hash=absent`; exactly one `[Rpg]` WARNING: `[20:37:28] [Server
  thread/WARN]: [Rpg] PACK the server sends no resource pack (resource-pack in server.properties is empty). Without it a
  player sees the missing-texture cube (magenta and black) on the Pylon marker, the Rift marker, the Short Bow, the
  Withered Shortbow and the Slingshot. This jar's pack is plugins/Rpg/pack/rpg-pack.zip, sha1
  a4d838ebdb29f0891f7148d9a87bac192154e96c. How to set it: docs/LIVE-SERVER.md.`
- **R1e: SAME.** `[Rpg] CONTENT follow-jar from=none to=4655422b written=253 removed=0 kept=0`; 0 `CONTENT kept
  unknown=`; 0 `CONTENT refused`. The manifest's first line `4655422b`, 254 lines. The jar's `content/*.yml` entries
  (`unzip -l`): 253.
- **R1f: first line SAME in its text; second line DIFFERENT; third SAME.** Read: `[20:37:43] [Server thread/INFO]: System
  chat: Unknown or incomplete command. See below for error`, then `...g selftest<--[HERE]` (predicted `rpg
  selftest<--[HERE]`); then `[20:37:46] [Server thread/INFO]: Players only.` The first line carries a `System chat: `
  prefix the prediction does not quote. For the seat.
- **R1g: SAME.** `/SEVERE]` 0; `/ERROR]` 0; stack traces (`^\s+at `) 0; `Exception` 0; `WARN]` 1 (R1d's); `Refusing` 0;
  `Skipping` 0; `Selftest: dev server` 0.
- **R1h: SAME.** `[20:38:00] Stopping server`; `[Rpg] Disabling Rpg v0.1.0-SNAPSHOT`; `Saving players`; `Saving
  worlds`. `java exit=0`.

### R2 — START 2 (log copied to the scratchpad, 15634 bytes)

- **R2a: SAME.** `[20:41:39] [Server thread/INFO]: [Rpg] CONTENT follow-jar from=older to=4655422b written=253 removed=1
  kept=1`, and exactly one `[Rpg] CONTENT kept unknown=rehearsal-unknown.yml` (logged before the follow-jar line).
- **R2b: SAME.** `weapons/boltor.yml` `5924a7331d1e3fb4de3a8de91f5a4bd87fda88ea43bab84f8b7f756cc37146ee`; `unzip -p` of
  `content/weapons/boltor.yml` from the plugin jar piped to `sha256sum`: the same; not A10.1's `3e9cbc82…`.
- **R2c: SAME.** `weapons/rehearsal-extra.yml`: `No such file or directory`. `rehearsal-unknown.yml`: `# not ours`.
- **R2d: SAME.** `[Rpg] PACK server=set required=true hash=match`; 0 `[Rpg]` WARNING lines beginning `PACK`.
- **R2e: SAME.** The 9 lines `diff`ed against R1b's: 0 differ.
- **R2f: SAME.** First line `4655422b`; 254 lines; 0 `.shipped.tmp`.
- **R2g: SAME.** `/(ERROR|SEVERE)]` 0; WARN of any source 0 (so 0 server warnings about the pack's url to report);
  stack traces 0; `Exception` 0; `Refusing` 0; `Skipping` 0; `Selftest: dev server` 0. Control: the same WARN pattern
  reads 1 on start 1's log.
- **R2h: SAME.** `[20:41:54] Stopping server`; `[Rpg] Disabling Rpg v0.1.0-SNAPSHOT`; `Saving players`; `Saving
  worlds`. `java exit=0`.

### PART B — THE CHECKLIST

- **B1:** backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-11-pre-playtest` (absent before): `world` 196
  files / 196 copied; `Rpg` 260 / 260. His profile `run/plugins/Rpg/players/b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`:
  390 bytes, SHA-256 `a98a308f57c81491efa3e704c26833d60159f33ad2c2e0ee7b06a2af779bdacb`, `lastSeenEpochMillis`
  1796960088502 (2026-12-10 22:34:48.502), modified 2026-12-10 22:34:48. **His `.dat` is at
  `run/world/players/data/b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.dat`** (no `run/world/playerdata` exists on this world;
  CC'S CALL below): modified 2026-12-10 22:34:48. `run/logs/latest.log` copied (239917 bytes both); its `[Rpg] Build:
  b72733cc` is R0e's reference.
- **B2:** read by NbtIo from copies, run from the scratchpad (the dev log stayed 239917 bytes). Before:
  `difficulty_settings={difficulty:"normal"…}`, overworld clock `total_ticks:25000L`, weather `raining:0b
  thundering:0b`. After: `difficulty:"normal"`, `total_ticks:25000L`, `raining:0b thundering:0b`. The run's own line:
  `SELFTEST RUN RESTORED … time=1000 weather=clear … difficulty=NORMAL`.
- **B3:** `run/plugins/Rpg/config.yml` line 12: `  dev-pack-on-join: true`. `run/rpgfight`: absent.
- **Step 3 / tree:** `git status --porcelain` nothing; `git rev-parse HEAD` `4655422b996b61b56358ce098a6a837ec7c04dc6` =
  `git ls-remote --heads origin play/d-gate`. `java.exe` 0; `tail` 0.
- **B4:** "BOOTING NOW" sent in its own message, in a turn with no boot command; the boot was sent in the next turn,
  after Ben's "ok".
- **B5:** `tail -n +1 -f <feedB> | ./scripts/dev-server.sh --refresh-content`. Start mark (feed) 20:45:16.976; deployed
  jar (`run/plugins/rpg-0.1.0-SNAPSHOT.jar`, listed by `ls`) 20:47:07.750, NEWER than the mark; `latest.log`'s first line
  `[20:47:08] [ServerMain/INFO]: [bootstrap] Running Java 26 …`, after the jar. `Done (7.621s)!` at 20:47:15 in that
  log.
- **B6:** R0 below, read with 0 players online. "R0 PASSED" sent in its own message after R0k's read; the latest R0 line
  is `[20:47:27] … PARSECHECK END`; the message's own clock time was not recorded. **His first `joined the game`:
  20:50:34**, after every R0 line.
- **B7:** AS1 below; CC then told him, in its own message, to type the command.
- **B8:** `[20:51:52] BaronVonYeetus issued server command: /rpg selftest playtest` (once); `[20:52:02] … /stop`.
- **B9:** clean-stop lines below; `java.exe` 0; CC ran no `tail` of its own; the feeder (started 20:45:16) stopped,
  `tail` count 0; `server exit=0`. The boot's log copied to the scratchpad before any after-run check: 33436 bytes both.

### R0

- **R0a: SAME.** `[20:47:12] [Server thread/INFO]: This server is running Paper version 26.3-273-main@f9a9898
  (2026-12-01T09:41:35Z) (Implementing API version 26.3.build.273-stable)`.
- **R0b: SAME.** `[20:47:13] [Server thread/INFO]: [packetevents] Loading server plugin packetevents v2.14.0`.
- **R0c: SAME.** `[20:47:14] [Server thread/INFO]: [Rpg] Build: 4655422b`; built from tree
  `5d1566835038df82a737c9ec72a54999048359a7` (HEAD's, clean).
- **R0d: SAME.** `powershell -File docs/gates/GATE-playtest-r0b.ps1 -JarPath run/plugins/rpg-0.1.0-SNAPSHOT.jar`: 12
  `PRESENT`, 0 `ABSENT`; `--- absent`; 1 `ABSENT` (`MiningPack.class … 'assets/rpg/items/slingshot/slingshot.json'`), 0
  `PRESENT`; `--- controls`; 2 `PRESENT`. 17 lines.
- **R0e: SAME.** `Loaded`/`Custom recipes:`/`Mint-on-craft:`/`Convert-on-arrival:`/`Catalogue:` lines, stripped and
  sorted: 12 in B1's log, 12 in this log, `diff` empty. The Loaded line reads `10 accessories`. `git diff --stat
  5e3893fb HEAD -- paper/src/main/resources/content`: 0 lines.
- **R0f: SAME.** `[20:47:15] [Server thread/INFO]: [Rpg] Selftest: dev server, 826 scenarios across 95 gates [melee-cell,
  …, wolf-enchants, playtest]`, exactly one.
- **R0g: SAME.** `[Rpg] PACK file=pack/rpg-pack.zip sha1=a4d838ebdb29f0891f7148d9a87bac192154e96c bytes=19822`; `[Rpg]
  PACK server=none required=false hash=absent`; `run/server.properties` line 58 `resource-pack=`; 0 `[Rpg]` WARNING.
- **R0h: SAME.** 0 `[Rpg] CONTENT ` lines; `run/plugins/Rpg/content/.shipped`: `No such file or directory`.
- **R0i: SAME.** Before his join: `[Rpg]` at WARN/ERROR/SEVERE 0 (the pattern reads 1 on start 1's log); stack traces
  naming our package 0; `Refusing` 0; `Skipping` 0; `HEALTH SAVE` 0; `MANA SAVE` 0; `PLAYERHIT` 0. WARN from any source:
  0.
- **R0j: SAME.** `[Rpg] FIGHTWORLD sweep
  path=C:\Users\Neb91\IdeaProjects\minecraft-rpg-scaffold\run\world\dimensions\rpgfight folders=0`; 0 `deleting`; 0
  `orphan`.
- **R0k: SAME BY COUNT.** 16 lines fed (the two `say` brackets, the control, 13 table rows). Read, in the log's order:
  ```
  [20:47:27] [Server thread/INFO]: System chat: Expected double
  ...ft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]<--[HERE]
  [20:47:27] [Server thread/INFO]: Players only.
  [20:47:27] [Server thread/INFO]: Run this as a player.
  [20:47:27] [Server thread/INFO]: Players only.
  [20:47:27] [Server thread/INFO]: [Not Secure] [Server] PARSECHECK BEGIN
  [20:47:27] [Server thread/INFO]: [Not Secure] [Server] PARSECHECK END
  ```
  2 `[Server]` lines; exactly 1 parse reply, the control's (`Expected double`); 3 `rpg` refusals of the console, 0 parse
  errors. **As read, the two `say` lines are logged AFTER the replies, all in the same second**, so the replies do not
  sit between the brackets in the log. For the seat.

### AS1

- **AS1a: SAME** (NA's window). `[20:50:34] [Server thread/INFO]: System chat: BaronVonYeetus joined the game`;
  `[20:51:34] [Server thread/INFO]: [Rpg] HEALTH SAVE player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 state=live
  current=300.000 writes=300.000 tick=5174`; `[20:51:34] [Server thread/INFO]: [Rpg] MANA SAVE
  player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 state=live current=100.000 writes=100.000 tick=5174`. The same tick; 60
  seconds after the join. No `left the game` between; no `HEALTH SAVE` for him between the join and these.
- **AS1b: SAME.** `lastSeenEpochMillis` 1797040294764 = 20:51:34.764; the file modified 20:51:34.766: both within AS1a's
  second; each moved from B1's (1796960088502; 2026-12-10 22:34:48).
- **AS1c: SAME.** `run/world/players/data/b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.dat` modified 20:51:34.762, within AS1a's
  second; moved from B1's 2026-12-10 22:34:48.
- **Reported:** `<t>` 5174 (his join arrival lines carry `tick=3979`: 1195 ticks between); `<c>` 300.000; `<m>`
  100.000. His join: `PROFILE LOADED … health=182.000`, `HEALTH ARRIVAL … result=182.000`, `MANA ARRIVAL … result=88.050`.
  0 `timed save … failed` WARNINGs.

### MW1 (AUTO, selftest 4655422b)

The lines MW1 binds, in the log's order (m1 = `106c72fe-ff74-4678-9284-71ead16446e1`; each line's `[Server
thread/INFO]:` field removed, nothing else):
```
[20:51:56] [Rpg] SELFTEST playtest MW1 AT tag=m1 106c72fe-ff74-4678-9284-71ead16446e1 x=106.500 y=201.000 z=-3.500
[20:51:56] [Rpg] SELFTEST playtest MW1 DRIVE attack Player#attack target=106c72fe-ff74-4678-9284-71ead16446e1 zombie d=2.000 charge=1.000 attack_damage=23.000
[20:51:56] [Rpg] PLAYERHIT caster=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 source=iron_sword/left_click target=106c72fe-ff74-4678-9284-71ead16446e1 zombie element=kinetic sent=72.000 crit=false triggerScore=100
[20:51:56] [Rpg] SELFTEST playtest MW1 DRIVE attack Player#attack target=106c72fe-ff74-4678-9284-71ead16446e1 zombie d=3.306 charge=0.440 attack_damage=23.000
[20:51:56] [Rpg] SELFTEST playtest MW1 AT tag=m1 106c72fe-ff74-4678-9284-71ead16446e1 x=108.288 y=201.000 z=-3.500
[20:51:56] [Rpg] SELFTEST playtest MW1 DRIVE attack Player#attack target=106c72fe-ff74-4678-9284-71ead16446e1 zombie d=3.933 charge=0.600 attack_damage=23.000
[20:51:56] [Rpg] PLAYERHIT caster=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 source=iron_sword/left_click target=106c72fe-ff74-4678-9284-71ead16446e1 zombie element=kinetic sent=35.136 crit=false triggerScore=100
[20:51:57] [Rpg] SELFTEST playtest MW1 AT tag=m1 106c72fe-ff74-4678-9284-71ead16446e1 x=110.491 y=201.000 z=-3.500
[20:51:58] [Rpg] SELFTEST playtest MW1 DONE ticks=104
```
- **MW1a: SAME.** 3 `DRIVE attack Player#attack target=<m1> zombie`, each `attack_damage=23.000`; 0 `NO_DAMAGE_EVENT`.
- **MW1b: SAME.** 2 `PLAYERHIT … source=iron_sword/left_click target=<m1> zombie`: one between the first and second
  `DRIVE attack`, one between the third and `DONE`; **0 between the second and the third.**
- **MW1c: SAME.** `AT` x at tick 10 = 108.288 > x at tick -1 = 106.500 (+1.788).
- **Reported:** `sent=72.000 crit=false` (charge 1.000); `sent=35.136 crit=false` (charge 0.600); the refused hit's
  charge 0.440. The last `AT` x = 110.491: 5.991 from F (x 104.500; `PROBE … d=5.991`); NB's "about 6". m1's `customHP`:
  `1000.000/1000.000` before, `892.864/1000.000` after (107.136 = 72.000 + 35.136).
- **HURT lines in the whole run: 0** (0 predicted). The writer is `SelfTestBlast`'s `HURT before=` format.
- **The run's end:** `SELFTEST RUN FINISHED`; `SELFTEST RUN RESTORED … gamemode=SURVIVAL … time=1000 weather=clear …
  difficulty=NORMAL health=336.000 …`; `SELFTEST RUN HEALTH saved=336.000 customHP=350.000/350.000 wrote=none`.

### AFTER HIS /stop

- `[20:52:02] Stopping server`; `[Rpg] Disabling Rpg v0.1.0-SNAPSHOT`; `Saving players`; `Saving worlds`.
  `HEALTH SAVE … state=live current=350.000 writes=350.000 tick=5721` and `MANA SAVE … state=live current=100.000
  writes=100.000 tick=5721` at the stop.
- **His profile, against B1:** SHA-256 `fe0e7f79b58b5f6e274effe2a28c21cb3f5f2afac1ec3215d2ab31fc2116b816`, 390 bytes,
  modified 20:52:02. **Moved fields:** `lastSeenEpochMillis` 1796960088502 -> 1797040322155; `health` 182.0 -> 350.0;
  `mana` 88.05 -> 100.0. Every other field unchanged.
- His `.dat` modified 20:52:02. The world (B2 after) as above.

### CC'S CALLS IN THIS RUN

- His `.dat` read at `run/world/players/data/<uuid>.dat`, the only file for his uuid there (`find run/world -name
  'b6ae27e9*'`); the gate names `run\world\playerdata\`, which does not exist on this world. The alternative: STOP and
  ask the seat before B1.
- "BOOTING NOW" ended its turn; the boot command went in the next turn, after Ben's "ok". The alternative: the same
  turn, which booting.md step 4 does not count.
- A10.1's line was appended with CRLF to match `boltor.yml`; A10.5's edits kept `server.properties`' CRLF. The
  alternative: LF lines in a CRLF file.
- B2's NbtIo reader is a prior session's `PqLvl.java`, copied into this scratchpad, compiled against the pinned
  `run/versions/26.3/paper-26.3.jar` and run from the scratchpad on copies.

**Status (appended 2026-12-11): BOOTED. PART A and PART B READ, above. R1f's second line and R0k's bracket order are
for the seat; the seat rules every clause.**

## NOTES AFTER THE MERGE OF #523 TO #528 — 2026-12-11. APPENDED; NOTHING ABOVE IS EDITED

### PART 0: THE TWO SOURCES (read and executed in the merging context, scratchpad only)

- **S-A (R1f's second line):** executed against both brigadier copies the pinned 26.3 server runs (`paper-26.3.jar`'s own, and `brigadier-1.3.11.jar`): `new CommandSyntaxException(type, msg, "rpg selftest", 12).getContext()` printed `...g selftest<--[HERE]`.
  Source: `CommandSyntaxException.getContext()` (offsets 35-74), bounded by `CONTEXT_AMOUNT = 10`; the console line itself is built by `Commands.finishParsing` (offsets 90-210: `bipush 10`, `CommonComponents.ELLIPSIS` = `"..."`, `command.context.here` = `<--[HERE]`). SOURCED.
- **S-B (AS1c's path):** javap on `run/versions/26.3/paper-26.3.jar`: `LevelResource.PLAYER_DATA_DIR = "players/data"` (static init, offsets 28-33).
  Source: `PlayerDataStorage(LevelStorageAccess, DataFixer)` sets `playerDir` from it (offsets 11-22), and `PlayerDataStorage.save(Player)` writes `<uuid>.dat` there (offsets 37-122). SOURCED.

### THE SEAT'S RULING ON THE BOOTS OF 4655422b (verbatim, 2026-12-11)

PART 1. THE SEAT'S RULING ON THE BOOTS OF 4655422b (it holds only if PART 0 is sourced)
1. The readings commit 037e3ae2 is accepted: the seat read it from origin (GATE-playtest.md only, 237 lines added,
   0 removed, 0 carriage returns, a fast-forward of 4655422b). CI on it is green by your report.
2. PART A: R1a to R1e, R1g, R1h and R2a to R2h read SAME.
   R1f: its first and third lines are SAME: the bound text is there, and "System chat:" is the logger's prefix,
   outside the quoted text. Its second line is a WRONG PREDICTION WHERE THE GAME WAS RIGHT, closed by S-A.
3. PART B: R0a to R0j read SAME. R0k is SAME: the gate states it by count, the counts are as predicted, and the same
   order of the brackets was read on dbc4276a and on b72733cc.
   AS1a and AS1b are SAME, inside note NA. AS1c's time is SAME; its PATH is a WRONG PREDICTION WHERE THE GAME WAS
   RIGHT, closed by S-B. Your call to read the only file for his uuid is accepted.
   MW1a, MW1b and MW1c are SAME.
4. "R0 PASSED" was sent after R0k's read (20:47:27) and before his join (20:50:34), by your report; its own clock
   time was not recorded. Accepted. OWED: record it at every boot.
5. Your other CC'S CALLs are accepted. GATE-playtest: PASSED.

Status, appended 2026-12-11: RUN on 4655422b. PASSED.

### THE MERGE RECORD

Every PR squashed bottom first, on the seat's merge approval and its amendment (2026-12-11) and Ben's "good to merge". Before each squash its two checks (push, pull_request) read COMPLETED SUCCESS on the head squashed, attempt 1; no re-run. Every rebase: range-diff all "=", the tree EQUAL to the original head's, the lease pinned to the original head. Every squash's tree EQUAL to its head's, and check-absorbed ABSORBED with its control PASS, posted in the PR.

| PR | head squashed | rebased from | range-diff | tree | squash |
|---|---|---|---|---|---|
| #523 | dc105490 | (on master) | none | c8864a34 | cd6a4013 |
| #524 | 75a7ecbd | 2bb65ffa | 2 of 2 "=" | 6a58a332 | afa85e3a |
| #525 | 53d3e6fd | 4296c829 | 2 of 2 "=" | a632a06d | 17154b4d |
| #526 | a2f8406f | 03c7fb72 | 2 of 2 "=" | d55934c2 | f8cc5325 |
| #527 | 5769e7b1 | dfd52f5c | 1 of 1 "=" | 1a77325d | 05289472 |
| #528 | 5eddc137 | 037e3ae2 | 2 of 2 "=" | f5582529 | 008c1b26 |

Master 008c1b26a6e83d922d318cca5f36380a7d990e4e, tree f5582529d535f7b0ce9ac50713b4d16d0bea5460: EQUAL to the required final tree. #528's subject was given in other words (its title said NOT RUN). All six branches deleted, on the wire and locally.

One STOP, ruled by the seat's amendment: before #525's rebase the guard read live-bundle\ as untracked (it is ignored only from #527 on). It was moved to the scratchpad, not deleted; the guard was not loosened.

### OWED (recorded, not acted on)

- A witness of two attackers on one mob, at the first session with a second player on the live server.
- The few ticks after a selftest's end in which the timed save can run (#526's A1, withdrawn).
- The stray committed line "OLD" in `saveDefaultContent`'s javadoc; `ScenarioLint`'s 3-block javadoc.
- The clock time of "R0 PASSED", recorded at every boot.

### OPEN FOR BEN (recorded, not acted on)

- A claimed hit inside vanilla's damage window now flashes for one player alone too.
- A second player's hit inside that window deals damage and flashes, but does not push.
- Each timed save writes two INFO lines a player a minute.
- Solar Grenade's `rooted_TEMP` and Void Slash's `soaked_TEMP` are still in shipped content.
- Summoner is not in the class picker.
- Pylons, Rifts and parties do not survive a restart.
- PvP is as it is, and a plain swing at a player moves vanilla hearts only.

### WITNESSED BY BEN ON THE LIVE SERVER, 2026-12-11 (build 008c1b26)

In his words: "The server is up. I had a friend join it and we attacked a mob at the same time, it took damage from both of us."

This is the witness OWED for two attackers on one mob (#525 W1). It is his report of what he saw: no log line was read for it. The OWED item is closed.
