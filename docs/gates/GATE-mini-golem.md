# GATE — THE MINI GOLEM SEEDS (MG1 TO MG7), THE WHISTLE AT 20 S (BW1), AND THE OWED RE-READS (TB3RR, BL2R, BL3RA, BL3RB) (2026-12-01)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves it.** The one gate for the Mini Golem Seeds stack (the
seat's brief of 2026-12-01): #387 `feat/whistle-cooldown-20s`, #388 `feat/sentry-first-shot-eye`, #389
`feat/summon-vanguard-core`, #390 `feat/mini-golem-seeds`, #392 `feat/summon-drops-cleared` (ruling D), #393
`feat/kinetic-tremors-wielder-hit` (ruling K), and this branch, `feat/mini-golem-gate`, all on #386
`docs/blaze-lantern-merge-notes`. **Addendum 1 (the seat, 2026-12-01) and addendum 2 (Ben's words) win where they differ:
MG8 added, MG1's tooltip predicted whole, MG3 ruled OWED, every count restated.** The scenario is `paper/src/main/resources/selftest/GATE-mini-golem.yml`. **Every
prediction below was written before any boot.** No boot without the seat's approval from origin and Ben's own "ready". The
queue, the lint, SAFETY's shape, the press pattern and the parse table are held by `MiniGolemGateCommandTest`. Every
BINDING figure is EXECUTED in `MiniGolemGateArithmeticTest`, on the SHIPPED content and on the scenario's own waits (the
ticks between two steps are summed from the file, never typed). **No frozen gate is edited** (GATE-blaze-lantern,
GATE-tomes-2, GATE-summoner, GATE-armor-sets); the lines of them this stack moves are restated below.

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT** (the lesson of TB3R). Each row names the writer.

**GAME MODE: SURVIVAL.** **Every row is AUTO** (an AUTO reading is a reading of the server, never of the client). **ONE
ASK**, at the end (MG7).

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest mini-golem
```

- Typed ALONE, as one command. Its setup takes him to the pad. He may stand anywhere when he types it.
- **He presses nothing.** A gold TELL line in MG4 says what to watch. At the very end he answers **ONE question**: "Did a
  small Iron Golem stand between you and a zombie, then run in and knock one into the air?" (1200 ticks to answer). Then
  `/stop`.
- Rows set his class (mage), his RPG level, his max summons (reset to 1), and the gear score of what they give. The setup
  empties his armour slots and sets night and clear weather. The run's restore puts back his inventory, class, level,
  summons cap, accessories, builds, time of day and weather.
- **Zombies, his wolf, a small Blaze and a small iron golem appear on the pad.** Every zombie is NoAI except the four that
  must target him (TB3RR's two triggers, MG4's and MG5's threats), which keep their AI with **attack 0 and speed 0**: they
  cannot move or hurt him.

**How long it runs (an ESTIMATE, the sum of this scenario's `wait:` steps, 2691 ticks, not a measurement;
`tr -d '\r' < GATE-mini-golem.yml | awk '/^  - wait:/{s+=$3} END{print s}'`, 2026-12-01, after addendum 1's MG8):** about
two and a quarter minutes, plus up to 40 ticks of settle after each of its **14** kill steps (`grep -c '^  - cmd: "kill '`;
at most 560), each row's CLEAN and his answer (up to 1200). **THE GATE'S TOTAL TICKS: 2691 of waits; at most 2691 + 560 +
1200 = 4451 with every settle and the whole answer window** (the CLEANs not counted). *Corrected 2026-12-01: the first
draft counted "8 tagged kills (at most 320)"; it had 13 kill steps (the setup's five included), so its bound was short by
200.*

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, y up from his feet. **Every row begins at F, facing east.** The
interior is **x −2 .. 45, z −13 .. 13**, and the setup's `preflight: "-2 -13 45 13"` is the whole interior. G = F + (20, 0).
**His golem is born 2 on his LEFT, level** (facing east, so north): **F + (0, 0, −2)** (`SummonService`, CC'S CALL). His
Blaze at its hover point **F + (0, 1.5, −2)**.

| row | his stand | the mobs (feet, from his feet) | the summon's box | the reach box | interior? | preflight? |
|---|---|---|---|---|---|---|
| TB3RR | G (20, 0) | tq1, tq2 at G + (3, 0) | none (no summon) | none (a blink lands on the floor: GATE-tomes-2's LANDING) | yes | yes |
| BL2R | G | none | his wolf, within 8 of G: x 12..28, z −8..8 | none (no bolt) | yes | yes |
| BL3RA | F | b3a (6, −2) | the Blaze, within 4: x −4..4, z −4..4, y 0..4 | x −28..28, z −28..28 | yes | yes |
| BL3RB | F | b3b (6, −2) | as BL3RA | as BL3RA | yes | yes |
| BW1 | F | none | his wolf, within 8: x −8..8, z −8..8 | none | yes | yes |
| MG1 | F | none | the golem, within 8: x −8..8, z −8..8 | none (no target) | yes | yes |
| MG2 | F | none | none | none | yes | yes |
| MG4 | F | m4 (16, 0), AI | within 8 of him | x −28..36, z −28..28 (bolt range 20 from x −8..16) | yes | yes |
| MG5 | F | m5 (8, 0), AI | to m5: x −8..9, z −8..8 | none (no bolt while charging) | yes | yes |
| MG6 | F | m6 (6, 3), NoAI | within 8 of him | none (never a target) | yes | yes |
| MG8 | G (20, 0) | k8 G + (4, 3), NoAI, attack 80 | the golem, within 8 of G: x 12..28, z −8..8; its selector `distance=..8` | none (it dies; the item read: 12 of G, x 8..32, z −12..12) | yes | yes |
| MG7 | F | m7 (15, 0), NoAI | to m7: x −8..16, z −8..8 | none (charging) | yes | yes |

### THE REACH (as ruled for GATE-blaze-lantern)

EXECUTED, `MiniGolemGateArithmeticTest.theReach_…`. The golem's box over every row: within its guard radius 8 of him, and
out to MG7's m7 at 15 east; a bolt flies `bolt_range` 20 from it: **x −28..35, z −28..28**. The Blaze's (BL3RA, BL3RB):
**x −28..28, z −28..28**. The setup's **`preflight_void: "-28 -28 48 28 -8 8"`** (GATE-blaze-lantern's) reads every column
outside the pad's footprint over that x and z: **yes**, for every row.

**THE TOOL CANNOT COVER Y, AND BY HOW MUCH:** `SelfTestVoid.parse` refuses a height beyond 8 of his feet (the test's
control: `-9` is refused). The golem's bolt reach in y is ±20 of its box (y 0..2), so **−20..22**: covered from **−8 to
+8**, **short by 12 below and 14 above**. The Blaze's, as GATE-blaze-lantern: **short by 16 below and 20 above**. The pad
floats at floor y 200 (`SelfTestPadShape.FLOOR_Y`), which the check does not read.

## SAFETY — 0.000 (S-1 TO S-3), EVERY TERM EXECUTED (`MiniGolemGateArithmeticTest.safety_…`)

- **S-1, no row wounds him** (asserted, `MiniGolemGateCommandTest`): no `rpg damage`, no `kill @s`, and no `damage` but
  MG8's ONE, whose target is his golem by type (`@e[type=minecraft:iron_golem,distance=..8,limit=1,sort=nearest]`),
  dealt by k8, a NoAI zombie (it cannot act on him; its attack 80 reaches only the golem, through that command).
- **Every mob is NoAI, or unarmed and still** (asserted on every `summon`): the four with AI are summoned with
  `attack_damage` 0 and `movement_speed` 0, each targeted in its own summon's tick; **their seeded attack is 0.000**
  (EXECUTED, `MobScaling.attackDamage` on `MeleeSeed.attack(0.0)`); the nearest stands 3 from him, **contact needs 1.428**
  (EXECUTED).
- **His wolf, Blaze and golem cannot hurt him** (EXECUTED): `harms(SUMMON, PLAYER)` is false, and a bolt PASSES THROUGH him
  (`refusedSummonCell(SUMMON, PLAYER)`). The golem has no vanilla attack (every goal removed, `ATTACK_DAMAGE` 0, never a
  target: READ, G7 b).
- **S-2:** no wound, so nothing is executed against his health. **S-3:** the pad's score, 120, in every row.
- **THE SUM: 0.000** (≤ 20.000).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #386, #387, #388, #389, #390 and `feat/mini-golem-gate`, each
   equal to what the seat diffed; CI green on each by `headSha`. `git status --porcelain` prints nothing; `git rev-parse
   HEAD` equals `feat/mini-golem-gate`'s.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-mini-golem`: `run\world`,
   `run\plugins\Rpg` with their file and copy counts; his player `.dat` with its bytes, **and what he wears**; his build
   file's and accessory file's bytes and hash; his profile's `archetypeId`, element, `souls` and `lifetimeXp`; his XP bar.
