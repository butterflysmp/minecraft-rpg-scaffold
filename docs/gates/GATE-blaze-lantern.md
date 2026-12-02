# GATE — THE BLAZE LANTERN (BL1 TO BL9) AND THE CLUMP'S CU1 (2026-12-01)

**Status: NOT RUN.** The one gate for the Blaze Lantern stack (the seat's brief of 2026-12-01 and its addenda 1 and 2): #383
`feat/blaze-sentry-core`, #384 `feat/blaze-lantern`, and this branch, `feat/blaze-lantern-gate` (#385), on #382
`feat/clump-uncommon`. It carries #382's CU1. The scenario is `paper/src/main/resources/selftest/GATE-blaze-lantern.yml`.
**Every prediction below was written before any boot.** No boot without the seat's approval from origin and Ben's own
"ready". The queue, the lint, SAFETY's shape, the press pattern and the parse table are held by
`BlazeLanternGateCommandTest`. Every figure is EXECUTED in `BlazeLanternGateArithmeticTest`, on the SHIPPED content and on
the scenario's own waits (the ticks between two steps are summed from the file, never typed). GATE-tomes-2 is NOT touched;
the lines of it this stack moves are restated below (A STACKED BOOT).

**GAME MODE: SURVIVAL.** **Every row is AUTO** (an AUTO reading is a reading of the server, never of the client).
**ONE ASK**, at the end (BL9).

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest tomes-2+blaze-lantern
```

- Typed ALONE, as one command. tomes-2 runs first, whole (its own one ask at TB3R's end), then this gate. Its setup takes him
  to the pad. He may stand anywhere when he types it.
- **He presses nothing.** A gold TELL line in BL3 says what to watch. At the very end he answers **ONE question**: "Did a
  small Blaze stay beside you and fire three bolts at a time?" (1200 ticks to answer). Then `/stop`.
- Rows set his class (mage), his RPG level, his max summons (reset to 1), and the gear score of what they give. The setup
  empties his armour slots and sets night and clear weather. The run's restore puts back his inventory, class, level,
  summons cap, accessories, builds, time of day and weather.
- **Zombies, a cow, his wolf and a small Blaze appear on the pad.** Every zombie and the cow are NoAI: they cannot move or
  hurt him.

**How long it runs (an ESTIMATE, the sum of this scenario's `wait:` steps, 1249 ticks, not a measurement;
`tr -d '\r' < GATE-blaze-lantern.yml | awk '/^  - wait:/{s+=$3} END{print s}'`, 2026-12-01):** about a minute, plus BL2's
kill settle (up to 40 ticks), each row's CLEAN and his answer. **The whole command**, with tomes-2's 3199: 4448 ticks of
waits, about four minutes, plus its settles and its own answer.

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, y up from his feet. **Every row begins at F, facing east.** The
interior is **x −2 .. 45, z −13 .. 13**, and the setup's `preflight: "-2 -13 45 13"` is the whole interior. G = F + (20, 0).
**His Blaze is born at its hover point on his LEFT** (facing east, so north): **F + (0, 1.5, −2)**
(`SummonService`'s spawn, CC'S CALL). Its hover point stays 2 beside him and 1.5 up, on the side it is already on.

| row | his stand | the mobs (feet, from his feet) | the Blaze's box | interior? | preflight? |
|---|---|---|---|---|---|
| CU1 | F | none | none | yes | yes |
| BL1 | F | none | within 4 of him: x −4..4, z −4..4, y 0..4 | yes | yes |
| BL2 | **G** (20, 0) | his wolf, within 8 | x 16..24, z −4..4, y 0..4 | yes | yes |
| BL3 | F | b3 (6, −2) | as BL1 | yes | yes |
| BL4 | F | b4f (17, −2); b4n (6, 3) | as BL1 | yes | yes |
| BL5 | F | b5a (8, −2); b5b (0, 8); the wall x 4, z −4..0, y 0..3 | as BL1 | yes | yes |
| BL6 | F | b6n (5, −2); b6f (14, 5) | as BL1 | yes | yes |
| BL7 | F, then F + (8, 0) | b7 (3, 4) | x −4..12, z −4..4, y 0..4 | yes | yes |
| BL8 | F | cow c8 (5, −2) | as BL1 | yes | yes |
| BL9 | F | none | none (no cast) | yes | yes |

### THE REACH (RULED FOR THIS GATE: a 24-block range around a Blaze within 4 of him cannot fit inside the 27-wide pad)

EXECUTED, `BlazeLanternGateArithmeticTest.theReach_…`. The Blaze's box over every row (the union above): **x −4..24, z
−4..4, y 0..4**. Its reach (± `range` 24): **x −28..48, z −28..28, y −24..28**. The setup's **`preflight_void: "-28 -28 48
28 -8 8"`** reads every column outside the pad's footprint over that x and z.

| row | stand | the Blaze's box | its reach box | the void check covers it |
|---|---|---|---|---|
| BL1, BL3 to BL6, BL8 | F | x −4..4, z −4..4, y 0..4 | x −28..28, z −28..28, y −24..28 | **yes** in x and z; y to ±8 only |
| BL2 | G | x 16..24, z −4..4, y 0..4 | x −8..48, z −28..28, y −24..28 | **yes** in x and z; y to ±8 only |
| BL7 | F → F + (8, 0) | x −4..12, z −4..4, y 0..4 | x −28..36, z −28..28, y −24..28 | **yes** in x and z; y to ±8 only |

**THE TOOL CANNOT COVER Y, AND BY HOW MUCH:** `SelfTestVoid.parse` refuses a height beyond 8 of his feet (the test's
control: `-9` is refused). So the reach is covered from **−8 to +8**; it is **short by 16 below** (−24) and **by 20 above**
(+28). The pad floats at floor y 200 (`SelfTestPadShape.FLOOR_Y`), which the check does not read.

## SAFETY — 0.000 (S-1 TO S-3)

- **No row wounds him** (asserted): no `rpg damage`, no `damage`, no `kill @s`.
- **Every mob is NoAI** (asserted on every `summon`): the eight zombies and the cow cannot act.
- **His wolf and his Blaze cannot hurt him** (EXECUTED): `harms(SUMMON, PLAYER)` is false, and a bolt PASSES THROUGH him
  (`refusedSummonCell(SUMMON, PLAYER)`: `castRay` skips him, Q3). The Blaze has no vanilla attack (every goal removed,
  `ATTACK_DAMAGE` 0, never a target: READ, the brief's M4).
- **THE SUM: 0.000.**

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #378, #379, #380, #381, #382, #383, #384 and
   `feat/blaze-lantern-gate`, each equal to what the seat diffed; CI green on each by `headSha`. `git status --porcelain`
   prints nothing; `git rev-parse HEAD` equals `feat/blaze-lantern-gate`'s.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-blaze-lantern`: `run\world`,
   `run\plugins\Rpg` with their file and copy counts; his player `.dat` with its bytes, **and what he wears**; his build
   file's and accessory file's bytes and hash; his profile's `archetypeId`, element, `souls` and `lifetimeXp`; his XP bar.
5. **The world's saved difficulty, time and weather** (`level.dat`; `world_clocks.dat`; `weather.dat`), before and after.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a); **the deployed jar's mtime and `latest.log`'s first-line time
   read and recorded BEFORE any other line.**
9. R0 read on this boot's log, R0f included; **"R0 PASSED" in its own message the moment the last R0 line is read.** His
   first `joined the game` time reported beside R0's.
10. After his `/stop`: the clean-stop lines, no `java` process; the feeder stopped and counted (step 9a); his files and
    the world read again.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/blaze-lantern-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-blaze-lantern-r0b.ps1` **12 `PRESENT`, 0 `ABSENT`; then 1 `ABSENT`, 0
  `PRESENT`; then 3 `PRESENT`** (18 lines). `GATE-tomes-2-r0b.ps1` **6 / 0, 1 / 0, 3 / 0** and `GATE-tomes-r0b.ps1` **21 / 0,
  4 / 0, 2 / 0**, unchanged (nothing they read moved).
- **The snapshot's lines:** `CAPTURED` and `RESTORED`, `accessories=`, `builds=`, `souls=`, `time=` and `weather=` EQUAL,
  `summons=` as the run left it, no `NOT-RESTORED`.
- **R0c, RESTATED (this stack moves it; GATE-tomes-2's R0c is superseded for THIS boot):** `Loaded 13 abilities, **60**
  visuals, 5 statuses, 7 elements, 39 enchants, 4 pools, 8 fragments, 7 aspects, **30** weapons, 1 shields, 28 armor, 5
  tools, 10 accessories, 7 mobs, …`; **`Loaded 2 summon(s)`**; `Mint-on-craft: 42 indexed, 42 claiming, of **64** gear
  definitions` (the lantern has no recipe, so 42 and 42 stand; `BootCountLinesTest`). **0** `WARN]: [Rpg]`; none of
  `Refusing`, `Skipping`, `SEVERE`, `Exception`, `declares behaviour:`, `Dev-only accessories not loaded`.
- **R0d, RECOUNTED:** exactly one **`[Rpg] Selftest: dev server, 681 scenarios across 74 gates [melee-cell, …, tomes,
  tomes-2, blaze-lantern]`**. 74 files, 755 keys (`cat GATE-*.yml | tr -d '\r' | grep -cE '^[A-Za-z0-9_-]+:'`), 74 setups,
  so 681. Control: tomes-2's 744 + this gate's 11 (its setup, CU1, BL1 to BL9) = 755. Controls: `671 scenarios` ABSENT,
  `73 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK:** as GATE-tomes-2's R0f, over BOTH gates' tables (tomes-2's 47 and this gate's 45; 28 of this
  gate's are new to the parser since GATE-tomes-2's table, listed below). **The replies are logged BEFORE the `[Server]
  PARSECHECK BEGIN` line**, so the window read is every line from the first reply to END. **PREDICTED:** the control row alone
  fails to parse (`Expected double` … `<--[HERE]`); the player commands reply as refusals of the console; the wrapped
  vanilla lines print nothing.

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (45), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-blaze-lantern.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 45 (36 vanilla, 9 of ours, all `/rpg`;
`BlazeLanternGateCommandTest` asserts the 45; the rows generated from the same list). **New to the server's parser since
GATE-tomes-2's table (28):** the bounded wolf kill (`execute positioned … run kill @e[type=minecraft:wolf,dx=16,dy=4,dz=16]`),
the wall's `fill`, the nine tagged kills, the eight zombie summons and the cow's, `tp @s ~20 ~ ~ -90 0`, `tp @s ~8 ~ ~`,
`weather clear`, and five of ours (`rpg gearscore set 120`, `rpg give blaze_lantern`, `rpg give clump_of_gold`,
`rpg maxsummons reset`, `rpg playerxp set @s 2 levels`).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute positioned ~-8 ~-1 ~-8 run kill @e[type=minecraft:wolf,dx=16,dy=4,dz=16]` | `execute if entity @s run execute positioned ~-8 ~-1 ~-8 run kill @e[type=minecraft:wolf,dx=16,dy=4,dz=16]` |
| 2 | `fill ~4 ~ ~-4 ~4 ~3 ~ minecraft:stone` | `execute if entity @s run fill ~4 ~ ~-4 ~4 ~3 ~ minecraft:stone` |
| 3 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 4 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 5 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 6 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 7 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 8 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 9 | `kill @e[tag=b3,distance=..48]` | `execute if entity @s run kill @e[tag=b3,distance=..48]` |
| 10 | `kill @e[tag=b4f,distance=..48]` | `execute if entity @s run kill @e[tag=b4f,distance=..48]` |
| 11 | `kill @e[tag=b4n,distance=..48]` | `execute if entity @s run kill @e[tag=b4n,distance=..48]` |
| 12 | `kill @e[tag=b5a,distance=..48]` | `execute if entity @s run kill @e[tag=b5a,distance=..48]` |
| 13 | `kill @e[tag=b5b,distance=..48]` | `execute if entity @s run kill @e[tag=b5b,distance=..48]` |
| 14 | `kill @e[tag=b6f,distance=..48]` | `execute if entity @s run kill @e[tag=b6f,distance=..48]` |
| 15 | `kill @e[tag=b6n,distance=..48]` | `execute if entity @s run kill @e[tag=b6n,distance=..48]` |
| 16 | `kill @e[tag=b7,distance=..48]` | `execute if entity @s run kill @e[tag=b7,distance=..48]` |
| 17 | `kill @e[tag=c8,distance=..48]` | `execute if entity @s run kill @e[tag=c8,distance=..48]` |
| 18 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 19 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 20 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 21 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 22 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 23 | `rpg gearscore set 120` | `rpg gearscore set 120`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 24 | `rpg give blaze_lantern` | `rpg give blaze_lantern`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 25 | `rpg give bone_whistle` | `rpg give bone_whistle`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `rpg give clump_of_gold` | `rpg give clump_of_gold`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 27 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 28 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 29 | `rpg maxsummons reset` | `rpg maxsummons reset`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 30 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 31 | `rpg playerxp set @s 2 levels` | `rpg playerxp set @s 2 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 32 | `summon cow ~5 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["c8","selftest"]}` | `execute if entity @s run summon cow ~5 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["c8","selftest"]}` |
| 33 | `summon zombie ~ ~ ~8 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b5b","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~ ~ ~8 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b5b","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 34 | `summon zombie ~14 ~ ~5 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b6f","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~14 ~ ~5 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b6f","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 35 | `summon zombie ~17 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b4f","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~17 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b4f","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 36 | `summon zombie ~3 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b7","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b7","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 37 | `summon zombie ~5 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b6n","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~5 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b6n","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 38 | `summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3","selftest"],attributes:[{id:"minecraft:max_health",base:40.0}],Health:40.0f}` | `execute if entity @s run summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3","selftest"],attributes:[{id:"minecraft:max_health",base:40.0}],Health:40.0f}` |
| 39 | `summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b4n","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b4n","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 40 | `summon zombie ~8 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b5a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~8 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b5a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 41 | `time set 18000` | `execute if entity @s run time set 18000` |
| 42 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 43 | `tp @s ~20 ~ ~ -90 0` | `execute if entity @s run tp @s ~20 ~ ~ -90 0` |
| 44 | `tp @s ~8 ~ ~` | `execute if entity @s run tp @s ~8 ~ ~` |
| 45 | `weather clear` | `execute if entity @s run weather clear` |
<!-- PARSE-TABLE-END -->

## THE CLOCK

- **U** is a row's lantern press (its `DRIVE use` line, and the cast's `COOLDOWN start … key=blaze_lantern/right_click
  … tick=U`: a right-click's cast lands in the press's tick, K1).
- **The Blaze's goal runs on EVERY OTHER server tick** (READ, the seat's addendum 1: `PaperCustomGoal` never overrides
  `requiresUpdateEveryTick`, and `Mob.serverAiStep` ticks such a goal only when `(tickCount + getId()) % 2 == 0`). Every
  sentry rule is time-based against the tick: a decision, a shot and a drop each land on a goal tick, all of one parity.
- **A** is the first shot's tick: the goal's first tick with a target in sight, **A ∈ [U, U + 2]** after a press with a mob
  already there. **The shots of a burst: A, A + 4, A + 8; the next burst: A + 50** (EXECUTED on alternate ticks).
- **H1** is the first hit's tick. A bolt flies 1.2 a tick; it enters b3 (5.7 on) on its 5th segment; its damage lands
  that tick or the next (`applyDamageAs` hops to the victim's thread). **H1 ∈ [U + 4, U + 8]** (the 5.7 is INFERRED from
  vanilla's box, 0.6 wide).
- **Scorch burns** every 20 ticks from its first application (`Scorch.PERIOD_TICKS`), the window 120 refreshed by every hit.
- **A sight drop** comes at the first goal tick more than 20 after the last sight: **lastSeen + 22** (addendum 1), read as
  `tick − dropped_seen = 22` on the `SUMMON sentry` line.
- **A kill step settles** up to 40 ticks until no dying body is left (`SelfTestRun`); BL2 has one, between (a) and (c).

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST blaze-lantern <row> START` and its `DONE`. Every row stages itself (its level,
an empty inventory, cleared state and cooldowns, empty accessory slots, a mage, max summons 1, the gear score 120). **Every
Blaze row carries `ENTITIES SMALL_FIREBALL count=0 radius=48 dying=0`** (BL9; BL1's at U + 10, BL3's two, the others at
their end).

