# GATE — THE ACCESSORY STACK: DEV ACCESSORIES, SEVERAL ENCHANTS AND THE MANA NECKLACE, THE CLUMP OF GOLD (2026-11-30)

**Status: NOT RUN.** The ONE gate for three pieces, from the review seat's briefs of 2026-11-30: #374
`feat/dev-accessories` (D1 to D5: DA1), #375 `feat/accessory-multi-enchant` (M1 to M8: MM1 to MM5), #376
`feat/clump-of-gold` (G1 to G6 with the amendment, G2a to G2f, G5 extended, P1 to P6: CG1 to CG9). The stack, each on the
one before: master `d762c4529124`, #373, #374, #375, #376, and this gate's branch, `feat/accessory-stack-gate`, last. The
scenario is `paper/src/main/resources/selftest/GATE-accessory-stack.yml`. **Every prediction below was written before any
boot.** No boot without Ben's own "ready" and the seat's approval of this gate from origin. The queue, the lint, SAFETY's
shape, the one ask, CG7's cells and controls, CG8's timing and the parse table are held by `AccessoryStackGateCommandTest`;
every printed figure is EXECUTED in `AccessoryStackGateArithmeticTest` (on the SHIPPED content). Plans:
`PLAN-dev-accessories.md`, `PLAN-accessory-multi-enchant.md`, `PLAN-clump-of-gold.md`.

Ben, verbatim: *"I want to do two things  1. Add Mana Battery to the Lapis Necklace  2. Bring the Clump of Gold over
reworked"*; *"First column, One of Us - Piglins wont attack you unless provoked, Piglins Brutes won't attack you unless
provoked, level 3 Gain Fire Resistance when near Piglins. Second Column, Growth, Third Column Recovery"*; *"Swap the Fire
Resistance with the Piglin brutes"*.

**GAME MODE: SURVIVAL.** **Every row is AUTO**: every click, press and hit is driven; he presses nothing. **CG6 asks ONE
question**, of what he watched at the table.

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest accessory-stack
```

- Typed ALONE. Its setup takes him to the pad; he may stand anywhere when he types it.
- **He presses nothing.** In CG6 he looks at the enchanting table (a gold TELL line says when), then answers **ONE
  question**. Then `/stop`.
- Rows set his class, his RPG level, his vanilla XP bar, his accessory slots and his armour; the run's restore puts back
  his builds, class, souls, accessories (with their stored levels), XP bar, inventory, the blocks CG7 saved, **the time of
  day and the weather** (both NEW on the CAPTURED and RESTORED lines). Nothing is asked of his ground, position, inventory,
  builds, accessories or hands.
- **Piglins and piglin brutes appear on the pad**, three blocks or more from him, unarmed and unable to move. None can
  reach or hurt him (SAFETY). CG8 steps him 27 blocks east and back.

**How long it runs (an ESTIMATE, the sum of the scenario's `wait:` steps, 2322 ticks, not a measurement;
`awk '/^  - wait:/{s+=$3} END{print s}'` over the scenario, 2026-11-30; recounted after the seat's D1 and D2, 2322, as no
wait changed; nor did any command, so the PARSE CHECK table is unchanged):** about two minutes, plus each row's CLEAN and his
one answer.

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, in blocks. **Every row begins at F** (the row-start clean
teleports him to the pad's stand point). The pad's INTERIOR is **x −2.5 .. 45.5, z −13.5 .. 13.5** (`SelfTestPadShape`);
the `preflight: "0 -3 28 3"` is **x −0.5 .. 28.5, z −3.5 .. 3.5**. **Widened 2026-11-30 (the seat's D1)** from `"0 -3 6 3"`,
which did not cover CG8's step to (27, 0). THE STANDING RULE: every cell a row puts him on is inside the preflighted box
AND the pad's interior; for a step, the column each side of it too. `AccessoryStackGateCommandTest.d1_…` holds it for every
`tp` the gate sends.

**What the wider preflight reads** (setup, once, after `pad`; 29 x 7 = 203 columns, two body cells each, executed in
`SelfTestDrivers.preflight`): **`PREFLIGHT ok box=0..28 east -3..3 south air=406/406 floor solid=203/203`**. Any other
line ends the run before a row (`ABORTED preflight`).

| row | what | where, from F (block centre) | interior? | preflight? |
|---|---|---|---|---|
| all | him | F (0, 0) | yes | yes |
| CG2 | piglin `cg2c` (the control), then piglin `cg2p` | (3, 0) | yes | yes |
| CG2 | brute `cg2b` | (3, 2) | yes | yes |
| CG3 | piglin `cg3p`, then brute `cg3b` | (3, 0) | yes | yes |
| CG4 | brute `cg4b` | (3, 0) | yes | yes |
| CG7 | furnace, blast furnace, furnace, blast furnace (saved first, set to air after) | (3, 3), (4, 3), (5, 3), (6, 3) | yes | yes |
| CG7 | piglin `cg7p`, and the two drops at its feet | (3, −2) | yes | yes |
| CG8 | piglin `cg8p` | (4, 0) | yes | yes |
| CG8 | him, stepped away (x 26 .. 28, z −1 .. 1 round it) | (27, 0) | yes | yes |
| CG8 | him, back | F (0, 0) | yes | yes |
| CG9 | piglin `cg9p` | (3, 0) | yes | yes |

**Every body stands at least 3 blocks from him on one axis** (`AccessoryStackGateCommandTest` asserts it of every summon).

## SAFETY — 0.000 (S-1 TO S-3)

**This gate needs piglins and brutes WITH their AI, so it proves behaviour by READING THE MOB'S CHOICE** (its target, its
`ANGRY_AT`, the `ONEOFUS` and `ANGER` lines), never by letting a body reach him.

- **S-1, every term EXECUTED (`AccessoryStackGateArithmeticTest.safety_S1_*`):**
  - **No weapon.** Every body is summoned WITH an NBT argument. READ (javap, `SummonCommand`): that form passes `false`,
    which skips `Mob.finalizeSpawn`, the call that equips a piglin's crossbow or golden sword and a brute's golden axe.
    **So no body can shoot, and none holds an item with an `AttackRange`.**
  - **No reach.** A bare-handed mob's melee box is its own box inflated on x and z by `Mob.DEFAULT_ATTACK_REACH`. READ:
    `Math.sqrt(2.04f) − 0.6f`. Executed with both bodies 0.6 wide, it touches at **1.428** blocks centre to centre; the
    nearest body stands **3**. Every body has **`movement_speed` 0** in its NBT, so it never closes the gap.
  - **No damage.** Every body has **`attack_damage` 0** in its NBT (lint rule 4d: what a mob with its AI can deal is
    written). Two independent guards.
  - **THE SUM: 0.000.**
- **S-2: no row wounds him.** No `rpg damage`, no `damage`, no `kill @s`, no SPAWN, no press (asserted). His one melee hit
  (CG4) and his one ability-path hit (CG8) land on the bodies.
- **S-3: no gear score prices any of it**: no dealer prices damage to him.
- **What a piglin does in the overworld (READ):** it zombifies after `AbstractPiglin.CONVERSION_TIME = 300` ticks. Every
  body carries **`IsImmuneToZombification:1b`** (READ: the NBT key `AbstractPiglin` reads), so none converts, not even in
  CG8, which keeps one for over 760 ticks. Gold admiring and hoglin hunting are their own; there is no hoglin.
- **The kills:** the setup's `kill @e[tag=selftest,distance=..64]`, and each body's own `kill @e[tag=<its tag>,distance=..16]`.
- **If the control (CG2's first piglin choosing him) does not read `target=self`, the row is VOID, not a pass.** Nothing is
  staged to wound him to prove it.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for the six branches (#373, #374, #375, #376, this one) and master, equal to
   what the seat diffed; CI green on each by `headSha`. `git status --porcelain` prints nothing; `git rev-parse HEAD`
   equals `feat/accessory-stack-gate`'s.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-accessory-stack`: `run\world`,
   `run\plugins\Rpg` with their file and copy counts; his player `.dat` with its bytes; **his build file's and accessory
   file's bytes and hash; his profile's `archetypeId`, element and `souls` key.** His build file's and accessory file's
   bytes before the boot EQUAL their bytes after /stop.
5. **The world's saved difficulty**, read from the decompressed `level.dat`, before and after. **And the world's time and
   weather** (`DayTime`, `raining`, `thundering`), before and after.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a): `tail -n +1 -f <scratchpad>/console.txt |
   ./scripts/dev-server.sh --refresh-content`. **The deployed jar's mtime and `run/logs/latest.log`'s first-line time are
   read and recorded BEFORE any other line** (the first precedes the second); the `Done` is read in that log.
9. R0 read on this boot's log, R0f included; **"R0 PASSED" in its own message, the moment the last R0 line is read, before
   any tally, and before he logs in.** His first `joined the game` time reported beside R0's; a join before ANY R0 line
   voids R0.
10. After his `/stop`: the clean-stop lines, no `java` process left; **the feeder stopped and read stopped (step 9a)**;
    his build file, accessory file and profile read again; `level.dat`'s difficulty, time and weather read again.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/accessory-stack-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-accessory-stack-r0b.ps1` **15 `PRESENT`, 0 `ABSENT`; then 2 `ABSENT`, 0
  `PRESENT`; then 2 `PRESENT`** (21 lines, the two separators included); `docs/gates/GATE-mana-necklace-r0b.ps1` **11 / 0,
  1 / 0, 2 / 0**, unchanged. Read offline before commit: see *R0b, RUN BEFORE COMMIT*.
