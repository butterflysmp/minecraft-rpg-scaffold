# GATE — TOMES-2: THE RE-READ OF GATE-TOMES (TB3R, TH6cR, TB5R) (2026-12-01)

**Status: NOT RUN.** The re-read the seat's brief of 2026-12-01 asks for after the boot of `45b93314` (GATE-tomes,
frozen, its readings accepted). The stack: master, #378, #379 `b7fa389c`, #380 `1b8a42fa`, and `feat/tomes-gate` (#381),
whose new commits carry this gate. The scenario is `paper/src/main/resources/selftest/GATE-tomes-2.yml`. **Every
prediction below was written before any boot.** No boot without the seat's approval from origin and Ben's own "ready".
The queue, the lint, the click-label rule, SAFETY's shape, R3, D1, the mana reads and the parse table are held by
`TomesGate2CommandTest`; every figure is EXECUTED in `TomesGate2ArithmeticTest` (on the SHIPPED content).

**Why each row is here** (the seat's ruling on the readings):
- **TB3R:** GATE-tomes TB3 was VOID. Its click label `"Blink"` matched the input `"Blink Tome"` first; and its AI trigger
  could choose him before `mob_target`, whose 16-block search the landing then exceeded. **B2 at level III (three charges,
  the refused fourth, one charge back per 1200) has never been read by a boot. The stack does not merge until one does.**
- **TH6cR:** GATE-tomes TH6c was FAIL AS WRITTEN on its `before=` bound, which was estimated (102.600) and read 103.000.
- **TB5R:** GATE-tomes TB5's mana spend was NOT READ (no `probe_mana` in the row).
- **No other row is re-read, and why (R3's question, answered by execution):** the three readings that sat inside an
  ESTIMATED range (TH4 87.200, TH5 102.400, TH6c 103.000) were checked against the range COMPUTED from their own frozen
  steps (`TomesGate2ArithmeticTest.theFrozenReadings_lieInsideTheirComputedBounds`): all three inside, so TH4's and TH5's
  passes did not rest on luck. TB2's, TB4's and TB5's triggers were uncontrolled, but every line they read is the line
  the mechanism predicts (the luck was in whether the row could be read at all, and it was); TB6's trigger was NoAI,
  controlled already.

**GAME MODE: SURVIVAL.** **Every row is AUTO.** **ONE ASK**, at TB3R's end.

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest tomes-2
```

- Typed ALONE. Its setup takes him to the pad; he may stand anywhere when he types it.
- **He presses nothing.** In TB3R a gold TELL line says when to watch; he blinks three times in a row about eight seconds
  apart, and then, after about a minute and a half of nothing, once more. At the end he answers **ONE question**: "Did you
  blink three times in a row?" (3600 ticks to answer). Then `/stop`.
- Rows set his class, his RPG level, his vanilla XP bar, his saturation, his accessory slots and (TB5R) his Build cell;
  the setup empties his armour slots. The run's restore puts back his builds, class, souls, accessories (with their stored
  levels), XP bar, inventory, saturation, the time of day and the weather.
- **Zombies and his own wolf appear on the pad.** The Blink rows' zombies keep their AI and cannot move or hurt him.

**How long it runs (an ESTIMATE, the sum of the scenario's `wait:` steps, 3199 ticks, not a measurement;
`tr -d '\r' < GATE-tomes-2.yml | awk '/^  - wait:/{s+=$3} END{print s}'`, 2026-12-01):** about three minutes, plus each
kill's settle (up to 40 ticks each, eight kills), each row's CLEAN and his one answer.

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, F the stand point's block centre. **Every row begins at F.**
The interior is **x −2.5 .. 45.5, z −13.5 .. 13.5** from his feet; the setup's `preflight: "-2 -13 45 13"` is the whole
interior. G = F + (10, 0).

| row | what | where, from F | interior? | preflight? |
|---|---|---|---|---|
| all | him, at each row's start | F (0, 0) | yes | yes |
| TB3R, TB5R | him, before the tome and before every trigger | **(20, 0)** | yes | yes |
| TB3R, TB5R | each trigger zombie (WITH its AI, unarmed, still), summoned at its trigger step | **(23, 0)**, 3 east of him | yes | yes |
| TB3R, TB5R | him, after a blink: any spot the search can choose | THE LANDING | yes, every one | yes, every one |
| TH6cR | him, for the whole row | **G (10, 0)** | yes | yes |
| TH6cR | the NoAI zombie that hits the wolf by selector | (14, 3) | yes | yes |
| TH6cR, TB5R | his wolf | near where he whistles | its own | — |
| TB5R | him, for the refused press and the whistle | the landing | yes | yes |
| TB5R | him, for the accepted Smolder and its 105 ticks | **G (10, 0)**, by `return` then `tp @s ~10 ~ ~ -90 0` | yes | yes |

**THE AREA REACHES** (EXECUTED, `TomesGate2ArithmeticTest.areaReach_andTheLanding`, radii from content):

| row | what selects by radius | radius | centred on | reach | interior? | preflight? |
|---|---|---|---|---|---|---|
| TB5R | Smolder's four rings | 12 | G | x −2 .. 22, z −12 .. 12 | yes | yes |
| TH6cR | Radiant Pulse's heal | 8 | G | x 2 .. 18, z −8 .. 8 | yes | yes |
| TB3R, TB5R | the Blink's trigger, at each trigger | 5 | (20, 0) | x 15 .. 25, z −5 .. 5 | yes | yes |
| TB3R, TB5R | the Blink's trigger and clear checks after a landing | 5 | a pad floor cell | x −7 .. 50, z −18 .. 18 | NO | NO |

The last row READS hostile mobs and acts on none: **ACCEPTED for GATE-tomes by the seat (2026-12-01), stated, not
forbidden** (D3 binds what ACTS by radius). TB5R's trigger at (23, 0) is 13 from G, outside Smolder's 12 (executed).

### THE LANDING

As GATE-tomes' THE LANDING, unchanged: every blink of this gate is from (20, 0) with its trigger at (23, 0), at range 16
(Displacement 0 in both rows): **662 spots, every one on the interior's floor** (executed again here); the void preflight
proves nothing outside the footprint has a floor at any height a landing could take.

## R3 — A TRIGGER THE ROW CONTROLS

**READ (what is possible):**
- `mob_target: <tag>` (`SelfTestDrivers`) finds the nearest LIVING mob with that tag within **16** blocks and sets its
  target to him; with none, the row is **SKIPPED** with `no mob tagged <tag> within 16 blocks` (GATE-tomes TB3's line):
  it fails loudly.
- The Blink fires only for a hostile mob that is TARGETING him within 5 (READ, `Blinks`, #380's B6, read in GATE-tomes TB6:
  a NoAI zombie with no target blinked nothing over 40 ticks).
- `summon` with NBT gives a mob with its AI but no weapon (READ, `SummonCommand`).

**THE CONTROL (CC'S CALL):** **the trigger zombie is SUMMONED AT ITS TRIGGER STEP**, 3 east of him, and `mob_target` names
it in the same tick, with no step between (asserted). Before that step no hostile mob exists near him: the setup kills
stray hostiles within 64 and turns natural spawns off, and every earlier trigger is killed before the next is summoned
(asserted). So the blink happens at the first check after the trigger step, **B ∈ [M, M + 5]** (the check runs every 5
ticks), never before. **Before every trigger that follows a blink he is brought back to (20, 0)** (`return`, wait 2,
`tp @s ~20 ~ ~`, asserted), so `mob_target`'s target is always 3 from him and its 16-block search never depends on where
he landed. Summoning at the step was chosen over toggling `NoAI` with `data merge`: it needs no NBT READ and no second
command per trigger.

## R2 — A CLICK NAMES ITS CELL (code, in this branch)

**READ:** `click: <label>` matched every top-menu slot whose plain name STARTS WITH the label and clicked the FIRST in raw
order (`SelfTestDrivers`' CLICK arm); nothing checked a second match. GATE-tomes TB3's `"Blink"` therefore clicked slot 4,
`"Blink Tome"`, before slot 10, `"Blink I"`.

**THE RUN-TIME REFUSAL:** a label that more than one slot starts with is refused (`SelfTestClick.ambiguity`), logged as
**`DRIVE click AMBIGUOUS click "Blink" is ambiguous: it matches slot 4 "Blink Tome", slot 10 "Blink I"; name the cell by
its whole text`**, and the row is SKIPPED (VOID) with that line.

**THE LINT:** `ScenarioLint.clickLabels` (rule `CLICK_LABEL_PREFIX`) flags a `click:` label that is a prefix of the name of
an item the row itself put in the open menu with `shift_click: "bottom <id>"` (forgotten at a `close:`), the name from the
item's content file. **Run over every shipped gate (`ClickLabelLintTest`): it flags GATE-tomes TB3's two `"Blink"` clicks,
and nothing else.** GATE-tomes is frozen: TB3 is OWED, re-read here as TB3R, not edited. One id is NOT judged:
`iron_helmet` (an armour tier piece; its name is in the tier file, not a weapon or accessory file).

**In tomes-2** TB3R clicks `"Blink I"`, then `"Blink II"`: the cell's whole text at its current level.

## SAFETY — 0.000 (S-1 TO S-3)

- **No row wounds him.** No `rpg damage`, no `kill @s`, no `damage` but the wolf's (asserted). TH6cR hurts him only by
  raising his level (5: 100 of 120), which is no wound.
- **The triggers keep their AI and cannot hurt him** (executed): no weapon (summoned with NBT); contact at **1.428**
  blocks, each stands **3** east with `movement_speed` 0; `attack_damage` 0, seeded at **0.000**.
- **TB5R's Smolder cannot strike him** (READ, `CastExecutor.ringPass` skips the caster), and is cast at G.
- **A blink lands only on the pad's floor** (THE LANDING).
- **THE SUM: 0.000.**
- **The wolf's wound (TH6cR):** a NoAI zombie with `attack_damage` 10 hits it once by selector, priced **50.000** (EXECUTED
  in GATE-tomes); the wolf 100 → 50. Summons do not regenerate (READ in GATE-tomes' readings, TH3).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #378, #379, #380 and `feat/tomes-gate`, equal to what the seat
   diffed; CI green on each by `headSha`. `git status --porcelain` prints nothing; `git rev-parse HEAD` equals
   `feat/tomes-gate`'s.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-tomes-2`: `run\world`,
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

- **R0a:** `[Rpg] Build: <sha>`, `feat/tomes-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-tomes-2-r0b.ps1` **6 `PRESENT`, 0 `ABSENT`; then 1 `ABSENT`, 0 `PRESENT`;
  then 3 `PRESENT`** (12 lines); `GATE-tomes-r0b.ps1` **21 / 0, 4 / 0, 2 / 0**, unchanged.
- **The snapshot's lines:** `CAPTURED` and `RESTORED`, `accessories=`, `builds=`, `souls=`, `time=` and `weather=` EQUAL,
  no `NOT-RESTORED`.
- **R0c, RESTATED (no content file moved since GATE-tomes' boot):** `Loaded 13 abilities, 58 visuals, 5 statuses, 7
  elements, 39 enchants, 4 pools, 8 fragments, 7 aspects, 29 weapons, 1 shields, 28 armor, 5 tools, 10 accessories, 7 mobs,
  …` and `Mint-on-craft: 42 indexed, 42 claiming, of 63 gear definitions`, as GATE-tomes' boot read them. **0**
  `WARN]: [Rpg]`; none of `Refusing`, `Skipping`, `SEVERE`, `Exception`, `declares behaviour:`, `Dev-only accessories not
  loaded`.
- **R0d, RECOUNTED:** exactly one **`[Rpg] Selftest: dev server, 671 scenarios across 73 gates [melee-cell, …, tomes,
  tomes-2]`**. 73 files, 744 keys (`cat GATE-*.yml | tr -d '\r' | grep -cE '^[A-Za-z0-9_-]+:'`), 73 setups, so 671.
  Control: GATE-tomes' 740 + this gate's 4 (its setup, TB3R, TH6cR, TB5R) = 744. Controls: `668 scenarios` ABSENT,
  `72 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK:** as GATE-tomes' R0f, over the table below. **The replies are logged BEFORE the `[Server]
  PARSECHECK BEGIN` line** (READ at GATE-tomes' boot: a `say` broadcast is logged after the command replies), so the window
  read is every line from the first reply to END. **PREDICTED:** the control row alone fails to parse (`Expected double` …
  `<--[HERE]`); the 12 player commands reply as refusals of the console; the 35 wrapped vanilla lines print nothing.

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (47), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-tomes-2.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //; s/^\"(.*)\"$/\1/;
s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 47 (35 vanilla, 12 of ours: 10 `/rpg`, `build`, `enchanting`;
`TomesGate2CommandTest` asserts the 47; the rows generated from the same list). **New to the server's parser since
GATE-tomes' R0f:** the six `summon zombie ~3 ~ ~0 …` forms (tags `tr1` to `tr5`, `tb5r`) and their six `kill` forms.

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `build` | `build`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 2 | `damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw8,limit=1]` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw8,limit=1]` |
| 3 | `enchanting` | `enchanting`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 4 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 5 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 6 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 7 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 8 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 9 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 10 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 11 | `kill @e[tag=tb5r,distance=..48]` | `execute if entity @s run kill @e[tag=tb5r,distance=..48]` |
| 12 | `kill @e[tag=tr1,distance=..48]` | `execute if entity @s run kill @e[tag=tr1,distance=..48]` |
| 13 | `kill @e[tag=tr2,distance=..48]` | `execute if entity @s run kill @e[tag=tr2,distance=..48]` |
| 14 | `kill @e[tag=tr3,distance=..48]` | `execute if entity @s run kill @e[tag=tr3,distance=..48]` |
| 15 | `kill @e[tag=tr4,distance=..48]` | `execute if entity @s run kill @e[tag=tr4,distance=..48]` |
| 16 | `kill @e[tag=tr5,distance=..48]` | `execute if entity @s run kill @e[tag=tr5,distance=..48]` |
| 17 | `kill @e[tag=tw8,distance=..16]` | `execute if entity @s run kill @e[tag=tw8,distance=..16]` |
| 18 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 19 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 20 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 21 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 22 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 23 | `rpg give blink_tome` | `rpg give blink_tome`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 24 | `rpg give bone_whistle` | `rpg give bone_whistle`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 25 | `rpg give healing_tome` | `rpg give healing_tome`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 27 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 28 | `rpg mana set 0` | `rpg mana set 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 29 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 30 | `rpg playerxp set @s 10 levels` | `rpg playerxp set @s 10 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 31 | `rpg playerxp set @s 5 levels` | `rpg playerxp set @s 5 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 32 | `summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb5r","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb5r","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 33 | `summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tr1","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tr1","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 34 | `summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tr2","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tr2","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 35 | `summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tr3","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tr3","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 36 | `summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tr4","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tr4","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 37 | `summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tr5","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tr5","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 38 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw8","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw8","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` |
| 39 | `time set 18000` | `execute if entity @s run time set 18000` |
| 40 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 41 | `tp @s ~10 ~ ~ -90 0` | `execute if entity @s run tp @s ~10 ~ ~ -90 0` |
| 42 | `tp @s ~20 ~ ~` | `execute if entity @s run tp @s ~20 ~ ~` |
| 43 | `xp query @s levels` | `execute if entity @s run xp query @s levels` |
| 44 | `xp set @s 0 points` | `execute if entity @s run xp set @s 0 points` |
| 45 | `xp set @s 16 levels` | `execute if entity @s run xp set @s 16 levels` |
| 46 | `xp set @s 25 levels` | `execute if entity @s run xp set @s 25 levels` |
| 47 | `xp set @s 40 levels` | `execute if entity @s run xp set @s 40 levels` |
<!-- PARSE-TABLE-END -->

## THE CLOCK

As GATE-tomes' CLOCK. **E** is the equip's tick, **M** a `mob_target`'s (its `DRIVE mob_target … tick=M` line). A blink
lands in **[M, M + 5]**. **B1** is TB3R's first blink's tick. A charge comes back 1200 after the spend that started its
recharge, the next starting at once (READ and executed: `BlinkCharges`), logged `BLINK recharge … tick=<the tick it came
back>` at the first check that sees it. **A kill step settles** up to 40 ticks until no dying body is left (READ,
`SelfTestRun`, `SelfTestStaging.SETTLE_CAP_TICKS`), so M2 − M1 is 140 plus a settle: every TB3R prediction holds for a
settle from 0 to 40 (executed at both ends). Regen pays 0.2 every 20 ticks (`HealthRegenSystem.REGEN_PERIOD_TICKS`); a max
raise and a pulse's start each land within one 5-tick reconcile pass.

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST tomes-2 <row> START` and its `DONE`. Every row stages itself.

### TB3R — BLINK RAISED AT THE TABLE; THREE BLINKS IN A ROW; THE FOURTH REFUSED; ONE CHARGE BACK AT A TIME (B2)

1. **The table** (level 10, `/enchanting`, power 0): `SLOT 4 BOOK name="Blink Tome"` lore B(1,0,0); **`SLOT 10 ENDER_PEARL
   name="Blink I"`**, lore `"1 charge, back 60s after use"`, `""`, `"Active on this item."`, `"Click to raise its level --
   910 XP."`; `SLOT 12 "Mirage"`, `SLOT 14 "Displacement"`, each `"Locked. Click to unlock at I -- 352 XP."`.
2. **`click: "Blink I"`** (wallet 25 levels, 0 points = 910): `DRIVE click … slot=10 "Blink I"`; REPLY **`Blink is now II
   for 910 XP. (2 charges, each back 60s after use)`** (EXECUTED); the dump: **`SLOT 10 … name="Blink II"`**, lore `"2
   charges, each back 60s after use"`, `""`, `"Active on this item."`, `"Click to raise its level -- 2920 XP."`.
3. **`click: "Blink II"`** (wallet 40 levels = 2920): `DRIVE click … slot=10 "Blink II"`; REPLY **`Blink is now III for 2920
   XP. (3 charges, each back 60s after use)`**; the dump: `SLOT 10 … "Blink III"`, no price line. **`xp query`: `0`.**
   **No `DRIVE click AMBIGUOUS` line.**
4. Closed: **`HELD blink_tome BOOK x1`, lore B(3,0,0)**: `"Blink III" [gray]`, `"" []`, `"When a hostile mob targeting you
   comes within 5 blocks," [gold]`, `"you teleport up to 16 blocks to safety and turn invisible for 6s." [gold]`, `"Casting
   or attacking ends the invisibility." [gold]`, **`"3 charges, each back 60s after use" [gold]`**, `"Mage class accessory"
   [gray]`, `"" []`, `"Rare Accessory" [blue]` (EXECUTED; the name as `HELD` prints it, with its `[white, …] italic` wrapper).
5. At (20, 0), equipped at E: `STAGE accessory equip … stored=blink_tome(blink=3,mirage=0,blink_range=0)`; `BLINK START …`.
   **At E + 40, no mob near: no `BLINK wearer=` line; `INVIS present=false`.**
6. **Three triggers**, each summoned at its step (M1 = E + 40; M2, M3 each 140 plus a settle after the last): for k = 1, 2,
   3, **`BLINK wearer=<him> tick=Bk trigger=zombie <trk's uuid> dist=3.000 from=<F + (20.5, 1, 0.5)> to=<a pad floor cell>
   safe=662 forgot=1 charges=<2/3, then 1/3, then 0/3> range=16 invisibility=120`**, Bk ∈ [Mk, Mk + 5]; at Mk + 8 **`INVIS
   present=true ticks=<120 − (Mk + 8 − Bk)> … blinked=true`**; **`BLINK END … tick=Bk+120 reason=expired`**. **ONE
   `COOLDOWN start … key=accessory:blink … ticks=1200 … tick=B1`**, at the first blink only (EXECUTED: a spend while a
   recharge runs starts none). Every landing: on the interior's floor, more than 5 from its trigger (THE LANDING).
7. **The fourth trigger** (M4): at M4 + 20 **`TARGET tag=tr4 … target=self`**, **no fourth `BLINK wearer=` line**, `INVIS
   present=false`. (M4 ≤ M1 + 540 < B1 + 1200, settles at their worst.)
8. **Nothing near him** (tr4 killed): **`BLINK recharge player=<him> charges=1/3 tick=B1+1200`** with **`COOLDOWN start …
   tick=B1+1200`** (the next recharge starting at once), before the read 800 ticks after the kill; **`BLINK recharge …
   charges=2/3 tick=B1+2400`** with `COOLDOWN start … tick=B1+2400`, before the read 1200 later; **no other `BLINK
   recharge` line in the row** (the third would come at B1 + 3600, after it). `INVIS present=false` at both reads.
9. **The fifth trigger** (M5): **`BLINK wearer=… charges=1/3 range=16 invisibility=120 safe=662 forgot=1`**, B5 ∈ [M5, M5 +
   5], **and no `COOLDOWN start`** (one runs); at M5 + 8 `INVIS present=true … blinked=true`.
10. **THE ONE ASK: "Did you blink three times in a row?"** His answer, verbatim, is the row's Ben half.

### TH6cR — REFUND I ALONE, ITS BOUND COMPUTED (T3)

1. `Unlocked Refund I and made it active for 352 XP. (+5 Radiant Pulse self-heal)`.
2. The wolf: `SUMMON spawn … health=100.000`; the hit's reply `Target is invulnerable to the given damage type`;
   **`SUMMONPROBE … health=50.000/100.000`**.
3. In one tick, after the kill: `rpg playerxp set @s 5 levels` (100 of 120, no wound) and `STAGE accessory equip slot=0
   id=healing_tome tick=E stored=healing_tome(radiant_pulse=1,pulsar=0,overflow=0,refund=1)`; **`PULSE start …
   interval=240 tick=T0`**, T0 ∈ [E, E + 5].
4. At **T0 + 240** (≤ E + 245, read at E + 250): **`PULSE fire … interval=240 ally=10 self=15 healed=2`**; **`PULSE heal
   target=<him> kind=self amount=15.000 before=b after=b+15.000`**, **b from 102.200 to 102.600** (11 to 13 payments of
   0.2, COMPUTED from the row's own steps: the raise in the equip's tick, no settle in the window, the raise and the pulse
   each within a reconcile pass; `th6cR_theBound_fromTheRowsOwnSteps`); **`PULSE heal …'s Wolf kind=summon amount=10.000
   before=50.000 after=60.000`**; `REGEN … customHP=<b + 15 + the payments since>/120.000`.

### TB5R — WHILE BLINKED: THE REFUSED CAST, THE WHISTLE, AND THE ACCEPTED CAST AT G, WITH THE MANA READ (B4)

1. The cell staged (Class → Mage, Element → Fire, Q → Smolder); `expect_cell` passes. **No `DRIVE click AMBIGUOUS` line**
   (READ: each label matches one slot in the Build screen's dump of 2026-11-28).
2. At (20, 0), equipped at E with no mob near: `BLINK START`, no blink. The trigger summoned at M = E + 10: **`BLINK
   wearer=… dist=3.000 … safe=662 forgot=1 charges=0/1 range=16 invisibility=120`**, B ∈ [M, M + 5]; at M + 8 `INVIS
   present=true … blinked=true`.
3. **The refused press, at the landing:** `Mana set to 0.`; **`MANA current=0.050 max=100.000 tick=X`** a tick after the
   set; Smolder's refusal (`actionbar "Smolder -- needs 80 mana, you have 0"`), no Smolder `COOLDOWN start`; **`MANA
   current=0.100 … tick=X+1`**: **0 spent** (one tick of regen, EXECUTED); no `BLINK END`; `INVIS present=true …
   blinked=true`.
4. **The whistle, at the landing:** `Mana refilled to 100.`; **`MANA current=100.000 …`**; `COOLDOWN start …
   key=bone_whistle/right_click`, `SUMMON spawn …`; **`MANA current=60.050 …`** a tick later: **40 spent**; no `BLINK
   END`; `INVIS present=true … blinked=true`.
5. **The move:** `Mana refilled to 100.`; **`MANA current=100.000`**; `DRIVE return <F>`; `Teleported … to <F.x + 10> <F.y>
   <F.z>`; `INVIS present=true … blinked=true`; **`MANA current=100.000`**: **0 spent on the move**.
6. **The accepted press at G**, at C: **`COOLDOWN start … key=smolder base=6000 … tick=C`** and **`BLINK END wearer=<him>
   tick=C reason=cast`**; **`MANA current=20.050 … tick=C+1`**: **80 spent** (EXECUTED); at C + 2 `INVIS present=false …
   blinked=false`.
7. **Smolder:** `SMOLDER cast`; four `SMOLDER pulse n=1..4`, 30 apart, every `origin=` G; **no ring hit line** (the trigger
   is 13 from G). Zero or more `SUMMON hit … victim=<the trigger>` (his wolf's own bites, as GATE-tomes TB5 read three),
   none from Smolder. The last front ends at C + 105; the row's clean comes at C + 112.

## OWED (unit-held, listed, not skipped)

- Another player's heal and summon; a relog; a death, quit or class change during a blink; a boss as a trigger.
- The 4th charge recharge (B1 + 3600) and a higher charge count: past the row; unit-held (`BlinkChargesTest`).
- `iron_helmet`'s name for the click-label lint (an armour tier piece); `click_material:` keeps first-match (not R2's
  subject; its labels are materials, not names): OPEN FOR THE SEAT.

## CC'S CALLS

1. **TB3R waits for the second charge** (B1 + 2400), with nothing near him, because "one at a time, the next starting at
   once" is what B2 rules, and only the second recharge line, stamped exactly 1200 after the first, shows the next one
   started at once; a fifth trigger then spends one of the two (charges=1/3). It costs about a minute.
2. **R3 by summoning each trigger at its step**, not by toggling `NoAI`: no NBT READ, one command per trigger.
3. **TH6cR raises his level in the equip's own tick, after the kill**, so its window holds no settle and the bound is exact.
4. **TB5R's mana reads** sit one tick before and one tick after each press (K1's rule), so each carries exactly one
   tick of regen (0.050), executed.
5. **The ask is at TB3R's end**, after its last trigger is gone: an ask in the middle would pause the steps while the
   recharge clock runs on, and the refused fourth trigger could come after the first charge was back.
6. **R2 refuses only `click:` (names)**; `click_material:` is unchanged (above).

## OPEN FOR BEN

As GATE-tomes' (unchanged): a relog refills his charges; charges come back one at a time, 60 s each; nothing shows his
charges; every wording and icon of both tomes; other players' summons are healed; raising Pulsar takes effect after the
pulse already due.

## R0b, RUN BEFORE COMMIT

**READ OFFLINE, 2026-12-01, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this tree (`./mvnw clean package`, the
suite green: 2927 core (1 skipped), 108 storage, 2719 paper):** `GATE-tomes-2-r0b.ps1` printed **6 PRESENT, 0 ABSENT; 1
ABSENT, 0 PRESENT; 3 PRESENT** (12 lines); `GATE-tomes-r0b.ps1` **21 / 0, 4 / 0, 2 / 0** (29 lines). As predicted. **The first
run of this script read one control ABSENT**: my needle for `recharge_ticks` was anchored at column 0 and the key is
indented under `blink:`. The needle was corrected to the indented key and the run repeated; the jar did not change. The
absence needle (`  - click: "Blink"`, ABSENT in tomes-2) has its own positive control: the same needle reads PRESENT in
GATE-tomes.yml, where TB3 has the bare word.

## THE BRANCH'S MUTATIONS (2026-12-01, on the working tree; restored by `cp`, `cmp` identical)

Each: one edit, its line delta against the copy taken before it, the gate's test classes run, restored by `cp`, `cmp`
identical.

| mutation | rule | edit | red |
|---|---|---|---|
| MR2-REFUSAL | R2: the run refuses an ambiguous label | `SelfTestClick.ambiguity` refuses only at 3 matches | `SelfTestClickTest.twoMatches_refused_namingEverySlot` *"but was: <Optional.empty>"* |
| MR2-LINT | R2: the lint | `clickLabels` compares with `equals` instead of `startsWith` | `ClickLabelLintTest.theControls`; `everyShippedGate_…` *"control: TB3's defect is found"* |
| MR2-LABEL | R2: tomes-2 clicks the cell | TB3R's `"Blink II"` → `"Blink"` | `ClickLabelLintTest` *"tomes-2 is clean"*; `TomesGate2CommandTest.lintClean_andTheClickLabelRule` |
| MR3-SAMETICK | R3: targeted in its summon's tick | a `wait: 1` between tr2's summon and its `mob_target` (an insertion: 0 lines removed, 1 added) | `r3_…` *"TB3R tr2: targeted in its own summon's tick"* |
| MR3-RETURN | R3: back at (20, 0) after a blink | the `return` before tr3 → `wait: 1` | `r3_…` *"tr3: back at (20, 0) first"* |
| MR3-KILL | R3: the previous trigger killed first | tr1's kill → `wait: 1` | `r3_…` *"TB3R tr2: the previous trigger is killed first"*; the parse table (47 → 46) |
| MTH6C-RAISE | TH6cR: no settle in the window | the raise moved before the wolf-hitter's kill | `th6cR_theBound_…` *"no settling kill inside the window"*; `th6cR_theRaiseInTheEquipsTick` |
| MTB5-MANA | TB5R: a mana read before each press | the read before the accepted press → `probe_self` | `d1_andTheManaReads` *"a mana read before each stone press"* |

**Not mutable offline:** `SelfTestDrivers.clickNamed`'s call into `SelfTestClick` (it needs a live menu). R0b reads its
string in the jar; a boot that hits an ambiguous label is its witness.

## THE BOOT OF `6c024c7045ca` (feat/blaze-lantern-gate), 2026-12-01: THE READINGS (appended on that branch; no prediction above is edited)

This gate ran FIRST in `/rpg selftest tomes-2+blaze-lantern` (`SELFTEST RUN START tomes-2+blaze-lantern rows=13
selftest=6c024c70`). The checklist, R0 (R0c and R0d as GATE-blaze-lantern restates them, R0f over both tables) and the
run's restore are recorded in GATE-blaze-lantern.md's readings, the same boot. **This gate's own R0 lines that this stack
moved were read as restated there, not as written above** (`60 visuals`, `30 weapons`, `of 64 gear definitions`, `681
scenarios across 74 gates`). R0b: `GATE-tomes-2-r0b.ps1` **6 PRESENT, 0 ABSENT; 1 ABSENT, 0 PRESENT; 3 PRESENT** (12 lines);
`GATE-tomes-r0b.ps1` **21 / 0, 4 / 0, 2 / 0** (29). Every row ran: no `SKIPPED`, no `ABORT`.

| row | verdict |
|---|---|
| TB3R | **every clause as written but ONE: the two `COOLDOWN start` lines predicted beside the recharges were not written** |
| TH6cR | **AUTO PASS** (selftest 6c024c70) |
| TB5R | **AUTO PASS** |

**TB3R** (`DONE ticks=2779`). The table: `SLOT 10 ENDER_PEARL name="Blink I" [white, green] italic lore=["1 charge, back 60s
after use" [gray]; "" []; "Active on this item." [green]; "Click to raise its level -- 910 XP." [gray]]`; `SLOT 12 …
"Mirage"` and `SLOT 14 … "Displacement"`, each `"Locked. Click to unlock at I -- 352 XP."`. **`DRIVE click … slot=10 "Blink
I"`**; **`REPLY "Blink is now II for 910 XP. (2 charges, each back 60s after use)"`**; `SLOT 10 … "Blink II"`, `"Click to raise
its level -- 2920 XP."`. **`DRIVE click … slot=10 "Blink II"`**; **`REPLY "Blink is now III for 2920 XP. (3 charges, each back
60s after use)"`**; `SLOT 10 … "Blink III"`, no price line. `REPLY "<him> has 0 experience levels"`. **No `AMBIGUOUS` line.**
`HELD blink_tome BOOK x1 …` with `"Blink III" [gray]` and **`"3 charges, each back 60s after use" [gold]`**. `STAGE accessory
equip slot=0 id=blink_tome tick=29037 stored=blink_tome(blink=3,mirage=0,blink_range=0)`; `BLINK START …`; at E + 40 no
blink, `INVIS present=false`.
- **The three triggers** (`DRIVE mob_target … tick=` M1 29077, M2 29237, M3 29397): **`BLINK wearer=<him> tick=29079 …
  dist=3.000 … safe=662 forgot=1 charges=2/3 range=16 invisibility=120`**, then `tick=29239 … charges=1/3`, then
  `tick=29399 … charges=0/3`: each Bk = Mk + 2, inside [Mk, Mk + 5]. At each Mk + 8: **`INVIS present=true ticks=114 …
  blinked=true`** (120 − 6). `BLINK END … tick=29199`, `29359`, `29519` (each Bk + 120) `reason=expired`. **ONE `COOLDOWN
  start … key=accessory:blink base=1200 … ticks=1200 … tick=29079`** (B1), at the first blink only. The landings, from F
  (104.5, −3.5): (21, −5), (6, −3), (14, −9), and the fifth's (6, −1): on the interior's floor, each more than 5 from its
  trigger at (23, 0).
- **The fourth trigger** (M4 29557): **`TARGET tag=tr4 … type=zombie target=self dead=false`**; **no fourth `BLINK wearer=`
  line**; `INVIS present=false`.
- **The recharges:** **`BLINK recharge player=<him> charges=1/3 tick=30279`** (B1 + 1200) and **`BLINK recharge … charges=2/3
  tick=31479`** (B1 + 2400); no other `BLINK recharge` line in the row; `INVIS present=false` at both reads.
- **NOT AS WRITTEN:** step 8 predicted **`COOLDOWN start … tick=B1+1200`** beside the first recharge and **`COOLDOWN start …
  tick=B1+2400`** beside the second. **Neither line exists**: the row's window holds exactly ONE `COOLDOWN start`, B1's.
  The recharges themselves read exactly 1200 apart, one at a time.
- **The fifth trigger** (M5 31597): **`BLINK wearer=<him> tick=31599 … charges=1/3 range=16 invisibility=120 safe=662
  forgot=1`**, **no `COOLDOWN start`**; at M5 + 8 `INVIS present=true ticks=114 … blinked=true`.
- **THE ONE ASK, Ben's answer verbatim:** `ASK 1 question="Did you blink three times in a row?" answer="yes"`.

**TH6cR.** `REPLY "Unlocked Refund I and made it active for 352 XP. (+5 Radiant Pulse self-heal)"`; `SUMMON spawn …
summon=bone_whistle_wolf score=100 health=100.000`; `REPLY "Target is invulnerable to the given damage type"`; **`SUMMONPROBE …
health=50.000/100.000`**. `rpg playerxp set @s 5 levels` then **`STAGE accessory equip slot=0 id=healing_tome tick=31865
stored=healing_tome(radiant_pulse=1,pulsar=0,overflow=0,refund=1)`**; **`PULSE start … interval=240 tick=31869`** (T0 = E + 4).
**`PULSE fire … interval=240 ally=10 self=15 healed=2 tick=32109`** (T0 + 240); **`PULSE heal target=<him> kind=self
amount=15.000 before=102.400 after=117.400`** (b inside the computed 102.200 to 102.600); **`PULSE heal target=<him>'s Wolf
kind=summon amount=10.000 before=50.000 after=60.000`**; `REGEN rate=0.200 saturation=0.0 customHP=117.400/120.000`.

**TB5R.** `CELL class=mage element=fire`; each click names its cell (`"Class: Mage"`, `"Mage"`, `"Element: Fire"`, `"Fire"`, `"Q:
Smolder"`, `"Smolder"`), no `AMBIGUOUS`. `STAGE accessory equip … tick=32194 stored=blink_tome(blink=1,…)`; `BLINK START`;
`DRIVE mob_target … tick=32204` (M = E + 10); **`BLINK wearer=<him> tick=32204 … dist=3.000 … safe=662 forgot=1 charges=0/1
range=16 invisibility=120`**; `INVIS present=true ticks=112 … blinked=true`. **The refused press:** `REPLY "Mana set to 0."`;
**`MANA current=0.050 … tick=32213`**; `REPLY actionbar "Smolder -- needs 80 mana, you have 0"`; no Smolder `COOLDOWN start`;
**`MANA current=0.100 … tick=32214`**; no `BLINK END`; `INVIS present=true`. **The whistle:** `MANA current=100.000 …
tick=32216`; `COOLDOWN start … key=bone_whistle/right_click …`; `SUMMON spawn …`; **`MANA current=60.050 … tick=32217`**;
`INVIS present=true`. **The move:** `MANA current=100.000 … tick=32218`; `DRIVE return 104.50 201.00 -3.50`; `Teleported … to
114.500000, 201.000000, -3.500000`; `INVIS present=true`; **`MANA current=100.000 … tick=32221`**. **The accepted press at C =
32221:** **`COOLDOWN start … key=smolder base=6000 … tick=32221`**; **`BLINK END … tick=32221 reason=cast`**; **`MANA
current=20.050 … tick=32222`**; `INVIS present=false … blinked=false`. **Smolder:** `SMOLDER cast … tick=32222`; `SMOLDER pulse
n=1..4` at 32222, 32252, 32282, 32312, every `origin=114.500 201.000 -3.500` (G); **no ring hit line**; three `SUMMON hit …
victim=<the trigger>` from his wolf.