### CU1 — THE CLUMP'S TOOLTIP WHOLE AT MINT, UNCOMMON (#382; PLAN-clump-of-gold.md section 6, as predicted there)

- Two gives, each: **`HELD clump_of_gold RAW_GOLD x1 name="Clump of Gold" [white, green] italic`**, lore whole and in order:
  `"One of Us I" [gray]`, `"" []`, `"Piglins are neutral" [gold]`, `"Universal accessory" [gray]`, `"" []`, `"A lump of gold
  still in its rock." [gray] italic`, `"Piglins know their own." [gray] italic`, `"" []`, **`"Uncommon Accessory" [green]`**.
  The two identical. EXECUTED: `ClumpUncommonRowTest.theNextGatesRow_theTooltipWholeAtMint`.

### BL1 — THE ITEM, THE CAST, THE SECOND PRESS REFUSED

1. **`HELD blaze_lantern LANTERN x1 name="Blaze Lantern" [white, green] italic`**. Its lore, by named lines (the roll at
   acquisition may add an Unbreaking line: the lantern's only pool is `unbreaking`, `SummonerPoolsTest`): first
   **`"Fire"`**, then **`"Gear Score: 120"`**; **`"Kindle the Blaze  Right-Click"`**; `"Summons a small blaze beside you: 160
   health."`, `"It fires 3 bolts of 30 fire damage every 2.5s"`, `"(x gear score / 100). Recast to summon it anew."`;
   **`"Cooldown: 20.0s | Mana Cost: 60"`**; `"Mark  Left-Click"` and its two lines; the flavor; last **`"Uncommon Summoner
   Weapon" [green]`** (the golden lore's block, `golden-lore.txt`).
2. **The cast at U:** `MANA current=100.000 … tick=U−1`; `COOLDOWN start … key=blaze_lantern/right_click base=400 … tick=U`;
   **`SUMMON spawn … weapon=blaze_lantern … summon=blaze_lantern_blaze score=120 health=192.000 damage=36.000`**;
   **`MANA current=40.050 … tick=U+1`**: **60 spent** (EXECUTED through the real pool).
3. At U + 10: **`SUMMONPROBE weapon=blaze_lantern … alive=true health=192.000/192.000 … within=4.0:true target=none
   tier=none vanilla_target=none directed=none entity=blaze scale=0.500`**. ONE SUMMONPROBE line.
4. **The second press at U + 20** (EXECUTED from the file's waits): `MANA current=100.000 … tick=U+19`; **`REPLY "On
   cooldown for 19.0s"`** (400 − 20 = 380 ticks); no second `SUMMON spawn`, no second `COOLDOWN start`; **`MANA
   current=100.000 … tick=U+21`** (nothing spent; the pool is full); the same ONE SUMMONPROBE body.

### BL2 — THE CAP, REFUSED BOTH WAYS (D6 STANDS: Ben's "B", addendum 2), at G, max_summons 1

(a) The whistle at t_a: `SUMMON spawn … weapon=bone_whistle … summon=bone_whistle_wolf score=120 health=120.000
damage=24.000`; at t_a + 5, ONE `SUMMONPROBE weapon=bone_whistle … entity=wolf scale=1.000`.

The lantern at t_r: `MANA current=100.000 … tick=t_r−1`; **`SUMMON refused owner=<him> weapon=blaze_lantern
verdict=REFUSED_FULL max=1`**; the notice `actionbar "You cannot summon more (max 1)."` (`SummonService.notice`, SEAT
PLACEHOLDER); **no `COOLDOWN start … key=blaze_lantern/right_click`**; **`MANA current=100.000 … tick=t_r+1`** (nothing
spent; read outside the press's tick); ONE SUMMONPROBE, the wolf's, `alive=true`, **no blaze**.

(b) The row's bounded kill: `SUMMON removed … weapon=bone_whistle … cause=killed`; then **`SUMMONPROBE none owner=<him>
store=0`**. The lantern at t_b: `COOLDOWN start … key=blaze_lantern/right_click base=400 … tick=t_b`, **`SUMMON spawn …
summon=blaze_lantern_blaze score=120 health=192.000`**, **`MANA current=100.000` → `40.050`**: the refused press started
no cooldown (this press is not refused for one). At t_b + 5: ONE SUMMONPROBE, `entity=blaze`.

(c) The whistle at t_c (≥ t_a + 200: its cooldown over, EXECUTED from the waits): **`SUMMON refused owner=<him>
weapon=bone_whistle verdict=REFUSED_FULL max=1`**, its notice; **no `COOLDOWN start … key=bone_whistle/right_click`**;
`MANA current=100.000` before and after; ONE SUMMONPROBE, the blaze's, `alive=true`.

(d) The lantern at t_d = t_b + 410 (past its 400; EXECUTED, exact: no kill between): `COOLDOWN start …
key=blaze_lantern/right_click … tick=t_d`; **`SUMMON spawn …` (a NEW body) then `SUMMON removed … cause=replace`** (the old
one; the order SM1R read for the whistle); **`MANA current=100.000` → `40.050`**; at t_d + 5, ONE SUMMONPROBE, the new body,
`health=192.000/192.000 entity=blaze`.

### BL3 — ONE MOB IN SIGHT: THREE HITS OF 36, 4 APART; THE NEXT BURST AT +50; SCORCH; THE BURST THAT ENDS

b3: a NoAI zombie with vanilla max 40, so **custom 200** (40 x 5 x gs 100 / 100; `MOBSEED … zombie gs=100` READ on this
pad in GATE-tomes TB2), defence 0 (READ, GATE-summoner). The TELL before the press.

1. The control before the cast: **`PROBE tag=b3 <b3> zombie customHP=200.000/200.000 fireTicks=0 dead=false …`**.
2. **`SUMMON sentry … target=<b3> directed=false dist=<≈6.18> dropped=- order_dropped=- last_seen=A dropped_seen=-
   reason=acquired:nearest tick=A`**, A ∈ [U, U + 2].
3. **Three `SUMMON shot … victim=<b3> n=1/3 burst=A … tick=A`, `n=2/3 … tick=A+4`, `n=3/3 … tick=A+8`**; three
   **`SUMMON hit … victim=<b3> authored=30.000 score=120 sent=36.000 crit=none class=0 level=0 element=fire tick=…`**, each
   4 after the one before.
4. **At U + 20: `PROBE tag=b3 … customHP=92.000/200.000 fireTicks=<above 0>`** (200 − 3 x 36; no burn yet: the third hit
   by U + 16, the first burn not before U + 24; EXECUTED).
5. **Scorch:** `DOTTICK <b3> zombie status=scorch applier=<him> sent=10.000 cap=18.000 tick=H1+20`, and again at H1 + 40
   (min(5% of 200, 36 x 0.5) = 10; the cap 18).
6. **The second burst: `SUMMON shot … n=1/3 burst=A+50 … tick=A+50`, `n=2/3 … tick=A+54`**; its hits take b3 to 36, then 0:
   it dies on the 5th hit (EXECUTED: 200, 164, 128, 92, 82, 72, 36, 0). **`SUMMON burst_end … victim=<b3> fired=2/3
   burst=A+50`**, and **NO `n=3/3 … burst=A+50`**: the unfired shot goes at nobody. **`SUMMON sentry … target=none …
   dropped=dead … dropped_seen=<a goal tick> reason=dropped:dead`.**
7. At U + 80: no live b3 (`PROBE tag=b3 none within 16 blocks`, or `dead=true`); `SUMMONPROBE … target=none`.

### BL4 — THE PREFER RADIUS: SWITCHED TO A MOB INSIDE 12, REASON NEARER

1. b4f summoned at S (U + 10): **`SUMMON sentry … target=<b4f> dist=<≈17.07> … reason=acquired:nearest tick=<S..S+2>`**
   (17.066 from the hover point: beyond 12, inside 24; EXECUTED). Its first burst at that tick, over by S + 10.
2. At S + 20 (EXECUTED: after b4f's first burst, before its second), b4n summoned at (6, 3), **off b4f's firing line by 5**:
   **`SUMMON sentry … target=<b4n> directed=false dist=<≈7.95> … reason=switched:nearer tick=<S+20..S+22>`**. **No
   `burst_end`** (no burst runs at the switch). `SUMMONPROBE … target=<b4n>` at S + 24.
3. `PROBE tag=b4f … customHP=<below 1000.000>/1000.000` and `PROBE tag=b4n …` read; neither dead.

### BL5 — LOST SIGHT: HELD AT 20, DROPPED AT 22, THE VISIBLE SECOND MOB TAKEN

1. b5a at (8, −2) on the Blaze's line: **`SUMMON sentry … target=<b5a> … reason=acquired:nearest`**. b5b at (0, 8), 10.112
   from the hover point, visible, NOT taken: b5a (8.139) is inside 12 (EXECUTED). `SUMMONPROBE … target=<b5a>` before the
   wall.
2. **The wall at W** (`save_blocks: "4 0 -4 4 3 0"`, then `fill … minecraft:stone`; inside the pad; put back by the next
   row's CLEAN): it crosses the sight line to b5a for any Blaze eye from 1.5 to 2.5 up (EXECUTED) and is off b5b's line.
3. **At W + 18: `SUMMONPROBE … target=<b5a>`** (at most 20 unseen: held).
4. **`SUMMON sentry … target=<b5b> directed=false … dropped=sight … last_seen=<its tick> dropped_seen=L
   reason=dropped:sight,acquired:nearest tick=L+22`**, L ∈ [W − 2, W]: **`tick − dropped_seen = 22`**. At W + 28:
   `SUMMONPROBE … target=<b5b>`.
5. The bolts fired at b5a after W strike the wall (a bolt is stopped by blocks); b5a takes no hit after its last sight's
   burst.

### BL6 — HIS ORDER ON THE FARTHER MOB: DIRECTED, KEPT AGAINST THE NEARER INSIDE 12; NO CHASE

1. **`SUMMON sentry … target=<b6n> … reason=acquired:nearest`** (5.220).
2. His left click (`aim: b6f`, 2 ticks, `reload`): `DRIVE reload`; **`SUMMON sentry … target=<b6f> directed=true
   dist=<≈15.72> … reason=switched:directed`** (15.724: beyond 12; EXECUTED). His look at b6f passes 2 or more from b6n
   (EXECUTED), so the click picks b6f.
3. **At R + 4 and R + 44: `SUMMONPROBE … within=4.0:true target=<b6f> tier=directed … directed=<b6f>`**: kept, and the Blaze
   stayed within 4 of him (it did not chase). **No `SUMMON sentry` line between them** (b6n inside 12 does not take it).

### BL7 — IT FOLLOWS HIM

1. b7 at (3, 4): **`SUMMON sentry … target=<b7> … reason=acquired:nearest`**; in the move's tick M, before the teleport:
   `SUMMONPROBE … within=4.0:true target=<b7>`.
2. **He is moved 8 east at M** (`tp @s ~8 ~ ~`). **At M + 1: `SUMMONPROBE … dist_him=<≈8.38> within=4.0:false
   target=<b7>`** (the control: it WAS away; 8.382 from his new feet, inside 16, so it flies: **no `SUMMON teleport`**).
3. **At M + 30: `SUMMONPROBE … within=4.0:true target=<b7>`.** The bound, EXECUTED on this geometry with the shipped hover
   numbers: at worst (no air friction at all) **15 ticks** from the goal's first tick after the move, plus that tick's phase
   (2): 17 < 30. At the expected friction (0.91, INFERRED) 8. **How it looks is not read here: Ben judges it at the boot.**

### BL8 — NEVER A PASSIVE BODY

- The cow c8 at (5, −2), NoAI (not `Enemy`, not targeting a player: passive, `CombatSides.passive`). For 100 ticks after the
  cast: **no `SUMMON sentry` line and no `SUMMON shot` line in the row**; `SUMMONPROBE … target=none`;
  **`PROBE tag=c8 … cow customHP=50.000/50.000 fireTicks=0`** (10 x 5; untouched).

### BL9 — NO VANILLA FIREBALL, ACROSS THE GATE; THE ONE ASK

- **Every `ENTITIES SMALL_FIREBALL` line of the gate reads `count=0`** (one per Blaze row, 8, and BL9's at radius 64).
  **A SAMPLED CHECK, BOUNDED:** it sees any small fireball alive at those ticks within 48 (64) of him. The proof that none
  can exist is the READ (M4): every `SmallFireball` is made in `Blaze$BlazeAttackGoal.tick`, which `removeAllGoals`
  removes, and the Blaze is never given a target.
- **THE ONE ASK: "Did a small Blaze stay beside you and fire three bolts at a time?"** His answer, verbatim, is the gate's
  Ben half.

## A STACKED BOOT: WHAT THIS STACK MOVES IN GATE-tomes-2 (restated here; GATE-tomes-2 is not edited)

Grepped for each thing the stack changes (a weapon, a summon, two visuals, the summon lint, the SUMMONPROBE line):

- **R0c:** `58 visuals` → **60**; `29 weapons` → **30**; `Loaded 1 summon(s)` → **2**; `of 63 gear definitions` → **64**.
- **R0d:** `671 scenarios across 73 gates` → **681 across 74**.
- **The SUMMONPROBE line** gains ` entity=… scale=…` at its END: TH6cR and TB5R read `health=` and earlier fields only,
  which do not move.
- **No row of GATE-tomes-2 reads a weapon list, a loot pool or an enchant pool the lantern joins** (TB3R's table pools are
  the Blink Tome's; the lantern's roll pool is `unbreaking` alone).

## OWED (unit-held, listed, not skipped)

- The 24-block range's edge, a target beyond 24, the snap-back beyond 16, a directed order refused for range or sight,
  an order on a cow (refused, `passive`): `SummonSentryTest`, not staged.
- A second player's mobs, a relog, his death, quit or world change with a Blaze out (the removal hooks are kind-blind,
  `SummonSentryWiringTest`).
- Rain on the Blaze (refused as DROWNING, unchanged) and Peaceful (see OPEN FOR BEN): not staged.

## CC'S CALLS

1. **The gear score 120 in every row**, so no read value equals its authored one (192 ≠ 160, 36 ≠ 30).
2. **BL3's b3 at vanilla max 40** (custom 200), so its death lands inside the row on the 5th hit and the burst that ENDS is
   read; the other rows' mobs at 200 (custom 1000) so they live through the row.
3. **BL2 at G**, so the wolf's removal is a volume (`dx=16,dy=4,dz=16`) wholly inside the pad (`UNBOUNDED_KILL`).
4. **BL4's b4n off b4f's firing line**, so no bolt in flight at b4f strikes it when it appears.
5. **BL5 reads `tick − dropped_seen`** (a field added to the trace in #384) instead of predicting the drop's absolute tick.
6. **BL9 is a sampled check** with the READ as its proof (above).

## OPEN FOR BEN (SEAT PLACEHOLDERS 2026-12-01)

As the brief and the addenda list them: the 25 Ben named (it appears nowhere; every shot is 30); every distance measured
from the Blaze; a directed target kept against the prefer radius; range 24, shot gap 4, bolt speed 1.2, follow 4, teleport
back 16, hover height 1.5, hover standoff 2, hover speed 0.6; the bolt's look and sound; both ability names and descriptions
and the flavor; the summon's name; **water and rain refused** (it takes nothing); **a cow in a bolt's path is struck**;
**on Peaceful a Blaze is removed by vanilla** (READ: `blaze` is `notInPeaceful`, `Mob.checkDespawn` discards it; paper-api's
`Mob.setDespawnInPeacefulOverride(TriState)` would exempt one body; nothing built).

## R0b, RUN BEFORE COMMIT

**READ OFFLINE, 2026-12-01, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this tree (`./mvnw clean package`, the
suite green: 2961 core (1 skipped), 108 storage, 2752 paper):** `GATE-blaze-lantern-r0b.ps1` printed **12 PRESENT, 0
ABSENT; 1 ABSENT, 0 PRESENT; 3 PRESENT** (18 lines). `GATE-tomes-2-r0b.ps1` **6 / 0, 1 / 0, 3 / 0** and
`GATE-tomes-r0b.ps1` **23 PRESENT, 4 ABSENT** (21 + 2 PRESENT, 4 ABSENT, 29 lines), unchanged. As predicted. The absence
needle (`content/recipes/blaze_lantern.yml`) has its control: the same form finds `content/recipes/bone_whistle.yml`.
The class needles are specific on purpose: `scaleOf` (a method name), not the fragment ` scale=`, which may already
appear in the class.

## THE BRANCH'S MUTATIONS

2026-12-01, on the working tree. Each: one literal edit (a whole-file match that must occur exactly once), the line delta
against a pristine copy taken before it, the gate's two test classes run, restored by `cp`, `cmp` identical. The code's own
mutations are #383's (15) and #384's (11).

| mutation | rule | edit | red |
|---|---|---|---|
| KILLBOUND | every cleanup bounded to the pad's box | the wolf's volume kill → `kill @e[type=minecraft:wolf,distance=..8]` | the lint's `UNBOUNDED_KILL`; SAFETY's shape; BL2's step; the parse table |
| NOAI | every mob NoAI (SAFETY) | b3's `NoAI:1b` removed | the lint's `MOB_ACT_UNSTAGED`; SAFETY's shape; the parse table |
| VOID | the reach's void check | `preflight_void` back to tomes-2's `-8 -28 48 28 -3 1` | the setup's step |
| SAVEBLOCKS | the wall is saved and put back | BL5's `save_blocks` → a `note` | `bl5_…` *"save_blocks covers the wall"* |
| BL3READ | BL3's read between the third hit and the first burn | `wait: 20` → `26` | `bl3_…` *"expected 20"* |
| BL2WAIT | (c) after the whistle's cooldown | the `wait: 200` before (c) → `100` | `bl2_…` *"(c) after the whistle's cooldown: 119"* |
| PARSEROW | every command in the parse table | the `weather clear` row replaced | `everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` *"[weather clear]"* |

BL3READ's and BL2WAIT's edits span two lines whose FIRST lines are common context, so their marker counts (13/13, 3/3)
answer nothing; the line delta (1 each, against the pristine copy) is the reading.

**Not mutable offline:** every reading of a live body (the hover, the sight line, a bolt in a world, the probe's `scale=`).
The boot reads them.

## THE BOOT OF `6c024c7045ca`, 2026-12-01: THE READINGS (appended; no prediction above is edited)

Typed by Ben, once, after `tomes-2` in the same command: `/rpg selftest tomes-2+blaze-lantern` (`SELFTEST RUN START
tomes-2+blaze-lantern rows=13 selftest=6c024c70`, 07:25:34). Every row ran: no `SKIPPED`, no `ABORT`. The lines are read
from `run/logs/latest.log` of this boot, by their named fields. GATE-tomes-2's readings are in that file.

### THE CHECKLIST, TICKED

1. The seat's boot approval of `6c024c7045ca`; Ben's own "ready".
2. The heads on origin equal the seat's list: master `6fcc2eb77512`, #378 `2698c12d918a`, #379 `b7fa389ce481`, #380
   `1b8a42faf702`, #381 `9c4d98fb6ddf`, #382 `6b5b0b261473`, #383 `528089967fc2`, #384 `ab2e83de79e8`, #385 `6c024c7045ca`;
   CI `build completed success` on each by `headSha`. `git status --porcelain` empty; `HEAD` = `6c024c7045ca`. Before the
   boot, `check-crlf.sh`: `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text
   fixture still flagged; the sweep is not blind`; `swept 2128 files … 94 LF, 2034 CRLF, 0 MIXED`; `CLEAN`.
3. `java.exe count: 0`.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-01-pre-blaze-lantern` (a new folder): `run\world files=194
   copy=194`, `run\plugins\Rpg files=224 copy=224`; his player `.dat` 6554 bytes `5E97AD423A0E27F3…`, **wearing nothing**
   (its `equipment` compound empty); build file 775 bytes `ECE78D65EC2486CB…`; accessory file 95 bytes `FF48C3A3E4FB4DD8…`
   (`"entries": []`); profile 354 bytes `1B9E54180200D613…`, `archetypeId=mage elementId=fire souls=0 lifetimeXp=712611`.
   His XP bar (the `.dat`): `XpLevel 98`, `XpP 0.9019337`, `XpTotal 6122`.
5. Saved difficulty `normal`; overworld `total_ticks=25000` (`world/dimensions/minecraft/overworld/data/minecraft/
   world_clocks.dat`); `raining=0 thundering=0 rain_time=1 thunder_time=1 clear_weather_time=123821`. **A first reading
   took the top-level `world/data/minecraft/world_clocks.dat`, last written 2026-07-09 and reading 0: a stale file, not the
   live clock.** Recorded so the next booter reads the dimension's file.
6. `config line 12:   dev-pack-on-join: true`; no `run\rpgfight`.
7. "Booting now" sent in its own message, with "do NOT log in until I tell you R0 passed"; the boot ran on Ben's next
   message ("ok").
8. Boot as `tail -n +1 -f <scratchpad>/console.txt | ./scripts/dev-server.sh --refresh-content`; **deployed jar 07:01:18**
   (3205635 bytes), **`latest.log` first line 07:01:19**, read first; `Done (7.251s)` at 07:01:26.
9. R0 read by 07:02:10 with 0 `joined the game` lines; **"R0 PASSED" sent in its own message before he logged in. His first
   join: 07:25:24.**
10. After `/stop` (07:29:43; `Saving players` 07:29:43, `All dimensions are saved` 07:29:44, through `Awaiting termination
    of I/O pool`): `java.exe count: 0`. Step 9a: one `tail` before the kill, **`0`** after. Build file 775 bytes
    `ECE78D65EC2486CB…` and accessory file 95 bytes `FF48C3A3E4FB4DD8…`, **both byte-identical** to step 4. Profile 354 bytes
    `8B8D0D98B1C18352…`: it differs from the backup in `lastSeenEpochMillis` alone. Difficulty `normal`; `total_ticks=25000`,
    EQUAL; `raining=0 thundering=0`, EQUAL (`clear_weather_time=94811`, counted down). **His XP bar after: `XpLevel 98`,
    `XpP 0.9019337`, `XpTotal 6122`, EQUAL.**

### R0 — PASS

- **R0a:** `[Rpg] Build: 6c024c70`.
- **R0b:** on the deployed jar, `GATE-blaze-lantern-r0b.ps1` **12 PRESENT, 0 ABSENT; 1 ABSENT, 0 PRESENT; 3 PRESENT** (18
  lines). `GATE-tomes-2-r0b.ps1` **6 / 0, 1 / 0, 3 / 0** (12); `GATE-tomes-r0b.ps1` **21 / 0, 4 / 0, 2 / 0** (29).
- **R0c:** `Loaded 13 abilities, 60 visuals, 5 statuses, 7 elements, 39 enchants, 4 pools, 8 fragments, 7 aspects, 30
  weapons, 1 shields, 28 armor, 5 tools, 10 accessories, 7 mobs, …`; `Loaded 2 summon(s)`; `Mint-on-craft: 42 indexed, 42
  claiming, of 64 gear definitions`. `WARN]: [Rpg]` **0**. `Refusing` 0, `Skipping` 0, `SEVERE` 0, `Exception` 0,
  `declares behaviour:` 0, `Dev-only accessories not loaded` 0.
- **R0d:** exactly one `Selftest: dev server, 681 scenarios across 74 gates [melee-cell, …, tomes, tomes-2,
  blaze-lantern]`; `671 scenarios` and `73 gates` 0.
- **R0e:** `FIGHTWORLD sweep path=…\rpgfight folders=0`; `deleting` 0, `orphan` 0.
- **R0f:** both gates' tables fed together: 75 distinct commands (tomes-2's 47 and this gate's 45, 17 shared) and the
  control, between the two `say` lines. **The control alone failed to parse:** `Expected double`,
  `...ft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]<--[HERE]`. The 17 player commands replied as refusals of the console (11
  `Players only.`, 4 `No player was found`, 2 `Run this as a player.`); the 58 wrapped vanilla lines printed nothing. The
  replies logged at 07:02:10, before `[Server] PARSECHECK BEGIN`, as GATE-tomes-2's R0f predicted.

### THE RUN'S OWN LINES

- The setup: `PREFLIGHT ok box=-2..45 east -13..13 south air=2592/2592 floor solid=1296/1296`; **`PREFLIGHT void ok
  box=-28..48 east -28..28 south dy=-8..8 outside=2939 unloaded=0 read=49963 solid=0`**; `Set the weather to clear`; `Set
  minecraft:overworld to 18000 tick(s)`; `DIFFICULTY found=NORMAL set=NORMAL`.
- **`RUN RESTORED`:** `time=1000 weather=clear accessories=[-,-,-,-] souls=0 summons=0` and `builds=` EQUAL to `RUN
  CAPTURED`; `difficulty=NORMAL`; no `NOT-RESTORED`.
- **Every `SUMMON sentry` line names a staged body:** its eight targets are the eight zombies the rows summoned (b3, b4f,
  b4n, b5a, b5b, b6n, b6f, b7), each with its own `MOBSEED … zombie` line. No body outside the rows was named.

### THE ROWS, AS READ

| row | verdict | what was read |
|---|---|---|
| CU1 | **AUTO PASS** (selftest 6c024c70) | two `HELD clump_of_gold RAW_GOLD x1 name="Clump of Gold" [white, green] italic` lines, identical, lore as predicted word for word, last `"Uncommon Accessory" [green]` |
| BL1 | **AUTO PASS** | below |
| BL2 | **AUTO PASS but one clause: FAIL AS WRITTEN on the notice's CHANNEL** | below |
| BL3 | **FAIL AS WRITTEN on the shot ticks**; every other clause as written | below |
| BL4 | **AUTO PASS** | below |
| BL5 | **AUTO PASS** | below |
| BL6 | **AUTO PASS** | below |
| BL7 | **AUTO PASS on its binding clauses; its approximate figure NOT as written** | below |
| BL8 | **AUTO PASS** | below |
| BL9 | **AUTO PASS**, and Ben's answer | below |

**BL1.** `HELD blaze_lantern LANTERN x1 name="Blaze Lantern" [white, green] italic`, lore: `"Fire" [red]`, `"Gear Score:
120" [gray, aqua]`, `""`, `"Kindle the Blaze  Right-Click" [gold, yellow]`, the three description lines, `"Cooldown: 20.0s |
Mana Cost: 60" [dark_gray]`, `""`, `"Mark  Left-Click" [gold, yellow]` and its two lines, `""`, the flavor `[gray] italic`,
`""`, `"Uncommon Summoner Weapon" [green]` (no Unbreaking line rolled). `MANA current=100.000 … tick=32474`; `COOLDOWN start …
key=blaze_lantern/right_click base=400 … tick=32475` (U); **`SUMMON spawn … at=104.50 202.50 -5.50 summon=blaze_lantern_blaze
score=120 health=192.000 damage=36.000`** (F + (0, 1.5, −2)); **`MANA current=40.050 … tick=32476`**; **`SUMMONPROBE … alive=true
health=192.000/192.000 … dist_him=2.50 within=4.0:true target=none tier=none vanilla_target=none directed=none entity=blaze
scale=0.500`**; `ENTITIES SMALL_FIREBALL count=0`. The second press: `MANA current=100.000 … tick=32494`; **`REPLY "On cooldown
for 19.0s"`**; `MANA current=100.000 … tick=32496`; no second spawn, no second `COOLDOWN start`; the same body.

**BL2** (at G, `x=124.50`). (a) `COOLDOWN start … key=bone_whistle/right_click … tick=32547`; `SUMMON spawn … weapon=bone_whistle
… summon=bone_whistle_wolf score=120 health=120.000 damage=24.000`; `SUMMONPROBE … entity=wolf scale=1.000`. The lantern:
`MANA current=100.000 … tick=32553`; **`SUMMON refused owner=<him> weapon=blaze_lantern verdict=REFUSED_FULL max=1`**; **`REPLY
"You cannot summon more (max 1)." [red]`**; `MANA current=100.000 … tick=32555`; no lantern `COOLDOWN start`; one SUMMONPROBE,
the wolf's, `alive=true`. (b) `SUMMON removed … weapon=bone_whistle … cause=killed`; `REPLY "Killed <him>'s Wolf"`;
**`SUMMONPROBE none owner=<him> store=0`**; `COOLDOWN start … key=blaze_lantern/right_click … tick=32559` (t_b); `SUMMON spawn …
health=192.000`; `MANA 100.000 → 40.050`. (c) at 32766 (t_a + 219): **`SUMMON refused owner=<him> weapon=bone_whistle
verdict=REFUSED_FULL max=1`**, the same `REPLY`; no whistle `COOLDOWN start`; `MANA 100.000` both; the blaze `alive=true`. (d)
`COOLDOWN start … tick=32969` (**t_b + 410**); **`SUMMON spawn … body=6ca35b48…` then `SUMMON removed … body=0b1d64ee…
cause=replace`**; `MANA 100.000 → 40.050`; one SUMMONPROBE, the new body.
**NOT AS WRITTEN:** the gate predicted the notice as `actionbar "You cannot summon more (max 1)."`; it read as a CHAT line,
`REPLY "You cannot summon more (max 1)." [red]`, both times. The text is as predicted; the channel is not.

**BL3.** `MOBSEED … zombie gs=100 source=rolled max=200`; `PROBE tag=b3 … customHP=200.000/200.000 fireTicks=0`. U = 33025.
`SUMMON sentry … target=<b3> directed=false dist=6.185 dropped=- order_dropped=- last_seen=33025 dropped_seen=-
reason=acquired:nearest tick=33025` (A = U). The hits, each `authored=30.000 score=120 sent=36.000 crit=none class=0 level=0
element=fire`, at 33030 (H1 = U + 5), 33034, 33038. **At U + 20: `PROBE tag=b3 … customHP=92.000/200.000 fireTicks=113`.**
**`DOTTICK <b3> zombie status=scorch applier=<him> sent=10.000 cap=18.000`** at 33050 (H1 + 20) and 33070 (H1 + 40). The
second burst's hits at 33080 and 33084: it died on the 5th hit; **`SUMMON sentry … target=none … dropped=dead …
dropped_seen=33082 reason=dropped:dead tick=33084`**; **`SUMMON burst_end … victim=<b3> fired=2/3 burst=33076 tick=33084`**;
no `n=3/3 … burst=33076`. At U + 80: `PROBE tag=b3 none within 16 blocks`; `SUMMONPROBE … target=none`.
**NOT AS WRITTEN, THE SHOT TICKS:** predicted A, A + 4, A + 8 and A + 50, A + 54; read `n=1/3 tick=33025` (A), **`n=2/3
tick=33030` (A + 5)**, **`n=3/3 tick=33034` (A + 9)**, **`n=1/3 burst=33076 tick=33076` (A + 51)**, **`n=2/3 tick=33080` (A +
55)**. Read beside it: the first shot's `at=104.50 204.03 -5.50`, every later shot's `at=104.50 203.26 -5.50`; the first bolt
hit 5 ticks after it left, the later ones 4. In BL4, BL5 and BL6 (the Blaze already standing when the mob appeared) the bursts
read +0, +4, +8 exactly (BL4: 33164, 33168, 33172; BL5: 33298, 33302, 33306; 33348, 33352, 33356).

**BL4.** The press at 33154; b4f summoned at 33164: **`SUMMON sentry … target=<b4f> directed=false dist=17.066 …
reason=acquired:nearest tick=33164`**; its shots 33164, 33168, 33172. b4n summoned 20 later: **`SUMMON sentry … target=<b4n>
directed=false dist=7.953 … reason=switched:nearer tick=33184`**; no `burst_end` at the switch; `SUMMONPROBE … target=<b4n>`.
`PROBE tag=b4f … customHP=892.000/1000.000 fireTicks=107 dead=false`; `PROBE tag=b4n … customHP=1000.000/1000.000 dead=false`.
(After the reads, the row's own kills: b4n's next burst began at 33214 = 33164 + 50, then `dropped:dead` and `burst_end
fired=1/3`.)

**BL5.** `SUMMON sentry … target=<b5a> dist=8.139 … reason=acquired:nearest tick=33298`. b5b summoned, not taken.
`STAGE saved 20 blocks for the restore, box=4 0 -4 4 3 0`; `Successfully filled 20 block(s)` at W = 33312. **At W + 18:
`SUMMONPROBE … target=<b5a>`.** **`SUMMON sentry … target=<b5b> directed=false dist=10.112 dropped=sight order_dropped=-
last_seen=33332 dropped_seen=33310 reason=dropped:sight,acquired:nearest tick=33332`**: dropped_seen = W − 2, **tick −
dropped_seen = 22**. At W + 28: `SUMMONPROBE … target=<b5b>`. No shot at b5a after W (its last hit, 33312, was the third
shot of the burst fired before the wall).

**BL6.** `SUMMON sentry … target=<b6n> dist=5.220 … reason=acquired:nearest`. `DRIVE aim … target=<b6f> zombie d=14.866`;
`DRIVE reload held=blaze_lantern`; **`SUMMON sentry … target=<b6f> directed=true dist=15.724 … reason=switched:directed
tick=33451`**; at R + 4 and R + 44: **`SUMMONPROBE … dist_him=2.50 within=4.0:true target=<b6f> tier=directed
directed=<b6f>`**; no `SUMMON sentry` line between them.

**BL7.** `SUMMON sentry … target=<b7> dist=6.874 … reason=acquired:nearest`; before the move `SUMMONPROBE … dist_him=2.50
within=4.0:true target=<b7>`. `Teleported <him> to 112.500000, 201.000000, -3.500000`. **At M + 1: `SUMMONPROBE …
at=105.08 202.50 -5.35 dist_him=7.79 within=4.0:false target=<b7>`.** **At M + 30: `SUMMONPROBE … at=110.56 202.50 -3.99
dist_him=2.50 within=4.0:true target=<b7>`.** No `SUMMON teleport`.
**NOT AS WRITTEN, THE APPROXIMATE FIGURE:** M + 1's `dist_him` was predicted `≈8.38` (from its spawn point) and read **7.79**;
the same line's `at=105.08` is 0.58 east of the spawn point's 104.50.

**BL8.** In the row: **0 `SUMMON sentry` lines and 0 `SUMMON shot` lines**; `SUMMONPROBE … target=none`; **`PROBE tag=c8 … cow
customHP=50.000/50.000 fireTicks=0 dead=false`**.

**BL9.** **10 `ENTITIES SMALL_FIREBALL` lines in the gate, every one `count=0`** (nine at radius 48, BL9's at 64; the text above
counted "8, and BL9's": BL3 carries two). **Ben's answer, verbatim:** `ASK 1 question="Did a small Blaze stay beside you and fire
three bolts at a time?" answer="yes"`.

## NOTES AFTER THE MERGE OF #378 TO #385, 2026-12-01 (dated notes; appended; nothing above is edited)

### THE SEAT'S RULINGS ON THE BOOT OF `6c024c70` (2026-12-01)

1. **TB3R (GATE-tomes-2): FAIL AS WRITTEN on one clause**, the two `COOLDOWN start` lines predicted beside the recharges.
   The RULE it stood for is READ: `BLINK recharge` at B1 + 1200 and B1 + 2400, one at a time; three blinks, the fourth
   refused, the fifth at 1/3. The seat accepted a prediction of a trace line that nothing executed; the seat's miss. **The
   merge condition (a boot reads TB3R) was met.**
2. **BL2: FAIL AS WRITTEN on the notice's channel** (a chat `REPLY`, not the actionbar). Every rule read. The channel is the
   existing notice's, unchanged; OPEN FOR BEN.
3. **BL3: FAIL AS WRITTEN on the shot ticks** (A, A + 5, A + 9; A + 51, A + 55). Read with it: hits of 36.000, 92.000 at U +
   20, burns of 10, the death on the 5th hit, `burst_end fired=2/3`. BL4 and BL5 read +0, +4, +8 and +50 exactly. The
   seat's reading: the time-based rule fired at the first goal tick at or after its due tick, with the first decision on
   the other parity. A defect noted: the first shot left from y 204.03, the later ones from 203.26.
4. **BL7: PASS.** Its binding clauses read; the ≈8.38 was an approximate figure, not binding.

All other rows of both gates PASS as recorded. Both of Ben's answers: "yes".

### THE MERGE (Ben: "good to merge", given with the seat's merge approval, 2026-12-01)

Squashed bottom-up, each with its checks read on its head immediately before (every check `build COMPLETED SUCCESS`),
`--match-head-commit`, `scripts/check-absorbed.sh` ABSORBED with its control PASS (each verdict in its PR's conversation),
the next PR retargeted to master before its base was deleted, and rebased with `--onto` from its base's ORIGINAL tip with
patch ids and tree equal:

| PR | squash | tree |
|---|---|---|
| #378 | `5cb893ccc0e4955c194e96b5dcb636e24627e193` | `bd7ea8422ba4bd8734989332818cd9f2c27ad57e` |
| #379 | `499f46a39696518bba3ac4d62f3071ba3e9e9d6a` | `bc6e33ffb0c2b2b250f687df9cfa6eb6b6c591ba` |
| #380 | `8dd9bd297745c786a26d21a4d50e20079d6e951b` | `272d32cedfc0704cce3c0c23081e5d592a06c422` |
| #381 | `6a919c46421d5c0839c2164c6e40a2df58058136` | `40027ace3843c515f3bcb4f1c50e0139176b4661` |
| #382 | `56bc87c4726f2b9b06ed178cafd67cb1095d3778` | `419689aa2a01f2c0c43251a0097cdea6ea9a6718` |
| #383 | `26c69a946095a9bd76adada5aa28d361caa99cb3` | `d74552d9ae3b9464a6a8e14c67e70b355f4be0b9` |
| #384 | `cb7032e6609289e4b00cad3441f33ec7f08dfe96` | `449cfd5e8e14d0b9181b2f4951aa3d4804cbca39` |
| #385 | `3d58ee9beec24419ba0dfc2bb03b2e6dc7ae30c9` | `64ab4f19d8545279b4914752ebe5e0d111617151` |

**Master's tree after the last squash equals `64ab4f19d8545279b4914752ebe5e0d111617151`**, as the seat required. Every
branch of the stack is deleted from origin (`git ls-remote --heads origin <branch>` empty for each).

### TWO READS THE RULINGS ASKED FOR

**Which code writes `COOLDOWN start … key=accessory:blink`, and why none is written at a recharge (READ, the source at
`3d58ee9b`).** Its only writer is `BlinkTomes`' blink path (the charge spent, under `B2: ONE CHARGE SPENT`): `start.line(…,
COOLDOWN_KEY, now)` is logged only when that spend STARTS a recharge, `was.rechargeEnd() == BlinkCharges.NONE &&
after.rechargeEnd() != BlinkCharges.NONE`. A charge coming back is settled by `BlinkTomes.settled`, which logs only
`BLINK recharge` lines (`rechargeLine`), and `BlinkCharges.settle` rolls the next recharge on inside the state with no
`COOLDOWN start`. So on TB3R the one `COOLDOWN start` is B1's (the spend that began the first recharge); the two recharges
write none; and the fifth blink (a recharge already running) writes none, as TB3R step 9 predicted.

**The goal's first tick after `addGoal` (the parity in BL3).** READ, javap on the pinned 26.1.2 build 74 server jar,
`Mob.serverAiStep`: the goals tick through `tickRunningGoals(false)` (which skips our goal) only when BOTH `(tickCount +
getId()) % 2 != 0` AND `tickCount > 1` (`getfield tickCount; iconst_1; if_icmple` to `goalSelector.tick()`). **While
`tickCount <= 1`, `goalSelector.tick()` runs on either parity**, and it ticks running goals with `tickRunningGoals(true)`.
INFERRED from that and the readings: the Blaze cast with b3 already in sight made its first decision at its first entity
tick (U = 33025, `tickCount <= 1`), on the parity it would not keep; from `tickCount 2` on, the goal ran on one parity
only, so shot 2 (due 33029) fired at 33030 and shot 3 (due 33033) at 33034, the next burst (due 33075) at 33076. In BL4 and
BL5 the Blaze had stood for 10 ticks before its target appeared, so every decision was already on one parity: +0, +4, +8.

### OWED FOR THE NEXT STACK'S GATE (re-predicted from the executed facts above, in a NEW gate file; no frozen row edited)

- **TB3RR:** the recharge clause as it really traces: ONE `COOLDOWN start … key=accessory:blink` at the spend that starts
  a recharge, NONE at a recharge's return, and the `BLINK recharge` lines.
- **BL2R:** the refusal notice's real channel: `REPLY "You cannot summon more (max 1)." [red]`.
- **BL3R:** the burst ticks, predicted from the READ, in two cases: (a) the Blaze already standing when its mob appears
  (+0, +4, +8, +50 exactly), and (b) the cast with the mob already there (the first shot at the spawn tick, the next on the
  goal's parity: the first decision tick at or after each due tick).

### OWED CODE

- **The first shot's origin** when a sentry fires in its spawn tick: it left from y 204.03 (the eye before the scale took
  effect), the rest from 203.26.
- **The void check's height** against a 24-block reach: it reads ±8 only, short by 16 below and 20 above.
- **The snap-back teleport's free-space check:** none today; it can place the Blaze in a block.
- **The tooltip's unscaled 160 and 30** at any gear score (as the whistle's).
- **Peaceful removes a Blaze** (READ: `blaze` is `notInPeaceful`; `Mob.checkDespawn` discards it).
  `Mob.setDespawnInPeacefulOverride(TriState)` would exempt one body. OPEN FOR BEN.

### THE BOOTER'S NOTE (found on this boot)

**Read the clock from the dimension's file, `world/dimensions/minecraft/overworld/data/minecraft/world_clocks.dat`, never
the top-level `world/data/minecraft/world_clocks.dat`**, which was last written 2026-07-09 and reads `total_ticks=0`: a
stale file, not the live clock.
