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

## READINGS — THE BOOT OF `50fa5119`, 2026-12-08 (appended; nothing above was edited)

**Status, appended 2026-12-08: RUN.** Booted from `ride/g-gate` `50fa51195a7afb7e8ae5ed01f783defcd2223a1a`, tree
`1e0e34c4fbf5f64ee807c569c86544eee306b31d`, on the seat's approval and Ben's "READY". Every head on the wire equalled the
approval's list before the boot. **Two automatic clauses read DIFFERENT (RW2's leap travel and RW4's leap-end), and RW7's
saddle leaps all read `travelled=0.000`.** Each is reported as it read: the seat rules them, not CC.

### CARRIED STATE, AS TICKED

1. The seat's approval in context; Ben's own words: "READY".
2. `git ls-remote --heads origin`: all nine refs equal to the approval's list. CI by head commit: `pull_request` and `push`
   success on each ride branch and #501; `push` success on master. `git status --porcelain`: 0 lines. `git rev-parse
   HEAD`: `50fa51195a7afb7e8ae5ed01f783defcd2223a1a`, equal to `origin/ride/g-gate`.
2a. `./scripts/check-crlf.sh`: `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed
   text fixture still flagged; the sweep is not blind`; `swept 2460 files in the WORKING TREE (tracked + untracked, ignores
   honoured): 66 LF, 2394 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is mixed.`
3. `java.exe count=0 explorer.exe count=1 12:46:48`.
4. **The backup**, a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-08-pre-rideable-wolf`: `world src=194
   dst=194 bytes src=207179169 dst=207179169`; `Rpg src=254 dst=254 bytes src=1173419 dst=1173419`; `diff -rq`:
   `IDENTICAL`. **His profile file:** `bytes=386 sha256=e3fab49c00cc63b9a695b89ac2b9b9440631d1ab2a5dbec7686ed3ebc6fc092f
   lines=17`; `archetypeId mage`, `elementId fire`, `level 1`, `lifetimeXp 16`, `souls 0`, `health 100.0`, `mana 100.0`.
   **His `.dat`**, by the 26.3 server jar's `NbtIo` from a scratchpad copy `cmp`-equal to the live file and the backup's:
   `playerGameType=0`, `equipment=null`, `SelectedItemSlot=1`, `RootVehicle=null`, `Dimension="minecraft:overworld"`.
   The previous `latest.log`: `[02:48:24] [ServerMain/INFO]: [bootstrap] Running Java 26 …`; `[02:48:28] [Server
   thread/INFO]: [Rpg] Build: 116e05fc`.
5. The stage: nothing edited before the boot.
6. `difficulty_settings={difficulty:"normal",hardcore:0b,locked:0b}`; overworld `total_ticks:25000L`; weather
   `clear_weather_time:0,rain_time:42164,raining:0b,thunder_time:120056,thundering:0b`; `config.yml` `12:
   dev-pack-on-join: true`; `run\rpgfight`: does not exist.
7. "BOOTING NOW" in its own message, with "Ben: do NOT log in until I tell you R0 passed."; Ben answered "ok" before the
   boot command.
