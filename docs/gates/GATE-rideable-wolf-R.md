# GATE — THE RIDEABLE WOLF, RE-RUN: THE LEVEL BITE, THE LEAP AT 7, THE SADDLE'S SWEEP, A RECAST UNDER IT, HIS OWN HANDS (2026-12-08)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The re-run
gate of the seat's fix-round brief of 2026-12-08 and its AMENDMENT 2 (the level bite, W1 to W4). It re-runs what the
seat's rulings 4 to 6 on `GATE-rideable-wolf.md` sent here, and reads what this stack adds. **RW1 (as RW1R, for W1), RW3
and RW6 of the first gate are not re-run** except RW1's staging, which RW1R reuses with one body added. **Every
prediction below was written before any boot.** No boot without the seat's approval from origin and Ben's own "ready".
The scenario is `paper/src/main/resources/selftest/GATE-rideable-wolf-r.yml`. Two tests hold it:
- `GateRideableWolfRCommandTest`: the queue, the lint, the prelude, SAFETY's shape, the press rule, no teleport in a
  saddle, and the parse table.
- `GateRideableWolfRNumbersTest`: every BINDING number, EXECUTED on the SHIPPED content (the real summon and weapon
  loaders) and on the scenario's OWN waits and offsets, summed and parsed from the file, never typed.

**`GATE-rideable-wolf.md` and its scenario are FROZEN and untouched. No other frozen gate or old scenario is edited.**

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** Each row names its writers.

**GAME MODE: SURVIVAL, every row.**
- RW1R, RW2R, RW4R and RW5R are AUTO: driven, a reading of the server, never of the client.
- RW7R is Ben's own hands, the seat's explicit per-gate exception again.
- **ONE ASK**, the last step of RW7R.
- **NO ROW WOUNDS HIM** (SAFETY: 0.000, every term executed). **No row predicts a `HURT` line.**

