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