8. `tail -n +1 -f <feed> | ./scripts/dev-server.sh --refresh-content`. Start mark `12:51:57.609`; deployed jar
   `12:53:09.612` (3689077 bytes), NEWER than the mark; `latest.log`'s first line `[12:53:10] [ServerMain/INFO]:
   [bootstrap] Running Java 26 …`, after the jar; `[12:53:16] [Server thread/INFO]: Done (6.310s)! For help, type "help"`.
9. R0 read whole with 0 players; the last R0 read at 12:54:03 with `joined: 0`; "R0 PASSED" sent in its own message. His
   first `joined the game`: `[12:54:26]`, after it.
10. Ben typed `/rpg selftest rideable-wolf` once (12:54:30), answered the ask, and typed `/stop` (12:58:16). He also
    typed `/rpg spawn knell` inside RW7 (12:56:21): see RW7.
11. After his `/stop`: the clean-stop lines (below); `java.exe` 0; the booter ran no `tail` of his own, so the count is the
    feeder's: `tail count before: 1`, `tail count after: 0`. The boot command exited 0.

### R0

- **R0a:** `[12:53:13] [Server thread/INFO]: This server is running Paper version 26.3-273-main@f9a9898
  (2026-12-01T09:41:35Z) (Implementing API version 26.3.build.273-stable)`; lines naming `26.1.2`: 0.
- **R0b:** `[12:53:14] [Server thread/INFO]: [packetevents] Loading server plugin packetevents v2.14.0`; lines naming
  `2.13.0`: 0. The r0b script, whole: 16 `PRESENT` (N1 160, N1 23, N2 1.6, N4 kinetic, the clock 40, B7, B6, L8, L7,
  R8 1.0, R15, R14, R17, D1, `RW7:`, `- rideable-wolf`), `--- absent`, 3 `ABSENT` (`health: 100`, `element: nature`,
  `attack_cadence_ticks: 20`), `--- controls`, 2 `PRESENT` (`scale: 0.5`, `PQ7R:`).
- **R0c:** `[12:53:15] [Server thread/INFO]: [Rpg] Build: 50fa5119`. The jar was built from tree `1e0e34c4`.
- **R0e:** the 12 count lines against the previous boot's: ONE line differs, `64 visuals` → `66 visuals`.
- **R0f:** `[Rpg] Selftest: dev server, 801 scenarios across 90 gates [… player-quiver-r, rideable-wolf]`.
- **R0g:** `[12:53:16] [Server thread/INFO]: [Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3
  readFor=V_26_3`.
- **R0h:** `[Rpg]` WARN or above: 0; stack frames in our package: 0; `Refusing`: 0; `Skipping`: 0.
- **R0i:** `[12:53:16] [Server thread/INFO]: [Rpg] FIGHTWORLD sweep path=…\run\world\dimensions\rpgfight folders=0`;
  `deleting` 0, `orphan` 0.
- **R0j:** `RIDE ` lines 0, `SUMMON ` lines 0, `joined the game` 0.
- **R0k:** 42 lines fed (the 39 commands, the control, the two brackets). Every line of the log after them, whole:
  `System chat: Expected double` / `...ft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]<--[HERE]` (the control's), `Run this as a
  player.`, `Players only.` ×4, `No player was found` (the six `rpg` commands, refused at the console, as the table
  says), `[Not Secure] [Server] PARSECHECK BEGIN`, `[Not Secure] [Server] PARSECHECK END`, all at 12:53:41. **Both
  `[Server]` lines; exactly ONE parse reply, the control's.** The replies stand before BEGIN, as on every earlier boot that
  recorded it, so the table's sentence "between them" reads by count, not by order.

### THE ROWS

`[12:54:30] [Rpg] SELFTEST RUN START rideable-wolf rows=7 selftest=50fa5119 player=b6ae27e9-…`; setup `DONE ticks=48`.
`<O>` below is `owner=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 weapon=bone_whistle`, cut from the quoted lines.

**RW1 — AS PREDICTED, every clause.** Wolf `508f45dc`; a1 `5645006f`, a2 `72b26ebc`, w1 (the cow) `30b670d6`.
- `SUMMON target <O> body=508f45dc-… at=106.50 201.00 -3.50 target=5645006f-… why=directed reason=acquired:directed
  tick=1592`, after the order's `COOLDOWN start … key=bone_whistle/left_click … tick=1591`.
- `SUMMON bite <O> body=508f45dc-… at=106.50 201.00 -3.50 ridden=false yaw=-90.00 hits=2 tick=1592` (B = R + 1).
- Then `SUMMON hit … victim=5645006f-… authored=23.000 score=100 sent=23.000 crit=none class=0 level=0 element=kinetic
  tick=1592`, then the same with `victim=72b26ebc-…`. a1 first; both 23.
- **The named absence: no `SUMMON hit` whose `victim=` is `30b670d6` in the row.** The cow lived to `Killed Cow` at the
  row's cleanup.
- The next bite: `SUMMON bite … at=107.10 201.00 -3.50 ridden=false yaw=-90.00 hits=2 tick=1632`, B + 40, with its two
  hits on a1 then a2. Two bite lines in the window.
- Placement as it read: `MOBSEED 5645006f-… zombie … at=107.92 201.00 -3.50`, `MOBSEED 72b26ebc-… at=107.92 201.00
  -2.50`, `MOBSEED 30b670d6-… cow … at=108.92 201.00 -4.00`; his probe `him=104.418 201.000 -3.500`. No clause binds
  these; they are quoted for RW2.

**RW2 — ONE CLAUSE READ DIFFERENT.** Wolf `d53a06d8`, b1 `43a0dff9`.
- `SUMMON target … target=43a0dff9-… why=directed reason=acquired:directed tick=1778`: as predicted.
- **DIFFERENT:** predicted `travel=5.500 … speed=0.3929`; read `SUMMON leap <O> body=d53a06d8-… at=106.50 201.00 -3.50
  ridden=false yaw=-90.00 travel=5.418 ticks=14 speed=0.3870 tick=1778`. As it read beside it: `MOBSEED 43a0dff9-…
  zombie … at=113.42 201.00 -3.50`, and his probe `him=104.418 201.000 -3.500`.
- `SUMMON leap-end <O> body=d53a06d8-… at=111.92 201.00 -3.50 travelled=5.418 reason=landed tick=1792`: in [5.107,
  5.893], as predicted.
- `SUMMON bite … at=111.92 201.00 -3.50 ridden=false yaw=-90.00 hits=1 tick=1792` and its `SUMMON hit … victim=43a0dff9-…
  sent=23.000 … element=kinetic tick=1792`: as predicted.
- The read at R + 60: `SUMMONPROBE … at=112.87 201.00 -3.50 dist_him=8.45 within=16.0:true target=43a0dff9-… tier=directed`.

**RW3 — AS PREDICTED, every clause.** Wolf `f5d1e480`, y3 `19529e0e`.
- `RIDE mount rider=b6ae27e9-… body=f5d1e480-… summon=bone_whistle_wolf result=mounted tick=1921`; `DRIVE mount
  weapon=bone_whistle body=f5d1e480-… cancelled=true vehicle=f5d1e480-… tick=1921`; `RIDEPROBE … vehicle=f5d1e480-…
  passengers=[b6ae27e9-…] him=106.400 201.710 -3.500 body_at=106.500 201.000 -3.500 body_yaw=-80.00 step=1.000`.
- The notice: `HUD hold-end player=BaronVonYeetus reason=ride start=1921 until=1981 tick=1985` (M+60 ≤ 1985 ≤ M+69),
  before the Shift.
- The ride: `RIDE input … forward=true backward=false left=false right=false jump=false tick=1926`; the release `RIDE
  input … forward=false … tick=1946`; then `RIDEPROBE … body_at=113.500 202.000 -3.500 body_yaw=-90.00 step=1.000`:
  Δx 7.000, Δz 0.000, Δy 1.000. No `SUMMON leap` line in the ride.
- The yield: no `SUMMON target` and no `SUMMON bite` for `f5d1e480` from tick 1921 to the Shift.
- Shift: `DRIVE sneak on=true read=true tick=2008`; `RIDE dismount rider=b6ae27e9-… body=f5d1e480-… reason=sneak
  tick=2008`; `RIDEPROBE … vehicle=none passengers=[] … step=0.600 on_ground=true tick=2010`.
- The yield's control: `SUMMON target … target=19529e0e-… why=targeting reason=acquired:targeting tick=2010`, before the
  row's last probe. The clause is not hollow.

**RW4 — ONE CLAUSE READ DIFFERENT.** Wolf `b1810e9f`, c4 `fc3d82df`.
- `SUMMON bite <O> body=b1810e9f-… at=106.50 201.00 -3.50 ridden=true yaw=-90.00 hits=1 tick=2103`; `SUMMON hit …
  victim=fc3d82df-… authored=23.000 score=100 sent=23.000 crit=none class=0 level=0 element=kinetic tick=2103`. No
  `SUMMON target … why=directed` line in the row.
- `SUMMON bite-refused <O> body=b1810e9f-… at=106.50 201.00 -3.50 remaining=19 tick=2124` (C + 21).
- `RIDE input … jump=true tick=2152`; `SUMMON leap <O> body=b1810e9f-… at=106.50 201.00 -3.50 ridden=true yaw=-90.00
  travel=7.000 ticks=14 speed=0.5000 tick=2152`: as predicted.
- **DIFFERENT:** predicted `travelled` in [6.500, 7.500]; read `SUMMON leap-end <O> body=b1810e9f-… at=106.50 201.00
  -3.50 travelled=0.000 reason=landed tick=2152`, on the launch tick. The probe after reads `body_at=107.000 201.000
  -3.500`.
- Still aboard: `RIDEPROBE … vehicle=b1810e9f-… tick=2184`. No `HURT` line in the row.
- Shift: `RIDE dismount … body=b1810e9f-… reason=sneak tick=2184`; the last `RIDEPROBE … vehicle=none … tick=2188`.

**RW5 — AS PREDICTED, every clause.** Old wolf `c89f5f0a`, new `c3626fc5`. At tick 2637: `SUMMON spawn <O>
body=c3626fc5-… at=106.50 201.00 -3.50 summon=bone_whistle_wolf score=100 health=160.000 damage=23.000`; `RIDE dismount
rider=b6ae27e9-… body=c89f5f0a-… reason=replace tick=2637`; `SUMMON removed <O> body=c89f5f0a-… at=106.50 201.00 -3.50
cause=replace`. After: `RIDEPROBE … vehicle=none … tick=2642`; `SUMMONPROBE … body=c3626fc5-… alive=true
health=160.000/160.000 … within=8.0:true`.

**RW6 — AS PREDICTED, every clause.** Wolf `54982cec`. `SUMMON drops_cleared owner=b6ae27e9-… body=54982cec-… entity=wolf stacks=0
xp=0 tick=2707`; `RIDE dismount rider=b6ae27e9-… body=54982cec-… reason=death tick=2707`; `SUMMON removed <O>
body=54982cec-… at=106.50 201.00 -3.50 cause=death`. The same tick, in that order. The reply `Target is invulnerable to the
given damage type` [red], as the row allows. After: `RIDEPROBE none weapon=bone_whistle vehicle=none`; `SUMMONPROBE none
owner=b6ae27e9-… store=0`. No `HURT` line in the row.

**RW7 — REAL HANDS. Three binds read; one NOT READ; the saddle leaps all read `travelled=0.000`; Ben died to a Knell he
spawned.**
- The TELL: `Now ride it yourself. Right-click your wolf with an empty hand. Ride with W A S D. Switch to the Bone Whistle
  and left-click. Press Space. Press Shift. You have two minutes.`
- **Mount, READ:** `RIDE mount rider=b6ae27e9-… body=b13a8140-… summon=bone_whistle_wolf result=mounted tick=2853`, and on
  the SAME tick `RIDE mount … body=b13a8140-… result=refused:hand tick=2853`. After a recast, again: `RIDE mount …
  body=8f1e23e7-… result=mounted tick=3363`, then `RIDE mount … body=8f1e23e7-… result=refused:hand tick=3364`. Four
  `RIDE mount` lines in the row; those are all four.
- **Forward, READ:** first `RIDE input body=b13a8140-… forward=true backward=false left=false right=false jump=false
  tick=2861`. 163 lines carry `forward=true`.
- **Saddle bite, READ:** first `SUMMON bite <O> body=b13a8140-… at=113.94 201.00 -2.67 ridden=true yaw=-65.98 hits=0
  tick=2979`. 33 `SUMMON bite ` lines, 9 of them `ridden=false`; 14 `bite-refused`; 5 `SUMMON hit`, every one on the
  Knell `bb2e0217`.
- **Saddle leap, READ, and every one read `travelled=0.000`:** 10 `SUMMON leap … ridden=true … travel=7.000 ticks=14
  speed=0.5000` lines, each followed by `SUMMON leap-end … travelled=0.000 reason=landed` on the same tick or the next.
  First pair: `tick=3100`, then `leap-end … at=123.15 201.00 -5.23 travelled=0.000 reason=landed tick=3101`. 11
  `leap-refused … reason=cooldown`.
- **Dismount by his own Shift: NOT READ.** Two `RIDE dismount` lines in the row: `… body=b13a8140-… reason=replace
  tick=3333` (his recast from the saddle, with `SUMMON removed … cause=replace`) and the driven one after the window,
  `DRIVE sneak on=true read=true tick=5199` with `RIDE dismount … body=8f1e23e7-… reason=sneak tick=5199`.
- The last `RIDEPROBE … vehicle=none passengers=[] him=135.107 201.000 0.266 … step=0.600 on_ground=true tick=5203`.
- **Ben's own command, inside the window:** `[12:56:21] BaronVonYeetus issued server command: /rpg spawn knell`;
  `MOBSEED bb2e0217-… wither_skeleton gs=100 source=rolled max=360 at=125.08 201.71 -1.92`. **HURT, flagged: 17 lines,
  all in RW7, all after that command; 0 in RW1 to RW6.** Summed by `awk`, not by hand: `lines=17 total_after=139.250`;
  `wither_skeleton/knell lines=4 sum=71.000`; `self lines=13 sum=68.250`. Every line, whole:
  - `[12:57:15] … RW7 HURT before=2.000 after=2.000 defense=0.000 dealer=bb2e0217-8b1a-4850-8636-0a73b5fbba67 dealerType=wither_skeleton/knell`
  - `[12:57:15] … RW7 HURT before=5.250 after=5.250 defense=0.000 dealer=self dealerType=self`
  - `[12:57:17]`, `[12:57:19]`, `[12:57:21]`, `[12:57:23]`: `… RW7 HURT before=5.250 after=5.250 defense=0.000 dealer=self dealerType=self`, each
  - `[12:57:26] … RW7 HURT before=2.000 after=2.000 defense=0.000 dealer=bb2e0217-8b1a-4850-8636-0a73b5fbba67 dealerType=wither_skeleton/knell`
  - `[12:57:26]`, `[12:57:28]`, `[12:57:30]`: `… RW7 HURT before=5.250 after=5.250 defense=0.000 dealer=self dealerType=self`, each
  - `[12:57:31] … RW7 HURT before=2.000 after=2.000 defense=0.000 dealer=bb2e0217-8b1a-4850-8636-0a73b5fbba67 dealerType=wither_skeleton/knell`
  - `[12:57:31]`, `[12:57:33]`, `[12:57:35]`, `[12:57:37]`, `[12:57:39]`: `… RW7 HURT before=5.250 after=5.250 defense=0.000 dealer=self dealerType=self`, each
  - `[12:57:54] … RW7 HURT before=65.000 after=65.000 defense=0.000 dealer=bb2e0217-8b1a-4850-8636-0a73b5fbba67 dealerType=wither_skeleton/knell`
- Then `System chat: BaronVonYeetus withered away` (12:57:54); `SUMMON removed <O> body=8f1e23e7-… at=143.95 201.00 9.13
  cause=owner-death`; `HEALTH ARRIVAL player=BaronVonYeetus cause=respawn target=full max=105.000 net=0.000
  result=105.000 tick=5583`; `MOBREMOVE bb2e0217-8b1a-4850-8636-0a73b5fbba67` (12:57:55). The gate staged none of this.
  It is his command, and it is not reverted.

### THE ONE ASK

`[12:58:14] [Async Chat Thread - #1/INFO]: <BaronVonYeetus> the WASD input has a little bit of input delay and I have a
few other changes I'd like to make`; `SELFTEST rideable-wolf RW7 ASK 1 question="Was riding the wolf smooth enough to keep
as it is?" answer="the WASD input has a little bit of input delay and I have a few other changes I'd like to make"
ticks=752`. **Not a yes or a no: his words, as typed, for the seat.**

### THE END OF THE RUN, THE STOP, AND THE RESTORE

- `SELFTEST rideable-wolf RW7 DONE ticks=3218`; `SELFTEST RUN FINISHED`; `SELFTEST RUN RESTORED xp=16 cell=mage/fire
  gamemode=SURVIVAL held=1 mana=100.0 … difficulty=NORMAL health=100.000 … summons=0 …`; `SELFTEST RUN PAD tickets
  released=12 cause=end`; `SELFTEST RUN HEALTH saved=100.000 customHP=100.000/100.000 wrote=none`.
- The stop: `[12:58:16] … BaronVonYeetus issued server command: /stop`; `Stopping server`; `[12:58:17] … All RegionFile
  I/O tasks to complete`; `[MoonriseCommon] Awaiting termination of worker pool for up to 60s...`; `[MoonriseCommon]
  Awaiting termination of I/O pool for up to 60s...`. `java.exe` 0.
- **His profile file:** `bytes=386 sha256=13fbaed4d9bf0a065cdbe6b24b1305ebf90e97761e4ef2559243519a2c7ac02e`. `diff` against
  the backup: ONE line, `lastSeenEpochMillis` `1796747879627` → `1796752696788`.
- **His `.dat`**, by `NbtIo`, before and after: `playerGameType=0 Health=20.0f SelectedItemSlot=1 RootVehicle=null`, `Pos`
  equal, `XpLevel=98 XpP=0.97237587f`, `equipment=null`; Inventory `slots=3 : 0b="minecraft:bone"x1
  7b="minecraft:echo_shard"x1 8b="minecraft:nether_star"x1` both. The whistle in slot 0 now carries the new content's
  lore (`Kinetic`, `160 health, 23 damage`, `While riding it: your wolf bites in front of it.`).
- **The world:** `difficulty_settings={difficulty:"normal",hardcore:0b,locked:0b}`; overworld `total_ticks:25000L`;
  weather `raining:0b`, `thundering:0b`. `game_rules.dat` differs by bytes, and no gamerule differs by value (read by
  `NbtIo`). `diff -rq` also lists the region and entity files, `random_sequences.dat`, `raids.dat`, the clocks and
  `level_overrides.dat` of the other dimensions, `level.dat`, and his stats. **`plugins\Rpg`:** his profile, and the content
  `--refresh-content` deployed (`bone_whistle_wolf.yml`, `bone_whistle.yml`, the new `bone_whistle_bite.yml` and
  `bone_whistle_leap.yml`).

## THE SEAT'S RULINGS ON THE READINGS OF 50fa5119 (2026-12-08; appended, nothing above edited)
1. R0: PASS. R0k binds BY COUNT, and by count it read as predicted. The table's sentence "between them" is a
   wording defect of this gate; the re-run gate states R0k by count only.
2. RW1, RW3, RW5, RW6: AUTO PASS, every clause. RW3 is AUTO-PARTIAL; its Ben half was RW7's.
3. RW2, the leap line's travel=5.418 speed=0.3870 against the predicted 5.500 and 0.3929: A WRONG PREDICTION WHERE
   THE GAME WAS RIGHT. Closed by this note; no re-run. Predicted: travel 5.500, from an assumed distance of 7.000.
   Read: the wolf at 106.50, and b1 summoned 9 east of his stand, which read 104.418, so the distance was 6.918.
   The source, READ: SummonGoal.leapAt measures the level distance from the body to its victim;
   SummonLeap.autoTravel returns that distance less auto_land_short (1.5), 5.418; SummonLeap.heldSpeed is the travel
   over the flight's ticks, 5.418 / 14 = 0.3870. Every other RW2 clause read as predicted.
   FINDING, OWED: his stand read 104.418, not a block's centre, while the wolf stood at 106.50.
4. RW4, leap-end travelled=0.000 reason=landed on the launch tick: A BEHAVIOUR FAILURE. The ridden leap does not
   carry the wolf. It is fixed and re-run as RW4R in a NEW gate file. RW4's other clauses read as predicted.
5. RW7: the mount, forward and the saddle's bite were READ as bound. The saddle's leap line was READ, and its ends
   show ruling 4's failure under his own hands. His own Shift: NOT READ. Both go to the re-run gate's real-hands row.
6. THE ASK IS VOID: his answer was not a yes or a no, and he rode with ruling 4's failure. His words stand as typed,
   as feedback. It is asked again in the re-run gate.
7. The second RIDE mount line of each real click (refused:hand) is the same click's off-hand packet (the account's
   H.g, UNVERIFIED there, now read). No clause bound it. The seat rules a change for the fix: one click, one line.
8. RW7's HURT lines follow Ben's own command (/rpg spawn knell). The gate staged no damage. Nothing is reverted.
9. STATUS, appended: RUN, NOT PASSED. This gate merges with its stack only after the re-run gate is read.

Status, appended 2026-12-10: its behaviour failure (the ridden leap) and its void ask were re-run in GATE-wolf-enchants on b72733cc (RW4R2, RW7R2), and passed there.
