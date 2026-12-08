# GATE — THE RIDEABLE BONE WHISTLE WOLF: ITS BITE AND LEAP ON ITS OWN, HIS RIDE DRIVEN, THEN HIS OWN HANDS (2026-12-08)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one
gate of the seat's build brief of 2026-12-08 ("THE RIDEABLE BONE WHISTLE WOLF AND ITS REWORK"). **Every prediction below
was written before any boot.** No boot without the seat's approval from origin and Ben's own "ready". The scenario is
`paper/src/main/resources/selftest/GATE-rideable-wolf.yml`. Two tests hold it:
- `GateRideableWolfCommandTest`: the queue, the lint, SAFETY's shape, the press rule, no teleport in a saddle, and the
  parse table.
- `GateRideableWolfNumbersTest`: every BINDING number, EXECUTED on the SHIPPED content (the real summon, weapon and visual
  loaders) and on the scenario's OWN waits and offsets, summed and parsed from the file, never typed.

**No frozen gate and no old scenario is edited.**

**AMENDED 2026-12-08 by the seat's amendment 1, before any approval or boot (so edited, not noted):** A1, the bite spares a
passive body it was not aimed at (RW1's cow w1, and its named absence); A2, RW7's ride is bounded by the pad's barrier rim.

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** Each row names its writers.

**GAME MODE: SURVIVAL, every row.**
- RW1 to RW6 are AUTO: driven, a reading of the server, never of the client.
- RW7 is Ben's own hands, the seat's per-gate exception.
- **ONE ASK**, the last step of RW7.
- **NO ROW WOUNDS HIM** (SAFETY: 0.000, every term executed).

**THE STACK**, each PR on the one below, on #502 `ride/a-reads` `7608b39d` (the reads; docs only), on `origin/master`
`8e1ee981` and the notes PR #501's `116e05fc`:
- **#504 `ride/c-bite`** (Ride PR 2): FULL, reasons 1 and 5. It touches `core/**/summon/**` and `paper/**/summon/**`, and
  is the first use of a summon `bite:` loader key.
- **#505 `ride/d-leap`** (Ride PR 3): FULL, reasons 1 and 5. It touches `core/**/summon/**`, `core/**/mob/**` and
  `paper/**/summon/**`, and is the first `leap:` key.
- **#506 `ride/e-ride`** (Ride PR 4): FULL, reasons 1 and 5. It touches `core/**/summon/**`, `paper/**/summon/**` and
  `RpgListeners.java`, and is the first `ride:` key and the first mount of a player on a summon.
- This branch, **`ride/g-gate`**: LIGHT. This document, its R0b script, its scenario and index line, two tests, and the
  four shared tests' counts.

**LIGHT PRs, listed and not rowed:** #503 `ride/b-wolf-numbers` (Ride PR 1, N1-N5); #507 `ride/f-drivers` (Ride PR 5,
D1-D2).

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

| rule | why it is not read here | held by |
|---|---|---|
| **A second player cannot mount his wolf** (R2, `refused:owner`) | it needs a second player | `SummonRideTest.theMountIsRefusedByTheFirstFailingCheck_inTheBriefsOrder` |
| **Every other R2 refusal**: `hand` (an off-hand click), `hand-full`, `sneaking`, `riding` (on another vehicle), `occupied` (another body aboard), `dead`, `leaping` (mid-flight), `server` (vanilla refused the passenger) | each needs another body, another player, a second hand's packet, or a state no driver stages without a hollow row | `SummonRideTest.theMountIsRefusedByTheFirstFailingCheck_inTheBriefsOrder` (every reason, in the brief's order); `SummonRideWiringTest.theClickIsCancelledFirst_thenOfferedToTheMount_andTheMountStartsTheRideInTheBriefsOrder` (`refused:server` undoes the store) |
| **His quit while riding** (R12, `reason=quit`) | it needs his quit mid-run | `SummonRideTest.ourEjectsReasonIsTakenOnce_andAVanillaDismountIsSneakOrOther`, `SummonRideWiringTest.everyRemovalOfOursEjectsHimFirst_andARecastFromTheSaddleIsBornAtTheOldFeet` |
| **Every other removal ejects him first** (`removed`: world change, owner death, `/kill`, a stop) | one of ours is read (RW5 `replace`, RW6 `death`); the rest share `SummonRemovals.discard` | `SummonRideWiringTest.everyRemovalOfOursEjectsHimFirst_andARecastFromTheSaddleIsBornAtTheOldFeet` |
| **A saddle jump refused for `flying` or `airborne`** | no row jumps in a flight or off the ground | `SummonRideTest`, `SummonLeapTest` (the refusal order) |
| **The steering's left, right and backward** | RW3 drives forward only; RW7 is his | `SummonRideTest.theSteeringGoesWhereHeLooks_atTheRideSpeedOverTwenty`, `oppositeKeysAndNoKeysGiveZero` |
| **The step modifier is transient, never saved** | no restart | `SummonRideWiringTest.theStepIsATransientModifierOn_atTheMount_offAtTheDismount` |
| **The whistle's left-click line in the saddle** (R17's lore) | a tooltip is the client's | `SummonRideWiringTest.theWhistlesLeftClickSaysWhatItDoesInTheSaddle`, `GoldenLoreTest` |