**THE STACK**, each PR on the one below, on `ride/g-gate` `75c0bb34` (#508, frozen) and `ride/h-reads-2` `1fb2ccf0` (#509):
- **#510 `ride/i-leap-fix`** (F1-F3): FULL, reason 1 (`core/**/summon/**`, `paper/**/summon/**`).
- **#511 `ride/j-saddle-click`** (H1, S1-S5; P1 STOPPED and withdrawn by amendment 2's ruling 1): FULL, reason 1.
- **#512 `ride/k-bite-level`** (W1-W4): FULL, reason 1.
- **`ride/l-probes`** (the `probe_bite_sweep` probe): LIGHT. Listed, not rowed.
- This branch, **`ride/m-gate-r`**: LIGHT. This document, its R0b script, its scenario and index line, two tests, and the
  shared tests' counts.

**LIGHT PRs, listed and not rowed:** `ride/l-probes`; #509 `ride/h-reads-2` (docs only).

**THE PRELUDE (the reads account's I4; the seat's ruling 3's FINDING: his stand read 104.418 while the wolf stood at
106.50).** Every row opens with it, word for word (`GateRideableWolfRCommandTest.PRELUDE`): the clean and the cast, him
centred on his block (`execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`), the `use` that calls his wolf
onto his feet, **the wolf moved OFF him first** (`execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,…]
~ ~ ~ -90 0`), and only then **him centred again**. The row's FIRST probe of any kind is the prelude's `probe_ride`.
**PREDICTED, every row:** `RIDEPROBE … vehicle=none … him=<X>.500 201.000 <Z>.500 body_at=<X+2>.500 201.000 <Z>.500
body_yaw=-90.00 …`: his stand on a block's centre, the wolf **exactly 2.000 east** of him on the same z. **A row whose
first probe reads otherwise is VOID** (the failed-clause rule's void row). W = F + (2, 0, 0),
`GateRideableWolfRNumbersTest.theShippedBite_theClock_thePrelude`.

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

| rule | why it is not read here | held by |
|---|---|---|
| **The sweep DRAWN on his screen** (S1) | the hotbar is the client's | THE ONE ASK; `BiteSweepWiringTest` |
| **The sweep cannot block "Call the Wolf"** (S4) beyond RW5R's one recast | a refused cast is the client's own cooldown check | `BiteSweepWiringTest` (the cast path reads no item cooldown) |
| **The whistle's own group, at mint and healed at the bite** (S2) | no row mints two ways | `BiteSweepWiringTest`, `QuiverSweep`'s tests |
| **An off-hand click asks nothing and writes no line** (H1), driven | the `mount` driver raises the main hand only | `SummonRideTest` (no `hand` reason), `SummonRideWiringTest`; RW7R's named absence reads it under his real click |
| **The flight's other ends** (F1-F2): off a ledge, never off the ground, `TIME` | no row leaps off a ledge | `SummonLeapTest` |
| **W1's height band** and **its arc and reach edges** | no row stages a body above or below the band, or at an edge | `SummonBiteTest.w1a_…`, `w1b_…`, `w1c_…`; `w3_theDefectOnRecord_…` |
| **`vertical` is required** (W2) | the shipped wolf has it | `SummonLoaderBiteTest.w2_theBlockWithoutVerticalIsRefused_andANegativeOne` |
| **Every rule the first gate listed UNREAD that this stack did not touch** | by reference | `GATE-rideable-wolf.md`, *UNREAD HERE* (its `hand` row is H1's above) |

## THE CLOCK (READ)

The lines `GATE-rideable-wolf.md` *THE CLOCK* lists (`RIDE mount`, `RIDE input`, `RIDE dismount`, `DRIVE …`,
`RIDEPROBE …`, `SUMMON bite`, `SUMMON hit`, `SUMMON bite-refused`, `SUMMON leap`, `SUMMON leap-end`) are unchanged in
format by this stack (F3; W4). Two things changed what they carry:
- **`RIDE mount … result=refused:hand` no longer exists** (H1): an off-hand click writes no line.
- **`SUMMON leap-end … reason=landed`** is written only after the flight has left the ground (F1).

**THE NEW PROBE** (`ride/l-probes`, `SelfTestRide.sweepLine`, written by `SelfTestDrivers.probeBiteSweep`):
`BITESWEEP weapon=bone_whistle group=rpg:summon_bite_bone_whistle item=<i> clock=<c|none> cadence=40 body=<id|none>
vehicle=<id|none> tick=<t>`. `item` is `HumanEntity#getCooldown(Key)` on the whistle's bite group: READ on 26.3,
`ItemCooldowns.getRemainingCooldown`, `max(0, endTime − tickCount)`. `clock` is `SummonStore.biteRemaining` of his
summon, at the cadence the scenario gives (40, asserted equal to the shipped `attack_cadence_ticks`). It never judges.

**THE SWEEP'S PREDICTION, k ticks after the bite that started the clock: `item = clock = 40 − k`.** INFERRED, not READ
end to end: the bite sets the group's cooldown to the clock's 40 (`BiteSweep.show`, S1) on the scheduler phase, the probe
reads both on the scheduler phase, and `ItemCooldowns.tick` adds one to its count once per server tick (`Player.tick`,
called from `ServerPlayer.doTick`, READ). **The binding clause is `item = clock` at every probe while he rides; the
figure is the prediction.** A probe whose item and clock differ by a constant is reported as it read.

**HIS HURT LINE** (`SelfTestRun`'s `HURT before= after= …`) is predicted in no row.

## WHAT BEN TYPES

**Nothing, until "R0 PASSED".** Then he logs in, stands anywhere, and types ONE command:
**`/rpg selftest rideable-wolf-r`**. Its setup takes him to the pad.

He watches RW1R to RW5R. **At RW4R a gold line tells him to keep his hands off his mouse and keys** (in a saddle his client
sends his yaw every tick, H.a, and the driven ride steers by it).

**At RW7R a gold line asks for his hands** (SEAT PLACEHOLDER wording, the brief's): "Ride it yourself. Right-click your
wolf with an empty hand. Ride with W A S D. Switch to the Bone Whistle, left-click, and watch the whistle in your hotbar.
Press Space. Then press Shift to get off before the time ends." He has 1800 ticks (90 seconds).

At the very end he answers **ONE question** in chat, yes or no: **"After a bite, did the Bone Whistle in your hotbar show
the cooldown sweep?"** (1200 ticks to answer). Then `/stop`, and nothing else.

What the rows change, and what the run puts back: as `GATE-rideable-wolf.md` *WHAT BEN TYPES* (his class mage, RPG level 2,
max summons reset, the whistle at score 100; armour slots emptied; night, clear weather, difficulty normal; the run's
restore puts each back). No row builds a block.

**What appears on the pad:** his wolf, NoAI zombies, one NoAI cow, and NoAI wither skeletons at the Knell's scale. Not one
can move or hurt him.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #501 to #511, `ride/k-bite-level`, `ride/l-probes` and
   `ride/m-gate-r`, each EQUAL to what the seat diffed; CI green on each by its head commit (`gh run list --commit`).
   `git status --porcelain` prints nothing; `git rev-parse HEAD` equals `ride/m-gate-r`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
   named for the boot's date and `-pre-rideable-wolf-r`, with file and copy counts. Also:
   - his profile file's bytes and SHA-256;
   - his `.dat`'s `playerGameType` (**0**, SURVIVAL), read by the server jar's own `NbtIo` from a scratchpad copy;
   - `run\logs\latest.log` copied to the scratchpad, its `[Rpg] Build:` line quoted (R0e's reference: the previous boot,
     of `50fa5119`).
5. The world's saved difficulty, time and weather, before and after (as the first gate's step 5).
6. Config `dev-pack-on-join: true`; no `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed jar's
   mtime must be NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
9. R0 read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is read**;
   his first `joined the game` time beside it.
10. **Ben types `/rpg selftest rideable-wolf-r`, once.** He answers RW7R's one question in chat. Then `/stop`.
11. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile file and the world read again against the backup.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`; no line naming `26.1.2`.
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`; no line names `2.13.0`.
- **R0c:** `[Rpg] Build: <sha>`, `ride/m-gate-r`'s head, shortened, and the tree it was built from named in the report.
  Not `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** `powershell -File docs/gates/GATE-rideable-wolf-R-r0b.ps1` (a FORWARD-slash path) on the
  DEPLOYED jar. **PREDICTED: 10 `PRESENT`, 0 `ABSENT`; then 1 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`; 16 lines.** The
  absent needle's control is the third block's first line: `ConeShell` in `CastExecutor.class`. Each needle was read on
  this branch's local build by `unzip -p … | grep -c -a -F`: 1 for each PRESENT, 0 for `ConeShell` in `SummonBite.class`,
  3 in `CastExecutor.class`.
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and
  `Catalogue:` line, timestamps stripped and sorted, `diff`ed against the log of carried state 4 (the boot of
  `50fa5119`). **PREDICTED: NO LINE MOVES.** The one content file this stack changes since `50fa5119` is
  `bone_whistle_wolf.yml` (`git diff --name-status 50fa5119 HEAD -- paper/src/main/resources/content`: one `M`), by a key
  and comments; no file is added or removed. **If the reference log is not that boot's, say which build it was.**
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 806 scenarios across 91 gates […,
  rideable-wolf, rideable-wolf-r]`: 801 across 90 before it, plus this gate's 5 rows
  (`SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`).
- **R0g:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO.
- **R0h, NAMED ABSENCES, read before his join:** **0** `[Rpg]` lines at WARN or above; **0** stack traces naming our
  package; **0** each of `Refusing`, `Skipping`. **The WARN this stack could cause, READ:** a bite block without
  `vertical` is refused at load (W2, `SummonLoader`); the shipped wolf loads through the real loader
  (`SummonLoaderBiteTest.theShippedWolfLoadsExactlyThisTestsBite`), so 0.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `RIDE `, **0** `SUMMON ` and **0** `BITESWEEP ` lines.
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT ONLY** (the seat's ruling 1 on the first gate): every
  command of the table below fed to the console as written there, bracketed by `say PARSECHECK BEGIN` and
  `say PARSECHECK END`, with the CONTROL row. **PREDICTED, by COUNT:** 2 `[Server]` lines (`PARSECHECK BEGIN`,
  `PARSECHECK END`); **exactly 1 parse reply** in the log after `Done`, the control's (`Expected double`); the 6 `rpg`
  rows reply as refusals of the console, **0** of them a parse error. **New to any boot:** the two
  `execute align xz positioned …` forms of the prelude, the two `summon wither_skeleton` and their kills.
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (39), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-rideable-wolf-r.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 39 (33 vanilla, 6 `rpg`;
`GateRideableWolfRCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 39).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 2 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` |
| 3 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 4 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 5 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 6 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 7 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 8 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 9 | `kill @e[tag=a1,distance=..48]` | `execute if entity @s run kill @e[tag=a1,distance=..48]` |
| 10 | `kill @e[tag=a2,distance=..48]` | `execute if entity @s run kill @e[tag=a2,distance=..48]` |
| 11 | `kill @e[tag=b1,distance=..48]` | `execute if entity @s run kill @e[tag=b1,distance=..48]` |
| 12 | `kill @e[tag=c4,distance=..48]` | `execute if entity @s run kill @e[tag=c4,distance=..48]` |
| 13 | `kill @e[tag=r7t,distance=..48]` | `execute if entity @s run kill @e[tag=r7t,distance=..48]` |
| 14 | `kill @e[tag=r7z,distance=..48]` | `execute if entity @s run kill @e[tag=r7z,distance=..48]` |
| 15 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 16 | `kill @e[tag=t1,distance=..48]` | `execute if entity @s run kill @e[tag=t1,distance=..48]` |
| 17 | `kill @e[tag=w1,distance=..48]` | `execute if entity @s run kill @e[tag=w1,distance=..48]` |
| 18 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 19 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 20 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 21 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 22 | `rotate @s -90 0` | `execute if entity @s run rotate @s -90 0` |
| 23 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 24 | `rpg give bone_whistle` | `rpg give bone_whistle`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 25 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 27 | `rpg maxsummons reset` | `rpg maxsummons reset`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 28 | `rpg playerxp set @s 2 levels` | `rpg playerxp set @s 2 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 29 | `summon cow ~4.5 ~ ~-0.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["w1","selftest"]}` | `execute if entity @s run summon cow ~4.5 ~ ~-0.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["w1","selftest"]}` |
| 30 | `summon wither_skeleton ~3.2 ~ ~-1.2 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["t1","selftest"],attributes:[{id:"minecraft:scale",base:1.6},{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon wither_skeleton ~3.2 ~ ~-1.2 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["t1","selftest"],attributes:[{id:"minecraft:scale",base:1.6},{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 31 | `summon wither_skeleton ~8 ~ ~3 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["r7t","selftest"],attributes:[{id:"minecraft:scale",base:1.6},{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon wither_skeleton ~8 ~ ~3 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["r7t","selftest"],attributes:[{id:"minecraft:scale",base:1.6},{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 32 | `summon zombie ~3.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 33 | `summon zombie ~3.5 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3.5 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 34 | `summon zombie ~4.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~4.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 35 | `summon zombie ~8 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r7z","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~8 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r7z","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 36 | `summon zombie ~9 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~9 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 37 | `time set 18000` | `execute if entity @s run time set 18000` |
| 38 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 39 | `weather clear` | `execute if entity @s run weather clear` |

<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

**Frame:** F is his feet at each row's stand, the pad's `/rpg selftest` stand, centred on its block by the prelude, at
y 201 (`FLOOR_Y` 200 + 1). x is east and z is south. **W = F + (2, 0, 0)**, the prelude's wolf. The preflighted box is
`-2 -12 24 12`: x −2..24, z −12..12 from F. The pad's interior is x −2..45, z −13..13. Distances are LEVEL, feet to feet
(W1). Every figure: `GateRideableWolfRNumbersTest`.

| what | where, from F | in the preflight box and the pad | source |
|---|---|---|---|
| his stand, every row | (0, 0) | yes | the prelude |
| the wolf's place, W | (2, 0) | yes | the prelude; `theShippedBite_theClock_thePrelude` |
| a1, RW1R | (3.5, 0): 1.500 from W | yes | `rw1r_oneBiteThreeBodies_t1IsW1s_theWithdrawnConeMissesIt` |
| t1, RW1R, a NoAI wither skeleton at scale 1.6 | (3.2, −1.2): 1.697 from W, 45 degrees north of the facing | yes | same |
| a2, RW1R | (3.5, 1): 1.803 from W | yes | same |
| w1, RW1R, A1's NoAI cow (spared, never hit) | (4.5, −0.5): 2.550 from W | yes | same |
| RW1R's bite (ACTS: 23 to each body bitten; reach 3.0 and arc 120 on the level, vertical 1.0, from W) | x ≤ 5.0, \|z\| ≤ 3.0 | yes | same |
| b1, RW2R | (9, 0): 7.000 from W | yes | `rw2r_theLeapAtExactly7_travel5Point5_14Ticks` |
| RW2R's leap end at its farthest (W + 15 × 0.3929) | x ≤ 7.89 | yes | same |
| c4, RW4R | (4.5, 0): 2.500 from W | yes | `rw4r_theClick_theRefusal_theLeap_theThirdClick_theShift` |
| RW4R's saddle bites (ACTS, from the wolf along yaw −90) | x ≤ 5.0 before the leap; x ≤ 12.5 after it | yes | same |
| RW4R's saddle leap at its farthest (W + 15 × 0.5 + 0.48) | x ≤ 9.98 | yes | same (`< 24`) |
| RW5R's bite (ACTS, from W along yaw −90; nothing staged in it) | x ≤ 5.0, \|z\| ≤ 3.0 | yes | `rw5r_theRecastUnderASweep_400Apart_withinTheClock` |
| RW5R's new wolf | the old wolf's feet, y 201.00 | yes | same |
| r7z, RW7R, a NoAI zombie | (8, −3) | yes | `rw7r_theWindowIs1800_twoBodiesToBite_insideTheRim` |
| r7t, RW7R, a NoAI wither skeleton at scale 1.6 | (8, 3) | yes | same |
| **RW7R, his own ride** | wherever he steers it, inside the pad's interior | **bounded by the PAD'S BARRIER RIM**, as the first gate ruled (amendment 1, A2): step 1.000 + apex 1.709 < 4; the preflight does not cover the interior outside its box for this row | same |

## SAFETY — THE SUM THAT PRICES DAMAGE TO BEN: 0.000, EVERY TERM EXECUTED

**No step deals damage to anything.** This gate sends NO `damage` command, no `kill @s` and no `rpg damage`
(`GateRideableWolfRCommandTest.safety_noDamageAtAll_everyMobNoAI_oneAskAtTheEnd`). Every mob is NoAI and tagged: five
zombies (a1, a2, b1, c4, r7z), one cow (w1) and two wither skeletons at scale 1.6 (t1, r7t). A NoAI wither skeleton
neither moves nor attacks, so its wither effect never reaches him. His wolf's bite never harms him:
`MobHostility.harms(SUMMON, PLAYER, …)` is `false`, executed.

**His falls** are the only terms, each EXECUTED by the shipped `SummonLeap.fallDamage` in
`GateRideableWolfRNumbersTest.safety_everyFallIs0_theSumIs0` (gravity 0.08, READ):

| term | height | damage |
|---|---|---|
| RW4R's leap, ridden: its apex | 1.709 | **0** |
| RW4R, RW5R: off a wolf on the floor, his seat (0.81875 × 1.6, READ) | 1.310 | **0** |
| the worst READ bound: off at the leap's apex | 3.019 | **0** |
| control: a four-block fall | 4.000 | 1 |

**THE SUM: 0.000.** **S-3:** no dealer on the pad is aimed at him at any score; the four vanilla hostile types are killed
in the setup, and spawning is off. **No row predicts a `HURT` line; one in RW1R to RW5R is a finding.** RW7R is his own
hands; the same holds unless he rides off something high.

### RW1R — ON ITS OWN, ONE BITE, THREE BODIES (W1; A1). AUTO, SURVIVAL

**Staging:** the prelude; a1, a2 and the cow w1 as RW1 staged them; **t1**, a NoAI wither skeleton with `scale` 1.6 (the
Knell's) and max health 200, at (3.2, −1.2). His order on a1: `aim: a1`, then `reload` (the whistle's left click,
`direct()`).

**Lines, from the order (R) to the read at R + 60** (`SummonBites.bite`, `SummonTrace`):
- `BODY tag=t1 <id> type=wither_skeleton … scale=1.600 height=3.840 …` (`probe_body`, before the order): t1 is at the
  Knell's scale as the server holds it (2.4f × 1.6f, READ, section K).
- `SUMMON target … why=directed … reason=acquired:directed tick=`.
- **`SUMMON bite <identity> ridden=false yaw=-90.00 hits=3 tick=<B>`**, B ≥ R + 1 (a1 is in the goal's reach at once).
- At tick B, three `SUMMON hit … authored=23.000 score=100 sent=23.000 crit=none class=0 level=0 element=kinetic` lines,
  **nearest first by LEVEL distance: `victim=<a1>` (1.500), `victim=<t1>` (1.697), `victim=<a2>` (1.803)**.
- **NAMED ABSENCE (A1): no `SUMMON hit` line whose `victim=` is w1**, in either bite of the window.
- The next `SUMMON bite`, if any, at B + 40 or later; at most two in the window (`2 + 2 × 40 > 60`), each `hits=3`.
- **Executed:** `rw1r_oneBiteThreeBodies_t1IsW1s_theWithdrawnConeMissesIt`, at zombie sight heights 0.01, 1.74 and 1.95,
  t1 at the Knell's eye (3.360): W1 bites a1, t1, a2 and spares the cow.
- **What it reads if W1 is deleted** (the withdrawn `ConeShell` rule, executed in the same test): **`hits=2`, and no
  `SUMMON hit` on t1**. Without A1: a hit on w1.

### RW2R — ON ITS OWN, A LEAP TO CLOSE IN, b1 EXACTLY 7.000 AWAY (F1; ruling 3's finding). AUTO, SURVIVAL

**Staging:** the prelude; b1 at (9, 0), NoAI: **7.000 from W** now that he and the wolf are both on block centres. His
order on b1.

**Lines:**
- `SUMMON target … reason=acquired:directed`.
- `SUMMON leap <identity at W> ridden=false yaw=-90.00 travel=5.500 ticks=14 speed=0.3929 tick=<L>`.
- `SUMMON leap-end <identity> travelled=<t> reason=landed tick=<E>`, **t ∈ [5.107, 5.893]** (14 ∓ 1 ticks × 0.3929; a
  tick either way, CC'S CALL as in the first gate).
- Then a `SUMMON bite … ridden=false … hits=1` and its hit of 23 on b1.
- **Executed:** `rw2r_theLeapAtExactly7_travel5Point5_14Ticks`.
- **Deleted:** with no autonomous leap, no `SUMMON leap` line. With the prelude's old order, his stand off-centre, the
  travel reads short again (5.418 on `50fa5119`).

### RW4R — DRIVEN, THE SADDLE'S BITE AND ITS SWEEP, ITS REFUSAL, THE LEAP, SHIFT (F1, S1, S3; amendment 2's ruling 1). AUTO, SURVIVAL

**Staging:** the prelude; c4 at (4.5, 0), NoAI; his hand emptied, the hands-off TELL, `tp @s ~ ~ ~ -90 0`, one tick,
`mount`; the whistle in his hand in the saddle. Then, with `rotate @s -90 0` one tick before each press: a click (C); a
second at C + 21; c4 killed; Space at C + 29, released at C + 31; a third click at C + 62; Shift at C + 65. **P1's
own-attack clause and its control are DELETED** (amendment 2, ruling 1).

**Lines, by named fields** (k = ticks after C; `GateRideableWolfRNumbersTest.rw4r_theClick_theRefusal_theLeap_theThirdClick_theShift`):
- **The mount:** `DRIVE mount … cancelled=true vehicle=<wolf>`; `RIDE mount … result=mounted`; `RIDEPROBE … vehicle=<wolf>
  … step=1.000`.
- **C:** `SUMMON bite <identity> ridden=true yaw=-90.00 hits=1 tick=<C>`, then `SUMMON hit … victim=<c4> … sent=23.000 …
  element=kinetic`. No `SUMMON target … why=directed`.
- **k = 2:** `BITESWEEP … item=38 clock=38 cadence=40 body=<wolf> vehicle=<wolf>`.
- **k = 21:** `SUMMON bite-refused <identity> remaining=19 tick=<C+21>`.
- **k = 23:** `BITESWEEP … item=17 clock=17 …`: **unchanged by the refusal** (item = clock; a refused click shows
  nothing new, S1).
- **Space, k = 29:** `RIDE input … jump=true`; `SUMMON leap <identity> ridden=true yaw=-90.00 travel=7.000 ticks=14
  speed=0.5000 tick=<C+29>`; `SUMMON leap-end … travelled=<t> reason=landed`, **t ∈ [6.500, 7.500]** (F1: it leaves the
  ground before it may land; on `50fa5119` it read 0.000 on the launch tick).
- **Still aboard:** the RIDEPROBE at k = 61 shows `vehicle=<wolf>`.
- **k = 62:** `SUMMON bite … ridden=true … hits=0` (c4 is gone; the clock ran out at k = 40).
- **k = 65:** `BITESWEEP … item=37 clock=37 …`.
- **Shift, k = 65:** `DRIVE sneak on=true read=true`; `RIDE dismount rider=<him> body=<wolf> reason=sneak tick=`.
- **k = 69:** `RIDEPROBE … vehicle=none`; **`BITESWEEP … item=0 clock=33 … vehicle=none`**: S3 cleared the sweep at the
  dismount while the bite's clock still runs (CC'S CALL: the third click is what makes the clear distinguishable from the
  clock running out).
- **NO `HURT` line.**
- **Deleted:** without S1 every BITESWEEP reads `item=0`; without S3's clear the last reads `item=33`;
  without F1 the leap-end reads `travelled=0.000` on the launch tick.

### RW5R — DRIVEN, THE RECAST UNDER A SWEEP (S4). AUTO, SURVIVAL

**Staging:** the prelude; mounted as in RW4R, with the whistle in his hand. **The whistle's own cooldown (400) is waited
out IN the saddle** (its two `use` steps are 400 ticks apart, executed). Then a click (R, nothing ahead), and the
right-click recast at R + 15, inside the bite's clock (25 left).

**Lines:**
- `SUMMON bite … ridden=true yaw=-90.00 hits=0 tick=<R>`.
- `BITESWEEP … item=36 clock=36 …` at R + 4, and `item=26 clock=26` at R + 14: the sweep is running at the recast.
- **At R + 15, in no bound order among them:** `RIDE dismount … reason=replace`; `SUMMON removed <where> cause=replace`;
  `SUMMON spawn <identity at=<x> 201.00 <z>> summon=bone_whistle_wolf score=100 health=160.000 damage=23.000`: **the sweep
  did not block "Call the Wolf"**, and the new body is on the pad's floor.
- **At R + 20:** `RIDEPROBE … vehicle=none`; one summon of his (`probe_summon 8`); `BITESWEEP … item=0 clock=0
  body=<the NEW wolf> vehicle=none` (the eject cleared the sweep; the new body has never bitten).
- **Executed:** `rw5r_theRecastUnderASweep_400Apart_withinTheClock`.
- **Deleted:** if the sweep blocked the cast, no `SUMMON spawn` line, and the last BITESWEEP names the OLD body.

### RW7R — REAL HANDS (the seat's per-gate exception). BEN, SURVIVAL

**Staging:** the prelude; r7z, a NoAI zombie, at (8, −3), and r7t, a NoAI wither skeleton at scale 1.6, at (8, 3); his
held slot emptied (`HELDID slot=1 item=empty`, the whistle left in slot 0 beside it); the TELL; a window of **1800
ticks** (executed: nothing driven inside it). After it, a driven Shift makes sure he is off, a RIDEPROBE, the kills, and
THE ONE ASK.

**Binds, each read AT LEAST ONCE inside the window. A clause he did not reach is NOT READ, never a failure:**
- `RIDE mount … result=mounted` (his real right click: the ONLY witness of `PlayerInteractAtEntityEvent`);
- `RIDE input … forward=true`;
- `SUMMON bite … ridden=true`;
- `SUMMON leap … ridden=true`, whose `SUMMON leap-end` reads **`travelled=` above 0.000**. The executed floor of the bind
  is 0.000 exclusive: his own ride may meet a body or a wall. For an unobstructed level leap the executed band is
  [6.500, 7.500] (RW4R's), reported beside the reading, not bound;
- `RIDE dismount … reason=sneak` **from his own Shift**, inside the window.

**NAMED ABSENCE (H1): no `RIDE mount` line with `result=refused:hand`** in the window. Any other `RIDE mount …
result=refused:<reason>` is reported as it read.

**The last RIDEPROBE:** `vehicle=none`.

## THE ONE ASK — the last step of RW7R

**"After a bite, did the Bone Whistle in your hotbar show the cooldown sweep?"** Yes or no, in chat, within 1200 ticks.
It is his alone: the sweep is drawn by his client.

## SEAT PLACEHOLDERS AND CC'S CALLS IN THIS GATE

Each is the seat's or CC's, dated 2026-12-08, never Ben's:

- **The RW7R TELL** and **`vertical: 1.0`**: SEAT PLACEHOLDERS (the brief; amendment 2, W2).
- **The RW4R TELL text:** CC's wording.
- **The tolerances, a tick either way** (RW2R, RW4R): CC'S CALL, as the first gate. The alternative is an exact figure.
- **t1 at (3.2, −1.2)** (RW1R): CC'S CALL. The amendment asks for a body close beside W and off the facing, where the
  withdrawn cone misses it and W1 bites it, with no two level distances equal: 1.697 at 45 degrees does all three
  (executed). The alternative, (3, −1) at 1.414, puts t1 first in the order; this places it between a1 and a2, so the
  order clause reads the LEVEL sort and not only "nearest".
- **The third click in RW4R:** CC'S CALL, so that the probe after Shift separates S3's clear (item 0) from the clock's own
  end (clock 33). The alternative, the brief's literal "the probe reads 0" after the first clock ran out, reads 0 with or
  without S3.
- **The cadence is the probe's argument** (`ride/l-probes`): no summon registry reaches the selftest; the numbers test
  asserts it is the shipped 40. The alternative is a store accessor in core.
- **The item figure `40 − k` is INFERRED** (THE CLOCK); `item = clock` is the binding clause.
- **RW7R's held slot:** `hold: empty` takes the first empty hotbar slot, slot 1, beside the whistle in slot 0. The brief's
  "the whistle in the next slot" reads as adjacent; the alternative, the whistle in slot 1, needs a driver that places an
  item in a chosen slot, which does not exist.
- **RW7R's driven Shift after the window:** it ensures he is off before the ask.
- **RW5R's bite has nothing ahead** (`hits=0`): the sweep is what the row reads, not a hit.
