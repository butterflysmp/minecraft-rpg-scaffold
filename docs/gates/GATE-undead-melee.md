# GATE — UNDEAD MELEE: THE CELL AND ITS FRAGMENTS, HARVESTER, HUNGER BESIDE A PASSIVE COW, THRASH ON SUNDER (2026-11-29)

**Status: NOT RUN.** From the review seat's brief of 2026-11-29 (U1 to U6; W1 to W3 are tooling, held offline). The
scenario is `paper/src/main/resources/selftest/GATE-undead-melee.yml`. The stack, in order, each branch on the one
before: `docs/souls-merge-notes` (#354), `feat/gate-tooling`, `feat/spare-passives`, `feat/soul-fragments`,
`feat/harvester`, `feat/hunger`, `feat/undead-melee`, and this gate's branch, `feat/undead-melee-gate`, last. **Every
prediction below was written before any boot.** No boot without Ben's own "ready" and the seat's approval of this gate
from origin. The queue, the lint, the safety shape and the parse table are held by `UndeadMeleeGateCommandTest`; every
figure is EXECUTED in `UndeadMeleeGateArithmeticTest`; the mechanisms are unit-held in `SparePassivesTest`,
`SoulsTransitionTest`, `HarvesterTest`, `HungerTest` and `ThrashTest` (`docs/plans/PLAN-undead-melee.md`).

**GAME MODE: SURVIVAL.** Every row is AUTO but one: **UM2 asks ONE question.** ONE gate for the stack: CC'S CALL.

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest undead-melee
```

- Typed ALONE. Its setup takes him to the pad; he may stand anywhere when he types it.
- **He answers ONE question, UM2's** (below). Then `/stop`.
- Rows pick into his Build screen (the Undead Melee cell, two fragments, an aspect) and the run's restore puts his
  builds back (`builds=` on the CAPTURED and RESTORED lines), and his souls (`souls=`). Nothing is asked of his ground,
  position, inventory, builds or accessories.

**How long it runs (an ESTIMATE, the sum of the scenario's `wait:` steps, 618 ticks, not a measurement; 616 before G2's
`wait: 2`, recounted 2026-11-29 by `awk '/^  - wait:/{s+=$3} END{print s}'` over the scenario):** about 31 seconds, plus each row's CLEAN and his one answer.

## THE COORDINATE TABLE (RESTATED 2026-11-29 FOR THE SEAT'S G1 AND G2)

**The frame: from his feet at F = (0, 0)**, x east, z south, in blocks; dy 0 is the floor's level and his feet stand at
dy 1. F is the stand point, block-centred (`SelfTestPad.standLocation`: the stand column + 0.5). **Every row begins at F**
(READ, `SelfTestRun.nextScenario`: the row-start clean teleports him to `stage()`, the pad's stand point), so UM3 does
not inherit UM2's G, and UM4 starts at F. **G = F + (10, 0)**, block-centred, facing east: `execute align xz positioned
~10.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` from F, the form `GATE-smolder-3.yml`'s SM8 uses. A summon at `~d ~ ~e` stands at
his feet + (d, e), so its distance from him is exactly sqrt(d² + e²) (the bodies are on his level). **Every offset is
kept relative to him, so no prediction moves.** (`ScenarioLint`'s GROUND rule reads a summon's offset from HIM, not from
F, so it checks UM2's and UM3's bodies at their offsets from G; the table adds the 10.)

**The two boxes, in this frame.** The pad's INTERIOR is columns x −2 .. 45, z −13 .. 13 (READ, `SelfTestPadShape` X1,
X2, Z1, Z2), so **x −2.5 .. 45.5, z −13.5 .. 13.5** from his feet; the BARRIER rim is the ring outside it. The
`preflight: "-2 -12 30 12"` reads columns x −2 .. 30, z −12 .. 12 from his block at the setup (F), so **x −2.5 .. 30.5,
z −12.5 .. 12.5**. Every row's reach must lie in both (the seat's D3, from the Smolder gate).

| row | what | where, from F | reach, from F | inside the interior (x −2.5 .. 45.5, z −13.5 .. 13.5)? | inside the preflight (x −2.5 .. 30.5, z −12.5 .. 12.5)? |
|---|---|---|---|---|---|
| UM1 | him | F (0, 0), facing east | | yes | yes |
| UM1 | `k`, the swing's body | F + (2, 0) | the swing's reach 3.0: x ≤ 3 | yes | yes |
| UM1 | the drop kills' box (`~-1 ~-1 ~-2`, `dx=5,dy=3,dz=4`) | his feet + (−1, −1, −2) to + (5, 3, 3) | x −1 .. 5, dy 0 .. 4, z −2 .. 3 | yes | yes |
| UM2 | him, all three casts | **G = (10, 0)**, facing east | | yes | yes |
| UM2 | `i`, `o` at N = 20 | G + (7, 0), G + (9, 0): **(17, 0), (19, 0)** | | yes | yes |
| UM2 | Harvester at N = 20, a sphere of 8 | | **x 2 .. 18, z −8 .. 8** | yes | yes |
| UM2 | `i`, `o` at N = 35 | G + (8.5, 0), G + (9.5, 0): **(18.5, 0), (19.5, 0)** (a zombie's half-width 0.3: to x 19.8) | | yes | yes |
| UM2 | Harvester at N = 35, a sphere of 9 (and the refused cast at N = 0, which reaches nothing) | | **x 1 .. 19, z −9 .. 9** | yes | yes |
| UM3 | him, both casts and the swing | **G = (10, 0)** | | yes | yes |
| UM3 | `a` (zombie), `b` (zombie), `c` (cow) | G + (3, 0), G + (0, 3), G + (0, −3): **(13, 0), (10, 3), (10, −3)** | | yes | yes |
| UM3 | Hunger, a sphere of 8 | | **x 2 .. 18, z −8 .. 8** | yes | yes |
| UM3 | the swing on `c`, facing north (yaw 180) | `c` at 3.0 | | yes | yes |
| UM3 | the mid-row drop kills' box (unchanged form, now at G): covers `a`'s death | G + (−1, −1, −2) to + (5, 3, 3) | **x 9 .. 15, dy 0 .. 4, z −2 .. 3** | yes | yes |
| UM3 | **G2: the last drop kills' box** (`~-1 ~-1 ~-4`, `dx=5,dy=3,dz=8`): covers `b`'s and `c`'s columns | G + (−1, −1, −4) to + (5, 3, 5) | **x 9 .. 15, dy 0 .. 4, z −4 .. 5** | yes | yes |
| UM4 | him, both presses | F (0, 0), facing east | | yes | yes |
| UM4 | `z` | F + (6, 0) | | yes | yes |
| UM4 | Sunder's dash, 5 east, and its landing bursts: Sunder's own (a BOX of half-extent 3.0 at his live feet, READ `sunder.yml`) and Thrash's (a burst of 3.0) | he lands near x 5 | **x 2 .. 8, z −3 .. 3** | yes | yes |

A selector box is `(x, y, z)` to `(x + dx + 1, y + dy + 1, z + dz + 1)`, the form the old table used (+ (6, 4, 5) for
`dx=5,dy=3,dz=4`); INFERRED from that table and not re-read here, and no prediction rests on its far edge.

**VERTICAL, WHICH CANNOT BE MOVED.** A sphere reaches as far below his feet as beside him: Harvester's 9 to dy −8 (8
below the floor), Hunger's 8 to dy −7, the landing's 3 to dy −2. **The preflight reads nothing below the floor**
(READ, `SelfTestDrivers.preflight`: per column dy 0 and 1 from his block, his feet and head, and the floor beneath, pad
dy 0; one layer of floor, and no cell under it). The pad's floor is one layer of stone at Y 200
(`SelfTestPadShape.FLOOR_Y`); what is under it, to dy −8, was NOT READ (INFERRED air: the pad is built in open sky).
The burst hits only bodies; it places and reads no block. **The seat accepts the reach below the floor for this gate
because the pad stands at Y 200** (G1, 2026-11-29). **"Area reaches below the pad" is OWED, for the seat to rule
generally** (OWED, below).

## SAFETY — 0.000 (S-1 TO S-3)

- **NO row wounds him.** No `rpg damage`, no `damage`, no `kill @s`, no SPAWN (asserted).
- **Every mob is a frozen body a row summons itself**: ten `summon` steps, nine zombies and one cow, each `NoAI:1b` and
  tagged `selftest` (asserted). A NoAI mob runs no goals, so it never attacks or moves; at night (18000) none burns; none
  carries a weapon or a potion.
- **His own casts:** Harvester and Hunger are MOB side only (the table's `CONSUMED_BURST` and `DEVOUR` spare players);
  Sunder's landing is free of fall damage by its own rule (READ, `sunder.yml`: "a Sunder landing never deals fall damage
  at any height"); the 200 is a burst on the landing's bodies, and a burst never hits its caster (READ,
  `EffectApplier.applyToEach`: "never himself").
- **No S-1 term to execute:** no dealer prices damage to him; S-3 has no dealer's score to seed.
- **THE SUM: 0.000**, at or under 20.000.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for the eight branches, equal to what the seat diffed; CI green on
   each by `headSha`. `git status --porcelain` prints nothing and `git rev-parse HEAD` equals
   `feat/undead-melee-gate`'s head.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-undead-melee`: `run\world`,
   `run\plugins\Rpg` with their file counts and copy counts; his player `.dat` with its bytes; **his build file's and
   accessory file's bytes and hash; his profile's `archetypeId`, element and `souls` key.** His build file's bytes before
   the boot EQUAL its bytes after /stop.
5. **The world's saved difficulty,** read from the decompressed `level.dat`, before and after.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a): `tail -n +1 -f <scratchpad>/console.txt |
   ./scripts/dev-server.sh --refresh-content`. The `Done` matched to a log newer than the deployed jar.
9. R0 read on this boot's log, R0f included; **"R0 PASSED" in its own message, before he logs in.** His first `joined
   the game` time reported beside R0's.
10. After his `/stop`: the clean-stop lines, no `java` process left; **the feeder stopped and read stopped (step 9a:
    `ps -e | awk '$NF=="/usr/bin/tail"' | wc -l` prints `0`)**; his build file, accessory file and profile read again.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/undead-melee-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-undead-melee-r0b.ps1` **16 `PRESENT`, 0 `ABSENT`; then 3 `ABSENT`, 0
  `PRESENT`; then 2 `PRESENT`** (23 lines, the two separators included); `docs/gates/GATE-souls-2-r0b.ps1` **7 / 0, 2 /
  0, 2 / 0**, unchanged. **Read offline before commit** on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this
  branch's working tree, 2026-11-29: exactly those figures, both scripts (a reading of a local build, not of a boot).
- **D2's lines:** `SELFTEST RUN CAPTURED … builds=[…] souls=<s>` and `SELFTEST RUN RESTORED … souls=<s> … builds=[…]`,
  the two `builds=` fields EQUAL and the two `souls=` fields EQUAL, no `NOT-RESTORED`. **The CAPTURED `builds=` names no
  `melee/undead` cell** (the cell is new; a re-run after a restore finds none either), and UM1's first reading depends on
  that (below).
- **R0c, RECOUNTED from the content directories** (`ls content/<d>/*.yml | wc -l`, 2026-11-29; the stack adds 2
  abilities, 3 visuals, 1 pool, 2 fragments, 1 aspect, and nothing else the line counts): `Loaded 13 abilities, 55
  visuals, 5 statuses, 7 elements, 31 enchants, 4 pools, 8 fragments, 7 aspects, 28 weapons, 1 shields, 28 armor, 5
  tools, 8 accessories, 7 mobs, …` (the shields, armor and tools figures are the boot of `d79366ad`'s, which no branch
  here moves) and `Mint-on-craft: 42 indexed, 42 claiming, of 62 gear definitions`, unchanged. **0** `WARN]: [Rpg]`
  (control: `INFO]: [Rpg] Loaded` 1 or more); none of `Refusing`, `Skipping`, `SEVERE`, `Exception`.
- **R0d:** exactly one **`[Rpg] Selftest: dev server, 618 scenarios across 67 gates [melee-cell, …, souls-2,
  undead-melee]`**. Recount: 67 files, 685 keys (`cat GATE-*.yml | grep -cE '^[A-Za-z0-9_-]+:'`), 67 setups, so 618.
  Control: souls-2's 680 + this gate's 5 (its setup and four rows) = 685. Controls: `614 scenarios` ABSENT, `66 gates`
  ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK (`booting.md` step 5a, in W3's VERBATIM form):** with **0 players online**, after `Done` and
  BEFORE "R0 passed", every line of the console column below is appended to the console file, in order, between `say
  PARSECHECK BEGIN` and `say PARSECHECK END`. **PREDICTED:** `[Server] PARSECHECK BEGIN` and `[Server] PARSECHECK END`
  both in the log; **the control row alone produces a parse error** (`Expected double` at the `~`, with `<--[HERE]`); no
  other line between BEGIN and END carries a parse error's tells (`Unknown or incomplete command`, `Incorrect argument`,
  `Expected`, `Invalid`, `<--[HERE]`). **Any parse error but the control's is an R0 failure: STOP, and Ben does not log
  in.** A wrapped vanilla row prints nothing or a "test failed" line (`@s` is no entity from the console). A player
  command's reply (a refusal of the console) is a pass when it is no parse error. **A parse proves a command can be
  read, never that it does what its row intends.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (51), AND HOW EACH IS CHECKED

**W3, the seat's 2026-11-29: the console line IS the command, under the guard, `~` and all; nothing is substituted.**
READ (javap, the pinned 26.1.2 jar): every coordinate argument parses from its `StringReader` alone
(`Vec3Argument.parse`, `BlockPosArgument.parse`, `WorldCoordinate.parseDouble`), so the console reads a `~` as a player
does. Counted from the file: `grep -oP '^\s+- cmd: ["'"'"']\K.*(?=["'"'"']\r?$)' GATE-undead-melee.yml | sort -u | wc -l`
= 51 (33 vanilla, 18 `/rpg` or `/build`). `UndeadMeleeGateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim`
holds the table to the file, and each vanilla row's console line to the command verbatim.

<!-- PARSE-TABLE-BEGIN -->

| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 2 | `execute align xz positioned ~10.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 3 | `execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:experience_orb,dx=5,dy=3,dz=4]` | `execute if entity @s run execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:experience_orb,dx=5,dy=3,dz=4]` |
| 4 | `execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:item,dx=5,dy=3,dz=4]` | `execute if entity @s run execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:item,dx=5,dy=3,dz=4]` |
| 5 | `execute positioned ~-1 ~-1 ~-4 run kill @e[type=minecraft:experience_orb,dx=5,dy=3,dz=8]` | `execute if entity @s run execute positioned ~-1 ~-1 ~-4 run kill @e[type=minecraft:experience_orb,dx=5,dy=3,dz=8]` |
| 6 | `execute positioned ~-1 ~-1 ~-4 run kill @e[type=minecraft:item,dx=5,dy=3,dz=8]` | `execute if entity @s run execute positioned ~-1 ~-1 ~-4 run kill @e[type=minecraft:item,dx=5,dy=3,dz=8]` |
| 7 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 8 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 9 | `item replace entity @s armor.chest from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.chest from entity @s weapon.mainhand` |
| 10 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 11 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 12 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 13 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 14 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 15 | `item replace entity @s weapon.offhand from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s weapon.offhand from entity @s weapon.mainhand` |
| 16 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 17 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 18 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 19 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 20 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 21 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 22 | `summon cow ~0 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,Tags:["c","selftest"]}` | `execute if entity @s run summon cow ~0 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,Tags:["c","selftest"]}` |
| 23 | `summon zombie ~0 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["b","selftest"],attributes:[{id:"minecraft:max_health",base:20.0}],Health:20.0f}` | `execute if entity @s run summon zombie ~0 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["b","selftest"],attributes:[{id:"minecraft:max_health",base:20.0}],Health:20.0f}` |
| 24 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["k","selftest"],attributes:[{id:"minecraft:max_health",base:1.0}],Health:1.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["k","selftest"],attributes:[{id:"minecraft:max_health",base:1.0}],Health:1.0f}` |
| 25 | `summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["a","selftest"],attributes:[{id:"minecraft:max_health",base:10.0}],Health:10.0f}` | `execute if entity @s run summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["a","selftest"],attributes:[{id:"minecraft:max_health",base:10.0}],Health:10.0f}` |
| 26 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["z","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["z","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 27 | `summon zombie ~7 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["i","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~7 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["i","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 28 | `summon zombie ~8.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["i","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~8.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["i","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 29 | `summon zombie ~9 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["o","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~9 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["o","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 30 | `summon zombie ~9.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["o","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~9.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["o","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 31 | `time set 18000` | `execute if entity @s run time set 18000` |
| 32 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 33 | `tp @s ~ ~ ~ 180 0` | `execute if entity @s run tp @s ~ ~ ~ 180 0` |
| 34 | `build` | `build`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 35 | `rpg critchance -1` | `rpg critchance -1`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 36 | `rpg enchant active 0 0` | `rpg enchant active 0 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 37 | `rpg enchant candidate 0 soul_bank` | `rpg enchant candidate 0 soul_bank`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 38 | `rpg enchant clear` | `rpg enchant clear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 39 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 40 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 41 | `rpg give iron_chestplate` | `rpg give iron_chestplate`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 42 | `rpg give iron_sword` | `rpg give iron_sword`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 43 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 44 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 45 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 46 | `rpg souls` | `rpg souls`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 47 | `rpg souls set 0` | `rpg souls set 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 48 | `rpg souls set 19` | `rpg souls set 19`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 49 | `rpg souls set 20` | `rpg souls set 20`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 50 | `rpg souls set 25` | `rpg souls set 25`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 51 | `rpg souls set 35` | `rpg souls set 35`, as it is: a player command; its reply is not predicted, only that it carries no parse error |

<!-- PARSE-TABLE-END -->

## THE CLOCK

The server tick; a `wait: N` resumes exactly N ticks later; steps with no wait between them run in one tick. A melee hit
and every `applyDamage` reach the store through the body's scheduler and may land a tick later, so a `PLAYERHIT`, a
death and its `SOULS gain` line carry the press's tick or one after (a RANGE, not a control). A reconcile pass runs
within 5 ticks of a Build screen change or an `item replace`; each row reads its `rpg souls` after a `wait: 10`. A
`REPLY` belongs to the earliest unanswered command whose text it answers (P-R1). **A `probe_mana` in the same tick as
the press reads the spend exactly** (mana is lazily integrated: no tick elapses between the two reads).

## THE LINES (trace is on: the setup turns it on)

- `SOULS gain player=<him> victim=<kind> harvesting=<h> before=<b> after=<a> max=<m> tick=<t>`;
  `SOULS clamp player=<him> before=<b> after=<a> max=<m> tick=<t>`; the dev reply `REPLY "SOULS player=<him>
  current=<c> max=<m> harvesting=<h> seeded=true"`.
- **U3:** `HARVESTER cast player=<him> souls=<N> damage=<30N> radius=<r> tick=<t>`, then each hit's `PLAYERHIT`.
- **U4:** per body, nearest first, `HUNGER soul player=<him> victim=<kind> before=<b> after=<a> tick=<t>` then
  `HUNGER take victim=<kind> max=<m> amount=<m/2> crit=none defense=bypassed tick=<t>`; then ONE `HUNGER cast
  player=<him> casterMax=<M> selected=<n> gained=<g> tick=<t>`. **No PLAYERHIT for Hunger's take** (it is not the
  applier's hit).
- `COOLDOWN start player=<him> key=<ability> base=<b> reduction=<r> ticks=<t> kind=<ultimate|active> tick=<t>`.
- `MANA current=<c> max=<m> tick=<t>` (`probe_mana`); `PROBE tag=<x> … <kind> customHP=<h>/<max>` (`probe`).
- `LANDING caster=<id> source=sunder how=LANDED slam=true at=<x y z>`.

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST undead-melee <row> START` and its `DONE`. **Every row is SURVIVAL, on the
pad, and stages itself:** level 1, `clear_inventory`, `clear_state` (cooldowns cleared), `accessory: clear`, his four
armour slots and his off hand emptied, a full heal, a 10-tick settle; **every row picks the Undead Melee cell in the
Build screen itself** (Class → Melee, Element → Undead) and `expect_cell: "melee undead"`; UM2 to UM4 also pick Soul
Vessel into Fragment 1 and Reaper into Fragment 2 (a pick is offered back into the slot that holds it, and no row puts
either in the other's slot). **Crit is staged away in every row** (`rpg critchance -1`, the fixture in the off hand;
it SURVIVES arrival since W1, a gold nugget). **Every damage sum names its terms** (EXECUTED,
`UndeadMeleeGateArithmeticTest`): `sent = (amount x score/100) x enchant + class + level, x charge x crit`; a stone
cast's score is **100** (READ: `GearScoreItems.heldScore` gives `GearScore.orAbsent`'s 100 for an unstamped stone), no
damage enchant is active (`rpg enchant clear` or none), class damage 0 (no gear grants it), the level's weapon bonus at
level 1 is **0** and a stone cast adds none (`Caster.weaponLevelDamage`), charge 1 (an ability; a swing after a full
40-tick charge), crit 1. **A zombie's defence is 0** (READ on the boot of `d79366ad`, SO7R: `sent=71.000` then
`customHP=929.000/1000.000`), so a body's fall equals `sent`; a cow's is INFERRED the same (vanilla armour 0).

### UM1 — THE CELL; NO FRAGMENT: MAX 0, HARVESTING 0; SOUL VESSEL; REAPER; A KILL; THE CLAMP (U2, U6)

- After the cell pick (his first Undead Melee build: no fragment slotted): `STAGE` … `expect_cell` passes; **`REPLY
  "SOULS player=<him> current=0 max=0 harvesting=0 seeded=true"`**. *(If the CAPTURED `builds=` named a `melee/undead`
  cell with fragments, this line reads them instead, and the row is read against them.)*
- Soul Vessel into Fragment 1: **`… current=0 max=20 harvesting=0 …`**.
- Reaper into Fragment 2: **`… current=0 max=20 harvesting=1 …`**.
- The iron sword, score 100, after 40: `HELDID … item=iron_sword`; `PROBE tag=k … zombie customHP=5.000/5.000`
  (EXECUTED `MobScaling.maxHealth(1.0, false, true, 100)` = 5); the swing: **`PLAYERHIT … source=iron_sword/left_click
  target=<k> zombie … sent=23.000 crit=false triggerScore=100`**; **`SOULS gain player=<him> victim=zombie harvesting=1
  before=0 after=1 max=20 tick=<t>`** (Reaper's 1 with an iron sword; BEN: "make these both Fragments"); **`… current=1
  max=20 harvesting=1 …`**. The two drop kills run.
- Fragment 1 emptied (Soul Vessel unslotted, the soul held): **ONE `SOULS clamp player=<him> before=1 after=0 max=0
  tick=<t>`**; **`… current=0 max=0 harvesting=1 …`** (Ben's ruling A: the clamp).

### UM2 — HARVESTER: REFUSED AT 0; N = 20 (RADIUS 8); N = 35 (RADIUS 9); THE ONE ASK (U3)

- **All three casts are made from G = F + (10, 0)** (G1; the coordinate table). Every body's offset from him is as it
  was, so **no prediction below moved**, and the ask's wording is unchanged.

- Soul Vessel and Reaper slotted, Soul Bank III worn (max 20 + 30): **`… current=0 max=50 harvesting=1 …`** after
  `rpg souls set 0`.
- `PROBE tag=i … customHP=1500.000/1500.000`, `PROBE tag=o … 1500.000/1500.000` (EXECUTED: 300 x 5).
- **Q at 0 souls: REFUSED.** No `HARVESTER cast` line, **no `COOLDOWN start … key=harvester`**, no PLAYERHIT. (The
  stone's reply, `Harvester -- needs 1 souls, you have 0`, is on his action bar: not a line; SEAT PLACEHOLDER wording.)
- `rpg souls set 20` (**`… current=20 max=50 …`**); Q, AT ONCE, with no cooldown cleared: it CASTS, which is the
  reading that the refusal started none. **`COOLDOWN start player=<him> key=harvester base=3600 reduction=0
  ticks=3600 kind=ultimate tick=<t>`**; **`HARVESTER cast player=<him> souls=20 damage=600 radius=8 tick=<t>`**; **ONE
  `PLAYERHIT … target=<i> zombie element=undead sent=600.000 crit=false triggerScore=100`** (600 x 100/100 x 1 + 0 + 0,
  x 1 x 1); **no PLAYERHIT naming `o`** (9.0 > 8). After: **`… current=0 max=50 …`**; `i` **900.000/1500.000**, `o`
  **1500.000/1500.000**.
- `clear_state` (the cooldown cleared), the bodies replaced at 8.5 and 9.5 (`1500.000/1500.000` each), `rpg souls set
  35`; Q: **`COOLDOWN start … key=harvester base=3600 reduction=0 ticks=3600 kind=ultimate`**; **`HARVESTER cast …
  souls=35 damage=1050 radius=9 …`**; **ONE `PLAYERHIT … target=<i> … sent=1050.000 crit=false`**, none naming `o`
  (9.5 > 9). After: **`… current=0 max=50 …`**; `i` **450.000/1500.000**, `o` **1500.000/1500.000**.
- **THE ASK, 3600 ticks:** *"Did a dark-green burst go off around you, and did your soul counter drop from 35/50 to
  0/50? (yes / no / not sure)"* **PREDICTED: yes.** Answer logged verbatim; "not sure" or none is NOT STATED. The look is
  a SEAT PLACEHOLDER (`harvester_burst.yml`): a dark-green spiral at the burst's radius, a long-distance trail at 8, a
  sound.
- The chestplate off: **`SOULS clamp`? NONE** (his souls are 0); **`… current=0 max=20 …`**.

### UM3 — HUNGER: HALF ITS MAX, A SOUL, A PASSIVE COW SPARED; THE SECOND CAST KILLS; THE COW TAKES AN AIMED SWING (U4, U1)

- **Both casts and the swing are made from G = F + (10, 0)** (G1). Every body's offset from him is as it was, so **no
  prediction below moved**.

- Soul Vessel and Reaper (max 20, harvesting 1): **`… current=0 max=20 harvesting=1 …`**.
- `PROBE tag=a … zombie customHP=50.000/50.000`, `PROBE tag=b … zombie 100.000/100.000`, `PROBE tag=c … cow
  50.000/50.000` (EXECUTED: 10 x 5; 20 x 5; the cow's vanilla 10 x 5, passive, its GS ignored).
- Right (Hunger), facing east: **`MANA current=100.000 max=100.000`** then, the same tick, **`MANA current=60.000
  max=100.000`** (40 mana). **`COOLDOWN start player=<him> key=hunger base=800 reduction=0 ticks=800 kind=active`**.
  **`HUNGER soul player=<him> victim=zombie before=0 after=1`**, **`HUNGER take victim=zombie max=50 amount=25
  crit=none defense=bypassed`**, then **`HUNGER cast player=<him> casterMax=100 selected=1 gained=1`** (b at 100 is
  not under his 100; the cow is PASSIVE: U1). After: `a` **25.000/50.000**, `b` **100.000/100.000**, `c`
  **50.000/50.000**; **`… current=1 max=20 …`**. No `PLAYERHIT` from the cast.
- `clear_state`, mana refilled; Right again: **`HUNGER soul … before=1 after=2`**, **`HUNGER take … max=50 amount=25 …`**,
  **`HUNGER cast … selected=1 gained=1`**; `a` dies to it (25 − 25); **`SOULS gain player=<him> victim=zombie
  harvesting=1 before=2 after=3 max=20`** (Reaper, through the engine's one credit, a tick after the take). After:
  **`… current=3 max=20 …`**; `b` **100.000/100.000**, `c` **50.000/50.000**.
- **THE AIMED SWING ON THE PASSIVE BODY:** the iron sword at score 100, after 40, facing north (yaw 180):
  **`PLAYERHIT … source=iron_sword/left_click target=<c> cow … sent=23.000 crit=false triggerScore=100`**; `c`
  **27.000/50.000** ("he can still kill a cow").
- **G2: the row's last `kill @e[tag=selftest,…]` kills `b` and `c`, which drop their loot** at G + (0, 3) and G + (0, −3)
  (a vanilla `kill` is a death, so the loot table runs; INFERRED, not read in the jar). After a `wait: 2`, a drop kill
  over both columns, `execute positioned ~-1 ~-1 ~-4 run kill @e[type=minecraft:item,dx=5,dy=3,dz=8]` and the same for
  `experience_orb` (GATE-souls-2's parsed form, widened in z): x 9 .. 15, z −4 .. 5 from F, inside both boxes. **Not
  predicted**: whether any item or orb is there to remove (zombie loot can roll none; the cow was struck by him 5+ ticks
  before, so it may drop experience, INFERRED). Its witness is that it parses (R0f) and that nothing fails.

### UM4 — THRASH ON SUNDER: REFUSED AT 19; 20 SOULS, NO MANA, BOTH BURSTS; WITHOUT THRASH, 30 MANA AND ONE (U5)

- Thrash into Aspect 1. `PROBE tag=z … 1500.000/1500.000`. `rpg souls set 19`: **`… current=19 max=20 …`**.
- **Left at 19: REFUSED.** `MANA` before and after, the same tick: **equal**; **no `COOLDOWN start … key=sunder`**; no
  `LANDING` line; **`… current=19 …`**; `z` **1500.000/1500.000**. (The action bar: `Sunder -- needs 20 souls, you have
  19`.)
- `rpg souls set 25`; **Left: `MANA` before and after EQUAL** (no mana); **`COOLDOWN start … key=sunder base=240
  reduction=0 ticks=240 kind=active`**; the dash; **`LANDING … source=sunder how=LANDED slam=true at=…`**; on `z`, **TWO
  PLAYERHITs: `… element=kinetic sent=20.000 crit=false`** (Sunder's own, unchanged) **and `… element=undead
  sent=200.000 crit=false`** (Thrash's, ON TOP; the order between the two not predicted beyond Sunder's own burst being
  first in the list). After: **`… current=5 …`** (25 − 20); `z` **1280.000/1500.000** (1500 − 20 − 200).
- `return:`; Aspect 1 emptied; `clear_state`; a fresh `z` (`1500.000/1500.000`); `rpg souls set 25`. **Left: `MANA
  current=100.000` then `70.000`** (30 mana); **`COOLDOWN start … key=sunder base=240 …`**; **ONE PLAYERHIT on `z`,
  `element=kinetic sent=20.000`**, no undead one; **`… current=25 …`** (no souls spent); `z` **1480.000/1500.000**.

## WHAT ONLY THE BOOT CAN SHOW

- That the Build screen's clicks land in the order written (the picker returns to the Build screen after a pick: READ in
  `GATE-recovery-chronos.yml`'s CH5, which picks a class, an element and a slot in one session).
- The look of Harvester's burst, Hunger's cast and Thrash's landing (UM2's ask covers Harvester's; **Hunger's and
  Thrash's looks are OWED**, not asked: one ask a gate).
- `CombatSides.passive` on a live cow (a signature row holds the wiring; UM3 is its behavioural witness), and
  `stats.max` on a live zombie through `BukkitCombatant.snapshot` (UM3's `casterMax=100` and the selection).
- That Sunder's landing lands within 3.0 of `z` (READ: a 5-block facing dash; the box half-extent is 3.0).

## OWED (rows a boot cannot stage here, listed, not skipped)

- **Hunger and Thrash's looks** (above), and the Build screen's `Cost: 20 souls (30)` line and Thrash's icon lore, read
  only by a DUMP this gate does not take (unit-held: `ThrashTest.theBuildScreenShowsTheChangedCost`).
- **The stone's refusal wording** on his action bar (`StoneNoticeTextTest`), not a server line.
- **Chronos reducing Hunger** (an ACTIVE): no Chronos chestplate is staged (unit-held by the slot's kind; READ
  `CooldownReduction.Kind.ofSlot`).
- **A neutral mob targeting him is not passive** (an angry wolf): a NoAI body targets nobody, so no frozen staging can
  present it; unit-held (`CombatSidesPassiveTest`).
- **The other area paths** (cone, area, pulse, travel-end burst, fused burst, shockwave, ignite, implosion, crystal shot,
  homing pick) sparing a passive body: unit-held per path (`SparePassivesTest`); this gate reads Hunger's and Sunder's
  landing burst only.
- **AREA REACHES BELOW THE PAD, FOR THE SEAT TO RULE GENERALLY** (G1, 2026-11-29). A sphere reaches as far below his
  feet as beside him, and the preflight reads no cell under the floor (the coordinate table's VERTICAL). Accepted for
  this gate by the seat because the pad stands at Y 200; no general rule exists for a gate whose reach could meet
  ground or bodies beneath the floor.

## G2'S READ: WHAT HAPPENS TO AN ITEM STILL LYING ON THE PAD WHEN A RUN ENDS (2026-11-29, source, not booted)

- **It stays on the pad floor.** READ, `SelfTestRun.end` (the one funnel every exit passes): the restore
  (`SelfTestSnapshot.restore`) removes, within 48 blocks of him, every `selftest`-TAGGED entity and every experience orb
  in the pad's region (`removedOnRestore`); an ITEM is neither, so it is not removed. Then his summons, his fused
  chunks, his blink, and the pad's chunk tickets are released. **Nothing at a run's end removes a dropped item, and
  nothing removes the pad**: the floor and rim are taken away only by the dev command `/rpg selftest pad remove`
  (`SelfTestPad.remove`, called only from `SelfTestService`; READ by `grep -rn "SelfTestPad.remove" paper/src/main/java`).
- **It does not fall to his ground on its own**: the floor is still under it. **It falls only if the pad is removed while
  its chunk is loaded** (INFERRED: an item entity with air beneath it falls), and it may despawn first (vanilla's item
  age, INFERRED, not read).
- **The next run clears it**: the PAD step's own item clear (`SelfTestRun.pad` → `clearDroppedItems`, every item in the
  pad's region that is not one of our markers or fused chunks, logged on the `ITEMS` line) runs in every pad gate's
  setup. **The row-start clean does NOT clear items** (READ, `nextScenario`: blocks, tagged mobs by `remove()`, summons,
  fused chunks, pulses, drum, blink, and the linger pass over projectiles, clouds and markers), so an item dropped in one
  row lies on the pad through the rest of the run.
- **A row-start clean drops no loot**: it removes tagged mobs with `Entity.remove()`, not a death. **A scripted
  `kill @e[tag=selftest,…]` IS a death** and drops loot (INFERRED from vanilla's `kill`: no `kill` path was read here).
  **In this gate, besides UM3's last kill (now followed by G2's drop kill), four kills of live bodies are followed by no
  drop kill, and are NOT fixed here** (the seat's G2 named the cow's): UM2's mid-row kill (`i` at 900/1500, `o`, at
  (17, 0) and (19, 0)), UM2's kill after the ask (`i`, `o` at (18.5, 0), (19.5, 0)), and UM4's two (`z`, near (6, 0)).
  Their loot lies on the pad until the next run's pad step. **UM4's second dash lands near x 5, within a block of the
  first `z`'s loot**, so he may pick it up (INFERRED); no prediction reads his inventory, and the run's restore puts his
  inventory back. Every other row's first `kill` meets no live body (the row-start clean has removed them). Older gates
  were not swept and are not edited.

## THE STACK'S EARLIER GATES: WHAT A–F MOVE THAT THEY READ (the stacked-gate rule)

- **R0c's and R0d's counts** move (restated above). Every earlier gate's R0 is FROZEN and is not edited.
- **The crit fixture is a gold nugget** (W1): `GATE-souls.md` and `GATE-souls-2.md` staged it with `-1`, and on a re-run
  it would now survive the move to the off hand. Neither is re-run here. Instrument: `grep -rln "critchance" docs/gates`.
- **Passive bodies under area hits** (U1): `grep -lE "summon (cow|pig|sheep|chicken|villager|wolf|...)"` over the
  scenarios finds only `GATE-bone-club.yml`'s wolf, read by `interact_entity`, which no area path reaches: no reading
  moves.
- **The undead element's base of 20 is deleted** (U2): `GATE-souls.yml` staged a MAGE (not undead) and read max 0, which
  stays 0.
- **Melee offers two elements** (U6): `GATE-melee-cell.yml` clicks `Element` then `Fire`, which is still offered.
- **The Build screen's cost line** names a non-mana resource (U3): every shipped cost before this stack is mana, which
  stays bare, so no earlier DUMP moves.
- Swept by the greps named; not swept beyond them.

## CC'S CALLS (this gate's)

- ONE gate for the stack, one ask (Harvester's), the rows in ruling order; Hunger's and Thrash's looks OWED.
- UM1's first reading assumes a fresh Undead Melee build (the cell is new); the CAPTURED `builds=` is its witness.
- Sunder's landing read by its two PLAYERHITs on one body near the landing, not by a position.
- The bodies' healths staged so no two figures a row reads collide (5, 50, 100, 1500; 600, 1050, 25, 23, 20, 200).
- **G2's drop kill (2026-11-29):** ONE box over both `b`'s and `c`'s columns (the seat named the cow's; `b` dies in the
  same kill), the item AND orb pair as UM1 and UM3's mid-row drop kills send it, after a `wait: 2` (CC'S CALL: the
  alternative is the same tick as the kill, which no reading needs).

## R0b, RUN BEFORE COMMIT

`powershell -File docs\gates\GATE-undead-melee-r0b.ps1 -JarPath paper\target\rpg-0.1.0-SNAPSHOT.jar` on a local
package of this branch's tree, 2026-11-29: 16 PRESENT / 0 ABSENT; 3 ABSENT / 0 PRESENT; 2 PRESENT (23 lines), and
`GATE-souls-2-r0b.ps1` 7 / 0, 2 / 0, 2 / 0. Both as predicted.

## READINGS — THE BOOT OF `1f93b036`, 2026-11-29 (written after the run; nothing above this heading was edited)

**R0 PASSES. UM1, UM2 and UM3 PASS. UM4 FAILS AS WRITTEN on three fields**: two staging defects in this gate, both
read in the log, and nothing wrong in the code that the log shows (below). Ben's one answer (UM2): **"yes"**.

### THE CHECKLIST, TICKED

1. The seat's approval of `1f93b036b5f5` (2026-11-29); Ben's own words, "good to boot".
2. The nine heads on origin equal the seat's list; CI `build` success, twice, on each of the eight branch heads by
   `headSha`; `git status --porcelain` empty; `HEAD` = `1f93b036b5f5e7d4eff11181b69bf451af6c2fb6`.
3. `java.exe count: 0`.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-11-29-pre-undead-melee`: `run\world files=193 copy=193`,
   `run\plugins\Rpg files=201 copy=201`; his player `.dat` 5798 bytes; build file 775 bytes sha256 `ECE78D65EC2486CB…`;
   accessory file 95 bytes `FF48C3A3E4FB4DD8…`; profile 354 bytes `8179BE721227CF45…`, `archetypeId "mage"`,
   `elementId "fire"`, `souls: 0`.
5. Saved difficulty `normal` (the decompressed `level.dat`'s `difficulty_settings`), before and after.
6. `config line 12:   dev-pack-on-join: true`; `rpgfight exists: False`.
7. "Booting now" sent in its own message; the boot ran on Ben's next message ("ok").
8. Boot 06:10:24 as `tail -n +1 -f <scratchpad>/console.txt | ./scripts/dev-server.sh --refresh-content`; deployed jar
   06:11:10; `latest.log` first line 06:11:11; `Done (6.316s)` at 06:11:16.
   > **A VOID FIRST WAIT, CC'S, 2026-11-29.** CC's first wait for `Done` tested the log against the jar BEFORE this boot
   > had redeployed it, so it matched the PREVIOUS boot's log (`Build: d79366ad`, `Done` 00:40:51, jar 00:40:43). Its
   > figures were discarded unused; the second wait required a jar newer than this boot's start (06:10:24) and a log
   > newer than that jar. Every R0 line below is from the 06:11:11 log.
9. R0 read at 06:11:59 with 0 `joined the game` lines; "R0 passed" sent in its own message. **His first join: 06:12:18**,
   after R0.
10. After `/stop` (06:13:13; the clean-stop lines through `Awaiting termination of I/O pool`): `java.exe count: 0`.
    The console feeder was still running (`feeders before: 1`); stopped with step 9a's `kill`, then `ps -e | awk
    '$NF=="/usr/bin/tail"' | wc -l` printed **`0`**. Build file 775 bytes `ECE78D65EC2486CB…` and accessory file 95
    bytes `FF48C3A3E4FB4DD8…`, **both byte-identical** to step 4. Profile 354 bytes `C51DD4C447F32899…`: the ONLY
    difference from the backup is `lastSeenEpochMillis` (the quit save); `archetypeId "mage"`, `elementId "fire"`,
    `souls: 0`, unchanged. His player `.dat` 5795 bytes.

### R0 — PASS

- R0a `[Rpg] Build: 1f93b036`.
- R0b on the deployed jar (06:11:10): `GATE-undead-melee-r0b.ps1` 16 PRESENT / 3 ABSENT / 2 PRESENT (23 lines);
  `GATE-souls-2-r0b.ps1` 7 / 2 / 2 (13 lines).
- R0c `Loaded 13 abilities, 55 visuals, 5 statuses, 7 elements, 31 enchants, 4 pools, 8 fragments, 7 aspects, 28
  weapons, 1 shields, 28 armor, 5 tools, 8 accessories, 7 mobs, …`; `Mint-on-craft: 42 indexed, 42 claiming, of 62 gear
  definitions`; `WARN]: [Rpg]` 0 (control `INFO]: [Rpg] Loaded` 7); `Refusing`, `Skipping`, `SEVERE`, `Exception` 0 each.
- R0d one `[Rpg] Selftest: dev server, 618 scenarios across 67 gates [melee-cell, …, souls-2, undead-melee]`;
  `614 scenarios` 0, `66 gates` 0.
- R0e `FIGHTWORLD sweep … folders=0`; `deleting` 0, `orphan` 0.
- **R0f — PASS**, 0 players online, the 54 lines fed in order (BEGIN, the control, the table's 33 vanilla and 18 player
  rows, END): **the control alone failed to parse** (`Expected double` / `…dz=4]<--[HERE]`). Tells in the slice:
  `Unknown or incomplete command` 0, `Incorrect argument` 0, `Invalid` 0, `Expected` 1, `<--[HERE]` 1. The 33 wrapped
  vanilla rows printed nothing; the 18 player rows replied `Players only.` x16, `Run this as a player.` x1 (`build`),
  `No player was found` x1 (`rpg playerxp set @s 1 levels`: `@s` names nobody from the console; a resolution, not a
  parse error). `[Server] PARSECHECK BEGIN` and `END` both in the log, logged after the other replies, as on the
  souls-2 boot.
- D2's lines: `CAPTURED … builds=[ranger/fire:…;melee/fire:…] souls=0` and `RESTORED … souls=0 … builds=[…]`, **both
  fields EQUAL** (compared as strings); the CAPTURED `builds=` names **no `melee/undead` cell**; 0 `NOT-RESTORED`;
  `BUILDS restore write settled ok=true`. The run: `START undead-melee rows=4 selftest=1f93b036`, `FINISHED`.
- The setup: `PAD stood at=104.50 201.00 -3.50 yaw=-90.000`; `PREFLIGHT ok box=-2..30 east -12..12 south air=1650/1650
  floor solid=825/825`; **`ITEMS cleared=1 pad [rotten_flesh x1]`**: an item the souls-2 run left on the pad, removed by
  this run's pad step. **G2's READ, observed**: an item outlives its run on the pad and the next pad step clears it.

### THE ROWS

F is `104.50 201.00 -3.50`; G, `114.50 201.00 -3.50` (every UM2 and UM3 `Teleported` reply), so G = F + (10, 0).

- **UM1 — PASS.** `CELL class=melee element=undead`; `current=0 max=0 harvesting=0 seeded=true`; Soul Vessel
  (`Saved: Fragment 1 = Soul Vessel`): `current=0 max=20 harvesting=0`; Reaper: `current=0 max=20 harvesting=1`;
  `HELDID slot=0 item=iron_sword offhand=gold_nugget` (W1: the fixture survived arrival); `PROBE tag=k … zombie
  customHP=5.000/5.000 … d=2.000`; **`PLAYERHIT … source=iron_sword/left_click … zombie element=kinetic sent=23.000
  crit=false triggerScore=100`**; **`SOULS gain player=BaronVonYeetus victim=zombie harvesting=1 before=0 after=1 max=20
  tick=1545`**; `current=1 max=20 harvesting=1`; drop kills `Killed Rotten Flesh`, `Killed 2 entities`; Fragment 1
  emptied: **ONE `SOULS clamp player=BaronVonYeetus before=1 after=0 max=0 tick=1557`**; `current=0 max=0 harvesting=1`.
- **UM2 — PASS.** `current=0 max=50 harvesting=1` (Soul Bank III: `Slot 0 active: Soul Bank III (+30 Max Souls).`);
  `PROBE tag=i … 1500.000/1500.000 … d=7.000`, `PROBE tag=o … 1500.000/1500.000 … d=9.000`.
  - **Q at 0: REFUSED.** No `HARVESTER cast`, no `COOLDOWN start … key=harvester`, no PLAYERHIT before the `souls set
    20`; the action bar `Harvester -- needs 1 souls, you have 0`.
  - `current=20 max=50`; **`COOLDOWN start … key=harvester base=3600 reduction=0 ticks=3600 kind=ultimate tick=1648`**;
    **`HARVESTER cast player=BaronVonYeetus souls=20 damage=600 radius=8 tick=1649`**; **ONE `PLAYERHIT … source=harvester
    target=<i> zombie element=undead sent=600.000 crit=false triggerScore=100`**, none naming `o`; `current=0 max=50`;
    `i` **900.000/1500.000**, `o` **1500.000/1500.000**.
  - The bodies replaced: `i` 1500/1500 at `d=8.500`, `o` 1500/1500 at `d=9.500`; `current=35 max=50`; **`COOLDOWN start
    … key=harvester base=3600 reduction=0 ticks=3600 kind=ultimate tick=1684`**; **`HARVESTER cast … souls=35
    damage=1050 radius=9 tick=1685`**; **ONE `PLAYERHIT … target=<i> … sent=1050.000 crit=false`**, none naming `o`;
    `current=0 max=50`; `i` **450.000/1500.000**, `o` **1500.000/1500.000**.
  - **THE ASK: `answer="yes" ticks=114`**, verbatim. Predicted yes.
  - The chestplate off: 0 `SOULS clamp` lines in the row; `current=0 max=20`.
- **UM3 — PASS.** `current=0 max=20 harvesting=1`; `PROBE tag=a … zombie 50.000/50.000`, `tag=b … zombie
  100.000/100.000`, `tag=c … cow 50.000/50.000`, each `d=3.000`.
  - First cast: **`MANA current=100.000 max=100.000 tick=1903`**, **`MANA current=60.000 max=100.000 tick=1903`**;
    **`COOLDOWN start … key=hunger base=800 reduction=0 ticks=800 kind=active tick=1903`**; **`HUNGER soul … victim=zombie
    before=0 after=1 tick=1904`**, **`HUNGER take victim=zombie max=50 amount=25 crit=none defense=bypassed tick=1904`**,
    **`HUNGER cast … casterMax=100 selected=1 gained=1 tick=1904`**; `a` **25.000/50.000**, `b` **100.000/100.000**, `c`
    **50.000/50.000**; `current=1 max=20`; no PLAYERHIT from the cast.
  - Second cast: `COOLDOWN start … key=hunger … tick=1909`; **`HUNGER soul … before=1 after=2 tick=1910`**, **`HUNGER take
    … max=50 amount=25 … tick=1910`**, **`HUNGER cast … selected=1 gained=1 tick=1910`**; **`SOULS gain … victim=zombie
    harvesting=1 before=2 after=3 max=20 tick=1910`**; `current=3 max=20`; `b` **100.000/100.000**, `c`
    **50.000/50.000**. *Recorded:* Reaper's gain landed IN the take's tick (1910), not "a tick after" as the row's
    parenthetical said; the predicted line carries no tick, and THE CLOCK states it as a range (the tick or one after).
  - The mid-row drop kills (at G): `Killed Rotten Flesh`, `Killed 3 entities`.
  - **The aimed swing:** **`PLAYERHIT … source=iron_sword/left_click target=<c> cow element=kinetic sent=23.000
    crit=false triggerScore=100`**; `c` **27.000/50.000**.
  - **G2:** the last kill `Killed 2 entities` (`b`, `c`); then the item drop kill **`Killed 2 entities`**, the orb drop
    kill `No entity was found` (neither predicted; both parsed and ran).
- **UM4 — FAILS AS WRITTEN on three fields; every other field as predicted.**
  - `Saved: Aspect 1 = Thrash`; `PROBE tag=z … 1500.000/1500.000 … d=6.000`; `current=19 max=20`.
  - **Left at 19: REFUSED** (as predicted): action bar `Sunder -- needs 20 souls, you have 19`; no `COOLDOWN start …
    key=sunder`, no `LANDING`; `current=19`; `z` 1500.000/1500.000. `MANA 100.000` and `100.000` at tick 2063 (equal, as
    predicted; but see (b): this pair is no witness).
  - **With Thrash:** `rpg souls set 25` replied **`current=20 max=20`** (see (a)). `MANA 100.000`, `100.000` (tick 2069;
    equal as predicted, and no witness, (b)); **`COOLDOWN start … key=sunder base=240 reduction=0 ticks=240 kind=active
    tick=2070`**; **`LANDING … source=sunder how=LANDED slam=true at=110.21 201.00 -3.50`** (5.71 east of F; `z` then at
    `d=0.689`); **`PLAYERHIT … source=sunder … element=kinetic sent=20.000 crit=false`** then **`PLAYERHIT … source=sunder
    … element=undead sent=200.000 crit=false`** (Sunder's own first); `z` **1280.000/1500.000**. **After: `current=0`,
    PREDICTED `current=5`: FAIL AS WRITTEN.** (20 spent: 20 − 20.)
  - **Without Thrash:** `Saved: Aspect 1 = (empty)`; a fresh `z` 1500.000/1500.000; `rpg souls set 25` replied
    **`current=20 max=20`**. **`MANA current=100.000` then `100.000` (tick 2164), PREDICTED `100.000` then `70.000`: FAIL AS
    WRITTEN** (b). `COOLDOWN start … key=sunder base=240 … tick=2165`; `LANDING … at=110.21 201.00 -3.50`; **ONE
    `PLAYERHIT … element=kinetic sent=20.000 crit=false`**, no undead one; `z` **1480.000/1500.000**. **After: `current=20`,
    PREDICTED `current=25`: FAIL AS WRITTEN** (a); no souls were spent (20 before, 20 after).

### UM4'S TWO CAUSES, READ IN THIS LOG (no code is changed by this commit)

- **(a) THE STAGING ASKED FOR MORE SOULS THAN HIS MAX.** UM4 slots Soul Vessel (max 20) and no Soul Bank, and `rpg souls
  set 25` is clamped to the max: its own reply reads `current=20 max=20`, twice. The row's `current=5` and `current=25`
  assumed 25 was held. The mechanism the fields were for read as built: the Thrash press spent exactly 20 (20 → 0); the
  plain press spent none (20 → 20).
- **(b) A SWING'S CAST LANDS A TICK AFTER THE PRESS, SO A SAME-TICK `probe_mana` READS BEFORE IT.** Both UM4 presses:
  `DRIVE swing` and both `MANA` lines at tick T, `COOLDOWN start … key=sunder` at T + 1 (2069 → 2070; 2164 → 2165).
  UM3's `use: right_click` spent in the press's tick (`MANA 100 → 60` and `COOLDOWN start` all at 1903). So THE CLOCK's
  sentence *"a `probe_mana` in the same tick as the press reads the spend exactly"* holds for `use` and NOT for `swing`.
  **The two "MANA equal" readings (at 19, and with Thrash) are therefore HOLLOW in TIME**: they would read equal whether
  or not mana was spent. **Not a reading, an observation by an instrument this gate did not name:** the action bar
  showed `✦ 100/100` after the Thrash press and `✦ 70/100` after the plain one (then 71, 72 as mana regenerated).
- **OWED, for the seat:** a re-read of UM4's souls and mana fields, staged within the max and with a mana read at least
  a tick after a swing's press. Not built here.

### OBSERVED, NOT PREDICTED

- UM2's two kills (`Killed 2 entities`, twice) and UM4's two (`Killed Zombie`, twice) met live bodies and no drop kill
  followed them; whether loot dropped was not read (G2's READ; OWED by the seat's boot message). The setup's `ITEMS cleared=1 pad [rotten_flesh x1]` is the souls-2 run's loot, cleared by this run's pad step.
- The look of Hunger's cast and Thrash's landing: OWED, not asked.

### THE SEAT'S RULING ON THESE READINGS, 2026-11-29 (an addition after the merge; nothing above is edited)

- **R0 PASS** (R0f: the control alone failed to parse). **UM1 PASS. UM2 PASS**, Ben's answer "yes". **UM3 PASS.**
- **UM4 stays recorded FAIL AS WRITTEN on its three fields, and does NOT block the merge:**
  - **(a)** the two souls fields missed because the row set 25 souls at a max of 20. What they were for was read:
    Thrash refused at 19, spent exactly 20 (20 -> 0), and the plain press spent none (20 -> 20).
  - **(b)** the mana fields were probed in the swing's own tick, a tick before its cost; they are HOLLOW and prove
    nothing either way. **Not read by this boot:** "Thrash spends no mana" and "plain Sunder spends 30". The seat
    accepts the merge without them: an ability carries ONE cost and `replace_cost` replaces it (`AspectApplication`,
    read by the seat), `ThrashTest` holds it, and plain Sunder's cost is unchanged shipped code.
- **The seat's own error:** it read UM4 and did the sum 25 − 20 = 5 without checking the row's max of 20.
- **OWED** (the seat briefs): UM4's re-read, souls staged within the max and mana read at least a tick after a swing's
  press; a lint or a `verification.md` note so a probe in a swing's own tick is not written again; and a sweep of the
  older gates for the same hollow same-tick mana probe after a swing.