## A FINDING PREDICTED BEFORE THE BOOT: THE `mount` DRIVER IS NOT THE EVENT A REAL CLICK RAISES

The brief's D1 names a synthetic `PlayerInteractEntityEvent`, and PR 5 built that. READ (the reads account, H.g): on 26.3
a real right click on an entity raises ONE `PlayerInteractAtEntityEvent`. That event shares the parent's handler list,
so `RpgListeners.onSummonInteract` takes both. **The driven mounts (RW3 to RW6) therefore witness the listener and the
mount path, never the click's own event.** RW7's mount is Ben's real click, and it is the only witness of that.
Recorded for the seat, not changed.

## THE CLOCK (READ)

**The ride's lines** are written by `SummonRides`, through `SummonTrace`:
- `RIDE mount rider=<him> body=<wolf> summon=bone_whistle_wolf result=<mounted|refused:<reason>> tick=<t>`, one per
  click. Then `SummonRides.mount` logs it last, after `addPassenger`, the store, the steps and the notice.
- `RIDE input rider= body= forward= backward= left= right= jump= tick=`, one per key change while he rides, **under
  `/rpg mobtrace` only**. The setup's `trace: on` turns that switch on.
- `RIDE dismount rider= body= reason=<sneak|death|replace|removed|quit|other> tick=`, from the ONE `EntityDismountEvent`
  listener (MONITOR). Our own ejects carry their reason. A vanilla dismount reads `sneak` when he is sneaking, else
  `other`.

**The selftest's own lines** are PR 5's (`SelfTestRide`):
- `DRIVE mount weapon=bone_whistle body=<wolf> cancelled=<b> vehicle=<id|none> tick=<t>`, read back AFTER the event;
- `DRIVE ride_input forward= backward= left= right= jump= tick=`;
- `DRIVE sneak on= read= tick=`;
- `RIDEPROBE weapon= body= vehicle= passengers=[…] him=x y z body_at=x y z body_yaw= step= on_ground= tick=`.