5. **The world's saved difficulty, time and weather** (`level.dat`; **the dimension's**
   `world/dimensions/minecraft/overworld/data/minecraft/world_clocks.dat`, never the stale top-level one; `weather.dat`),
   before and after.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a); **the deployed jar's mtime and `latest.log`'s first-line time
   read and recorded BEFORE any other line.**
9. R0 read on this boot's log, R0f included; **"R0 PASSED" in its own message the moment the last R0 line is read.** His
   first `joined the game` time reported beside R0's.
10. After his `/stop`: the clean-stop lines, no `java` process; the feeder stopped and counted (step 9a); his files and
    the world read again.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/mini-golem-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-mini-golem-r0b.ps1` **19 `PRESENT`, 0 `ABSENT`; then 1 `ABSENT`, 0
  `PRESENT`; then 4 `PRESENT`** (26 lines; addendum 1 added rulings D and K, MG8 and one control).
- **The snapshot's lines:** `CAPTURED` and `RESTORED`, `accessories=`, `builds=`, `souls=`, `time=` and `weather=` EQUAL,
  `summons=` as the run left it, no `NOT-RESTORED`.
- **R0c, RESTATED (this stack moves it):** `Loaded 13 abilities, **62** visuals, 5 statuses, 7 elements, 39 enchants, 4
  pools, 8 fragments, 7 aspects, **31** weapons, 1 shields, 28 armor, 5 tools, 10 accessories, 7 mobs, …`; **`Loaded 3
  summon(s)`**; the recipes **9** (was 8; `BoltorRecipeTest`); `Mint-on-craft: 42 indexed, 42 claiming, of **65** gear
  definitions` (a recipe never populates the material axis, so 42 and 42 stand; `BootCountLinesTest`). **0** `WARN]:
  [Rpg]`; none of `Refusing`, `Skipping`, `SEVERE`, `Exception`, `declares behaviour:`, `Dev-only accessories not loaded`.
- **R0d, RECOUNTED:** exactly one **`[Rpg] Selftest: dev server, 693 scenarios across 75 gates [melee-cell, …,
  blaze-lantern, mini-golem]`**. 75 files, 768 keys (`cat GATE-*.yml | tr -d '\r' | grep -cE '^[A-Za-z0-9_-]+:'`), 75
  setups, so 693. Control: 755 + this gate's 13 (its setup and 12 rows) = 768. Controls: `681 scenarios` and
  `692 scenarios` ABSENT, `74 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK:** as GATE-blaze-lantern's R0f, over this gate's table. **The replies are logged BEFORE the
  `[Server] PARSECHECK BEGIN` line**, so the window read is every line from the first reply to END. **PREDICTED:** the
  control row alone fails to parse (`Expected double` … `<--[HERE]`); the player commands reply as refusals of the
  console; the wrapped vanilla lines print nothing.

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (54), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-mini-golem.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 54 (40 vanilla, 14 of ours: 12 `/rpg`, and `enchanting`
and `recipes`, which open our screens; `MiniGolemGateCommandTest` asserts the 54; MG8 added three: its zombie, its
`damage` and its kill; the rows generated from the same list).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `damage @e[type=minecraft:iron_golem,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=k8,limit=1]` | `execute if entity @s run damage @e[type=minecraft:iron_golem,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=k8,limit=1]` |
| 2 | `enchanting` | `enchanting`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 3 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 4 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 5 | `give @s minecraft:carved_pumpkin 1` | `execute if entity @s run give @s minecraft:carved_pumpkin 1` |
| 6 | `give @s minecraft:iron_ingot 4` | `execute if entity @s run give @s minecraft:iron_ingot 4` |
| 7 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 8 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 9 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 10 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 11 | `kill @e[tag=b3a,distance=..48]` | `execute if entity @s run kill @e[tag=b3a,distance=..48]` |
| 12 | `kill @e[tag=b3b,distance=..48]` | `execute if entity @s run kill @e[tag=b3b,distance=..48]` |
| 13 | `kill @e[tag=k8,distance=..48]` | `execute if entity @s run kill @e[tag=k8,distance=..48]` |
| 14 | `kill @e[tag=m4,distance=..48]` | `execute if entity @s run kill @e[tag=m4,distance=..48]` |
| 15 | `kill @e[tag=m5,distance=..48]` | `execute if entity @s run kill @e[tag=m5,distance=..48]` |
| 16 | `kill @e[tag=m6,distance=..48]` | `execute if entity @s run kill @e[tag=m6,distance=..48]` |
| 17 | `kill @e[tag=m7,distance=..48]` | `execute if entity @s run kill @e[tag=m7,distance=..48]` |
| 18 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 19 | `kill @e[tag=tq1,distance=..48]` | `execute if entity @s run kill @e[tag=tq1,distance=..48]` |
| 20 | `kill @e[tag=tq2,distance=..48]` | `execute if entity @s run kill @e[tag=tq2,distance=..48]` |
| 21 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 22 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 23 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 24 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 25 | `recipes` | `recipes`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `rpg gearscore set 120` | `rpg gearscore set 120`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 27 | `rpg give blaze_lantern` | `rpg give blaze_lantern`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 28 | `rpg give blink_tome` | `rpg give blink_tome`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 29 | `rpg give bone_whistle` | `rpg give bone_whistle`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 30 | `rpg give mini_golem_seeds` | `rpg give mini_golem_seeds`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 31 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 32 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 33 | `rpg maxsummons reset` | `rpg maxsummons reset`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 34 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 35 | `rpg playerxp set @s 10 levels` | `rpg playerxp set @s 10 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 36 | `rpg playerxp set @s 2 levels` | `rpg playerxp set @s 2 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 37 | `rpg playerxp set @s 3 levels` | `rpg playerxp set @s 3 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 38 | `summon zombie ~15 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m7","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~15 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m7","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 39 | `summon zombie ~16 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~16 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` |
| 40 | `summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tq1","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tq1","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 41 | `summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tq2","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tq2","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 42 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k8","selftest"],attributes:[{id:"minecraft:attack_damage",base:80.0}]}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k8","selftest"],attributes:[{id:"minecraft:attack_damage",base:80.0}]}` |
| 43 | `summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 44 | `summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3b","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3b","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 45 | `summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m6","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m6","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 46 | `summon zombie ~8 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m5","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~8 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m5","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` |
| 47 | `time set 18000` | `execute if entity @s run time set 18000` |
| 48 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 49 | `tp @s ~20 ~ ~` | `execute if entity @s run tp @s ~20 ~ ~` |
| 50 | `tp @s ~20 ~ ~ -90 0` | `execute if entity @s run tp @s ~20 ~ ~ -90 0` |
| 51 | `weather clear` | `execute if entity @s run weather clear` |
| 52 | `xp set @s 0 points` | `execute if entity @s run xp set @s 0 points` |
| 53 | `xp set @s 25 levels` | `execute if entity @s run xp set @s 25 levels` |
| 54 | `xp set @s 40 levels` | `execute if entity @s run xp set @s 40 levels` |
<!-- PARSE-TABLE-END -->

## THE CLOCK

- **U** is a row's press (its `DRIVE use` line, and the cast's `COOLDOWN start … tick=U`: a right-click's cast lands in the
  press's tick, K1). **M** a `mob_target`'s tick (its `DRIVE mob_target` line); **S** a summon command's tick.
- **Every summon's goal runs on EVERY OTHER server tick** (READ, GATE-blaze-lantern's notes: a Paper goal is ticked only when
  `(tickCount + getId()) % 2 == 0`, **except while `tickCount <= 1`, when it runs on either parity**). Every rule here is
  time-based against the tick, so a decision, a shot, a bolt and a hit each land on a goal tick of one parity, after the
  body's first tick.
- **A** is a summon's first decision that sees its target: the first goal tick at or after the mob appears (or is
  targeted), **A ∈ [S, S + 1]** or **[M, M + 1]**.