- **D2's lines:** `SELFTEST RUN CAPTURED … accessories=[…] builds=[…] souls=<s> time=<t> weather=<w>` and `SELFTEST RUN
  RESTORED … time=<t> weather=<w> … accessories=[…] … builds=[…] souls=<s>`. The `accessories=`, `builds=`, `souls=`,
  **`time=` and `weather=`** fields EQUAL between the two lines, no `NOT-RESTORED`. An enchantable accessory prints with
  EVERY declared enchant's stored level (`mana_necklace(mana_bank=<n>,mana_battery=<m>)`,
  `clump_of_gold(one_of_us=<n>,growth=<m>,recovery=<k>)`).
- **R0c, RECOUNTED** (`ls content/<d>/*.yml | wc -l`, 2026-11-30: the stack adds TWO content files,
  `content/accessories/clump_of_gold.yml` and `content/enchants/one_of_us.yml`): `Loaded 13 abilities, 58 visuals, 5
  statuses, 7 elements, 32 enchants, 4 pools, 8 fragments, 7 aspects, 29 weapons, 1 shields, 28 armor, 5 tools, 10
  accessories, 7 mobs, …` (**`32 enchants`, was 31; `10 accessories`, was 9**; the rest as GATE-mana-necklace's boot read
  them) and `Mint-on-craft: 42 indexed, 42 claiming, of 63 gear definitions`, UNCHANGED. **0** `WARN]: [Rpg]` (control:
  `INFO]: [Rpg] Loaded` 1 or more); none of `Refusing`, `Skipping`, `SEVERE`, `Exception`. **A `Skipping malformed` line
  naming `clump_of_gold.yml` or `one_of_us.yml` is an R0 failure.** On a dev server **no** `Dev-only accessories not loaded`
  line (#374's R0c).
- **R0d:** exactly one **`[Rpg] Selftest: dev server, 652 scenarios across 71 gates [melee-cell, …, mana-necklace,
  accessory-stack]`**. Recount: 71 files, 723 keys (`cat GATE-*.yml | grep -cE '^[A-Za-z0-9_-]+:'`), 71 setups, so 652.
  Control: mana-necklace's 707 + this gate's 16 (its setup, DA1, MM1 to MM5, CG1 to CG9) = 723. Controls: `637 scenarios`
  ABSENT, `70 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK (`booting.md` step 5a, W3's VERBATIM form):** with **0 players online**, after `Done` and BEFORE
  "R0 passed", every line of the console column below is appended to the console file, in order, between `say
  PARSECHECK BEGIN` and `say PARSECHECK END`. **PREDICTED:** `[Server] PARSECHECK BEGIN` and `END` both in the log; **the
  control row alone produces a parse error** (`Expected double` at the `~`, with `<--[HERE]`); no other line between BEGIN
  and END carries a parse error's tells (`Unknown or incomplete command`, `Incorrect argument`, `Expected`, `Invalid`,
  `<--[HERE]`). **Any parse error but the control's is an R0 failure: STOP, and Ben does not log in.** The wrapped vanilla
  rows print nothing (a `summon`'s NBT and a `setblock` are parsed under the guard, nothing executes); the player rows
  reply as a refusal of the console, a pass when it is no parse error. **A parse proves a command can be read, never that
  it does what its row intends.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (69), AND HOW EACH IS CHECKED

Counted from the file: `grep -oP '^\s+- cmd: ["'"'"']\K.*(?=["'"'"']\r?$)' GATE-accessory-stack.yml | sed 's/\\"/"/g' | sort -u
| wc -l` = 69 (45 vanilla, 24 of ours: 22 `/rpg`, `enchanting` and `gear`; `AccessoryStackGateCommandTest` asserts the 69).
**New to this stack:** every `summon minecraft:piglin…` and `summon minecraft:piglin_brute…` form (the NBT is parsed by
the server's own reader here, before any row sends it), the four `setblock` furnace forms and their air forms, `tp @s ~27 ~
~`, `xp set @s 0|15|16 levels`, `rpg mobdamage 1`, `rpg give clump_of_gold`, `rpg enchant candidate 0 mana_battery`, and the
dev accessories' gives.

<!-- PARSE-TABLE-BEGIN -->

| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `enchanting` | `enchanting`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 2 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 3 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 4 | `gear` | `gear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 5 | `item replace entity @s armor.chest from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.chest from entity @s weapon.mainhand` |
| 6 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 7 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 8 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 9 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 10 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 11 | `kill @e[tag=cg2b,distance=..16]` | `execute if entity @s run kill @e[tag=cg2b,distance=..16]` |
| 12 | `kill @e[tag=cg2c,distance=..16]` | `execute if entity @s run kill @e[tag=cg2c,distance=..16]` |
| 13 | `kill @e[tag=cg2p,distance=..16]` | `execute if entity @s run kill @e[tag=cg2p,distance=..16]` |
| 14 | `kill @e[tag=cg3b,distance=..16]` | `execute if entity @s run kill @e[tag=cg3b,distance=..16]` |
| 15 | `kill @e[tag=cg3p,distance=..16]` | `execute if entity @s run kill @e[tag=cg3p,distance=..16]` |
| 16 | `kill @e[tag=cg4b,distance=..16]` | `execute if entity @s run kill @e[tag=cg4b,distance=..16]` |
| 17 | `kill @e[tag=cg7p,distance=..16]` | `execute if entity @s run kill @e[tag=cg7p,distance=..16]` |
| 18 | `kill @e[tag=cg8p,distance=..16]` | `execute if entity @s run kill @e[tag=cg8p,distance=..16]` |
| 19 | `kill @e[tag=cg9p,distance=..16]` | `execute if entity @s run kill @e[tag=cg9p,distance=..16]` |
| 20 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 21 | `rpg enchant active 0 0` | `rpg enchant active 0 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 22 | `rpg enchant candidate 0 mana_battery` | `rpg enchant candidate 0 mana_battery`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 23 | `rpg enchant clear` | `rpg enchant clear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 24 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 25 | `rpg enchant pool` | `rpg enchant pool`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 27 | `rpg give brawlers_gauntlet` | `rpg give brawlers_gauntlet`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 28 | `rpg give clump_of_gold` | `rpg give clump_of_gold`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 29 | `rpg give fletchers_quiver` | `rpg give fletchers_quiver`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 30 | `rpg give healing_tome` | `rpg give healing_tome`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 31 | `rpg give iron_chestplate` | `rpg give iron_chestplate`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 32 | `rpg give keen_charm` | `rpg give keen_charm`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 33 | `rpg give mana_necklace` | `rpg give mana_necklace`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 34 | `rpg give mending_charm` | `rpg give mending_charm`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 35 | `rpg give sages_scroll` | `rpg give sages_scroll`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 36 | `rpg give ward_charm` | `rpg give ward_charm`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 37 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 38 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 39 | `rpg mobdamage 1` | `rpg mobdamage 1`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 40 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 41 | `rpg playerxp set @s 10 levels` | `rpg playerxp set @s 10 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 42 | `rpg stats` | `rpg stats`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 43 | `setblock ~3 ~ ~3 minecraft:air` | `execute if entity @s run setblock ~3 ~ ~3 minecraft:air` |
| 44 | `setblock ~3 ~ ~3 minecraft:furnace` | `execute if entity @s run setblock ~3 ~ ~3 minecraft:furnace` |
| 45 | `setblock ~4 ~ ~3 minecraft:air` | `execute if entity @s run setblock ~4 ~ ~3 minecraft:air` |
| 46 | `setblock ~4 ~ ~3 minecraft:blast_furnace` | `execute if entity @s run setblock ~4 ~ ~3 minecraft:blast_furnace` |
| 47 | `setblock ~5 ~ ~3 minecraft:air` | `execute if entity @s run setblock ~5 ~ ~3 minecraft:air` |
| 48 | `setblock ~5 ~ ~3 minecraft:furnace` | `execute if entity @s run setblock ~5 ~ ~3 minecraft:furnace` |
| 49 | `setblock ~6 ~ ~3 minecraft:air` | `execute if entity @s run setblock ~6 ~ ~3 minecraft:air` |
| 50 | `setblock ~6 ~ ~3 minecraft:blast_furnace` | `execute if entity @s run setblock ~6 ~ ~3 minecraft:blast_furnace` |
| 51 | `summon minecraft:piglin ~3 ~ ~ {Tags:["selftest","cg2c"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon minecraft:piglin ~3 ~ ~ {Tags:["selftest","cg2c"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 52 | `summon minecraft:piglin ~3 ~ ~ {Tags:["selftest","cg2p"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon minecraft:piglin ~3 ~ ~ {Tags:["selftest","cg2p"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 53 | `summon minecraft:piglin ~3 ~ ~ {Tags:["selftest","cg3p"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon minecraft:piglin ~3 ~ ~ {Tags:["selftest","cg3p"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 54 | `summon minecraft:piglin ~3 ~ ~ {Tags:["selftest","cg9p"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon minecraft:piglin ~3 ~ ~ {Tags:["selftest","cg9p"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 55 | `summon minecraft:piglin ~3 ~ ~-2 {Tags:["selftest","cg7p"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon minecraft:piglin ~3 ~ ~-2 {Tags:["selftest","cg7p"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 56 | `summon minecraft:piglin ~4 ~ ~ {Tags:["selftest","cg8p"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon minecraft:piglin ~4 ~ ~ {Tags:["selftest","cg8p"],IsImmuneToZombification:1b,CanPickUpLoot:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 57 | `summon minecraft:piglin_brute ~3 ~ ~ {Tags:["selftest","cg3b"],IsImmuneToZombification:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon minecraft:piglin_brute ~3 ~ ~ {Tags:["selftest","cg3b"],IsImmuneToZombification:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 58 | `summon minecraft:piglin_brute ~3 ~ ~ {Tags:["selftest","cg4b"],IsImmuneToZombification:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon minecraft:piglin_brute ~3 ~ ~ {Tags:["selftest","cg4b"],IsImmuneToZombification:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 59 | `summon minecraft:piglin_brute ~3 ~ ~2 {Tags:["selftest","cg2b"],IsImmuneToZombification:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon minecraft:piglin_brute ~3 ~ ~2 {Tags:["selftest","cg2b"],IsImmuneToZombification:1b,attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 60 | `time set 18000` | `execute if entity @s run time set 18000` |
| 61 | `tp @s ~27 ~ ~` | `execute if entity @s run tp @s ~27 ~ ~` |
| 62 | `xp query @s levels` | `execute if entity @s run xp query @s levels` |
| 63 | `xp set @s 0 levels` | `execute if entity @s run xp set @s 0 levels` |
| 64 | `xp set @s 0 points` | `execute if entity @s run xp set @s 0 points` |
| 65 | `xp set @s 15 levels` | `execute if entity @s run xp set @s 15 levels` |
| 66 | `xp set @s 16 levels` | `execute if entity @s run xp set @s 16 levels` |
| 67 | `xp set @s 25 levels` | `execute if entity @s run xp set @s 25 levels` |
| 68 | `xp set @s 40 levels` | `execute if entity @s run xp set @s 40 levels` |
| 69 | `xp set @s 5 levels` | `execute if entity @s run xp set @s 5 levels` |

<!-- PARSE-TABLE-END -->


## THE CLOCK

The server tick; a `wait: N` resumes exactly N ticks later; steps with no wait between them run in one tick. The reconcile
pass runs every 5 ticks, so every max-mana, max-health, regen and Fire Resistance reading is taken **10 ticks or more after**
what moved it (two passes or more). **A piglin or brute's target is read 60 ticks after it is summoned** (READ: its sensors
scan on their own period; `StartAttacking` runs each tick it has none), and **40 ticks after his hit** (CG4, CG8). The
anger an ability hit writes ends **600 ticks after the hit** (`AngerLedger.VANILLA_ANGER_DURATION_TICKS`, READ from
`PiglinAi.ANGER_DURATION`), so CG8 waits 600 before its third read. A `REPLY` belongs to the earliest unanswered command
whose text it answers (P-R1).

## THE LINES (trace is on: the setup turns it on)

- **`HELD <id> <MATERIAL> x<n> name=<styled> lore=[<styled>; …]`** (`dump: held`): predicted as the PLAIN text, in order.
- **`SCREEN EnchantMenu …`, then `SLOT <raw> <MATERIAL> name=… lore=[…]`** (`dump: menu`): **4** the input, **10, 12, 14**
  the first cells of columns 1, 2, 3 (`EnchantMenuLayout.rawSlotFor(c, 0)`), 7, 8, 48, 49 the chrome.
- **`MANA current=<c> max=<m> tick=<t>`**: `max=` is the reading.
- **`SELF customHP=<cur>/<max> …`** and **`REGEN rate=<per second> …`**: his max health and his health regen, the store's.
- **`STAGE accessory equip slot=<s> id=<id> tick=<t> stored=<name>`**: `stored=` names EVERY declared enchant and its
  stored level, in column order, a locked one at 0 (#375).
- **`TARGET tag=<t> <uuid> type=<type> target=<self|none|type uuid> dead=<b> angry_at=<self|none|uuid>`** (`probe_target`):
  **`angry_at=` is NEW (this gate), for piglins and brutes only**: the brain's `ANGRY_AT`, the server's own "provoked".
  `target=` is the brain's `ATTACK_TARGET` (READ: `AbstractPiglin.getTarget()` reads it).
- **`FIRERES present=<b> ticks=<n> ambient=<b> particles=<b>`** (`probe_fire_resistance`, NEW): his Fire Resistance as the
  server holds it. One of Us's is ambient with no particles.
- **`ONEOFUS refuse mob=<u> kind=<piglin|piglin_brute> player=<him> level=<L> provoked=false tick=<t>`**, once per mob per
  change of verdict; **`ONEOFUS allow mob=<u> kind=… player=<him> level=<L> provoked=true by=<angry_at|universal_anger>
  tick=<t>`** when a start is allowed because he is provoked; **`ONEOFUS fire player=<him> near=<n> <on|off> tick=<t>`** on
  each change (#376 G2f).
- **`ANGER set mob=<u> kind=<k> player=<him> until=<tick>`** and **`ANGER clear mob=<u> player=<uuid> reason=<expired|unload|
  disable|died|removed|load|replaced-by-other> tick=<t>`** (#376 P6).
- **`VANILLA use=raw_gold_block input=<clump_of_gold|raw_gold> result=<MATERIAL xN|none>`**; **`VANILLA furnace_load at=…
  block=<TYPE> input=<id>`**; **`VANILLA furnace_read at=… block=<TYPE> input=<id|none> fuel=<TYPE xN|none> result=<TYPE
  xN|none> burn=<t> cook=<t>`**; **`VANILLA pickup item=<id> dropped=<uuid> at=<mob>`**; **`VANILLA pickup_read tag=<t>
  item=<uuid> present=<b> mob=<uuid> mainhand=<TYPE xN|none> offhand=<TYPE xN|none>`** (all NEW).
- **The `rpg stats` reply**: its `Accessories` block, one line per ACTIVE enchant of an enchantable accessory, each under
  the accessory's name (#375 M7); its `Mana Regen` line in the sheet's unit.
- **The table's chat replies** (REPLY): `Unlocked <E> I and made it active for <c> XP.<effect>`, `<E> is now <N> for <c>
  XP.<effect>`, `<E> costs <c> XP; you have <w>.`, `<E> is already at its maximum.`

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST accessory-stack <row> START` and its `DONE`. **Every row stages itself**: his
RPG level, `clear_inventory`, `clear_state`, `accessory: clear`, a class, a wait of 6. His armour was emptied by the setup;
only MM5 wears a piece.

**THE TOOLTIPS (EXECUTED, `AccessoryStackGateArithmeticTest`):** the tail of the necklace's is `"Universal accessory"`, `""`,
`"A deep blue stone on a fine chain."`, `"It holds what you spend."`, `""`, `"Common Accessory"`; the Clump's the same with
`"A lump of gold still in its rock."`, `"Piglins know their own."`.
- **N(1,0)** = `"Mana Bank I"`, `""`, `"Mana: +10"`, tail. **Byte-identical to GATE-mana-necklace's T(I).**
- **N(2,3)** = `"Mana Bank II"`, `"Mana Battery III"`, `""`, `"Mana: +20"`, `"Mana Regen: +3/5s"`, tail.
- **N(3,3)** = `"Mana Bank III"`, `"Mana Battery III"`, `""`, `"Mana: +30"`, `"Mana Regen: +3/5s"`, tail.
- **C(1)** = `"One of Us I"`, `""`, `"Piglins are neutral"`, Clump tail.

### DA1 — THE SIX GIVE WITH "DEV ITEM" LAST; THE KEEN CHARM WORN, UNCHANGED; THE NECKLACE WITHOUT IT (#374)

As `PLAN-dev-accessories.md` predicts it, word for word: six `HELD` lines, each the golden lore ending **`"Dev item"`**
(brawlers_gauntlet NETHERITE_SCRAP, fletchers_quiver SHULKER_SHELL, mending_charm ECHO_SHARD, sages_scroll
PRISMARINE_CRYSTALS, ward_charm ECHO_SHARD, keen_charm ECHO_SHARD); the Keen Charm worn: `stored=keen_charm`, the reply's
**`  Keen Charm: +5% Crit Chance`**; the necklace: `HELD mana_necklace LAPIS_LAZULI x1 name="Mana Necklace"`, lore **N(1,0)**,
**no** `"Dev item"`. (The order of the six differs from the plan's table only in the gives' order; each line is the same.)

### MM1 — THREE FRESH NECKLACES, IDENTICAL; MANA BANK I ACTIVE; MANA BATTERY LOCKED AND NOT ON THE ITEM (#375)

Three `HELD mana_necklace LAPIS_LAZULI x1 name="Mana Necklace"`, lore **N(1,0)**, byte-identical after the timestamp. **No**
`"Mana Battery"`, no `"Locked"`, no `"Mana Regen"` line.

### MM2 — WORN FRESH: MAX MANA 110; MANA REGEN EXACTLY AS WITH NOTHING WORN (#375)

1. Held: **`MANA … max=100.000`**; `rpg stats`: no `Accessories` line; its `Mana Regen` line = **R** (his bare reading).
2. **`STAGE accessory equip slot=1 id=mana_necklace tick=<t> stored=mana_necklace(mana_bank=1,mana_battery=0)`**;
   **`MANA … max=110.000`**; `rpg stats`: `Accessories`, then **exactly one** line **`  Mana Necklace: Mana Bank I, +10 Max
   Mana`**; `Mana Regen` **= R**, unchanged. (R = `5.00/5s` is INFERRED, `StatsSheetTest`'s bare reading; **the binding
   prediction is that the two readings are EQUAL**.)

### MM3 — AT THE TABLE, EACH COLUMN ON ITS OWN (#375)

The Nexus `/enchanting` screen, **bookshelf power 0**. Wallets staged at 0 points (EXECUTED: 15 levels = 315, 16 = 352, 25 =
910, 40 = 2920, 5 = 55).
1. At 15 levels, into the table: `SLOT 4 LAPIS_LAZULI name="Mana Necklace"`, lore N(1,0); **`SLOT 10 LAPIS_LAZULI
   name="Mana Bank I"`**, lore `"+10 Max Mana"`, `""`, `"Active on this item."`, `"Click to raise its level -- 910 XP."`;
   **`SLOT 12 REDSTONE_BLOCK name="Mana Battery"`**, lore `"+1 Mana Regen/5s"`, `""`, `"Locked. Click to unlock at I -- 352
   XP."`; **no** SLOT 14 or 16, **no** `No weapon enchant` or `No unique enchant`.
2. The click on Mana Battery at 15: REPLY **`Mana Battery costs 352 XP; you have 315.`**; SLOT 12 unchanged; `xp query`
   **15**.
3. At 16: REPLY **`Unlocked Mana Battery I and made it active for 352 XP. (+1 Mana Regen/5s)`**; SLOT 12 `"Mana Battery I"`,
   lore `"+1 Mana Regen/5s"`, `""`, `"Active on this item."`, `"Click to raise its level -- 910 XP."`; **SLOT 10 unchanged**;
   `xp query` **0**.
4. At 25: REPLY **`Mana Battery is now II for 910 XP. (+2 Mana Regen/5s)`**. At 40: **`Mana Battery is now III for 2920 XP.
   (+3 Mana Regen/5s)`**, SLOT 12 with no price line; `xp query` **0**.
5. At 25, Mana Bank: **`Mana Bank is now II for 910 XP. (+20 Max Mana)`**; **SLOT 12 unchanged** (`"Mana Battery III"`).
6. At 5, Mana Battery: **`Mana Battery is already at its maximum.`**; `xp query` **5** (nothing charged).
7. Closed: **`HELD mana_necklace …`, lore N(2,3)**.

### MM4 — BOTH AT III, WORN; OFF; ON AGAIN (#375)

Bought on its own wallets (no dump between: the last `dump: menu` shows SLOT 10 `"Mana Bank III"` and SLOT 12 `"Mana
Battery III"`). The first `rpg stats` (nothing worn): its Mana Regen line = **R**.
1. **`STAGE accessory equip slot=2 … stored=mana_necklace(mana_bank=3,mana_battery=3)`**; **`MANA … max=130.000`**; `rpg
   stats`: **`  Mana Necklace: Mana Bank III, +30 Max Mana`** and **`  Mana Necklace: Mana Battery III, +3/5s Mana Regen`**;
   Mana Regen **R + 3.00/5s** (EXECUTED: the III moves the line by `3.00/5s`; INFERRED `8.00/5s`).
2. Off through `/gear` (raw 28): `ACCESSORY menu unequip … slot=2 …`; **`max=100.000`**; Mana Regen **R**; **`HELD …` lore
   N(3,3)**.
3. **`STAGE accessory equip slot=3 … stored=mana_necklace(mana_bank=3,mana_battery=3)`**; `max=130.000`; both sheet lines.

### MM5 — UNCHANGED: ARMOR'S MANA BATTERY, AND THE HEALING TOME (#375)

1. The iron chestplate: REPLY **`Pool: growth, mana_bank, mana_battery, protection, recovery, soul_bank, unbreaking`** (as
   GATE-mana-necklace MN6 read it); its `HELD` lore carries **`"Mana Battery III"`** and **`"Mana Regen: +3/5s"`** (armor's
   line). Worn: the `rpg stats` Mana Regen line **R + 3.00/5s**. The three `REGEN rate=` readings (health regen) are
   **EQUAL**: Mana Battery moves mana, not health (a control).
2. The Healing Tome: its `HELD` lore **byte-identical to `golden-lore.txt`** at this branch (no enchant, no `"Dev item"`).

### CG1 — THREE FRESH CLUMPS, IDENTICAL; ONE OF US I ACTIVE; GROWTH AND RECOVERY LOCKED AND NOT ON THE ITEM (#376 G4)

Three **`HELD clump_of_gold RAW_GOLD x1 name="Clump of Gold"`**, lore **C(1)**, byte-identical after the timestamp. **No**
`"Growth"`, `"Recovery"`, `"Health"` or `"Locked"` line.

### CG2 — LEVEL I: THE CONTROL CHOOSES HIM; WITH THE CLUMP A PIGLIN'S START IS REFUSED; A BRUTE CHOOSES HIM; NO FIRE RESISTANCE

1. **THE CONTROL (no Clump):** **`TARGET tag=cg2c <u> type=piglin target=self dead=false angry_at=none`**. *If it reads
   `target=none`, the row is VOID.*
2. With the Clump: **`STAGE accessory equip slot=1 id=clump_of_gold … stored=clump_of_gold(one_of_us=1,growth=0,recovery=0)`**.
3. Piglin `cg2p`: one **`ONEOFUS refuse mob=<cg2p> kind=piglin player=<him> level=1 provoked=false tick=<t>`** (exactly one
   for that mob: the verdict never changes); **`TARGET tag=cg2p … type=piglin target=none dead=false angry_at=none`**, 60
   ticks after it was summoned.
4. **`FIRERES present=false ticks=0 ambient=false particles=false`**: a piglin within 16, and no Fire Resistance at I.
5. Brute `cg2b`: **`TARGET tag=cg2b … type=piglin_brute target=self dead=false angry_at=none`** (a brute chooses him at I);
   **no** `ONEOFUS` line names `cg2b`.

### CG3 — LEVEL II: FIRE RESISTANCE ON WITH A PIGLIN WITHIN 16, OFF AFTER; A BRUTE STILL CHOOSES HIM

1. At the table (25 levels): REPLY **`One of Us is now II for 910 XP. (Piglins are neutral, Fire Resistance near
   Piglins)`**. Worn: `stored=clump_of_gold(one_of_us=2,growth=0,recovery=0)`; **`FIRERES present=false …`** (none near).
2. Piglin `cg3p`, 20 ticks: **`ONEOFUS fire player=<him> near=1 on tick=<t>`**; **`FIRERES present=true ticks=<210..220>
   ambient=true particles=false`** (CC'S CALL: 220, refreshed below 210 on the 5-tick pass).
3. Killed, 20 ticks: **`ONEOFUS fire player=<him> near=0 off tick=<t>`**, within 5 ticks of the body dying (dead bodies
   do not count); **`FIRERES present=false ticks=0 …`**.
4. Brute `cg3b`: **`TARGET tag=cg3b … type=piglin_brute target=self …`** (Ben's amendment: a brute STILL attacks at II);
   **`FIRERES present=true …`** and an `on` line (a brute within 16 gives it too). Killed: `off`, `present=false`.

### CG4 — LEVEL III: A BRUTE'S START IS REFUSED; HIS MELEE HIT PROVOKES IT: ALLOWED, PROVOKED=TRUE

1. At the table: II (25 levels, 910) then **`One of Us is now III for 2920 XP. (Piglins are neutral, Fire Resistance near
   Piglins, Piglin Brutes are neutral)`**; SLOT 10 `"One of Us III"`. Worn: `stored=clump_of_gold(one_of_us=3,…)`.
2. Brute `cg4b`: **`ONEOFUS refuse mob=<cg4b> kind=piglin_brute player=<him> level=3 provoked=false tick=<t>`**; **`TARGET
   tag=cg4b … target=none … angry_at=none`**; **`FIRERES present=true …`** (Fire Resistance as at II).
3. **His melee hit**, aimed one tick before (`aim: cg4b`, `attack: cg4b`, `Player#attack`; READ: `PiglinBruteAi.wasHurtBy` → `maybeRetaliate` writes
   `ANGRY_AT` for 600): **`ONEOFUS allow mob=<cg4b> kind=piglin_brute player=<him> level=3 provoked=true by=angry_at
   tick=<t>`**; **`TARGET tag=cg4b … target=self … angry_at=self`**. **No** `ANGER set` line (melee is vanilla's).

### CG5 — GROWTH AND RECOVERY: LOCKED AT MINT; UNLOCKED AND RAISED; WORN; OFF (#376 G3, G6)

1. Bare: `SELF customHP=<h>/<M>`, `REGEN rate=<r>`. **Worn fresh**: **`SELF customHP=…/<M>`** (the same max) and **`REGEN
   rate=<r>`** (the same rate): locked Growth and Recovery grant nothing. `rpg stats`: exactly **`  Clump of Gold: One of Us
   I, Piglins are neutral`**.
2. At the table (16, then 25, then 16 levels): REPLIES **`Unlocked Growth I and made it active for 352 XP. (+10 Max
   Health)`**, **`Growth is now II for 910 XP. (+20 Max Health)`**, **`Unlocked Recovery I and made it active for 352 XP.
   (+1 Health Regen/5s)`**; `xp query` **0** after each. The dump: SLOT 10 `"One of Us I"`, SLOT 12 `"Growth II"`, SLOT 14
   `"Recovery I"`.
3. **Worn** (slot 2): **`SELF customHP=<h'>/<M + 20.000>`**; **`REGEN rate=<r + 0.200>`** (EXECUTED: Recovery I adds 0.2 per
   second); `rpg stats`: **`  Clump of Gold: One of Us I, Piglins are neutral`**, **`  Clump of Gold: Growth II, +20 Max
   Health`**, **`  Clump of Gold: Recovery I, +1/5s Health Regen`**.
4. **Off** (`accessory: clear`): **`SELF customHP=<h''>/<M>`**, `h''` at most `M` (READ, `HealthState`: a fall in max
   clamps current down); **`REGEN rate=<r>`**.

### CG6 — THE TABLE SHOWS THREE COLUMNS FOR THE CLUMP; THE ONE ASK (#376 G6)

1. At 0 levels: `SLOT 4 RAW_GOLD name="Clump of Gold"`, lore C(1); **`SLOT 10 GOLD_INGOT name="One of Us I"`**, lore
   `"Piglins are neutral"`, `""`, `"Active on this item."`, `"Click to raise its level -- 910 XP."`; **`SLOT 12 GOLDEN_APPLE
   name="Growth"`**, lore `"+10 Max Health"`, `""`, `"Locked. Click to unlock at I -- 352 XP."`; **`SLOT 14
   GLISTERING_MELON_SLICE name="Recovery"`**, lore `"+1 Health Regen/5s"`, `""`, `"Locked. Click to unlock at I -- 352 XP."`;
   **no** SLOT 16, no empty marker.
2. **THE ONE ASK** (3600 ticks): `ASK 1 … Did the table show One of Us, Growth and Recovery in three columns for the Clump of
   Gold? -> <his words, verbatim>`. **PREDICTED: "yes".** Its Ben half is what his client DREW.

### CG7 — RAW GOLD SAFETY: EACH USE REFUSES THE CLUMP, A PLAIN RAW GOLD ACCEPTED BESIDE IT (#376 G5)

| line | predicted |
|---|---|
| `VANILLA use=raw_gold_block input=clump_of_gold result=` | **`none`** (the crafting guard: CONTAINS_GEAR) |
| `VANILLA use=raw_gold_block input=raw_gold result=` | **`RAW_GOLD_BLOCK x1`**, the control |
| `VANILLA furnace_read at=3,0,3 block=FURNACE` | **`input=clump_of_gold fuel=COAL x1 result=none burn=0 cook=0`** (never lit, no fuel spent: `FurnaceBurnEvent` refused) |
| `VANILLA furnace_read at=4,0,3 block=BLAST_FURNACE` | **`input=clump_of_gold fuel=COAL x1 result=none burn=0 cook=0`** |
| `VANILLA furnace_read at=5,0,3 block=FURNACE` | **`input=none fuel=none result=GOLD_INGOT x1`**, `burn` above 0 (the control: lit, 200 ticks, smelted) |
| `VANILLA furnace_read at=6,0,3 block=BLAST_FURNACE` | **`input=none fuel=none result=GOLD_INGOT x1`**, `burn` above 0 (100 ticks) |
| `VANILLA pickup_read tag=cg7p` (the Clump) | **`present=true`**, `mainhand=none offhand=none` (the pickup guard) |
| `VANILLA pickup_read tag=cg7p` (plain raw gold) | **`present=false`** (picked up, the control); `offhand=RAW_GOLD x1` is INFERRED (raw gold is `piglin_loved`, admired in the off hand) |

*If a control reads as refused, its row is VOID, not a pass.* The four cells are set to air afterwards, and the run's
restore puts back what `save_blocks` saved.

### CG8 — AN ABILITY-PATH HIT PROVOKES A PIGLIN FOR 600 TICKS (#376 P1, P2)

**RESTATED 2026-11-30 (the seat's D2), before any boot.** Every prediction below is BINDING and rests on a READ; the
step's READ is (e)'s, below it.

- **(a) Before the hit**, with the Clump at I: **`ONEOFUS refuse mob=<cg8p> kind=piglin … level=1 provoked=false`**, and
  **`TARGET tag=cg8p … target=none … angry_at=none`**.
- **(b) The hit**, ONE ability-path hit: aimed, `rpg mobdamage 1` (the dev command routes through
  `BukkitCombatant.applyDamage`, THE entry point abilities use, credited to him; CC'S CALL, accepted). **`ANGER set
  mob=<cg8p> kind=piglin player=<him> until=<hit tick + 600>`**; REPLY `PIGLIN damaged: <c>/<m> custom HP`. **This is the
  row that fails without P1.**
- **(c) After it**: **`ONEOFUS allow mob=<cg8p> … provoked=true by=angry_at`**, and (40 ticks after the hit) **`TARGET
  tag=cg8p … target=self … angry_at=self`**.
- **(d) At until** (the `wait: 600`): **`ANGER clear mob=<cg8p> player=<his uuid> reason=expired tick=<until>`**, and the
  mob's `ANGRY_AT` read directly as EMPTY: **`TARGET tag=cg8p … angry_at=none`**. `angry_at=` is
  `Mob.getMemory(MemoryKey.ANGRY_AT)`, the API's memory read, already in `probe_target` (no new probe). Its `target=` is
  **`self`** (G2c: nothing ends a fight while he is in reach; (e)'s READ, its last step).
- **(e) The step away and back**: `tp @s ~27 ~ ~`, 60 ticks, `return`, 60 ticks: **`ONEOFUS refuse mob=<cg8p> kind=piglin …
  level=1 provoked=false`** (a NEW verdict line, allow → refuse, printed only when a START is raised, which a brain raises
  only with no target), and **`TARGET tag=cg8p … target=none … angry_at=none`**.

**(e)'s READ: WHERE A PIGLIN'S FIGHT ENDS** (javap, `run/versions/26.1.2/paper-26.1.2.jar`, 2026-11-30):
1. `PiglinAi.initFightActivity` stops attacking through `StopAttackingIfTargetInvalid.create(condition)`, whose condition
   is `!isNearestValidAttackTarget(level, piglin, target)`; that compares the target with `findNearestValidAttackTarget`.
2. `findNearestValidAttackTarget` returns him only from: `ANGRY_AT` (empty after (d)); `UNIVERSAL_ANGER` with
   `NEAREST_VISIBLE_ATTACKABLE_PLAYER` (no universal anger is set); `NEAREST_VISIBLE_NEMESIS` (no wither skeleton); or
   `NEAREST_TARGETABLE_PLAYER_NOT_WEARING_GOLD` when `Sensor.isEntityAttackable`. Otherwise `Optional.empty()`.
3. `PiglinSpecificSensor.doTick` builds that memory from `NEAREST_VISIBLE_LIVING_ENTITIES` and writes it every scan as an
   `Optional`, empty when he is not in the list (`Brain.setMemory(type, Optional)`).
4. `NearestLivingEntitySensor.doTick` fills the list from the piglin's bounding box **inflated by its own
   `FOLLOW_RANGE`** on all three axes. **A piglin's `FOLLOW_RANGE` is 16**: `Piglin.createAttributes` does not set it, and
   `Mob.createMobAttributes` adds it at 16.0. The gate's summon sets only `attack_damage` and `movement_speed`.
5. So the box reaches x 4 ± (0.3 + 16) = **−12.3 .. 20.3**. Standing at 27 his box is x 26.7 .. 27.3: **outside by 6.4**.
   (Independently, `TargetingConditions.test` caps the attack range at `range × visibility ≤ 16`; he is 23 away.)
6. Both sensors scan every **20 ticks** (`Sensor()` is `Sensor(20)`; Paper's `tick-rates.sensor` sets only the villager's
   `secondarypoisensor` here, READ in `run/config/paper-world-defaults.yml`). The list is refreshed within 20 ticks of his
   arrival and the memory within 20 more: **the fight ends within 40 ticks; he waits 60.**
7. The forget raises a target event with a NULL target (`TargetReason.TARGET_INVALID`, the condition's arm); every listener of
   ours returns on a null target, so none cancels it (READ: `RpgListeners.onHiddenTarget`, `onSidesTarget`,
   `onShotTargeted`, `onPairTargeted`, `onStationaryTarget`).
8. Back at F (4 blocks off) the sensors find him within 40 ticks; with no target, `StartAttacking` raises its START, and
   One of Us refuses it (`refusesStart`, level 1, not provoked). He waits 60.

**The step is 27 because the box ends at 20.3** (the smallest whole step clear of it with a block to spare is 22); 27 is
kept, so no command changes, and the preflight now covers it (D1).

### CG9 — THE ACCEPTED EDGE: A PIGLIN ALREADY TARGETING HIM WHEN THE CLUMP GOES ON KEEPS ITS TARGET (#376 G2c)

1. No Clump: **`TARGET tag=cg9p … target=self …`**.
2. The Clump put on: `stored=clump_of_gold(one_of_us=1,…)`; 60 ticks later **`TARGET tag=cg9p … target=self …`** STILL, and
   **no** `ONEOFUS` line names `cg9p` (no START is raised while it holds its target). OPEN FOR BEN.

## WHAT ONLY THE BOOT CAN SHOW

- That a real piglin's brain picks him in 60 ticks (the control), and that the refusal holds over the window.
- That a real piglin's fight ends within the 60 ticks he stands at (27, 0), and a new START is raised and refused within
  the 60 after he is back (CG8 (e); READ, timed from the sensors' 20-tick scans, not measured).
- The Fire Resistance pass on a real player: its icon, its length, its removal within one pass.
- The furnace and pickup guards on real blocks and a real piglin.
- The CAPTURED and RESTORED weather and time, read against `level.dat` before and after.

## OWED (a boot cannot stage these here; unit-held, listed, not skipped)

- **A chunk unload, a world unload, a server stop and a crash, each with a pending anger clear** (#376 P3): held by
  `AbilityAngerTest`; that Paper raises `EntityRemoveEvent` on unload before it saves the entity is UNVERIFIED (the
  load-time marker closes the path either way).
- **A hit on a piglin beside a brute provoking the brute** (INFERRED, `PLAN-clump-of-gold.md`): not staged.
- **A chest or gold block NOT provoking a brute** (READ): not staged (it would need a container and a piglin group).
- **Universal anger** (`provoked=true by=universal_anger`): unit-held (`OneOfUsTest`, `ClumpOfGoldPaperTest`); the gamerule
  is not changed on his world.
- **The multiplayer edge** (G2e): needs a second player.
- **Mana regen at I and II on the sheet** (#375's plan row 3 step 7): the boot reads III (MM4); I and II are EXECUTED
  (`AccessoryMultiEnchantPaperTest.m6_*`).

## THE STACK'S EARLIER GATES: WHAT THIS STACK MOVES THAT THEY READ (the stacked-gate rule)

- **`GATE-mana-necklace` (frozen):** a re-run would read the same T(I) (a locked Mana Battery is not on the item), the same
  MN3 cells for column 1, but **`stored=mana_necklace(mana_bank=<n>,mana_battery=0)`** where it read
  `mana_necklace(mana_bank=<n>)`, and **10 accessories, 32 enchants** at R0c, and its MN6 Keen Charm with one more lore line
  (#374's `"Dev item"`). Nothing in it is edited.
- **Every gate that summons a piglin or brute and hits it with an ability:** none does (`git grep -l piglin` over
  `selftest/*.yml` before this gate: 0).
- **Every gate whose run restores the world's time:** unchanged; the weather is now restored too.

## READS (READ / INFERRED / UNVERIFIED)

The jar READs (piglin neutrality, the target seam, brute targeting and provocation, `getTarget()` on brain mobs, the saved
memory, Fire Resistance, raw gold's uses, the overworld) are `PLAN-clump-of-gold.md` §2; those this gate adds:
- **READ:** `/summon` with NBT skips `finalizeSpawn` (`SummonCommand.spawnEntity(..., false)`), so no equipment.
- **READ:** `Mob.DEFAULT_ATTACK_REACH = Math.sqrt(2.04f) − 0.6f`; the attack box is the body's box inflated by it on x and z.
- **READ:** the NBT keys `IsImmuneToZombification` (`AbstractPiglin`) and `CanPickUpLoot` (`Mob`).
- **READ:** a cancelled `FurnaceBurnEvent` leaves the furnace unlit with its fuel; a cancelled `FurnaceSmeltEvent` takes
  nothing.
- **READ (was INFERRED until the seat's D2, 2026-11-30):** a piglin's sensor drops a player 27 blocks away and its fight
  ends within 40 ticks; the eight steps are CG8's *(e)'s READ*.
- **INFERRED:** a picked-up raw gold is held in the off hand while admired (CG7's offhand field; `present=false` binds).

## CC'S CALLS

1. The ask is CG6's (the seat's suggestion), on the Clump's table.
2. Bodies are summoned with NBT (unarmed), `attack_damage` 0 and `movement_speed` 0, at 3 or 4 blocks: the choice is read,
   the body never reaches him.
3. CG8's ability-path hit is `rpg mobdamage 1`, the entry point abilities use, not a weapon (a shot would likely kill the
   piglin and leave nothing to read). Stated plainly so the seat can rule otherwise.
4. CG8 steps him 27 blocks east to end the fight before reading a NEW start: the piglin's sensing box ends at x 20.3 (READ),
   and the preflight covers x 0 .. 28 (the seat's D1).
5. CG4 is staged as melee class, so his fist hit is a melee hit with nothing in hand.
6. MM3 reads the cells and replies; the worn mana-regen readings are MM4's at III (not between purchases).
7. `probe_target`'s `angry_at=` is appended for piglins and brutes only, so every other mob's `TARGET` line keeps its shape.
8. The weather is captured and restored with the time (storm, thunder, and the three durations).

## OPEN FOR BEN (every placeholder, one list)

From #375: the tooltip's wording and order with two enchants; the sheet line wording; three spellings of one number
(`"Mana Regen: +3/5s"`, `"+3 Mana Regen/5s"`, `"+3/5s Mana Regen"`); two necklaces each contributing.
From #376: a mob already attacking him keeps attacking (G2c); a refused piglin targets nobody where vanilla would fall
through to a farther player (G2e); a spell hit riles one, a sword hit riles the group (P4); what provokes a brute; what
Fire Resistance does not cover (Scorch, fire-element hits, a ghast fireball's explosion); no mob picks up ANY accessory;
the Clump's rarity, "near" (16), Growth's and Recovery's numbers, the flavour, the icon, every One of Us line.
From #374: the `"Dev item"` line's wording, colour and place.

## R0b, RUN BEFORE COMMIT

On the jar `./mvnw package` built from this tree: `powershell -File docs/gates/GATE-accessory-stack-r0b.ps1 -JarPath
paper/target/<jar>` and `GATE-mana-necklace-r0b.ps1` beside it. Their readings are recorded in this branch's report.

**READ OFFLINE, 2026-11-30, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this tree (`./mvnw package`):**
`GATE-accessory-stack-r0b.ps1` printed **15 PRESENT, 0 ABSENT; then 2 ABSENT, 0 PRESENT; then 2 PRESENT** (21 lines);
`GATE-mana-necklace-r0b.ps1` printed **11 / 0, 1 / 0, 2 / 0** (16 lines). As predicted.

## THE BRANCH'S MUTATIONS (2026-11-30, on the working tree; restored by `cp`, `cmp` identical)

| mutation | edit | red |
|---|---|---|
| D-WEATHER | `weatherField` returns `clear` | `AccessoryStackGateCommandTest.theNewGrammar` *"expected <thunder> but was <clear>"* |
| D-GRAMMAR | the `furnace_read` form dropped from `vanillaUseArg` | the scenario is REFUSED at load (`Refusing … #CG7: vanilla_use takes …`): 7 command-test rows, both `SelfTestScenariosTest` count rows (652 → 651), and `theNewGrammar` |
| D-SAFETY | CG8's piglin summoned at `~2` instead of `~4` | `safety_everyBodyIsUnarmedStillAndOutOfReach…` *"at least 3 blocks out on an axis"*; the parse table row. (The first try put a marker inside the summon's text, so the SHAPE check fired, not the distance check: discarded and redone with no marker; marker grep not applicable, byte delta 0.) |
| D1-PREFLIGHT (the seat's D1) | the preflight back to `"0 -3 6 3"` | `d1_everyCellHeStandsOn_andTheColumnEachSide…` *"(26, -1) at his stand (27, 0) is inside box=0..6 east -3..3 south"*. Marker present 1, original gone 0, delta 1 line |
| D1-COLUMN (the seat's D1) | the preflight one column short, `"0 -3 27 3"` (his cell covered, the column east of it not) | the same row, *"(28, -1) at his stand (27, 0) is inside box=0..27 east …"*. Marker present 1, original gone 0, delta 1 line |

## READINGS — THE BOOT OF `d0d6eb03`, 2026-11-30 (written after the run; nothing above this heading was edited)

**R0 PASSES. All fifteen rows (DA1, MM1 to MM5, CG1 to CG9) PASS on every named field; no row is VOID.** Ben's one
answer (CG6), verbatim: **"yes"**. **No `HURT` line names him; no `HURT` or `PLAYERHIT` line of any kind is in the run.**

**Three things for the seat to rule, none a reading that failed:**
1. **MM5's prediction names "three `REGEN rate=` readings"; its scenario takes two** (two `probe_regen` steps). Both read
   `rate=0.200`, EQUAL. A defect of this gate's prose, the shape of GATE-mana-necklace's MN1 `HELDID` one.
2. **CG3 step 2's band `ticks=<210..220>` is narrower than the mechanism.** The effect is refreshed when it is below 210 on
   the 5-tick pass, so between passes a read can land on 205..220. Step 2 read `219` (inside the band). Step 4, the brute,
   read `209`, and CG4 read `208`; both predict only `present=true`. The band passed by the timing of the read.
3. **R0f's bracket held no lines.** Both `say PARSECHECK` lines were logged after every reply, in the same second
   (20:45:15), so nothing sits between BEGIN and END; the replies are in this boot's log after `Done`. Read below.

### THE CHECKLIST, TICKED

1. The seat's boot approval of `d0d6eb03b772` (2026-11-30); Ben's own word, "ready".
2. The heads on origin equal the seat's list: master `d762c452`, #373 `ec3fe844`, #374 `4794df0f`, #375 `d32dbd29`, #376
   `243746bf`, #377 `d0d6eb03`; CI success, push and pull_request, on each by commit. `git status --porcelain` empty;
   `HEAD` = `d0d6eb03b772165c9345e90fd00da37b06e20ded`.
3. `java.exe count: 0`.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-11-30-pre-accessory-stack` (a new folder): `run\world
   files=193 copy=193`, `run\plugins\Rpg files=215 copy=215`; his player `.dat` 6230 bytes `BB30B9A1BD19C30B…`; build
   file 775 bytes `ECE78D65EC2486CB…`; accessory file 95 bytes `FF48C3A3E4FB4DD8…` (`"entries": []`); profile 354 bytes
   `E35944C288018BF9…`, `archetypeId=mage elementId=fire souls=9 lifetimeXp=712611`. His XP bar (the `.dat`): `XpLevel 114`,
   `XpP 0.2108295`, `XpTotal 6122`.
5. Saved difficulty `normal` (the decompressed `level.dat`), before and after. **Time and weather are not in `level.dat` on
   26.1** (`DayTime`, `raining`, `thundering` all ABSENT there, READ): the overworld clock is
   `dimensions/minecraft/overworld/data/minecraft/world_clocks.dat` and the weather is `…/weather.dat` beside it. Before:
   overworld `total_ticks=25000` (time of day 1000); `raining=0 thundering=0 rain_time=1 thunder_time=1
   clear_weather_time=144804`.
6. `config line 12:   dev-pack-on-join: true`; no `run\rpgfight`.
7. "Booting now" sent in its own message, with "do NOT log in until I tell you R0 passed"; the boot ran on Ben's next
   message ("ok").
8. Boot as `tail -n +1 -f <scratchpad>/console.txt | ./scripts/dev-server.sh --refresh-content`; **deployed jar 20:44:48**
   (3117910 bytes), **`latest.log` first line 20:44:49**, read first; `Done (7.358s)` at 20:44:56. (Two waits written to
   catch `Done` fired on the PREVIOUS boot's jar and log, 02:40:34 / 02:40:35, while Maven was still building; both were
   read as stale by their times and discarded before any R0 line was read.)
9. R0 read by 20:45:15 with 0 `joined the game` lines; **"R0 PASSED" sent in its own message before he logged in. His
   first join: 20:46:57.**
10. After `/stop` (20:50:06; `Saving players` 20:50:06, `All dimensions are saved` 20:50:07, through `Awaiting termination
    of I/O pool`): `java.exe count: 0`. The feeder stopped with step 9a's `kill`; step 9a's count printed **`0`**. Build
    file 775 bytes `ECE78D65EC2486CB…` and accessory file 95 bytes `FF48C3A3E4FB4DD8…`, **both byte-identical** to step 4.
    Profile 354 bytes `B2B73DCEC43E3EAC…`, `archetypeId=mage elementId=fire souls=9 lifetimeXp=712611`; it differs from the
    backup **only** in `lastSeenEpochMillis` (`Compare-Object` prints that one line each way). Difficulty `normal`;
    overworld `total_ticks=25000`, EQUAL; `raining=0 thundering=0`, EQUAL (`clear_weather_time=141312`, counted down).
    **His XP bar after: `XpLevel 98`, `XpP 0.9019337`, `XpTotal 6122` — NOT the backup's, and not the run's doing:** the
    run's `RESTORED` read `vanilla_xp=114+0.211` at 20:49:22, equal to the backup. **After the run, Ben played:** he
    typed `/rpg give clump_of_gold` (20:49:36), equipped it (`ACCESSORY menu equip … slot=1 item=clump_of_gold`
    20:49:58) and unequipped it (20:50:03); his saved inventory holds a Clump whose `rpg:enchant_data` reads
    `v1;one_of_us=3:0;growth=3:0;recovery=3:0` (READ, the `.dat`), so he bought all three to III at the table (trace
    was off after the restore, so the purchases are not logged). **The drop is exactly those eight purchases,
    EXECUTED:** `XpCurve.totalPoints(114, 0.2108295)` = 42360, `XpCurve.totalPoints(98, 0.9019337)` = 30166, a drop of
    12194; One of Us I→II→III (910 + 2920), Growth and Recovery each 0→III (352 + 910 + 2920) = 12194. `XpTotal` did
    not move (READ); the table writes its spend through `setLevel` / `setExp` from a points wallet (READ, `EnchantMenu`'s
    spend), and that those two leave `XpTotal` alone is INFERRED.

### R0 — PASS

- R0a `[Rpg] Build: d0d6eb03`.
- R0b on the deployed jar: `GATE-accessory-stack-r0b.ps1` **15 PRESENT / 0 ABSENT, 2 ABSENT / 0 PRESENT, 2 PRESENT / 0
  ABSENT** (21 lines); `GATE-mana-necklace-r0b.ps1` **11 / 1 / 2** (16 lines), unchanged.
- R0c `Loaded 13 abilities, 58 visuals, 5 statuses, 7 elements, 32 enchants, 4 pools, 8 fragments, 7 aspects, 29 weapons,
  1 shields, 28 armor, 5 tools, 10 accessories, 7 mobs, 1 mob elements, 8 recipes, 1 ores, 4 vein sizes`; `Mint-on-craft:
  42 indexed, 42 claiming, of 63 gear definitions`; `WARN]: [Rpg]` 0 (control `INFO]: [Rpg] Loaded` 7); `Refusing`,
  `Skipping`, `SEVERE`, `Exception` 0 each; `Dev-only accessories not loaded` 0.
- R0d one `[Rpg] Selftest: dev server, 652 scenarios across 71 gates […, accessory-stack]`; `637 scenarios` 0, `70 gates` 0.
- R0e `FIGHTWORLD sweep … folders=0`; `deleting` 0, `orphan` 0.
- **R0f — PASS**, 0 players online, 72 lines fed (BEGIN, the control, the table's 69, END), all logged at 20:45:15:
  **the control alone failed to parse** (`Expected double` / `…x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]<--[HERE]`). Over every
  line of the log after `Done`: `Unknown or incomplete command` 0, `Incorrect argument` 0, `Invalid` 0, `Expected` 1,
  `<--[HERE]` 1 (both the control's). The 24 player rows replied as console refusals: 21 `Players only.`, 1 `Run this as
  a player.`, 2 `No player was found` (the two `rpg playerxp set @s …` rows: `@s` from the console names no player, a
  selector that parsed and matched nobody). The 45 wrapped vanilla rows printed nothing. **The bracket:** `[Server]
  PARSECHECK BEGIN` and `END` are both in the log, but AFTER the 25 replies, not around them; a `say` goes out through
  the chat broadcast, the replies do not. That the console read all 72 lines is shown by the 25 replies (the control's
  and the 24 player rows', every non-silent line) and by both `say` lines.

### THE ROWS

**DA1 — PASS.** Six `HELD` lines, each ending `"Dev item" [dark_gray]`: `brawlers_gauntlet NETHERITE_SCRAP`,
`fletchers_quiver SHULKER_SHELL`, `mending_charm ECHO_SHARD`, `sages_scroll PRISMARINE_CRYSTALS`, `ward_charm ECHO_SHARD`,
`keen_charm ECHO_SHARD`. Worn: `STAGE accessory equip slot=1 id=keen_charm tick=2677 stored=keen_charm`; `rpg stats`
`Accessories` / **`  Keen Charm: +5% Crit Chance`** (and `Crit Chance  20%` against MM2's bare `15%`). The necklace:
`HELD mana_necklace LAPIS_LAZULI x1 name="Mana Necklace"`, lore `"Mana Bank I"`, `""`, `"Mana: +10"`, `"Universal accessory"`,
`""`, `"A deep blue stone on a fine chain."`, `"It holds what you spend."`, `""`, `"Common Accessory"` = **N(1,0)**, no
`"Dev item"`.

**MM1 — PASS.** Three `HELD mana_necklace LAPIS_LAZULI x1 name="Mana Necklace"`, each lore **N(1,0)**, identical after the
timestamp; no `"Mana Battery"`, `"Locked"` or `"Mana Regen"`.

**MM2 — PASS.** Held: `MANA current=100.000 max=100.000 tick=2737`; `rpg stats`: no `Accessories` line, `Mana Regen
5.00/5s` (R). Worn: `STAGE accessory equip slot=1 id=mana_necklace tick=2737
stored=mana_necklace(mana_bank=1,mana_battery=0)`; `MANA current=100.350 max=110.000 tick=2747`; `rpg stats`: `Accessories`
/ exactly one line **`  Mana Necklace: Mana Bank I, +10 Max Mana`**; `Mana Regen   5.00/5s` = R, EQUAL.

**MM3 — PASS.** Bookshelf power 0 (`SLOT 7 … "Bookshelf Power 0/30"`). Wallets and replies, in order:
- At 15: `SLOT 4` lore N(1,0); **`SLOT 10 LAPIS_LAZULI name="Mana Bank I"`** `"+10 Max Mana"`, `""`, `"Active on this item."`,
  `"Click to raise its level -- 910 XP."`; **`SLOT 12 REDSTONE_BLOCK name="Mana Battery"`** `"+1 Mana Regen/5s"`, `""`,
  `"Locked. Click to unlock at I -- 352 XP."`; no SLOT 14 or 16, no `No weapon enchant` / `No unique enchant` (count 0).
  Click: **`Mana Battery costs 352 XP; you have 315.`**; SLOT 12 unchanged; `xp query` **15**.
- At 16: **`Unlocked Mana Battery I and made it active for 352 XP. (+1 Mana Regen/5s)`**; SLOT 12 `"Mana Battery I"`, `"+1
  Mana Regen/5s"`, `""`, `"Active on this item."`, `"Click to raise its level -- 910 XP."`; SLOT 10 unchanged; `xp query`
  **0**.
- At 25: **`Mana Battery is now II for 910 XP. (+2 Mana Regen/5s)`** (SLOT 12 price now 2920); at 40: **`Mana Battery is now
  III for 2920 XP. (+3 Mana Regen/5s)`**, SLOT 12 with no price line; `xp query` **0**.
- At 25, Mana Bank: **`Mana Bank is now II for 910 XP. (+20 Max Mana)`**; SLOT 12 `"Mana Battery III"`, unchanged.
- At 5: **`Mana Battery is already at its maximum.`**; `xp query` **5**.
- Closed: `HELD mana_necklace …` lore `"Mana Bank II"`, `"Mana Battery III"`, `""`, `"Mana: +20"`, `"Mana Regen: +3/5s"`, tail
  = **N(2,3)**.

**MM4 — PASS.** Nothing worn: `Mana Regen   5.00/5s` (R). Bought on its own wallets (Bank II, III; Battery I, II, III,
each reply as MM3's); the dump: SLOT 10 `"Mana Bank III"`, SLOT 12 `"Mana Battery III"`, both with no price line.
1. `STAGE accessory equip slot=2 id=mana_necklace tick=2829 stored=mana_necklace(mana_bank=3,mana_battery=3)`; `MANA
   current=100.720 max=130.000`; **`  Mana Necklace: Mana Bank III, +30 Max Mana`**, **`  Mana Necklace: Mana Battery III,
   +3/5s Mana Regen`**; `Mana Regen   8.00/5s` = R + 3.00.
2. Off through `/gear` (top slot 28): `ACCESSORY menu unequip player=BaronVonYeetus slot=2 item=mana_necklace tick=2842`;
   `MANA current=100.000 max=100.000`; `Mana Regen   5.00/5s` = R; `HELD` lore **N(3,3)**.
3. `STAGE accessory equip slot=3 … stored=mana_necklace(mana_bank=3,mana_battery=3)`; `max=130.000`; both sheet lines;
   `Mana Regen   8.00/5s`.

**MM5 — PASS** (with the prose defect above). REPLY **`Pool: growth, mana_bank, mana_battery, protection, recovery,
soul_bank, unbreaking`**; the chestplate's `HELD` lore carries `"Mana Battery III"` and `"Mana Regen: +3/5s"`; worn: `Mana
Regen   8.00/5s` = R + 3.00. `REGEN rate=0.200` twice, EQUAL. The Healing Tome: `HELD healing_tome BOOK x1 name="Healing
Tome"`, lore `"Radiant Pulse"`, `"Every 4s, heals hurt players within 8 blocks"`, `"for 1 health per your level"`, `"Mage class
accessory"`, `""`, `"Rare Accessory"`: line for line `golden-lore.txt`'s `-- healing_tome` block; no enchant, no `"Dev
item"`.

**CG1 — PASS.** Three `HELD clump_of_gold RAW_GOLD x1 name="Clump of Gold"`, identical after the timestamp, lore `"One of Us
I"`, `""`, `"Piglins are neutral" [gold]`, `"Universal accessory"`, `""`, `"A lump of gold still in its rock."`, `"Piglins know
their own."`, `""`, `"Common Accessory"` = **C(1)**; `Growth`, `Recovery`, `Health`, `Locked` 0.

**CG2 — PASS.**
1. Control: **`TARGET tag=cg2c 7860cb67… type=piglin target=self dead=false angry_at=none`**.
2. `STAGE accessory equip slot=1 id=clump_of_gold tick=3032 stored=clump_of_gold(one_of_us=1,growth=0,recovery=0)`.
3. **`ONEOFUS refuse mob=9eefdac6… kind=piglin player=BaronVonYeetus level=1 provoked=false tick=3057`**, the only ONEOFUS
   line for that mob; **`TARGET tag=cg2p 9eefdac6… type=piglin target=none dead=false angry_at=none`**.
4. **`FIRERES present=false ticks=0 ambient=false particles=false`**.
5. **`TARGET tag=cg2b 5e232463… type=piglin_brute target=self dead=false angry_at=none`**; no ONEOFUS line names `5e232463`.

**CG3 — PASS.**
1. **`One of Us is now II for 910 XP. (Piglins are neutral, Fire Resistance near Piglins)`**; `stored=clump_of_gold(one_of_us=2,
   growth=0,recovery=0)`; `FIRERES present=false ticks=0`.
2. Piglin `50555ea0…`: **`ONEOFUS fire player=BaronVonYeetus near=1 on tick=3245`**; **`FIRERES present=true ticks=219
   ambient=true particles=false`**.
3. Killed: **`ONEOFUS fire … near=0 off tick=3265`**, in the kill's tick; **`FIRERES present=false ticks=0`**.
4. Brute `8f943e58…`: `on tick=3305`; **`TARGET tag=cg3b … type=piglin_brute target=self dead=false angry_at=none`**;
   **`FIRERES present=true ticks=209 ambient=true particles=false`**. Killed: `off tick=3365`; `FIRERES present=false`.

**CG4 — PASS.**
1. **`One of Us is now II for 910 XP. …`**, then **`One of Us is now III for 2920 XP. (Piglins are neutral, Fire Resistance
   near Piglins, Piglin Brutes are neutral)`**; `SLOT 10 GOLD_INGOT name="One of Us III"`; `stored=clump_of_gold(one_of_us=3,
   growth=0,recovery=0)`.
2. Brute `b323dc28…`: `ONEOFUS fire … on tick=3445`; **`ONEOFUS refuse mob=b323dc28… kind=piglin_brute … level=3
   provoked=false tick=3452`**; **`TARGET tag=cg4b … target=none dead=false angry_at=none`**; `FIRERES present=true
   ticks=208 ambient=true`.
3. `DRIVE aim … d=3.000`, `DRIVE attack Player#attack … charge=1.000`; **`ONEOFUS allow mob=b323dc28… kind=piglin_brute …
   level=3 provoked=true by=angry_at tick=3503`**; **`TARGET tag=cg4b … target=self dead=false angry_at=self`**. No `ANGER
   set` line in the row (the run's only `ANGER` lines are CG8's).

**CG5 — PASS.**
1. Bare: `SELF customHP=145.000/145.000`, `REGEN rate=0.400`. Worn fresh: `stored=clump_of_gold(one_of_us=1,growth=0,
   recovery=0)`; `SELF customHP=145.000/145.000`, `REGEN rate=0.400`, both EQUAL; `rpg stats` `Accessories` / exactly
   **`  Clump of Gold: One of Us I, Piglins are neutral`**.
2. **`Unlocked Growth I and made it active for 352 XP. (+10 Max Health)`**, **`Growth is now II for 910 XP. (+20 Max
   Health)`**, **`Unlocked Recovery I and made it active for 352 XP. (+1 Health Regen/5s)`**; `xp query` **0** after each;
   SLOT 10 `"One of Us I"`, SLOT 12 `"Growth II"`, SLOT 14 `"Recovery I"`.
3. Worn (`slot=2 … stored=clump_of_gold(one_of_us=1,growth=2,recovery=1)`): **`SELF customHP=145.600/165.000`** (M + 20);
   **`REGEN rate=0.600`** (r + 0.200); `rpg stats` **`  Clump of Gold: One of Us I, Piglins are neutral`**, **`  Clump of
   Gold: Growth II, +20 Max Health`**, **`  Clump of Gold: Recovery I, +1/5s Health Regen`** (`Max Health 165`, `Health
   Regen 3.00/5s`).
4. Off: **`SELF customHP=145.000/145.000`** (145.600 clamped to the new max); **`REGEN rate=0.400`**.

**CG6 — PASS.** At 0 levels: `SLOT 4 RAW_GOLD name="Clump of Gold"` lore C(1); **`SLOT 10 GOLD_INGOT name="One of Us I"`**
`"Piglins are neutral"`, `""`, `"Active on this item."`, `"Click to raise its level -- 910 XP."`; **`SLOT 12 GOLDEN_APPLE
name="Growth"`** `"+10 Max Health"`, `""`, `"Locked. Click to unlock at I -- 352 XP."`; **`SLOT 14 GLISTERING_MELON_SLICE
name="Recovery"`** `"+1 Health Regen/5s"`, `""`, `"Locked. Click to unlock at I -- 352 XP."`; no SLOT 16 (count 0). **THE
ONE ASK:** `ASK 1 question="Did the table show One of Us, Growth and Recovery in three columns for the Clump of Gold?"
answer="yes" ticks=111`; his chat line `<BaronVonYeetus> yes`. **Ben, verbatim: "yes".**

**CG7 — PASS.** Each use refused for the Clump and accepted for plain raw gold beside it:

| line | read |
|---|---|
| `VANILLA use=raw_gold_block input=clump_of_gold` | `result=none` |
| `VANILLA use=raw_gold_block input=raw_gold` (control) | `result=RAW_GOLD_BLOCK x1` |
| `furnace_read at=3,0,3 block=FURNACE` | `input=clump_of_gold fuel=COAL x1 result=none burn=0 cook=0` |
| `furnace_read at=4,0,3 block=BLAST_FURNACE` | `input=clump_of_gold fuel=COAL x1 result=none burn=0 cook=0` |
| `furnace_read at=5,0,3 block=FURNACE` (control) | `input=none fuel=none result=GOLD_INGOT x1 burn=1381 cook=0` |
| `furnace_read at=6,0,3 block=BLAST_FURNACE` (control) | `input=none fuel=none result=GOLD_INGOT x1 burn=581 cook=0` |
| `pickup_read tag=cg7p` (the Clump) | `present=true … mainhand=none offhand=none` |
| `pickup_read tag=cg7p` (plain raw gold, control) | `present=false … mainhand=none offhand=RAW_GOLD x1` (the INFERRED offhand, read) |

The four cells: `STAGE saved 4 blocks for the restore, box=3 0 3 6 0 3`; set to air at the row's end; **put back by CG8's
row-start clean, `CLEAN blocks=4 blocksBack=4/4`.**

**CG8 — PASS, (a) to (e).**
- (a) **`ONEOFUS refuse mob=45ecde59… kind=piglin … level=1 provoked=false tick=4325`**; **`TARGET tag=cg8p … target=none
  dead=false angry_at=none`**.
- (b) `DRIVE aim … d=4.000`, `CMD /rpg mobdamage 1`: **`ANGER set mob=45ecde59… kind=piglin player=BaronVonYeetus
  until=4971`** (the hit's tick 4371, + 600); REPLY **`PIGLIN damaged: 79/80 custom HP`**.
- (c) **`ONEOFUS allow mob=45ecde59… kind=piglin … level=1 provoked=true by=angry_at tick=4371`**; **`TARGET tag=cg8p …
  target=self dead=false angry_at=self`**.
- (d) **`ANGER clear mob=45ecde59… player=b6ae27e9… reason=expired tick=4971`** (= until); **`TARGET tag=cg8p …
  target=self dead=false angry_at=none`**.
- (e) `tp @s ~27 ~ ~` → `Teleported BaronVonYeetus to 131.500000, 201.000000, -3.500000`; `DRIVE return 104.50 201.00
  -3.50`; **`ONEOFUS refuse mob=45ecde59… kind=piglin … level=1 provoked=false tick=5085`** (a NEW verdict line, allow →
  refuse); **`TARGET tag=cg8p … target=none dead=false angry_at=none`**. The step's READ held: a START was raised again,
  which a brain raises only with no target, so the fight had ended at 27.

**CG9 — PASS.** **`TARGET tag=cg9p 40748b0f… type=piglin target=self dead=false angry_at=none`**; `STAGE accessory equip
slot=1 … tick=5230 stored=clump_of_gold(one_of_us=1,growth=0,recovery=0)`; 60 ticks later **`TARGET tag=cg9p … target=self
dead=false angry_at=none`** STILL; no ONEOFUS line names `40748b0f`.

### THE RUN'S OWN LINES

- `SELFTEST RUN START accessory-stack rows=15 selftest=d0d6eb03`; setup: `PAD … interior=-2..45 east -13..13 south
  cells=7250 placed=0 repaired=0 ok=7250`; **`PREFLIGHT ok box=0..28 east -3..3 south air=406/406 floor solid=203/203`**,
  as predicted; `DIFFICULTY found=NORMAL set=NORMAL`.
- **CAPTURED:** `armour=1 offhand=0 class=mage accessories=[-,-,-,-] builds=[ranger/fire:…;melee/fire:…] souls=9 time=1000
  weather=clear`. **RESTORED:** `xp=712611 cell=mage/fire gamemode=SURVIVAL … time=1000 weather=clear blocks=4
  blocksBack=0/0 … difficulty=NORMAL health=116.000 vanilla_xp=114+0.211 … souls=9 accessories=[-,-,-,-]
  builds=[…the same…] armour=1 offhand=0`. `accessories=`, `builds=`, `souls=`, `time=` and `weather=` EQUAL; no
  `NOT-RESTORED`.
- **27 `MOBREMOVE` lines:** 18 at 20:47:16, about 10 s after the setup moved him to the pad (the shape of
  GATE-mana-necklace's burst, read there as far chunks unloading; not re-read here), and 9 that are exactly the 9 bodies
  this gate summoned (`MOBSEED … source=rolled` 9, each with a `MOBREMOVE`), one per `kill`.
- The 15 rows' `DONE ticks=` sum to **2663** (`grep "DONE ticks=" | grep -v setup`, summed), the setup's 48 more; the
  gate's estimate was the waits' 2322 alone, so the difference is each row's CLEAN and staging, as that estimate said.

## THE SEAT'S RULING ON THE READINGS, 2026-11-30 (appended after the merge; nothing above was edited)

The seat verified from origin: master `d762c4529124`; #373 `ec3fe844c984`, #374 `4794df0f6e20`, #375 `d32dbd29400c`, #376
`243746bf366b`, #377 `d7a0522f7925` (the readings commit, +230 / -0 in this file only, on `d0d6eb03b772`); the readings
head's tree `0300b4e35e15e5e5690aa6ba07f99de3d772ef42`; each head an ancestor of the next; 0 carriage returns; 0 words
deleted by the readings commit.

- **R0 PASS** ("R0 PASSED" sent before his join at 20:46:57; the control alone failed to parse). **DA1, MM1 to MM5 and CG1
  to CG9 PASS on every named field; no row VOID; no `HURT` or `PLAYERHIT` line in the run.** Ben's one answer (CG6): "yes".
  **CG8 (e), the step read from the jar, PASS on a real piglin.**
- **The three points raised with the readings, none a failed reading, are ruled PROSE defects of a gate the seat approved
  without catching:**
  1. **MM5's prose names three `REGEN` readings where the scenario takes two** (both 0.200): the row is PASS.
  2. **CG3 step 2's band 210..220 is narrower than the refresh rule allows (205..220)**; it read 219: PASS. **For the next
     gate that reads this effect, the band is the rule's.**
  3. **R0f's BEGIN and END bracket held no lines**, because the two `say` lines go out through chat and log after the
     replies. The check itself was read whole (72 lines, the control alone failing): **R0f is PASS. OWED: make the bracket
     real (a marker that logs in order) or drop the claim that it brackets; the seat will rule.**
- **Ben's XP bar differing from the backup is his own play after the run** (eight purchases, 12194 points by `XpCurve`); the
  run's own restore read exact. **Accepted.**

## THE MERGE OF #373 TO #377, 2026-11-30

Ben, verbatim: **"good to merge"**, with the seat's merge approval of the same day. Origin read before the first squash:
master `d762c452`; original tips #373 `ec3fe844`, #374 `4794df0f`, #375 `d32dbd29`, #376 `243746bf`, #377 `d7a0522f`, all
as the seat listed, recorded before the first squash. Bottom-up, each squash bound by `--match-head-commit`, each PR's checks
read on that head immediately before (`build` COMPLETED SUCCESS, push and pull_request), each rebase `--onto` from the
ORIGINAL tip with patch ids equal and the tree equal, each next PR retargeted to master before its base was deleted.

| PR | squashed head | squash | check-absorbed.sh |
|---|---|---|---|
| #373 | `ec3fe844` (no rebase, tree `356ecdf4`) | `124061bf` | control PASS; ABSORBED at `124061bf` |
| #374 | `986ad070` (from `4794df0f`, 2 commits, tree `584842d0`) | `deb029fd` | control PASS; ABSORBED at `deb029fd` |
| #375 | `4e7c7d6d` (from `d32dbd29`, 1 commit, tree `635624fd`) | `dfc561a0` | control PASS; ABSORBED at `dfc561a0` |
| #376 | `37b32b5e` (from `243746bf`, 1 commit, tree `35a74b50`) | `1de4cc7e` | control PASS; ABSORBED at `1de4cc7e` |
| #377 | `f2c6fa8c` (from `d7a0522f`, 3 commits) | `6fcc2eb7` | control PASS; ABSORBED at `6fcc2eb7` |

**`origin/master^{tree}` = `0300b4e35e15e5e5690aa6ba07f99de3d772ef42`, the readings head's tree.** #377's squash subject
carries no "(NOT RUN)". No CI run was re-run. The five branches are deleted; `git ls-remote --heads origin` listed master
alone. CI on master `6fcc2eb7`: `build` push, completed, success (run 46572703178). **Merge defects: none found**; every step went as written, and no STOP was raised.

## OWED AFTER THE MERGE (the seat will brief; nothing here is built)

1. R0f's bracket (above).
2. Anger: an ability hit then a melee hit ending vanilla's newer anger early; a hit beside a brute (INFERRED);
   unload-before-save unverified; anger passed to nearby adults on an ability hit (not built, OPEN FOR BEN).
3. The deletion of the six dev accessories (`PLAN-dev-accessories.md` section 4: five questions for the seat).
4. Unit-held only: relog, restart, death; a non-dev server's load line.
5. From before: the one-tick hit gap; other homing weapons on a boot; real held fire; area reaches below the pad; summoner
   SM8C's wolf kill; the setups' `distance=..64` mob sweeps; the Blink Tome under Chronos; souls kept through death, relog
   and restart; a summon's kill row; the looks of Hunger and Thrash.