**The bite** (`SummonBites.bite`, on the wolf's own thread):
- first one `SUMMON bite <identity> ridden=<b> yaw=<deg> hits=<n> tick=<t>`;
- then one `SUMMON hit <identity> victim=<id> authored=23.000 score=100 sent=23.000 crit=none class=0 level=0
  element=kinetic tick=<t>` per body bitten, nearest first.

On its own, the goal bites on the first tick its held target is within its reach (2.0, centre to centre) and the ONE
bite clock reads 0. That clock is 40 ticks, the wolf's `attack_cadence_ticks`. In the saddle, his left click bites, or
writes `SUMMON bite-refused <identity> remaining=<r> tick=<t>`.

**The leap** (`SummonLeaps.launch`):
- `SUMMON leap <identity at the launch point> ridden=<b> yaw=<deg> travel=<blocks> ticks=<n> speed=<b/t> tick=<t>`;
- then, from an every-tick task on the wolf's entity scheduler, `SUMMON leap-end <identity at the end> travelled=<blocks>
  reason=<landed|time|removed> tick=<t>`.

**The notice's hold** (`SummonRides.notice`, `ActionBarHolds`, `StatsBarSystem`): at the mount, his action bar is held
for `notice_ticks` 60, traced when `/rpg mobtrace` is on. Its end is logged by the first stats beat (every 10 ticks) at
or after `until`: `HUD hold-end player=BaronVonYeetus reason=ride start=<M> until=<M+60> tick=<t>`, with
`M+60 ≤ t ≤ M+69`.

**HIS HURT LINE** is `SelfTestRun`'s, written for every change of his health store during a run
(`HURT before= after= defense= dealer= dealerType=`). **No row predicts one.**

## WHAT BEN TYPES

**Nothing, until "R0 PASSED".** Then he logs in, stands anywhere, and types ONE command:
**`/rpg selftest rideable-wolf`**. Its setup takes him to the pad.

He watches RW1 to RW6. **At RW3 a gold line tells him to keep his hands off his mouse and keys.** In a saddle his client
sends his yaw every tick (H.a), and the driven ride steers by it.

**At RW7 a gold line asks for his hands:** "Now ride it yourself. Right-click your wolf with an empty hand. Ride with W A S
D. Switch to the Bone Whistle and left-click. Press Space. Press Shift. You have two minutes."

At the very end he answers **ONE question** in chat, yes or no: **"Was riding the wolf smooth enough to keep as it is?"**
(1200 ticks to answer). Then `/stop`, and nothing else.

What the rows change, and what the run puts back:
- The rows set his class (mage), his RPG level (2), his max summons (reset to 1) and the gear score of the whistle they
  give (100).
- The setup empties his armour slots and sets night, clear weather and difficulty normal.
- The run's restore puts back his inventory, class, level, summons cap, accessories, time of day, weather and
  difficulty.
- RW3's step of stone is a saved block, put back at the next row's start.

**What appears on the pad:** his wolf, and NoAI zombies. Not one zombie can move or hurt him.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #501, #502 to #507 and `ride/g-gate`, each EQUAL to what the
   seat diffed; CI green on each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing;
   `git rev-parse HEAD` equals `ride/g-gate`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
   named for the boot's date and `-pre-rideable-wolf`, with file and copy counts. Also:
   - his profile file's bytes and SHA-256;
   - his `.dat`'s `playerGameType` (**0**, SURVIVAL), read by the server jar's own `NbtIo` from a scratchpad copy;
   - `run\logs\latest.log` copied to the scratchpad, its `[Rpg] Build:` line quoted (R0e's reference).
5. The world's saved difficulty, time and weather (`level.dat`; the dimension's
   `world/dimensions/minecraft/overworld/data/minecraft/world_clocks.dat`; `weather.dat`), before and after.
6. Config `dev-pack-on-join: true`; no `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed jar's
   mtime must be NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
9. R0 read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is read**;
   his first `joined the game` time beside it.
10. **Ben types `/rpg selftest rideable-wolf`, once.** He answers RW7's one question in chat. Then `/stop`, and nothing else.
11. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile file and the world read again against the backup.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`; no line naming `26.1.2`.
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`; no line names `2.13.0`.
- **R0c:** `[Rpg] Build: <sha>`, `ride/g-gate`'s head, shortened, and the tree it was built from named in the report.
  Not `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** `powershell -File docs/gates/GATE-rideable-wolf-r0b.ps1` (a FORWARD-slash path) on the
  DEPLOYED jar. **PREDICTED: 16 `PRESENT`, 0 `ABSENT`; then 3 `ABSENT`, 0 `PRESENT`; then 2 `PRESENT`; 23 lines.**
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and
  `Catalogue:` line, timestamps stripped and sorted, `diff`ed against the log of carried state 4. **PREDICTED: EXACTLY ONE
  LINE MOVES.** In the `Loaded 13 abilities, …` line, **`64 visuals` → `66 visuals`** (+ `bone_whistle_bite`,
  `bone_whistle_leap`; `GateRideableWolfNumbersTest.r0_theVisualsAre66_twoMoreThanMaster`); every other count on it is
  unchanged. `Loaded 3 summon(s)` is unchanged (the wolf is reworked, not added). **If the reference log is not the build
  of `8e1ee981`'s content, say which build it was; the prediction is the move this stack makes, against that.**
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 801 scenarios across 90 gates […,
  player-quiver-r, rideable-wolf]`: 794 across 89 before it, plus this gate's 7 rows
  (`SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`).
- **R0g:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO.
- **R0h, NAMED ABSENCES, read before his join:**
  - **0** `[Rpg]` lines at WARN or above;
  - **0** stack traces naming our package;
  - **0** each of `Refusing`, `Skipping`.
  - **The WARN this stack could cause, READ:** a malformed summon file is skipped at load (`SummonLoader`'s refusals, e.g.
    `'ride.<k>' is missing or not a number; it has no default`). The shipped wolf loads through the real loader
    (`SummonLoaderRideTest.theShippedWolfsRide_throughTheRealLoader_isPointThreeFiveATick`), so 0.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `RIDE ` lines and **0** `SUMMON ` lines (each is written for a player's summon, READ).
- **R0k, THE PARSE CHECK** (booting.md step 5a): every command of the table below, fed to the console as written there,
  bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row. **PREDICTED, by COUNT:**
  - both `[Server]` lines;
  - **exactly ONE parse reply after `Done`, the control's** (`Expected double`);
  - the `rpg` rows reply as refusals of the console, and are not parse errors.
  - **New to any boot: `rotate @s -90 0`** (first sent by this gate), the step of fill, the wolf's tp, and the wolf's
    damage.
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (39), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-rideable-wolf.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 39 (33 vanilla, 6 `rpg`;
`GateRideableWolfCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 39).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=k6,limit=1]` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=k6,limit=1]` |
| 2 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 3 | `fill ~5 ~ ~-2 ~13 ~ ~2 minecraft:stone` | `execute if entity @s run fill ~5 ~ ~-2 ~13 ~ ~2 minecraft:stone` |
| 4 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 5 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 6 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 7 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 8 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 9 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 10 | `kill @e[tag=a1,distance=..48]` | `execute if entity @s run kill @e[tag=a1,distance=..48]` |
| 11 | `kill @e[tag=a2,distance=..48]` | `execute if entity @s run kill @e[tag=a2,distance=..48]` |
| 12 | `kill @e[tag=b1,distance=..48]` | `execute if entity @s run kill @e[tag=b1,distance=..48]` |
| 13 | `kill @e[tag=c4,distance=..48]` | `execute if entity @s run kill @e[tag=c4,distance=..48]` |
| 14 | `kill @e[tag=k6,distance=..48]` | `execute if entity @s run kill @e[tag=k6,distance=..48]` |
| 15 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 16 | `kill @e[tag=w1,distance=..48]` | `execute if entity @s run kill @e[tag=w1,distance=..48]` |
| 17 | `kill @e[tag=y3,distance=..48]` | `execute if entity @s run kill @e[tag=y3,distance=..48]` |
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
| 30 | `summon zombie ~0 ~ ~8 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["y3","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~0 ~ ~8 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["y3","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 31 | `summon zombie ~3.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 32 | `summon zombie ~3.5 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3.5 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 33 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k6","selftest"],attributes:[{id:"minecraft:attack_damage",base:80.0}]}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k6","selftest"],attributes:[{id:"minecraft:attack_damage",base:80.0}]}` |
| 34 | `summon zombie ~4.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~4.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 35 | `summon zombie ~9 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~9 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 36 | `time set 18000` | `execute if entity @s run time set 18000` |
| 37 | `tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~2 ~ ~0 -90 0` | `execute if entity @s run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~2 ~ ~0 -90 0` |
| 38 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 39 | `weather clear` | `execute if entity @s run weather clear` |
<!-- PARSE-TABLE-END -->

**PREDICTED for R0k:** both `[Server]` lines; between them, exactly ONE parse reply, the CONTROL's (`Expected double`). The
six `rpg` rows each reply as a refusal of the console, never a parse error. Each vanilla row parses, and nothing runs
because `@s` is no entity from the console.

## THE COORDINATE TABLE

**Frame:** F is his feet at each row's stand, the pad's `/rpg selftest` stand, centred on its block, at y 201
(`FLOOR_Y` 200 + 1). x is east and z is south. **W = F + (2, 0, 0)** is where each row's wolf is put
(`tp @e[type=minecraft:wolf,…] ~2 ~ ~0 -90 0`). The preflighted box is `-2 -12 24 12`: x −2..24, z −12..12 from F. The
pad's interior is x −2..45, z −13..13.

| what | where, from F | in the preflight box and the pad | source |
|---|---|---|---|
| his stand, every row | (0, 0) | yes | the prelude |
| the wolf's place, W | (2, 0) | yes | the prelude's wolf tp |
| a1, RW1 | (3.5, 0) | yes | its summon |
| a2, RW1 | (3.5, 1) | yes | its summon |
| w1, RW1, A1's NoAI cow (READS only: spared by the bite, never hit) | (4.5, -0.5): 2.550 from W (a1 1.500, a2 1.803) | yes | its summon; `rw1_oneBiteTwoBodies_a1First_theZombiesOutliveTwo` |
| RW1's bite reach (ACTS: 23 to each body in the cone; reach 3.0, arc 120, from W) | x ≤ 5.0, \|z\| ≤ 3.0 | yes | `rw1_oneBiteTwoBodies_a1First_theZombiesOutliveTwo` |
| b1, RW2 | (9, 0) | yes | its summon |
| RW2's leap end at its farthest (W + 15 × 0.3929) | x ≤ 7.89 | yes | `rw2_theLeapAt7_travel5Point5_14Ticks_thenTheBite` |
| RW3's step of stone (saved, put back at the next row's start) | x 5..13, z −2..2, at his feet's level | yes | `save_blocks: "5 0 -2 13 0 2"` and its `fill` |
| y3, RW3 (READS only: a target in the trigger radius) | (0, 8) | yes | its summon |
| RW3's ride at its farthest (W + 21 × 0.35, + the wolf's half-width 0.48) | x ≤ 9.83 | yes | `rw3_theRideEast_theStep_theNotice_theYield` |
| c4, RW4 | (4.5, 0) | yes | its summon |
| RW4's saddle bite's reach (ACTS, from W along yaw −90) | x ≤ 5.0, \|z\| ≤ 3.0 | yes | `rw4_theSaddleBite_itsRefusal_theSaddleLeap` |
| RW4's saddle leap at its farthest (W + 15 × 0.5 + 0.48) | x ≤ 9.98 | yes | `rw4_theSaddleBite_itsRefusal_theSaddleLeap` (`< 24`) |
| RW5's new wolf | the old wolf's feet, y 201.00 | yes | `rw5_theRecastWaitsOutTheWhistle_andIsBornOnTheFloor` |
| k6, RW6 | (4, 3) | yes | its summon |
| RW6's one hit (ACTS: on the nearest wolf within 8 of him, by type) | his own wolf, at W | yes | `WOLF_WOUND`, `GateRideableWolfCommandTest` |
| **RW7, his own ride** | wherever he steers it, inside the pad's interior x −2..45, z −13..13 | **bounded by the PAD'S BARRIER RIM** (`SelfTestPadShape`, the rim from dy 0 to `RIM_HEIGHT` 4), not by the preflight box; **the preflight does not cover the interior outside its box for this row** (the seat's ruling, amendment 1, A2). No fence is built. Executed: step_height 1.000 + the leap's apex 1.709 = 2.709 < 4 | `rw7_hisRideIsBoundedByThePadsRim` |

## SAFETY — THE SUM THAT PRICES DAMAGE TO BEN: 0.000, EVERY TERM EXECUTED

**No step deals him damage.** No `damage` command names him, and nothing is `kill @s` or `rpg damage`. The ONE `damage`
command selects `type=minecraft:wolf` (`GateRideableWolfCommandTest.safety_noWound_everyZombieNoAI_oneAskAtTheEnd`). Every
mob is NoAI, so none moves or attacks (six zombies, a1, a2, b1, y3, c4 and k6, and RW1's cow w1). His wolf's bite never harms him:
`MobHostility.harms(SUMMON, PLAYER, …)` is `false`, executed.

**His falls** are the only terms, each EXECUTED by the shipped `SummonLeap.fallDamage` in
`GateRideableWolfNumbersTest.safety_everyFallIs0_theSumIs0`. Gravity is 0.08, the GRAVITY attribute's default (READ,
`Attributes`).

| term | height | damage |
|---|---|---|
| RW4's leap, ridden: its apex (`SummonLeap.apex(launch_up, 0.08)`) | 1.709 | **0** |
| RW5, RW6: off a wolf on the floor, his seat (passenger attachment 0.81875 × 1.6, READ) | 1.310 | **0** |
| RW3: off a wolf on the step | 2.310 | **0** |
| the worst READ bound: off at the leap's apex | 3.019 | **0** |
| control: a four-block fall | 4.000 | 1 |

**THE SUM: 0.000.**

**S-3, the worst score:** no dealer on the pad is aimed at him at any score. k6's attack 80 is priced only against his
wolf (RW6). The four vanilla hostile types are killed in the setup, and spawning is off.

**No row predicts a `HURT` line.** One in RW1 to RW6 is a finding. RW7 is his own hands; the same holds unless he rides off
something high.

### RW1 — ON ITS OWN, ONE BITE, TWO BODIES (B1-B7, N3, N4). AUTO, SURVIVAL

**Staging:** the prelude; his wolf at W; a1 at (3.5, 0) and a2 at (3.5, 1). Both are NoAI with max health 200, so their
custom HP is `MobScaling.maxHealth(200, …, 100)`, more than three bites. **A1 (the seat's amendment 1, 2026-12-08):** w1, a
NoAI cow, at (4.5, −0.5), 2.550 from W: inside the bite's cone and reach, at a distance equal to neither a1's (1.500) nor
a2's (1.803). His order on a1: `aim: a1`, then `reload`. That
is the whistle's left click, which directs his wolf (`direct()`).

**Lines, from the order (R) to the read at R + 60:**
- `SUMMON target … why=directed … reason=acquired:directed tick=` (the goal's).
- `SUMMON bite <identity> ridden=false yaw=-90.00 hits=2 tick=<B>`, with B ≥ R + 1. a1 is already within the goal's reach
  (1.5 ≤ 2.0, `SummonGoal.REACH`), so no path is walked first.
- At tick B, two `SUMMON hit … authored=23.000 score=100 sent=23.000 crit=none class=0 level=0 element=kinetic` lines,
  `victim=<a1>` then `victim=<a2>`: **a1 first** (nearest first). **No 0.5 multiplier:** both are 23 (Ben's words).
- **A NAMED ABSENCE (A1): no `SUMMON hit` line whose `victim=` is w1**, in either bite of the window. The cow is passive and
  is not the body the bite was aimed at (a1, his order), so it is spared: the area arm (U1; Ben: "5. Yes").
- **The next `SUMMON bite` line, if the window holds one, is at B + 40 or later** (the one bite clock, 40). At most two
  bite lines in the window: `2 + 2 × 40 > 60`.
- **Executed:** `rw1_oneBiteTwoBodies_a1First_theZombiesOutliveTwo`. It runs the cone at sight heights 0.01, 1.74 and 1.95,
  on the shipped wolf's bite, and gets hits=2 with a1 first. With w1 at its feet, eye (1.3) and top (1.4) (READ,
  `EntityTypes.<clinit>`, the 26.3 server jar: `sized(0.9f, 1.4f)`, `eyeHeight(1.3f)`), the same cone bites it when it is
  NOT passive (hits=3) and spares it when it is (hits=2, a1 then a2): inside the cone, spared only by passive. `theWolfAt100_theKineticWhistle_theClocks` gives health
  160.000, damage 23.000, clock 40 and the element kinetic, through the real loaders.
- **What it reads if the rule is deleted:** a sword-sweep 0.5 would read `sent=11.500`; a single-target bite would read
  `hits=1`; the old element would read `element=nature`; **without A1, `hits=3`**, and a `SUMMON hit` on w1.

### RW2 — ON ITS OWN, A LEAP TO CLOSE IN (L1-L8). AUTO, SURVIVAL

**Staging:** the prelude; b1 at (9, 0), 7 east of W, NoAI. His order on b1.

**Lines:**
- `SUMMON target … reason=acquired:directed`.
- `SUMMON leap <identity at W> ridden=false yaw=-90.00 travel=5.500 ticks=14 speed=0.3929 tick=<L>`. The distance is 7.0, in
  [auto_min 5, auto_max 8], and the rise is 0, so it leaps (`SummonLeap.autoTravel`; travel = 7.0 − 1.5).
- `SUMMON leap-end <identity> travelled=<t> reason=landed tick=<E>`, with **t ∈ [5.107, 5.893]** (14 ∓ 1 ticks × 0.3929;
  CC'S CALL, a tick either way).
- Then a `SUMMON bite … ridden=false … hits=1` and its hit of 23 on b1. Landed, b1 is within reach.
- The read at R + 60 shows his wolf by b1 (`probe_summon 16`).
- **Executed:** `rw2_theLeapAt7_travel5Point5_14Ticks_thenTheBite`. Its control is that ridden, `autoTravel` never leaps.
- **Deleted:** with no autonomous leap, RW2 reads no `SUMMON leap` line, and its bite comes after a walk.

### RW3 — DRIVEN, HIS RIDE EAST, THE STEP, THE YIELD, THE NOTICE, SHIFT (R2-R8, R11, R14, D1). AUTO-PARTIAL, SURVIVAL

**Staging:** the prelude. Then:
- the step of stone, x 5..13 and z −2..2, at his feet's level (saved, put back at RW4's start);
- y3 at (0, 8), NoAI;
- his hand emptied, and the TELL to keep his hands off;
- `tp @s ~ ~ ~ -90 0`, one tick, then `mount: bone_whistle` (the driver; see the finding above);
- `mob_target: y3` in the saddle, so y3 targets HIM;
- `rotate @s -90 0`, a tick, then forward held 20 ticks (`ride_input 1 0 0 0 0`), with `rotate` again before the release.

**Lines, by named fields:**
- **The mount (M):**
  - `DRIVE mount weapon=bone_whistle body=<wolf> cancelled=true vehicle=<wolf> tick=<M>`;
  - `RIDE mount rider=<him> body=<wolf> summon=bone_whistle_wolf result=mounted tick=<M>`;
  - `RIDEPROBE … vehicle=<wolf> … step=1.000`.
- **The notice:** `HUD hold-end player=BaronVonYeetus reason=ride start=<M> until=<M+60> tick=<t>`, with
  **M+60 ≤ t ≤ M+69**. It is read before Shift, 87 ticks after the mount (executed). The notice's text is the client's:
  NOT READ here; RW7 is where he sees it.
- **The ride:**
  - `DRIVE ride_input forward=true …`, then `RIDE input … forward=true … tick=`;
  - at the release, `forward=false`;
  - the RIDEPROBE after: the body's x has risen by **Δx ∈ [6.650, 7.350]** from its probe at the mount; **|Δz| ≤ 0.01**;
    **Δy = 1.000**, the step climbed;
  - **NO `SUMMON leap` line** in the ride. The step is climbed by `step_height`, not by a jump.
- **The yield:** from the mount to the Shift, **NO `SUMMON target` and NO `SUMMON bite` line for his wolf**, though y3, in
  the trigger radius (8.25 ≤ 30), targets him.
- **Shift:**
  - `DRIVE sneak on=true read=true`;
  - `RIDE dismount rider=<him> body=<wolf> reason=sneak tick=`;
  - the RIDEPROBE after: `vehicle=none` and `step=0.600`. That is STEP_HEIGHT's registered default (READ, `Attributes`;
    `Wolf.createAttributes` sets none).
- **The yield's control:** after the dismount, a `SUMMON target … victim=<y3>` (or its acquisition by the goal) before the
  row's last probe. If none comes, the yield clause reads hollow and is reported as such. **The staging has a precedent:**
  `GATE-wither-rot.yml` staged "targeting him" on NoAI mobs the same way. Its header reads: `"Targeting him" is STAGED by
  mob_target (a NoAI mob keeps the target it is given)`.
- **Executed:** `rw3_theRideEast_theStep_theNotice_theYield`. It checks 20 ticks held, 0.350 east a tick, the bounds, the
  step's place and step 1.000, the notice's 60 against 87, and y3 in the radius.
- **AUTO-PARTIAL:** the AUTO half witnesses the listener and the steering from `PlayerInputEvent` down. His keys' decode
  and what he sees are RW7's.

### RW4 — DRIVEN, THE SADDLE'S BITE, ITS REFUSAL, THE SADDLE'S LEAP (R9, R10). AUTO, SURVIVAL

**Staging:** the prelude. Then:
- c4 at (4.5, 0), 2.5 ahead of W, NoAI;
- mounted as in RW3; the whistle in his hand in the saddle;
- `rotate`, then `reload` (his left click); 21 ticks later, another;
- c4 killed; then `rotate`, `ride_input 0 0 0 0 1` (Space), released 2 ticks later.

**Lines:**
- **The first click (C):** `SUMMON bite <identity> ridden=true yaw=-90.00 hits=1 tick=<C>`, then its `SUMMON hit …
  victim=<c4> … sent=23.000 … element=kinetic`. **NO `SUMMON target … why=directed` line**: the saddle bites; it does not
  order (R10).
- **The second click:** `SUMMON bite-refused <identity> remaining=19 tick=<C+21>` (40 − 21, executed).
- **Space:**
  - `RIDE input … jump=true`;
  - `SUMMON leap <identity> ridden=true yaw=-90.00 travel=7.000 ticks=14 speed=0.5000 tick=<J>`;
  - `SUMMON leap-end … travelled=<t> reason=landed tick=`, with **t ∈ [6.500, 7.500]**.
- **He is still aboard:** the RIDEPROBE 30 ticks after shows `vehicle=<wolf>`.
- **NO `HURT` line** (SAFETY: the apex is 1.709, and he is seated).
- **Shift:** `RIDE dismount … reason=sneak`; the last RIDEPROBE shows `vehicle=none`.
- **Executed:** `rw4_theSaddleBite_itsRefusal_theSaddleLeap`.

### RW5 — DRIVEN, A RECAST FROM THE SADDLE (R13, R12, fork 7). AUTO, SURVIVAL

**Staging:** the prelude; mounted as in RW3, with the whistle in his hand. **The whistle's own cooldown (400) is waited out
IN the saddle.** `clear_state` would remove his wolf, so the row cannot clear the cooldown that way. Its two `use` steps
are 400 ticks apart (executed). Then `rotate`, and `use`.

**Lines, at the recast's tick, in no bound order among them:**
- `RIDE dismount … reason=replace`;
- `SUMMON removed <where> cause=replace`;
- `SUMMON spawn <identity at=<x> 201.00 <z>> summon=bone_whistle_wolf score=100 health=160.000 damage=23.000`.

The new wolf is born at the old wolf's feet, **on the pad's floor (y 201.00)**, never at his seat.

**After:** `RIDEPROBE … vehicle=none`, and one summon of his (`probe_summon 8`).

**Executed:** `rw5_theRecastWaitsOutTheWhistle_andIsBornOnTheFloor`.

### RW6 — DRIVEN, HIS WOLF KILLED UNDER HIM (R12, fork 6). AUTO, SURVIVAL

**Staging:** the prelude. k6 at (4, 3): NoAI, attack 80. Mounted as in RW3. Then ONE
`damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=k6,limit=1]`. Its
reply may read `Target is invulnerable to the given damage type`, and **the hit still lands**: it is read by the summon's
lines, never by the reply (gate-rows.md).

**Lines, READ in `RpgListeners`, all on ONE tick (D):**
1. `SUMMON drops_cleared owner=<him> body=<wolf> entity=wolf … tick=<D>`, written at HIGHEST.
2. Then, from `onSummonBodyDeath` at MONITOR, through `SummonRemovals.discard`, which ejects him first:
   `RIDE dismount … reason=death tick=<D>`.
3. Then `SUMMON removed <where> cause=death`.

**The dismount's tick EQUALS the drops line's tick.**

**After:** `RIDEPROBE … vehicle=none`, his summon gone (`probe_summon 8` shows none), and no `HURT` (his fall is 1.310: 0).

**Executed:** `rw6_oneHitKillsHisWolf_underHim`: k6's hit is priced at 400.000, and the wolf reads 0.000/160.000.

### RW7 — REAL HANDS (the seat's per-gate exception). BEN, SURVIVAL

**Staging:** the prelude: his wolf at W, the whistle in his inventory, an empty hand. The TELL, then a window of **2400
ticks** (executed: nothing driven inside it). After it, a driven Shift ensures he is off, a RIDEPROBE, and THE ONE ASK.

**Binds, each read AT LEAST ONCE inside the window. A clause he did not reach is NOT READ, never a failure:**
- `RIDE mount … result=mounted` (his real right click: the ONLY witness of `PlayerInteractAtEntityEvent`);
- `RIDE input … forward=true`;
- `SUMMON bite … ridden=true`;
- `SUMMON leap … ridden=true`;
- `RIDE dismount … reason=sneak`.

Nothing else in the window is bound, and any `RIDE mount … result=refused:<reason>` is reported as it read.

**The last RIDEPROBE:** `vehicle=none`.

## THE ONE ASK — the last step of RW7

**"Was riding the wolf smooth enough to keep as it is?"** Yes or no, in chat, within 1200 ticks. It is his alone: the
feel of the ride, which no line can read.

## SEAT PLACEHOLDERS AND CC'S CALLS IN THIS GATE

Each is the seat's or CC's, dated 2026-12-08, never Ben's:

- **The TELL texts** (RW3, RW7): CC's wording. Ben gave none.
- **The ask's wording** is the brief's.
- **The tolerances, a tick either way** (RW2, RW3, RW4): CC'S CALL. The alternative is an exact travelled figure, which a
  landing a tick early or late would void.
- **The yield's zombie** (RW3): NoAI, given a target by `mob_target`, with the acquisition after the dismount as its
  control. That a NoAI mob keeps the target `mob_target` gives it is the staging `GATE-wither-rot.yml` used (its header: "a
  NoAI mob keeps the target it is given"). The alternative, an AI zombie with attack 0 and speed
  0 under the pad rule, was not taken because the brief says the zombies are NoAI. If the control's acquisition does not
  come, the yield clause is hollow, and is reported so.
- **RW3's hands-off TELL:** in a saddle his client sends his yaw every tick (H.a). The alternative is none, and a stray turn
  would steer the driven ride.
- **RW5 waits 400 ticks in the saddle** rather than clearing the cooldown: `clear_state` removes summons (READ).
- **RW7's ride is bounded by the pad's barrier rim, not the preflight box: THE SEAT'S RULING** (amendment 1, A2), not a CC'S
  CALL. No fence is built.
- **RW7's driven Shift after the window:** it ensures he is off before the ask. The alternative is the ask with him
  possibly aboard.
- **The `mount` driver raises `PlayerInteractEntityEvent`, not the real click's `PlayerInteractAtEntityEvent`.** See the
  finding above.