- **A kill step settles** up to 40 ticks until no dying body is left (`SelfTestRun`).

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST mini-golem <row> START` and its `DONE`. Every row stages itself (its level, an
empty inventory, cleared state, cooldowns and summons (`clear_state` removes his summons, READ: `SummonRemoval.CLEAR`),
empty accessory slots, a mage, max summons 1, the gear score 120).

### TB3RR — THE BLINK RECHARGE AS IT REALLY TRACES (GATE-blaze-lantern's notes, OWED; no ask)

The writers, READ at `3d58ee9b` (GATE-blaze-lantern's "TWO READS"): `COOLDOWN start … key=accessory:blink` is written ONLY by
`BlinkTomes`' spend path, and only when that spend STARTS a recharge (`was.rechargeEnd() == NONE && after.rechargeEnd() !=
NONE`); a charge coming back is logged by `BlinkTomes.settled` as `BLINK recharge` alone, and `BlinkCharges.settle` rolls
the next recharge on inside the state with no `COOLDOWN start`.

1. **To Blink III at the table, as TB3R** (GATE-tomes-2 TB3R steps 1 to 4, the same clicks and the same lines, read there).
2. **Two triggers at G** (tq1 at M1 = E + 40, tq2 at M2, 140 plus a settle after): **`BLINK wearer=<him> … charges=2/3 …`**
   at B1 ∈ [M1, M1 + 5], then **`charges=1/3`** at B2 ∈ [M2, M2 + 5].
3. **EXACTLY ONE `COOLDOWN start … key=accessory:blink … ticks=1200 … tick=B1`** in the row: at the first spend; **NONE at
   the second spend** (a recharge already runs; EXECUTED through `BlinkCharges`).
4. **EXACTLY ONE `BLINK recharge player=<him> charges=2/3 tick=B1+1200`**, and **NO `COOLDOWN start` at that tick** (the next
   recharge rolls on inside the state).
5. **The read at M1 + 1240** (EXECUTED from the file's waits; plus the two kills' settles, 0 to 80): after B1 + 1200 at the
   latest first blink (M1 + 5 + 1200 = M1 + 1205), before B1 + 2400 at the longest settles (M1 + 1320): **`INVIS
   present=false`**, and **no second `BLINK recharge` line**. The row stops there (the second recharge was read on
   2026-12-01).

### BL2R — THE CAP'S NOTICE IN ITS REAL CHANNEL (OWED), at G, max_summons 1

The writer, READ: `SummonNotice.notify` sends `player.sendMessage(Component.text(notice, NamedTextColor.RED))`: a chat REPLY,
red; the text is `SummonService.notice` (EXECUTED by reflection).

1. The whistle at t_a: `SUMMON spawn … weapon=bone_whistle … summon=bone_whistle_wolf score=120 health=120.000
   damage=24.000`; at t_a + 5 ONE `SUMMONPROBE weapon=bone_whistle … alive=true … entity=wolf scale=1.000`.
2. The lantern at t_r: `MANA current=100.000 … tick=t_r−1`; **`SUMMON refused owner=<him> weapon=blaze_lantern
   verdict=REFUSED_FULL max=1`**; **`REPLY "You cannot summon more (max 1)." [red]`**; **no `COOLDOWN start …
   key=blaze_lantern/right_click`**; **`MANA current=100.000 … tick=t_r+1`**; ONE SUMMONPROBE, the wolf's, `alive=true`,
   no blaze.

### BL3RA — THE BURST, THE BLAZE STANDING WHEN ITS MOB APPEARS (OWED, case a)

The writer, READ: `SummonSentryGoal.shoot` logs `SUMMON shot … at=<the bolt's origin> … tick=<now>`; the origin is
`SummonBolt.eye`: the Blaze's feet + its SCALED eye (#388, S1).

1. Cast at U; the Blaze stands 10 ticks (EXECUTED); b3a summoned at S = U + 10.
2. **`SUMMON sentry … target=<b3a> … reason=acquired:nearest tick=A`**, **A ∈ [S, S + 1]**.
3. **`SUMMON shot … victim=<b3a> n=1/3 burst=A … tick=A`, `n=2/3 … tick=A+4`, `n=3/3 … tick=A+8`; `n=1/3 burst=A+50 …
   tick=A+50`, `n=2/3 … tick=A+54`** (EXECUTED on alternate ticks for A = S and A = S + 1).
4. **Every `SUMMON shot` line's `at=` y reads `203.26`** (the Blaze's feet 202.50, his + 1.5, + its eye 1.53 x 0.5;
   EXECUTED). Binding as long as the SUMMONPROBE's `at=` y reads 202.50 (its hover height, unchanged by #388).
5. REPORTED: `PROBE tag=b3a … customHP=` (1000 − 36 x the hits before it; its count of hits is not predicted, the read
   falling near the fifth bolt's flight).

### BL3RB — THE BURST, THE MOB ALREADY THERE (OWED, case b)

1. b3b summoned; the cast at U, 3 ticks later (EXECUTED: the mob first).
2. **`SUMMON sentry … target=<b3b> … reason=acquired:nearest tick=U`** (the Blaze's first tick: its goal runs at
   `tickCount <= 1` on either parity, READ).
3. **The shots, on the goal's one parity after its first tick** (EXECUTED both ways): **either `U, U+4, U+8; U+50, U+54`
   or `U, U+5, U+9; U+51, U+55`** — the first decision tick at or after each due tick; the boot of 6c024c70 read the second.
   Which one is decided by the body's entity id, so it is not predicted; **the five ticks must be one of the two lists**.
4. **Every `SUMMON shot` `at=` y reads `203.26`, THE FIRST INCLUDED** (S1: the boot of 6c024c70 read the first at 204.03).
5. REPORTED: `PROBE tag=b3b … customHP=`.

### BW1 — THE WHISTLE AT 20 S (W1)

1. **`HELD bone_whistle BONE x1 name="Bone Whistle"`**, its lore as `golden-lore.txt`'s block with `"Gear Score: 120"`
   after its element, and **`"Cooldown: 20.0s | Mana Cost: 40"`** (EXECUTED: 400 / 20).
2. The cast at U: `COOLDOWN start … key=bone_whistle/right_click base=400 … tick=U`; `SUMMON spawn … summon=bone_whistle_wolf
   score=120 health=120.000`; **`MANA current=100.000` → `60.050`** (EXECUTED through the real pool).
3. **The second press at U + 20** (EXECUTED from the file's waits): `MANA current=100.000 … tick=U+19`; **`REPLY "On
   cooldown for 19.0s"`** (400 − 20 = 380 ticks; EXECUTED); no second `SUMMON spawn`, no second `COOLDOWN start`; **`MANA
   current=100.000 … tick=U+21`**.

### MG1 — THE ITEM AND THE CAST

1. **`HELD mini_golem_seeds PUMPKIN_SEEDS x1 name="Mini Golem Seeds"`**, its lore WHOLE, in order (the golden lore's
   block, with the score line the give adds): **`"Kinetic"`**, **`"Gear Score: 120"`**, `""`, **`"Raise the Golem
   Right-Click"`**, `"Summons a small iron golem: 320 health."`, `"It strikes for 50 and knocks the mob up,"`, `"and fires a
   bolt of 25 every 3s from afar"`, `"(x gear score / 100). Recast to replace it."`, **`"Cooldown: 20.0s | Mana Cost:
   45"`**, `""`, **`"Charge  Left-Click"`**, `"Sends your golem at the mob you point at"`, `"(up to 32 blocks)."`, `""`,
   `"Plant iron, reap a guardian."` (italic), `""`, last **`"Common Summoner Weapon"`**.
   **WHAT THE ROLL AT ACQUISITION CAN ADD, AFTER RULING K (#393):** its unique slot has NO candidate (`kinetic_tremors`
   requires a wielder's hit, which the seeds lack); its normal slots offer `unbreaking` alone; no weapon-specific enchant.
   So **AT MOST ONE extra line can appear, an `Unbreaking` line (I, II or III)**, placed as GATE-blaze-lantern BL1's
   (the same pool). **It CANNOT carry `Kinetic Tremors`, or any other enchant line.** (EXECUTED: `UniqueSlotContentTest`
   and `MASTER_POOLS`.)
2. **The cast at U:** `MANA current=100.000 … tick=U−1`; `COOLDOWN start … key=mini_golem_seeds/right_click base=400 …
   tick=U`; **`SUMMON spawn … weapon=mini_golem_seeds … summon=mini_golem score=120 health=384.000 damage=60.000`**;
   **`MANA current=55.050 … tick=U+1`**: **45 spent** (EXECUTED).
3. At U + 10: **`SUMMONPROBE weapon=mini_golem_seeds … alive=true health=384.000/384.000 … within=4.0:true target=none
   tier=none vanilla_target=none directed=none entity=iron_golem scale=0.500`**. ONE SUMMONPROBE line. No `SUMMON stance`
   line in the row (IDLE from birth).
4. **The second press at U + 20**: **`REPLY "On cooldown for 19.0s"`**; no second `SUMMON spawn`, no second `COOLDOWN
   start`; `MANA current=100.000 … tick=U+21`; the same ONE SUMMONPROBE body.

### MG2 — THE RECIPE MINTS IT

The Boltor recipe gate's route (READ there): `/recipes` offers what he can craft now; a click crafts it through
`InventoryCraft.craft` → `commitCraft`, logged `CRAFT minted`.

1. Before: **`INVENTORY mini_golem_seeds`** none. The menu's dump: **an entry named `"Mini Golem Seeds"`**.
2. **`DRIVE click … "Mini Golem Seeds"`**; **`CRAFT minted … mini_golem_seeds`**; after: **one slot holding
   `mini_golem_seeds`**; `HELD mini_golem_seeds PUMPKIN_SEEDS x1 name="Mini Golem Seeds"`, lore as MG1's (its gear score
   as minted, not predicted).

### MG3 — A VANILLA USE IS REFUSED: NOT STAGED, OWED (RULED: the seat's addendum 1, option (a))

**NO BOOT HAS READ A VANILLA REFUSAL OF THE SEEDS.** Not this gate's, and none before it: planting, the composter, a
chicken's food and a parrot's taming are refused only as the unit tests and the source read them.

**Why it is not staged:** no verb drives a right click on a block. READ: `USE` is a synthetic `PlayerInteractEvent
RIGHT_CLICK_AIR` (Scenario's verb list); a vanilla planting happens in `ServerPlayerGameMode.useItemOn`, which paper-api
cannot call without NMS. **UNIT-HELD:** `MintedSeedsUseTest` (the decisions; the listener's wiring in either hand; the
composter by click and by hopper; the chicken and the parrot through the entity guard's summoner clause) and the
placement guard every minted weapon already has (`onWeaponPlace`). **A block-click driver is OWED TOOLING**, not this
stack's (the seat, addendum 1).

### MG4 — SCREEN: A THREAT BEYOND 12 TARGETING HIM

m4 at (16, 0), its AI on, attack 0, speed 0; targeted at M (its summon's tick). Custom 1000 (200 x 5 at gs 100).

1. **`SUMMON target … target=<m4> why=targeting reason=acquired:targeting tick=A`**, A ∈ [M, M + 1] (the guard's decision on
   the golem's numbers: within the threat radius 20 of him; EXECUTED). Writer: `SummonVanguardGoal`, `SummonTrace.target`.
2. **`SUMMON stance … stance=screen from=idle target=<m4> directed=false dist_him=16.000 tick=A`** (EXECUTED: 16 of him,
   beyond 12). Writer: `SummonTrace.stance`.
3. **`SUMMON bolt … victim=<m4> … tick=A`, `tick=A+60`, `tick=A+120`** (the first as soon as it may: 16.125 from where it
   was born, inside 20; EXECUTED on alternate ticks). Three **`SUMMON hit … victim=<m4> authored=25.000 score=120
   sent=30.000 crit=none class=0 level=0 element=kinetic`** by M + 150 (the third bolt ≤ M + 121 flies ≤ 17 ticks; the
   fourth is not before M + 180; EXECUTED). Writer: `SummonBolt.launch`.
4. **No melee**: no `SUMMON hit … authored=50.000`, no `SUMMON knockup` in the row.
5. **At M + 150: `SUMMONPROBE … within=8.0:true target=<m4> tier=targeting … entity=iron_golem`**, and its `at=` within
   **2.0** (the stated tolerance: ARRIVE 1.0 + a node's half-diagonal 0.707 = 1.707; EXECUTED) **of F + (6, 0, 0)** in x and
   z (the screening point: min(6, 16 / 2) toward m4, level; EXECUTED). At M + 50 the same line is REPORTED (how far it has
   walked is not predicted).
6. **`PROBE tag=m4 … customHP=910.000/1000.000`** at M + 150 (1000 − 3 x 30; EXECUTED).
7. Allowed, not predicted: a `SUMMON target … reason=kept` line (if m4's own AI turns to the golem, its targeting reason
   lapses and the guard KEEPS it, G1).

### MG5 — CHARGE: A THREAT INSIDE 12 TARGETING HIM

m5 at (8, 0), its AI on, attack 0, speed 0; targeted at M.

1. **`SUMMON target … target=<m5> why=targeting reason=acquired:targeting tick=A`**; **`SUMMON stance … stance=charge
   from=idle target=<m5> directed=false dist_him=8.000 tick=A`** (EXECUTED: inside 12).
2. **Melee hits: `SUMMON hit … victim=<m5> authored=50.000 score=120 sent=60.000 crit=none class=0 level=0 element=kinetic
   tick=H1`**, then H1 + 20, H1 + 40, … (EXECUTED: 20 apart once in reach); **each followed by `SUMMON knockup … victim=<m5>
   strength=0.400 tick=<the same tick>`** (the file's `knock_up`; EXECUTED). Writer: `SummonVanguardGoal.strike`. H1 (when it
   first reaches it) is REPORTED.
3. **No `SUMMON bolt`** in the row (no bolt while charging; EXECUTED).
4. **`PROBE tag=m5 … customHP=`** = 1000 − 60 x (the `SUMMON hit … victim=<m5>` lines before it) (EXECUTED for 0 to 6).
5. **REPORTED, not binding: `AT tag=m5 … y=`** at M + 60 and M + 64 (its height after a knock-up; vanilla's 0.4 is scaled by
   its knockback resistance, ours is not: READ, G6).

### MG6 — NEVER A MOB THAT NEITHER HURT NOR TARGETS HIM (BEN: "6. A")

m6 at (6, 3), NoAI (it targets nobody), for 100 ticks after the golem's first 20:

- **No `SUMMON target`, no `SUMMON stance`, no `SUMMON bolt`, no `SUMMON hit` line in the row** (EXECUTED: the guard
  acquires nothing); **`SUMMONPROBE … target=none tier=none`**; **`PROBE tag=m6 … customHP=1000.000/1000.000`**.

### MG8 — A SUMMON'S DEATH DROPS NOTHING (RULING D; Ben: "1. Yes, no item drops"), at G

**THE DEATH IS STAGED BY A HIT, NOT `/kill`, BY THE READ (#392):** vanilla's `LivingEntity.kill` is
`hurtServer(genericKill)`, cause KILL, which `onSummonDamaged` CANCELS before removing the body (`SUMMON removed …
cause=killed`): no `EntityDeathEvent` fires and no loot table runs, so a `/kill` row would read `count=0` whatever the
listener did (a HOLLOW row). A summon's customHP reaching 0 is a REAL vanilla death (`MobDeathSystem`: `setHealth(0)`),
which runs the iron golem's loot table (3 to 5 iron, 0 to 2 poppies, no player condition).

The writers, READ: `RpgListeners.onSummonDeathDrops` (HIGHEST) writes `SUMMON drops_cleared`; `onSummonBodyDeath`
(MONITOR) removes it from the store, `SummonRemovals.remove(…, SummonRemoval.DEATH)`, logging `SUMMON removed … cause=death`.

1. The cast at U at G (`tp ~20`); k8 (NoAI, `attack_damage` 80) summoned at U + 20 at G + (4, 3); at U + 22 **`SUMMONPROBE
   weapon=mini_golem_seeds … alive=true health=384.000/384.000 … entity=iron_golem`** (the control: it lives).
2. **The one hit at D:** `damage @e[type=minecraft:iron_golem,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by
   @e[tag=k8,limit=1]`, priced at k8's seeded attack, **400.000 ≥ 384.000** (EXECUTED, as the wolf's wound of 50 was):
   **its customHP reaches 0.000.**
3. **`SUMMON drops_cleared owner=<him> body=<the golem> entity=iron_golem stacks=<1 or 2> xp=<n> tick=D…`**: 1 stack (the
   iron) or 2 (and the poppies; a count of 0 drops no stack, INFERRED). `xp=` is REPORTED (0 INFERRED: an iron golem has
   no XP reward and no player hurt it).
4. **`SUMMON removed owner=<him> weapon=mini_golem_seeds body=<the golem> … cause=death`** (NOT `killed`).
5. At D + 10: **`SUMMONPROBE none owner=<him> store=0`**; **`ENTITIES ITEM count=0 radius=12`** and **`ENTITIES
   EXPERIENCE_ORB count=0 radius=12`** (12 of G is x 8..32, z −12..12: wholly inside the pad; EXECUTED). **A SAMPLED
   CHECK:** it sees an item alive at that tick within 12; the drops_cleared line's `stacks=` is the count of what was there
   to drop.

### MG7 — HIS ORDER: A CHARGE BEYOND 12; THE ONE ASK

m7 at (15, 0), NoAI, of MG6's kind (it neither hurt nor targets him). His left click (`aim: m7`, 2 ticks, `reload`).

1. `DRIVE reload`; **`SUMMON target … target=<m7> why=directed reason=acquired:directed`**; **`SUMMON stance … stance=charge
   from=idle target=<m7> directed=true dist_him=15.000`** (EXECUTED).
2. **At least one `SUMMON hit … victim=<m7> authored=50.000 … sent=60.000 … element=kinetic` and its `SUMMON knockup …
   strength=0.400`** before the read at R + 200; **`PROBE tag=m7 … customHP=`** = 1000 − 60 x those hits.
3. **THE ONE ASK: "Did a small Iron Golem stand between you and a zombie, then run in and knock one into the air?"** His
   answer, verbatim, is the gate's Ben half.

## WHAT THIS STACK MOVES IN THE FROZEN GATES (restated here; none is edited)

- **GATE-blaze-lantern:** R0c `60 visuals` → **62**, `30 weapons` → **31**, `Loaded 2 summon(s)` → **3**, `of 64 gear
  definitions` → **65**; R0d `681 scenarios across 74 gates` → **693 across 75**. **BL2 (c)** pressed the whistle 219 ticks
  after its first use, past 200: at 400 it would meet the whistle's own cooldown before the cap (its arithmetic test now
  pins the 200 as booted, a preserved reading). **BL3's first shot from 204.03** is #388's fix: a re-run reads 203.26.
- **GATE-summoner SM1R** (a second whistle press 202 ticks on) and **GATE-armor-sets AS4** (215): at 400 neither replays as
  written. No test pins them.
- **GATE-tomes-2:** nothing it reads moved (its R0c is superseded by any later stack's).
- **The whistle's 20.0 s**, the golden lore (158 renderings; unmoved by rulings D and K), the Chronos table and the tooltip
  cases (**1890**: 1896 with the seeds, then −6 by ruling K, kinetic_tremors' 3 levels x 2 scores) are restated in their
  tests. **Ruling K moves the wooden sword's `Has` pin** (`EnchantQuantityGateTest`: a sword HAS a wielder's hit) and no
  pool of any shipped gear but the seeds' unique slot.

## OWED (unit-held, listed, not staged)

- **The bolt withheld without line of sight** (`SummonVanguardTest`: `bolt(…, inSight=false, …)` is false).
- **The leave radius 14** (`SummonVanguardTest`: a charge held to 14.0, back to SCREEN at 14.001, on the same mob only).
- **The cap with the golem** (G8: a wolf or a Blaze alive refuses the seeds, and the reverse; a recast replaces its own:
  `MiniGolemSeedsContentTest`).
- **Give-up 32 and teleport-back 24** (the guard's own rules on the golem's numbers: `SummonVanguardTest`).
- **No souls from a summon's kill; removal on owner death, quit, world change** (kind-blind: `SummonVanguardWiringTest`).
- **MG3, every vanilla use of the seeds** (above): no boot has read one; a block-click driver is owed tooling.
- **A summon killed by `/kill` drops nothing** (no death follows: `SummonDropsWiringTest`, the READ); **a non-summon's
  drops untouched** (`SummonDropsTest`). Not staged: MG8 stages the death that runs the loot table.

## CC'S CALLS (each with its alternative)

1. **The kind's name, `vanguard`.** Alt: any other name.
2. **Born 2 on his left, level.** Alt: his feet (the wolf's; it pushed him, V7 (b)).
3. **The leave radius holds a charge only on the same mob.** Alt: on any mob.
4. **The screening point level at his feet, on the flat line.** Alt: a 3D point.
5. **ARRIVE 1.0 and REACH 2.0 (the wolf's) in Java.** Alt: content keys.
6. **The swing is `EntityEffect.ENTITY_ATTACK`** (vanilla's attack event, READ). Alt: `swingMainHand` (UNVERIFIED on a golem).
7. **A summon body never takes a vanilla target**, kind-blind (READ: `IronGolem.doPush`). Alt: leave the inert target.
8. **S1's fix: the eye read once at the spawn, x the scale.** Alt: hold the first shot to the body's second tick.
9. **The seeds' vanilla uses refused by `MintedSeedsUse`, the mushroom's form.** Alt: the bone's entity-only form.
10. **The gate:** the gear score 120; the AI threats at 16 and 8; m7 at 15 (aim's 16 with a block of margin); MG4's binding
    read at M + 150 with an earlier REPORTED one; MG7's 200-tick window.

## OPEN FOR BEN (SEAT PLACEHOLDERS 2026-12-01), AND THE TWO FINDINGS AS RULED

The leave radius 14, screen distance 6, threat radius 20, bolt range 20, bolt speed 1.2, melee cadence 20, give-up 32,
teleport back 24, damaged window 100, reach 32; the knock-up 0.4 (vanilla's); the bolt's red dust and its sound; both
ability names and descriptions and the flavor; the summon's name. **And, the seat's addendum 1 (OPEN FOR BEN):** the
golem's uncracked look (READ: `IronGolem.getCrackiness` reads its vanilla health over its vanilla max, 100; our HP is
custom, so, INFERRED, it never looks cracked until it dies); the chickens and parrots that follow him while he holds the
seeds; the tooltip's numbers at score 100.

- **RULING D, THE DROPS (#392, MG8):** a summon's death drops nothing and gives no XP, every kind. **The items are Ben's,
  verbatim (addendum 2): "1. Yes, no item drops".** **No XP is the SEAT'S ruling, OPEN FOR BEN** (he did not speak to it).
- **RULING K, KINETIC TREMORS (#393, MG1):** an enchant that acts on the wielder's hit is barred from a weapon whose hits are
  its summon's. **Ben, verbatim (addendum 2): "2. That's fine for now".** The seeds now roll no unique enchant;
  `unbreaking` in the normal slots.

## R0b, RUN BEFORE COMMIT

**READ OFFLINE, 2026-12-01, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this tree (`./mvnw clean package`, the
suite green: 2978 core (1 skipped), 108 storage, 2788 paper, on #393 and this branch after addendum 1):**
`GATE-mini-golem-r0b.ps1` printed **19 PRESENT, 0 ABSENT; 1 ABSENT, 0 PRESENT; 4 PRESENT** (26 lines), as predicted. (The
first draft's reading, on `3a693671`: 14 / 0, 1 / 0, 3 / 0, 20 lines.) The `requires` needle has its own control
(`deft_hands.yml`'s `requires: reload`). The absence needle (the whistle's old `    cooldown_ticks: 200`)
has its control: the same `ValueLine` form finds the lantern's `    cooldown_ticks: 400`. The class needles are the two new
trace lines' own prefixes (`SUMMON stance `, `SUMMON knockup `), not a fragment that may already appear in the class.

## THE BRANCH'S MUTATIONS

2026-12-01, on the committed tree (`51fef43d`). Each: one edit, its `git diff --numstat` (added/removed), the gate's two test
classes run, restored by `git checkout`, `git status` clean after all eight. MG8KILL and MG8READ: 2026-12-01, on `e03c0e93`
(addendum 1), the same way. The code's own for rulings D and K: #392's (3) and #393's (3). The code's own mutations are #387's (1),
#388's (2), #389's (6) and #390's (8).

| mutation | rule | edit | +/- | red |
|---|---|---|---|---|
| ARMED | an AI threat is unarmed (SAFETY) | m4's `attack_damage` 0.0 to 2.0 | 1/1 | SAFETY's shape *"unarmed and still"*; the parse table |
| SAMETICK | a threat is targeted in its own summon's tick | a `wait: 1` before `mob_target: m5` | 1/0 | SAFETY's shape *"targeted in its own summon's tick"* |
| PRESSGAP | MG1's second press 20 after the first | `wait: 9` to `8` | 1/1 | `mg1_…` *"expected: <20> but was: <19>"* |
| MG4READ | MG4's read at M + 150 | `wait: 100` to `90` | 1/1 | `mg4_…` *"expected: <150> but was: <140>"* |
| TB3RRWAIT | TB3RR's read after B1 + 1200 | `wait: 960` to `900` | 1/1 | `tb3RR_…` *"the waits from the first trigger to the read"* |
| AIMREACH | aim's reach with a block of margin | m7 at `~15` to `~16` | 1/1 | the lint's `PROBE_REACH`; the parse table |
| PARSEROW | every command in the parse table | the `weather clear` row removed | 0/1 | `everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` *"[weather clear]"* |
| ASKTEXT | the one ask, verbatim | its words changed | 1/1 | SAFETY's shape: the ask |
| MG8KILL | MG8's death by a hit, never `/kill` (ruling D's READ) | the `damage` line → `kill @e[type=minecraft:iron_golem,distance=..8]` | 1/1 | `mg8_…` *"no step CMD damage"*; the parse table |
| MG8READ | MG8's read 10 after the hit | `wait: 10` → `1` | 1/1 | `mg8_…` *"expected: <10> but was: <1>"* |

**Not mutable offline:** every reading of a live body (the walk, the sight line, a bolt in a world, the knock-up's height).
The boot reads them.

## THE BOOT OF `95d2c76d401b`, 2026-12-02: THE READINGS (appended; no prediction above is edited)

Typed by Ben: `/gamemode survival`, then `/rpg selftest mini-golem` (`SELFTEST RUN START mini-golem rows=12
selftest=95d2c76d`, 01:10:21). Every row ran: no `SKIPPED`, no `ABORT`. The lines are read from `run/logs/latest.log` of
this boot, by their named fields. **Approved by the seat's second diff (2026-12-01); this gate is FROZEN from that
approval, and this section is its readings, appended.**

### THE CHECKLIST, TICKED

1. The seat's boot approval of `95d2c76d401b`; **Ben's own "ready"**.
2. The heads on origin equal the seat's list: master `3d58ee9beec2`, #386 `72073b2acd9f`, #387 `ee846153d06a`, #388
   `a65212dfea95`, #389 `9e13e7c06c61`, #390 `0bf030db2a96`, #392 `41f65e85c89d`, #393 `53876a9efcba`, #391
   `95d2c76d401b`; CI `build completed success` on each by `headSha` (two runs each). `git status --porcelain` empty;
   `git rev-parse HEAD` = `git ls-remote --heads origin feat/mini-golem-gate` = `95d2c76d401b36623d33d251b9b2b9280d8248c7`.
   **`check-crlf.sh` was NOT run before this boot** (no step of this gate's checklist names it); it was run for this
   readings commit.
3. `java.exe` count: **0**.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-02-pre-mini-golem` (a new folder): `run\world` **194 files,
   194 copied**; `run\plugins\Rpg` **228 files, 228 copied**. His player `.dat` 6552 bytes `0AD02B974AD4CF76…`, **wearing
   nothing** (its `equipment` compound empty); build file 775 bytes `ECE78D65EC2486CB…`; accessory file 95 bytes
   `FF48C3A3E4FB4DD8…`; profile 354 bytes `8B8D0D98B1C18352…`, `archetypeId=mage elementId=fire souls=0
   lifetimeXp=712611`. His XP bar: `XpLevel 98`, `XpP 0.90193372964859`, `XpTotal 6122`.
5. Saved difficulty `normal`; the overworld's `world_clocks.dat`: `total_ticks=25000` and `total_ticks=20417` (two tags of
   that name, both printed); `raining=0 thundering=0 clear_weather_time=94811`.
6. `config line 12:   dev-pack-on-join: true`; no `run\rpgfight`.
7. "BOOTING NOW" sent in its own message, with "Ben: do NOT log in until I tell you R0 passed."; the boot ran on Ben's next
   message ("ok").
8. Boot as `tail -n +1 -f <scratchpad>/feed.txt | ./scripts/dev-server.sh --refresh-content`; **deployed jar
   `run/plugins/rpg-0.1.0-SNAPSHOT.jar` 01:08:52.42** (3239624 bytes), **`latest.log` first line `[01:08:53]`**, read
   first; `Done (7.560s)` at 01:09:00.
9. R0 read by 01:09:20 with **0** `joined the game` lines; **"R0 PASSED" sent in its own message before he logged in. His
   first join: 01:10:13.**
10. After his `/stop` (01:14:59; `Saving players` 01:14:59, `All dimensions are saved` 01:15:00, through `Awaiting
    termination of I/O pool`): `java.exe` count **0**. Step 9a: the feeder killed, **`0`** `tail` left. Build file 775
    bytes `ECE78D65EC2486CB…` and accessory file 95 bytes `FF48C3A3E4FB4DD8…`, **both byte-identical** to step 4.
    Difficulty `normal`; `total_ticks=25000` and `20417`, EQUAL; `raining=0 thundering=0`, EQUAL
    (`clear_weather_time=90722`, counted down). **His XP bar after: `XpLevel 98`, `XpP 0.943370282649994`, `XpTotal 6152`;
    profile `lifetimeXp=712641` (it differs from the backup in that and `lastSeenEpochMillis` alone); his `.dat` 6740 bytes
    with no `equipment` compound.** **These are not the run's:** `RUN RESTORED` read `xp=712611 vanilla_xp=98+0.902` at
    01:12:56, and after it Ben played on: one `/rpg give mini_golem_seeds` (01:13:01) and seven `/rpg spawn knell`, which
    his golem fought (`Knell died`, 01:13:16, and on). The +30 XP is from that play.

### R0 — PASS

- **R0a:** `[Rpg] Build: 95d2c76d`.
- **R0b:** on the deployed jar, `GATE-mini-golem-r0b.ps1` **19 PRESENT, 0 ABSENT; 1 ABSENT, 0 PRESENT; 4 PRESENT** (26
  lines), as predicted.
- **R0c:** `Loaded 13 abilities, 62 visuals, 5 statuses, 7 elements, 39 enchants, 4 pools, 8 fragments, 7 aspects, 31
  weapons, 1 shields, 28 armor, 5 tools, 10 accessories, 7 mobs, 1 mob elements, 9 recipes, 1 ores, 4 vein sizes`;
  `Loaded 3 summon(s)`; `Mint-on-craft: 42 indexed, 42 claiming, of 65 gear definitions`. `WARN]: [Rpg]` **0**.
  `Refusing` 0, `Skipping` 0, `SEVERE` 0, `Exception` 0, `declares behaviour:` 0, `Dev-only accessories not loaded` 0.
- **R0d:** exactly one `Selftest: dev server, 693 scenarios across 75 gates [melee-cell, …, mini-golem]`; `681
  scenarios` 0, `692 scenarios` 0, `74 gates` 0.
- **R0e:** `FIGHTWORLD sweep path=…\rpgfight folders=0`; `deleting` 0, `orphan` 0.
- **R0f:** the table's 54 commands and the control, between the two `say` lines, at 01:09:20 with 0 players online. **The
  control alone failed to parse:** `Expected double`, `...ft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]<--[HERE]`. The 14
  commands of ours replied as refusals of the console (9 `Players only.`, 1 `Run this as a player.`, 4 `No player was
  found`); the 40 wrapped vanilla lines printed nothing. The replies logged before `[Server] PARSECHECK BEGIN`, as
  predicted.

### THE RUN'S OWN LINES

- The setup: `PREFLIGHT ok box=-2..45 east -13..13 south air=2592/2592 floor solid=1296/1296`; **`PREFLIGHT void ok
  box=-28..48 east -28..28 south dy=-8..8 outside=2939 unloaded=0 read=49963 solid=0`**; `Set the weather to clear`; `Set
  minecraft:overworld to 18000 tick(s)`; `DIFFICULTY found=NORMAL set=NORMAL`.
- **`RUN RESTORED`:** `time=1000 weather=clear accessories=[-,-,-,-] souls=0` and `builds=` EQUAL to `RUN CAPTURED`;
  `summons=1` (MG7's golem, as the run left it); `difficulty=NORMAL`; `armour=0 offhand=0`; no `NOT-RESTORED`.

### THE ROWS, AS READ

**THE GATE GOVERNS: three clauses did not read as written, and each is reported as it read (marked DIFFERS).**

| row | verdict | what was read |
|---|---|---|
| TB3RR | AS PREDICTED | Blink III reached at the table (`HELD blink_tome … "Blink III"`; `STAGE accessory equip … blink=3`). `DRIVE mob_target … tag=tq1 tick=1729` (M1); **`BLINK … charges=2/3 … tick=1733`** (B1 = M1 + 4); `tag=tq2 tick=1889` (M2); **`charges=1/3 … tick=1893`** (M2 + 4). **EXACTLY ONE `COOLDOWN start … key=accessory:blink … ticks=1200 … tick=1733`** in the row, none at the second spend. **EXACTLY ONE `BLINK recharge … charges=2/3 tick=2933`** (B1 + 1200), no `COOLDOWN start` at 2933. Then `INVIS present=false`, logged after the recharge line and before `BLINK STOP … tick=3013`; no second `BLINK recharge`. |
| BL2R | AS PREDICTED | `COOLDOWN start … bone_whistle/right_click base=400 … tick=3066`; `SUMMON spawn … summon=bone_whistle_wolf score=120 health=120.000 damage=24.000`; `SUMMONPROBE … alive=true … entity=wolf scale=1.000`. `MANA current=100.000 … tick=3072`; **`SUMMON refused … weapon=blaze_lantern verdict=REFUSED_FULL max=1`**; **`REPLY "You cannot summon more (max 1)." [red]`**; no `blaze_lantern/right_click` line (0); `MANA current=100.000 … tick=3074`; one SUMMONPROBE, the wolf's, `alive=true`, no blaze (two probe lines in the row, one at each read). |
| BL3RA | AS PREDICTED; DIFFERS: A SIXTH SHOT, AND THE HP SUM | `COOLDOWN start … tick=3123` (U); b3a at S = 3133; **`SUMMON sentry … reason=acquired:nearest tick=3133`** (A = S). **Shots `n=1/3 burst=3133 tick=3133`, `n=2/3 tick=3137`, `n=3/3 tick=3141`; `n=1/3 burst=3183 tick=3183`, `n=2/3 tick=3187`** (A, +4, +8, +50, +54). **DIFFERS: a sixth, `n=3/3 burst=3183 tick=3191` (A + 58), logged before the read;** the clause listed five ticks. **Every `SUMMON shot` `at=` y reads `203.26`**; the SUMMONPROBE's `at=` y `202.50`. REPORTED: `PROBE tag=b3a … customHP=748.000/1000.000 fireTicks=118`. **DIFFERS: the stated form, `1000 − 36 x the hits before it`, gives 784 for its six hits (3137 … 3195); the other 36 are two `DOTTICK … status=scorch … sent=18.000` lines on b3a (3157, 3177): 1000 − 6 x 36 − 2 x 18 = 748.** |
| BL3RB | AS PREDICTED; DIFFERS: A SIXTH SHOT, AND THE HP SUM | b3b first; `COOLDOWN start … tick=3268` (U); **`SUMMON sentry … reason=acquired:nearest tick=3268`** (U). **Shots at 3268, 3272, 3276; 3318, 3322: the FIRST list (`U, U+4, U+8; U+50, U+54`).** DIFFERS: a sixth, `n=3/3 burst=3318 tick=3326`, before the read. **Every `at=` y reads `203.26`, THE FIRST INCLUDED.** REPORTED: `customHP=748.000/1000.000`; DIFFERS as BL3RA: six bolts and two Scorch ticks (3292, 3312). |
| BW1 | AS PREDICTED | `HELD bone_whistle BONE x1 name="Bone Whistle"`, lore `"Nature"`, `"Gear Score: 120"`, …, **`"Cooldown: 20.0s \| Mana Cost: 40"`**, …, `"Common Summoner Weapon"`. `MANA current=100.000 … tick=3403`; `COOLDOWN start … bone_whistle/right_click base=400 … tick=3404` (U); `SUMMON spawn … score=120 health=120.000`; **`MANA current=60.050 … tick=3405`**. The second press: `MANA current=100.000 … tick=3423` (U + 19); **`REPLY "On cooldown for 19.0s"`**; no second spawn (1 in the row), no second `COOLDOWN start`; `MANA current=100.000 … tick=3425` (U + 21). |
| MG1 | AS PREDICTED | **`HELD mini_golem_seeds PUMPKIN_SEEDS x1 name="Mini Golem Seeds"`**, lore WHOLE, in order: `"Kinetic"`, `"Gear Score: 120"`, `""`, `"Raise the Golem  Right-Click"`, `"Summons a small iron golem: 320 health."`, `"It strikes for 50 and knocks the mob up,"`, `"and fires a bolt of 25 every 3s from afar"`, `"(x gear score / 100). Recast to replace it."`, `"Cooldown: 20.0s \| Mana Cost: 45"`, `""`, `"Charge  Left-Click"`, `"Sends your golem at the mob you point at"`, `"(up to 32 blocks)."`, `""`, `"Plant iron, reap a guardian."` (italic), `""`, `"Common Summoner Weapon"`. **No enchant line: no `Unbreaking`, no `Kinetic Tremors`.** `MANA current=100.000 … tick=3476`; `COOLDOWN start … mini_golem_seeds/right_click base=400 … tick=3477` (U); **`SUMMON spawn … summon=mini_golem score=120 health=384.000 damage=60.000`**; **`MANA current=55.050 … tick=3478`**. **`SUMMONPROBE … alive=true health=384.000/384.000 … within=4.0:true target=none tier=none vanilla_target=none directed=none entity=iron_golem scale=0.500`**. No `SUMMON stance` in the row (0). The second press: **`REPLY "On cooldown for 19.0s"`**; 1 spawn in the row; `MANA current=100.000 … tick=3498` (U + 21); the same body's SUMMONPROBE. |
| MG2 | AS PREDICTED | `INVENTORY mini_golem_seeds slots=[]`; the menu's `SLOT 0 PUMPKIN_SEEDS name="Mini Golem Seeds"` (`"Needs:"`, `"  Carved Pumpkin"`, `"  4x Iron Ingot"`); **`DRIVE click … slot=0 "Mini Golem Seeds"`**; **`CRAFT minted … weapon=mini_golem_seeds material=pumpkin_seeds score=100`**; `INVENTORY mini_golem_seeds slots=[0x1]`; `HELD mini_golem_seeds PUMPKIN_SEEDS x1 name="Mini Golem Seeds"`, lore as MG1's with `"Gear Score: 100"` (as minted), no enchant line. |
| MG3 | NOT STAGED, OWED | As ruled. **No boot has read a vanilla refusal of the seeds; this one did not either.** |
| MG4 | AS PREDICTED | `DRIVE mob_target … tag=m4 tick=3605` (M); **`SUMMON target … why=targeting reason=acquired:targeting tick=3605`** (A = M); **`SUMMON stance … stance=screen from=idle … directed=false dist_him=16.000 tick=3605`**. **`SUMMON bolt … dist=16.125 tick=3605`, `tick=3665`, `tick=3725`** (A, A + 60, A + 120); three **`SUMMON hit … authored=25.000 score=120 sent=30.000 crit=none class=0 level=0 element=kinetic`**, at 3618, 3673, 3733. **No melee: `authored=50` and `knockup` lines, 0.** At M + 150: **`SUMMONPROBE … at=109.92 201.00 -3.59 … within=8.0:true target=<m4> tier=targeting … entity=iron_golem`**: F is (104.50, −3.50) (the golem born at −5.50, 2 to his left), so the screening point F + (6, 0, 0) is (110.50, −3.50), and the read is **0.587** from it (≤ 2.0). REPORTED at M + 50: the same `at=109.92 201.00 -3.59`. **`PROBE tag=m4 … customHP=910.000/1000.000`**. No `reason=kept` line. |
| MG5 | AS PREDICTED | `DRIVE mob_target … tag=m5 tick=3844` (M); **`SUMMON target … reason=acquired:targeting tick=3845`** (A = M + 1); **`SUMMON stance … stance=charge from=idle … directed=false dist_him=8.000 tick=3845`**. **Hits `authored=50.000 score=120 sent=60.000 crit=none class=0 level=0 element=kinetic` at 3895 (H1, REPORTED: M + 51), 3915, 3935, 3955**, each with **`SUMMON knockup … strength=0.400`** at the same tick. **No `SUMMON bolt`** (0). **`PROBE tag=m5 … customHP=760.000/1000.000`** (1000 − 4 x 60), `dy=0.290`. **THE HEIGHTS (REPORTED, as asked): `AT tag=m5 … x=112.500 y=201.290 z=-3.500` at M + 60 (3904, nine ticks after H1's knock-up), `x=112.852 y=201.000 z=-3.456` at M + 64 (3908): 0.290 above the floor (y 201.000), then on it.** |
| MG6 | AS PREDICTED | `SUMMON target`, `stance`, `bolt` and `hit` lines in the row: **0** each. `SUMMONPROBE … target=none tier=none`; **`PROBE tag=m6 … customHP=1000.000/1000.000`**. |
| MG8 | AS PREDICTED; DIFFERS: THE TICK | `COOLDOWN start … mini_golem_seeds/right_click … tick=4222` (U), at G (`SUMMON spawn … at=124.50 201.00 -5.50`); k8 at U + 20 = 4242; at U + 22 = 4244, **`SUMMONPROBE … alive=true health=384.000/384.000 … entity=iron_golem`**, then in the same tick the hit (D = 4244, from the file's waits). **`SUMMON drops_cleared owner=<him> body=<the golem> entity=iron_golem stacks=2 xp=0 tick=4245`**: **`stacks=2`, `xp=0`, as read.** DIFFERS: the clause wrote `tick=D…`; it read **D + 1**. **`SUMMON removed … weapon=mini_golem_seeds … cause=death`** (not `killed`). At D + 10: **`SUMMONPROBE none owner=<him> store=0`**; **`ENTITIES ITEM count=0 radius=12 dying=0 types=[]`**; **`ENTITIES EXPERIENCE_ORB count=0 radius=12 dying=0`**. |
| MG7 | AS PREDICTED | `DRIVE reload held=mini_golem_seeds`; **`SUMMON target … why=directed reason=acquired:directed tick=4347`**; **`SUMMON stance … stance=charge from=idle … directed=true dist_him=15.000 tick=4347`**. **Five hits `authored=50.000 … sent=60.000 … element=kinetic`** at 4447, 4467, 4487, 4507, 4527, each with **`SUMMON knockup … strength=0.400`** at the same tick. `SUMMONPROBE … within=24.0:true … tier=directed … directed=<m7> entity=iron_golem`; **`PROBE tag=m7 … customHP=700.000/1000.000`** (1000 − 5 x 60), **`dy=0.000`**. **THE HEIGHT (as asked): this row stages no `at` read; the one height field is the PROBE's `dy=0.000` at the read, twenty ticks after the last knock-up.** |

**THE ONE ASK, BEN'S ANSWER VERBATIM:** `SELFTEST mini-golem MG7 ASK 1 question="Did a small Iron Golem stand between you
and a zombie, then run in and knock one into the air?" answer="yes" ticks=141`.

### WHAT THIS READ DOES NOT SETTLE (for the seat)

- **BL3RA and BL3RB, the sixth shot and the Scorch ticks:** the clauses named five shots and a sum of bolts alone; each
  read carries a sixth shot before the read and two Scorch ticks in `customHP`. Reported as read; not explained away.
- **MG8's tick:** `drops_cleared` at D + 1. Why one tick after the hit and not in it is **UNVERIFIED** (no read of the
  path from the hit to `setHealth(0)` was taken for this).
- **MG7's height:** none was staged; only the PROBE's `dy=0.000` was read.
- **MG3:** OWED, unchanged.

## NOTES AFTER THE MERGE OF #386 TO #393, 2026-12-02 (dated notes; appended; nothing above is edited)

### THE SEAT'S RULINGS ON THE BOOT OF `95d2c76d` (2026-12-02), AS GIVEN

The seat verified `feat/mini-golem-gate` at `bf53288cfe08` (tree `40ed43558085a6b4611e8cccc03ed9298b7ad542`) from origin:
`95d2c76d401b` its ancestor, one commit, one file, +100/−0, 0 carriage returns, 0 deleted words, every other head
unchanged. **The log lines are CC's reading; the seat says so to Ben.**

1. **BL3RA, BL3RB: FAIL AS WRITTEN on two clauses.** (a) The sixth shot at +58: the file's wait of 64 reaches it, and the
   seat approved a list of five without doing that sum (the seat's miss). **THE RULE IS READ:** bursts of three at +0, +4,
   +8 and +50, +54, +58, every shot from 203.26, the first included. **S1 is CLOSED.** (b) The health form left out
   Scorch: 1000 − 6 x 36 − 2 x 18 = 748 is consistent with both rules.
2. **MG8: FAIL AS WRITTEN on the tick** (D + 1, not D). **THE RULE IS READ:** drops cleared (`stacks=2`, `xp=0`),
   `cause=death`, no item, no orb. **Ruling D is CLOSED.**
3. **TB3RR, BL2R, BW1, MG1, MG2, MG4, MG5, MG6, MG7: PASS.** Ben's answer: "yes".
4. **MG3: NOT STAGED, OWED**, as ruled.

### THE MERGE RECORD

**Merge approved 2026-12-02: Ben, in his own words, "good to merge"; the seat's merge approval of #386, #387, #388, #389,
#390, #392, #393 and #391, bottom-up, by `.claude/skills/merge-procedure`.** Each PR's checks were read on the head
squashed (`--match-head-commit`), every one `build COMPLETED SUCCESS`; each next PR was retargeted to master before its
base was deleted, and rebased `--onto origin/master` from its base's ORIGINAL tip (given explicitly), its patch ids and
its tree EQUAL to the original's. `delete_branch_on_merge` is `false`; every deletion was `git push origin --delete`.

| PR | squash | ABSORBED (each: `control: PASS -- known-present tree found at <squash>; the search is not blind`) | rebased head squashed | its original tip |
|---|---|---|---|---|
| #386 | `bf09a6e104be` | `ABSORBED at bf09a6e104be94e3b83397a49f1c2e2ce0301677` | `72073b2acd9f` (not rebased) | `72073b2acd9f` |
| #387 | `972cb05f1094` | `ABSORBED at 972cb05f1094af1ad32b5da28da2cac55b7e276c` | `a32c403127b9` | `ee846153d06a` |
| #388 | `d433046dd885` | `ABSORBED at d433046dd8851bbe6edc1e2308d039de7a47df62` | `bb759acf04a1` | `a65212dfea95` |
| #389 | `1f2114871208` | `ABSORBED at 1f2114871208f46552c865b45874c39881011081` | `f017cad2d38f` | `9e13e7c06c61` |
| #390 | `bda2ad7aaa37` | `ABSORBED at bda2ad7aaa3710589257d3098e388450caebd349` | `69c66e4b0d40` | `0bf030db2a96` |
| #392 | `4ddb35df0aca` | `ABSORBED at 4ddb35df0acad262411ee67b2d76c76dd5a071fe` | `a26cc5b3c415` | `41f65e85c89d` |
| #393 | `8cff80758eab` | `ABSORBED at 8cff80758eab699c80760b7f2374842752b0ce04` | `239b21f78500` | `53876a9efcba` |
| #391 | `7064bc97876e` | `ABSORBED at 7064bc97876e5a40d8a19215f2b46b91461eb351` | `1fbd43c5a74c` | `bf53288cfe08` |

**Master's head `7064bc97876e5a40d8a19215f2b46b91461eb351`, tree `40ed43558085a6b4611e8cccc03ed9298b7ad542`: EQUAL to the
tree the seat named.** Every merged branch deleted; `git ls-remote --heads origin` read `refs/heads/master` alone after.

**TWO CI RUNS DIED BEFORE ANY TEST RAN, AND EACH WAS RE-RUN ONCE (as the approval allows, once per PR).** On #388's
rebased head (`pull_request` run 46826518222) and #393's (run 46827829827): `wget: Failed to fetch
https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip`, in `Build and
test`, the test steps `skipped`. Both re-runs (attempt 2) completed `success`. **A FINDING OF THE BOOTER'S OWN TOOL:** on
#388, the PR's check rollup read `build COMPLETED SUCCESS` (one check) while attempt 2 was still `in_progress`, so the
first wait read a stale green; the wait was redone on the RUNS by `headSha` (`gh run list --commit`), and the squash
waited for attempt 2's own `completed success`. No squash was taken on the stale reading.

### THE READ: FROM MG8'S HIT TO `setHealth(0)` TO THE DEATH EVENT (why `drops_cleared` logged at D + 1)

At `7064bc97`:

1. **READ:** the `damage … minecraft:mob_attack by @e[tag=k8]` command raises an `EntityDamageEvent` on the golem at D.
   `RpgListeners.onSummonDamaged` takes the `MOB_HIT` arm: it **cancels** the event and prices the hit (`SummonHitPrice`,
   400.000), then calls `BukkitCombatant…handle().applyDamageAs(MOB, priced, …)`.
2. **READ:** `applyDamageAs` does not apply the damage. It is `ctx.scheduler().onEntity(entity, () -> applyNow(…))`, and
   the shipped scheduler is `PaperScheduler` (`RpgPlugin`: `new PaperScheduler(this)`), whose `onEntity` is
   `entity.getScheduler().run(plugin, t -> task.run(), null)`.
3. **READ (the pinned paper-api 26.1.2 build 74 sources, `EntityScheduler.run`'s javadoc):** *"Schedules a task to execute
   on the next tick."* So `applyNow` runs at **D + 1**.
4. **READ:** in `applyNow`, `ctx.stats().damage` drains the custom health; the comment at that call records that it
   "fires the ENTIRE death chain synchronously -- seam -> MobDeathSystem.onChange -> setHealth(0) -> EntityDeathEvent ->
   RpgListeners" before it returns. `MobDeathSystem.onChange` calls `mob.setHealth(0)` (READ).
5. **INFERRED, not re-read today:** that `setHealth(0)` raises `EntityDeathEvent` inside that call (the code's own comment
   and the scorch flag that depends on it; no javap of `CraftLivingEntity.setHealth` was taken for this note).

**So the whole death runs at D + 1: `drops_cleared … tick=4245` for the hit at 4244 is the hop of step 3, one tick.**
Every mob hit on a summon goes through the same hop, so MG8R predicts the line at D + 1.

### OWED FOR THE NEXT GATE (a NEW gate file; each predicted only from executed facts and READs)

- **BL3RAR** (one case is enough): every shot the file's waits reach (bursts at +0, +4, +8 and +50, +54, +58 from the
  first decision, every `at=` y 203.26), and the health WITH Scorch: each `DOTTICK … status=scorch` on the mob counted
  in the sum beside the bolts.
- **MG8R:** the drops line at the tick the READ above gives, **D + 1**; `stacks=`, `xp=0`, `cause=death`, items 0, orbs 0.

### OWED TOOLING

- **A block-click driver** (a right click on a block, through vanilla's `useItemOn`, without NMS), **then MG3**: no boot
  has read a vanilla refusal of the seeds.

### OWED CODE, CARRIED

- The void check's height (`SelfTestVoid` reads ±8 of his feet; the golem's bolt reach in y is −20..22, short by 12 below and 14 above: THE REACH, above).
- The snap-back's free-space check.
- Tooltips unscaled by gear score: the lantern's, the seeds', the whistle's (they print the authored numbers; the
  summons hit for `x gear score / 100`).
- Peaceful and the Blaze.

### OPEN FOR BEN

- **XP from a summon's death:** none, the seat's ruling (`xp=0` read in MG8).
- **The knock-up's 0.4:** read as **0.290** above the floor nine ticks after a hit (MG5), on the floor four ticks later.
- **Kinetic Tremors on the seeds:** barred, Ben's "That's fine for now".
- **The golem's uncracked look.**
- **The placeholders of the brief.**

### THE BOOTER'S NOTE: `check-crlf.sh` IS NOT IN THE GATE CHECKLIST

`.claude/rules/booting.md` and this gate's CARRIED STATE do not name `scripts/check-crlf.sh`, and on this boot it was not
run before the boot command; it was run for the readings commit (`CLEAN -- no file in the sweep is mixed.`; its
`control:` line was not kept, because the output was piped through `tail -4`). **CC's view: it should be a step, step 3
of booting.md beside `git status --porcelain`, with its control line and its CLEAN line quoted in the report.** Why: a
boot's report and readings commit quote byte-shape figures (0 carriage returns in a changed blob, the gate's own CR
count), and `CLAUDE.md` makes the guard a REQUIRED STEP before any CR reading; GATE-blaze-lantern's boot ran it and
recorded both lines. Alternative: leave it to the readings commit alone, where the CR readings are taken. **For the
seat.**
