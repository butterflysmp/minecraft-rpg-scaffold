# GATE — SOULS 2: THE ROWS THE BOOT OF 08e7d273 DID NOT READ, AND RC1 AND CH1 FOR THIS STACK (2026-11-29)

**Status: NOT RUN.** From the seat's brief of 2026-11-29, after the boot of `08e7d273` aborted in SO1
(`GATE-souls.md`'s readings, at its bottom). The scenario is `paper/src/main/resources/selftest/GATE-souls-2.yml`.
**`GATE-souls.md` and `GATE-recovery-chronos.md` are FROZEN and are not edited**; every prediction below is restated
here in full, and none points at them. The stack is unchanged below this branch: #346 to #352 keep their heads; this gate
rides `feat/souls-gate`, the one gate branch, last. **Every prediction below was written before any boot.** No boot
without Ben's own "ready" and the seat's approval of this gate from origin. The queue, the lint, the row-for-row equality
with the frozen rows and the parse table are held by `SoulsTwoGateCommandTest`; every figure is EXECUTED in
`SoulsGateArithmeticTest` (the souls rows) and `SoulsTwoGateArithmeticTest` (RC1R and CH1R).

**GAME MODE: SURVIVAL.** Every row is AUTO but one: **SO3R asks ONE question.**

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest souls-2
```

- Typed ALONE (the earlier gates' rows all read on the boot of `08e7d273`, accepted by the seat). Its setup takes him to
  the pad; he may stand anywhere when he types it.
- **He answers ONE question, SO3R's** (below). Then `/stop`.
- No row picks into a build; none asks anything of his ground, position, inventory, builds or accessories. The run's
  restore puts back what it changed, his souls included (`souls=` on the CAPTURED and RESTORED lines).

**How long it runs (an ESTIMATE from the scenario's `wait:` steps, not a measurement):** the souls rows' 645 (as
`GATE-souls.md`) plus RC1R's 16 and CH1R's 20 (`GATE-recovery-chronos.md`'s per-row sums), **681 ticks**, about 34
seconds, with each row's CLEAN about half a minute more in all, plus his one answer.

## THE ROWS: WHAT CHANGED, AND WHAT DID NOT

- **SO1R to SO8R are SO1 to SO8 of `GATE-souls.yml`, step for step, but for the ten drop kills** (SO1R, SO3R, SO4R, and
  SO5R twice, each an item and an orb). **RC1R and CH1R are RC1 and CH1 of `GATE-recovery-chronos.yml`, step for step.**
  Asserted: `SoulsTwoGateCommandTest.theRowsAreTheFrozenRowsStepForStep` (ten steps differ, each by the one substitution).
- **The drop kill, old (cannot parse) and new:**
  `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` →
  **`execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:item,dx=5,dy=3,dz=4]`** (and the same for
  `minecraft:experience_orb`).

### G2: THE NEW FORM, READ ON THE DEPLOYED SERVER JAR (`run/versions/26.1.2/paper-26.1.2.jar`, `javap -c -p`)

- **(a) READ: a selector with `dx`/`dy`/`dz` and no `x`/`y`/`z` takes its corner from the command's position.**
  `net.minecraft.commands.arguments.selector.EntitySelectorParser.getSelector`: when `x`, `y` and `z` are all null the
  position function is `lambda$getSelector$0`, which returns its argument unchanged; `EntitySelector` applies it to
  `CommandSourceStack.getPosition()` and moves the box there (`EntitySelector.getAbsoluteAabb` → `AABB.move(Vec3)`).
- **(b) READ: the box tested is the command's position to that position plus (dx + 1, dy + 1, dz + 1), against the
  entity's hitbox.** `EntitySelectorParser.createAabb(double, double, double)`: for each non-negative delta the box is
  `AABB(0, 0, 0, dx + 1, dy + 1, dz + 1)` (the min corner is the position; each axis is d + 1 wide).
  `EntitySelector.lambda$getPredicate$1`: `Entity.getBoundingBox().intersects(box)`.
- **(c) READ: `execute positioned` with `~` offsets is relative to HIS position when the selftest dispatches it.** The
  `cmd:` step is `Player#performCommand` (`SelfTestDrivers.command`); `org.bukkit.craftbukkit.command.VanillaCommandWrapper
  .getListener` makes a `CraftPlayer`'s source with `ServerPlayer.createCommandSourceStack()`, whose position is the
  player's `position()` (his feet); `net.minecraft.server.commands.ExecuteCommand.lambda$register$2` ("positioned") is
  `withPosition(Vec3Argument.getVec3(ctx, "pos"))`, and `WorldCoordinates.getPosition` resolves each `~` against
  `CommandSourceStack.getPosition()`.
- **And why the old form failed, READ:** every position and volume option in
  `net.minecraft.commands.arguments.selector.options.EntitySelectorOptions` (`x`, `y`, `z`, `dx`, `dy`, `dz`) reads
  `StringReader.readDouble()`. A selector takes no `~`.

## THE COORDINATE TABLE (pad coordinates from the stand column F = (0, 0): x east, z south; dy 0 is the floor's level)

On the boot of `08e7d273` the pad read `stand=104,201,-4 floorY=200`: F's block is x 104, z −4; his feet stand at y 201
(dy 1), block-centred at (104.5, 201, −3.5).

| what | where | inside the pad's cleanup box x −3 .. 46, z −14 .. 14, dy −1 .. 16 |
|---|---|---|
| him, every row | F, block-centred (0.5, dy 1, 0.5), facing east where a row swings | yes |
| every zombie (`k`, `m`, `t`) | F + (2, 0): its column x 2 .. 3, z 0 .. 1 | yes |
| **the drop kills' tested box** | his feet (0.5, dy 1, 0.5) + (−1, −1, −2) = **corner (−0.5, dy 0, −1.5)**, to the corner + (6, 4, 5) = **(5.5, dy 4, 3.5)**: x −0.5 .. 5.5, dy 0 .. 4, z −1.5 .. 3.5 | **yes, whole**; and it contains the zombie's column (x 2 .. 3, z 0 .. 1) from the floor up |
| a swing's reach | 3.0 blocks, arc 120: the zombie at 2 | yes |
| RC1R, CH1R | nothing placed, no mob | yes |

The setup's preflight is `-2 -12 30 12` (GATE-souls's, inside the pad's interior). No row moves him otherwise and none
places a block. **An orb may reach him before it is removed** (it is drawn to a player a few blocks away and the zombie
dies two blocks from him): his XP is restored by the run's snapshot and every row sets his level, so it changes no
reading.

## SAFETY — 0.000 (S-1 TO S-3)

- **NO row wounds him.** No `rpg damage`, no `damage`, no `kill @s`, no SPAWN (asserted).
- **Every mob is a frozen zombie a row summons itself**: six `summon zombie ~2 ~ ~0 {NoAI:1b, …, Tags:[…, "selftest"]}`
  (asserted, all six), two blocks east of him. **What each can do: nothing that touches him.** A NoAI mob runs no goals,
  so it never attacks or moves; at night (18000) none burns, and a burning zombie does not damage a player beside it;
  none carries a weapon or a potion. The kill zombies (`max_health 1.0`: 5 custom health) die to the row's one hit; SO7R's
  (`200`: 1000) is removed by `kill @e[tag=selftest,distance=..64]` in its row. RC1R and CH1R stage no mob.
- **No S-1 term to execute**: no dealer prices damage to him; S-3 has no dealer's score to seed.
- **THE SUM: 0.000**, at or under 20.000.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for the nine branches, #346 to #352 unchanged from the seat's brief and
   `feat/souls-gate` equal to what the seat diffed; CI green on it by `headSha`. `git status --porcelain` prints nothing
   and `git rev-parse HEAD` equals `feat/souls-gate`'s head.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-souls-2`: `run\world`,
   `run\plugins\Rpg` with their file counts and copy counts; his player `.dat` (`run\world\players\data\<uuid>.dat`) with
   its bytes; **his build file's and accessory file's bytes and hash; his profile's `archetypeId`, element and `souls` key
   (absent, or its value).** His build file's bytes before the boot EQUAL its bytes after /stop.
5. **The world's saved difficulty,** read from the decompressed `level.dat`, before and after.
6. **Config:** line 12 `dev-pack-on-join: true`. No `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (the parse check needs it; `booting.md`'s step 5a):
   `tail -n +1 -f <scratchpad>/console.txt | ./scripts/dev-server.sh --refresh-content`. The `Done` matched to a log
   newer than the deployed jar (the trap that nearly caught the last boot: read both mtimes).
9. R0 read on this boot's log, R0f (the parse check) included; **"R0 PASSED" in its own message, before he logs in.** His
   first `joined the game` time reported beside R0's.
10. After his `/stop`: the clean-stop lines, no `java` process left; his build file, accessory file and profile read
    again (step 4).

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/souls-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-souls-2-r0b.ps1` **7 `PRESENT`, 0 `ABSENT`; then 2 `ABSENT`, 0
  `PRESENT`; then 2 `PRESENT`** (13 lines, the two separators included); `docs/gates/GATE-souls-r0b.ps1` **22 / 0, 6 / 0, 2 / 0**, unchanged.
- **D2's lines:** `SELFTEST RUN CAPTURED … builds=[…] souls=<s>` and `SELFTEST RUN RESTORED … souls=<s> … builds=[…]`,
  the two `builds=` fields EQUAL and the two `souls=` fields EQUAL, no `NOT-RESTORED`. **<s> predicted 0** (step 4 of the
  last boot: no `souls` key; if this boot's step 4 reads another value, <s> is it).
- **R0c:** `Loaded 11 abilities, 52 visuals, 5 statuses, 7 elements, 31 enchants, 3 pools, 6 fragments, 6 aspects, 28
  weapons, 1 shields, 28 armor, 5 tools, 8 accessories, 7 mobs, …` and `Mint-on-craft: 42 indexed, 42 claiming, of 62
  gear definitions`, **unchanged from the boot of `08e7d273`** (this branch adds no content; G4 changes a comment in
  `soul_bank.yml`). **0** `WARN]: [Rpg]` (control: `INFO]: [Rpg] Loaded` 1 or more); none of `Refusing`, `Skipping`,
  `SEVERE`, `Exception`.
- **R0d:** exactly one **`[Rpg] Selftest: dev server, 614 scenarios across 66 gates [melee-cell, …, souls, souls-2]`**.
  Recount: 66 files, 680 keys (`cat GATE-*.yml | grep -cE '^[A-Za-z0-9_-]+:'`), 66 setups, so 614. Control: 669 + 11
  (this gate's setup and ten rows) = 680 (held by `SelfTestScenariosTest`). Controls: `604 scenarios` ABSENT, `65 gates`
  ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK (the seat's G3; `booting.md` step 5a):** with **0 players online**, after `Done` and BEFORE "R0
  passed", every line of the console column of the table below is appended to the console file, in order, between
  `say PARSECHECK BEGIN` and `say PARSECHECK END`. **PREDICTED:** `[Server] PARSECHECK BEGIN` and `[Server] PARSECHECK END`
  both in the log (the positive control that the console was read); **the control row alone produces a parse error**
  (the reader's `Expected double` at the `~`, with `<--[HERE]`); each of the five `/rpg` rows replies `Players only.`; no
  other line between BEGIN and END carries a parse error's tells (`Unknown or incomplete command`, `Incorrect argument`,
  `Expected`, `Invalid`, `<--[HERE]`). **Any parse error but the control's is an R0 failure: STOP, and Ben does not log
  in.** A wrapped vanilla row prints nothing or a "test failed" line (`@s` is no entity from the console, so the `run`
  branch never executes): that is a pass. **A parse proves a command can be read, never that it does what the row
  intends** (below, WHAT ONLY THE BOOT CAN SHOW).

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (50), AND HOW EACH IS CHECKED

The console form of a vanilla command is `execute if entity @s run <the command>`, with each `~` replaced by the
absolute coordinate it stands for when he is at F (104.5, 201, −3.5): **from the console `@s` is no entity, so the
condition fails and NOTHING executes; the whole chain, the inner command included, is parsed first** (Brigadier parses
the full input, through `run`'s redirect, before anything runs; INFERRED from the dispatcher's design, and the CONTROL
row is what shows it at the boot: if the inner command were not parsed, the control would not fail). A `/rpg` command
the boot of `08e7d273` already sent is marked as parsed there; the five it never sent are run from the console as they
are, and each refuses a non-player first (READ: `RpgCommand`'s `critBoost`, `soulsSet`, the `give` branch and `enchant`
all begin `if (!(ctx.getSource().getExecutor() instanceof Player player))` → `Players only.`).

<!-- PARSE-TABLE-BEGIN -->

| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the pre-fix form:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned 104.5 201 -3.5 run tp @s 104.5 201 -3.5 -90 0` |
| 2 | `execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:experience_orb,dx=5,dy=3,dz=4]` | `execute if entity @s run execute positioned 103.5 200 -5.5 run kill @e[type=minecraft:experience_orb,dx=5,dy=3,dz=4]` |
| 3 | `execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:item,dx=5,dy=3,dz=4]` | `execute if entity @s run execute positioned 103.5 200 -5.5 run kill @e[type=minecraft:item,dx=5,dy=3,dz=4]` |
| 4 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 5 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 6 | `item replace entity @s armor.chest from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.chest from entity @s weapon.mainhand` |
| 7 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 8 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 9 | `item replace entity @s armor.head from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.head from entity @s weapon.mainhand` |
| 10 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 11 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 12 | `item replace entity @s weapon.mainhand from entity @s armor.chest` | `execute if entity @s run item replace entity @s weapon.mainhand from entity @s armor.chest` |
| 13 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 14 | `item replace entity @s weapon.offhand from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s weapon.offhand from entity @s weapon.mainhand` |
| 15 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 16 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 17 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 18 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 19 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 20 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 21 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["k","selftest"],attributes:[{id:"minecraft:max_health",base:1.0}],Health:1.0f}` | `execute if entity @s run summon zombie 106.5 201 -3.5 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["k","selftest"],attributes:[{id:"minecraft:max_health",base:1.0}],Health:1.0f}` |
| 22 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["m","selftest"],attributes:[{id:"minecraft:max_health",base:1.0}],Health:1.0f}` | `execute if entity @s run summon zombie 106.5 201 -3.5 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["m","selftest"],attributes:[{id:"minecraft:max_health",base:1.0}],Health:1.0f}` |
| 23 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["t","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie 106.5 201 -3.5 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["t","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 24 | `time set 18000` | `execute if entity @s run time set 18000` |
| 25 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s 104.5 201 -3.5 -90 0` |
| 26 | `rpg critchance -1` | `rpg critchance -1` — never sent by a boot; replies `Players only.` |
| 27 | `rpg enchant candidate 0 soul_bank` | `rpg enchant candidate 0 soul_bank` — never sent; replies `Players only.` |
| 28 | `rpg give iron_sword` | `rpg give iron_sword` — never sent by the boot of 08e7d273; replies `Players only.` |
| 29 | `rpg souls set 25` | `rpg souls set 25` — never sent; replies `Players only.` |
| 30 | `rpg souls set 9` | `rpg souls set 9` — never sent; replies `Players only.` |
| 31 | `rpg durability set 0` | parsed on the boot of 08e7d273 (RC6, CH8) |
| 32 | `rpg durability set 100000` | parsed on the boot of 08e7d273 (RC6, CH8) |
| 33 | `rpg enchant active 0 0` | parsed on the boot of 08e7d273 |
| 34 | `rpg enchant candidate 0 chronos` | parsed on the boot of 08e7d273 (CH1 to CH8) |
| 35 | `rpg enchant candidate 0 recovery` | parsed on the boot of 08e7d273 (RC1 to RC6) |
| 36 | `rpg enchant clear` | parsed on the boot of 08e7d273 |
| 37 | `rpg enchant level 0 0 1` | parsed on the boot of 08e7d273 |
| 38 | `rpg enchant level 0 0 2` | parsed on the boot of 08e7d273 |
| 39 | `rpg enchant level 0 0 3` | parsed on the boot of 08e7d273 |
| 40 | `rpg enchant pool` | parsed on the boot of 08e7d273 |
| 41 | `rpg enchant rollstats 500` | parsed on the boot of 08e7d273 |
| 42 | `rpg enchant show` | parsed on the boot of 08e7d273 |
| 43 | `rpg gearscore set 100` | parsed on the boot of 08e7d273 |
| 44 | `rpg give iron_chestplate` | parsed on the boot of 08e7d273 |
| 45 | `rpg give iron_helmet` | parsed on the boot of 08e7d273 |
| 46 | `rpg give soul_knife` | parsed on the boot of 08e7d273 (SO1) |
| 47 | `rpg heal 1000000` | parsed on the boot of 08e7d273 |
| 48 | `rpg playerxp set @s 1 levels` | parsed on the boot of 08e7d273 |
| 49 | `rpg souls` | parsed on the boot of 08e7d273 (SO1) |
| 50 | `rpg stats` | parsed on the boot of 08e7d273 |

<!-- PARSE-TABLE-END -->

**Counted from the file** (`grep -oP '^\s+- cmd: ["'"'"']\K.*(?=["'"'"']\r?$)' GATE-souls-2.yml | sort -u | wc -l` = 50:
25 vanilla, 25 `/rpg`; the "parsed on the boot of 08e7d273" marks by `grep -cF "CMD /<command>"` over that boot's log,
2026-11-29). `SoulsTwoGateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable` holds the table to the file.

## THE CLOCK

As `GATE-souls.md`'s (restated): the server tick; a `wait: N` resumes exactly N ticks later; steps with no wait between
them run in one tick. **K** is a row's `attack:` tick; the melee hit reaches the store through
`ctx.scheduler().onEntity(entity, …)`, which may run a tick later, so **the `PLAYERHIT`, the death and the `SOULS gain`
line carry K or K + 1** (a RANGE, not a control); the gain line carries the same tick as its hit's `PLAYERHIT`. A `SOULS
clamp` line is written by the reconcile loop's first pass after the piece changes, within 5 ticks of the `item replace`;
each row reads it after a `wait: 10`. A `REPLY` belongs to the earliest unanswered command whose text it answers (P-R1).

## THE LINES (trace is on: the setup turns it on)

- **`SOULS gain player=<him> victim=zombie harvesting=<h> before=<b> after=<a> max=<m> tick=<t>`**: every credited kill
  of a non-player, non-summon victim; a refusal reads `after == before`.
- **`SOULS clamp player=<him> before=<b> after=<a> max=<m> tick=<t>`**: his stored souls lowered to a fallen max, once.
- **`SOULS skip …`**: none staged here.
- **The dev reply:** `REPLY "SOULS player=<him> current=<c> max=<m> harvesting=<h> seeded=true"`, whole numbers.

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST souls-2 <row> START` and its `DONE`. **Every souls row is SURVIVAL, on the
pad, and stages itself**: level 1, `clear_inventory`, `clear_state`, `accessory: clear`, a mage, his four armour slots
and his off hand emptied, a full heal, a 10-tick settle. **His souls at every souls row's start are 0.** Every swing has
his view set one tick before it after a full charge (40 ticks; the knife's 0.6 needs 34, DERIVED as `20 / 0.6`). **The
kill zombie:** `max_health 1.0`, hostile, score 100: custom max **5** (EXECUTED, `MobScaling.maxHealth(1.0, false, true,
100)`), read `PROBE tag=k … zombie customHP=5.000/5.000`; one hit of the knife (71) or the iron sword (23) kills it.
**After each kill the row's two drop kills run** (the new form); **their replies are not predicted** (an empty box
replies "No entity was found" in red; a removed item or orb replies "Killed …"), **and no row's reading depends on them:
the row's reading is that the command RAN (no ABORT line) and the row reached its next step.**

### SO1R — MAX 0: THE KNIFE IN HAND, A KILL, NOTHING GAINED

- At the start: **`REPLY "SOULS player=<him> current=0 max=0 harvesting=0 seeded=true"`**; the sheet has no `Max Souls`
  and no `Soul Harvesting` line (its last line `  Crit Damage  2.00x`).
- `HELDID … item=soul_knife`; after 40: **`… current=0 max=0 harvesting=1 …`**; the sheet's LAST line **`☠ Soul
  Harvesting1`**, no `Max Souls` line.
- The kill: `PROBE tag=k … customHP=5.000/5.000`; `PLAYERHIT … source=soul_knife/left_click … element=undead …`, then
  **`SOULS gain player=<him> victim=zombie harvesting=1 before=0 after=0 max=0 tick=<t>`**.
- After: **`… current=0 max=0 harvesting=1 …`**; the two drop kills run; **no ABORT line; `SO1R DONE`.**
- The bar's souls field ABSENT at max 0: his screen; unit-held (`SoulsBarAndSheetTest`); OWED as a screen reading.

### SO2R — SOUL BANK I, II, III; TWO PIECES SUM; BROKEN GIVES NONE

- Start: **`… current=0 max=0 …`**.
- An iron chestplate with Soul Bank I worn: `ARMOR slot=CHEST item=iron_chestplate damage=0 max=240 broken=false`; the
  sheet's last line **`☠ Max Souls    10`**; **`… current=0 max=10 harvesting=0 …`**.
- II: **`☠ Max Souls    20`**, **`max=20`**; III: **`☠ Max Souls    30`**, **`max=30`**. **No `SOULS clamp` line** (his
  souls are 0).
- An iron helmet with Soul Bank II worn beside it: `ARMOR slot=HEAD item=iron_helmet … broken=false`; **`☠ Max Souls
  50`**, **`max=50`**.
- The helmet off; the chestplate broken (`rpg durability set 100000`) and worn alone: **`ARMOR slot=CHEST
  item=iron_chestplate damage=239 max=240 broken=true`**; **no `Max Souls` line**; **`max=0`**.
- Repaired (`rpg durability set 0`) and worn: **`ARMOR … damage=0 … broken=false`**; **`max=30`**.
- Flat at every score, and carried gives none: unit-held (`SoulBankTest`, `SoulBankModifierItemsTest`).

### SO3R — THE GAIN, AND THE ONE ASK

- Soul Bank III worn, the knife in hand, after 40: `ARMOR slot=CHEST … broken=false`; **`… current=0 max=30
  harvesting=1 …`**.
- The kill: `PROBE tag=k … customHP=5.000/5.000`; **`SOULS gain player=<him> victim=zombie harvesting=1 before=0 after=1
  max=30 tick=<t>`**; after: **`… current=1 max=30 …`**; the two drop kills run.
- **THE ASK, 3600 ticks, while the piece is still worn**, the frozen wording: *"Is there a soul counter (a skull) at the
  end of your action bar, and does it read 1/30? (yes / no / not sure)"* **PREDICTED: yes.** His bar reads, left to right,
  `❤ <hp>/<max>`, `⛨ <d>` (the chestplate's 16 at score 100, plus any of his own), `✦ <mana>/<max>`, and LAST **`☠ 1/30`**
  in dark green. Answer logged verbatim; "not sure" or none is NOT STATED.
- The piece off: **`SOULS clamp player=<him> before=1 after=0 max=0 tick=<t>`**; **`… current=0 max=0 harvesting=1 …`**.

### SO4R — THE CONTROL: AN IRON SWORD IN HAND, NO GAIN

- Soul Bank III worn, an iron sword in hand, after 40: **`… current=0 max=30 harvesting=0 …`**.
- The kill: **`SOULS gain … harvesting=0 before=0 after=0 max=30 tick=<t>`**; after **`current=0 max=30`**; the piece off:
  **no `SOULS clamp` line**.
- SO3R and SO4R differ in one staged term (the weapon in hand) and read `after=1` against `after=0`.

### SO5R — THE CAP

- Soul Bank I worn (max 10), the knife; **`rpg souls set 9`**: **`… current=9 max=10 harvesting=1 …`**.
- First kill (`k`): **`SOULS gain … harvesting=1 before=9 after=10 max=10`**; **`… current=10 max=10 …`**.
- Second kill (`m`, after a fresh 40): **`SOULS gain … harvesting=1 before=10 after=10 max=10`**; **`… current=10
  max=10 …`**.
- The piece off: **`SOULS clamp … before=10 after=0 max=0`**.

### SO6R — THE CLAMP (BEN'S RULING, 2026-11-28: "A because keep inventory is on so you don't lose your armor when you die")

- Soul Bank III worn; **`rpg souls set 25`**: **`… current=25 max=30 harvesting=0 …`**.
- A second chestplate at Soul Bank I put in the chest slot in ONE command: `ARMOR slot=CHEST … broken=false`; **ONE
  `SOULS clamp player=<him> before=25 after=10 max=10 tick=<t>`**; **`… current=10 max=10 …`**.
- The piece off: **`SOULS clamp … before=10 after=0 max=0`**; **`… current=0 max=0 …`**.
- That the clamp STAYS: unit-held (`SoulsTransitionTest.theClampStays_aRiseAfterItReturnsNothing`).

### SO7R — THE KNIFE'S TOOLTIP WHOLE, AND ITS HIT

- The crit staged away: `rpg critchance -1` in his off hand: chance 0 (EXECUTED,
  `SoulsGateArithmeticTest.so7_theHitSum_andTheCritStagedAway`); the sheet's **`  Crit Chance  0%`**.
- `HELDID … item=soul_knife`; the lore whole (EXECUTED, `so7_theKnifesTooltipWhole`): **`Undead`, `Gear Score: 100`,
  `""`, `Melee Damage: 71`, `Attack Speed: 0.6`, `+1 Soul Harvesting`, `""`, `Thin, cold, and patient.`, `What it cuts,
  it keeps.`, `""`, `Rare Melee Weapon`.**
- **THE SUM, every term:** `sent = ((71 x 100/100) x 1.0 + 0 + 0) x 1.0 x 1` = **71.000** (enchantMultiplier 1.0,
  classDamageBonus 0, weaponLevelDamage 0 at level 1, chargeScale 1.0 at a full charge, critMultiplier 1: crit staged to
  0). **No second reading is allowed.**
- The hit zombie `t` (1000, EXECUTED): two probes before the swing, 5 ticks apart, **equal** (`customHP=1000.000/1000.000`
  twice). **`PLAYERHIT caster=<him> source=soul_knife/left_click target=<t> zombie element=undead sent=71.000 crit=false
  triggerScore=100`**; the probe after reads below 1000 (not predicted to the point). **No `DOTTICK` and no `SCORCH`
  line naming `t`.** If his own fragments add melee damage, `sent=` reads 71 plus that term (the sheet's `Damage` line
  names it).

### SO8R — SOUL BANK'S TOOLTIP WHOLE, AND THE POOL OVER 500 ROLLS

- `HELDID … item=iron_helmet`; the lore whole (EXECUTED, `so8_soulBanksTooltipWhole`): **`Soul Bank III`, `""`, `Gear
  Score: 100`, `Defense: 10`, `Max Souls: +30`, `""`, `Set Bonus (4 pieces):`, `+100 Max Health`, `""`, `Honest plate. It
  has no opinion about who wears it.`, `""`, `Common Helmet`.**
- `rpg enchant show`: `"Iron Helmet -- 1 slot(s)"`, **`  Slot 0: [*soul_bank III]`**, **`  active: soul_bank III (+30
  Max Souls)`**.
- `rpg enchant pool`: **`Pool: growth, mana_bank, mana_battery, protection, recovery, soul_bank, unbreaking`**, **`Unique
  pool: `**, **`Weapon pool: `**.
- `rpg enchant rollstats 500`: **`ROLLSTATS iron_helmet element=none rolls=500 weaponPool=0 uniquePool=0 normalPool=7`**;
  slots 0 and 1 **`0=500 1=0 2=0 3=0 4=0`**; slots 2 and 3 `0=0 1=<a> 2=<b> 3=<c> 4=<d>`, summing to 500, **a ∈ [57, 105],
  b ∈ [157, 221], c ∈ [148, 212], d ∈ [30, 70]** (EXECUTED for a pool of SEVEN: below); the true-odds line.

### RC1R — RECOVERY'S TOOLTIP, WHOLE, AND THE POOL OVER 500 ROLLS, FOR THIS STACK

RC1 of `GATE-recovery-chronos.yml`, step for step: level 1, `clear_inventory`, `clear_state`, `accessory: clear`, a mage,
an iron helmet given into an empty hand, score 100, Recovery III in slot 0, active.

- **`HELDID slot=<n> item=iron_helmet`.**
- The lore whole (EXECUTED, `SoulsTwoGateArithmeticTest.theTwoTooltipsWhole`): **`Recovery III`, `""`, `Gear Score: 100`,
  `Defense: 10`, `Health Regen: +3/5s`, `""`, `Set Bonus (4 pieces):`, `+100 Max Health`, `""`, `Honest plate. It has no
  opinion about who wears it.`, `""`, `Common Helmet`**; the `Health Regen` value red.
- `rpg enchant show`: `"Iron Helmet -- 1 slot(s)"`, **`  Slot 0: [*recovery III]`**, **`  active: recovery III (+3 Health
  Regen/5s)`**.
- `rpg enchant pool`: **`Pool: growth, mana_bank, mana_battery, protection, recovery, soul_bank, unbreaking`** (THIS
  stack: seven, `soul_bank` among them; EXECUTED, `SoulsTwoGateArithmeticTest.thePoolOfSeven`), **`Unique pool: `**,
  **`Weapon pool: `**.
- `rpg enchant rollstats 500`: **`ROLLSTATS iron_helmet element=none rolls=500 weaponPool=0 uniquePool=0 normalPool=7`**;
  **`slot 0 (weapon): 0=500 1=0 2=0 3=0 4=0`**; **`slot 1 (unique): 0=500 1=0 2=0 3=0 4=0`**; slots 2 and 3 `0=0 1=<a>
  2=<b> 3=<c> 4=<d>`, summing to 500, **a ∈ [57, 105], b ∈ [157, 221], c ∈ [148, 212], d ∈ [30, 70]**; `ROLLSTATS true
  odds (before the pool cap): 4=10.000% 3=36.000% 2=37.800% 1=16.200%`.

**THE BANDS FOR A POOL OF SEVEN, EXECUTED, NOT CARRIED FROM THE SIX** (`SoulsTwoGateArithmeticTest
.theBandsForAPoolOfSeven_executedThroughTheRealRoll`): 200,000 real rolls of an iron helmet's normal slot, this stack's
roster, the shipped cascade by its own loader, seed 20261129. Read shares: **1 candidate 0.1619, 2 0.3770, 3 0.3607, 4
0.1004**, each within 0.005 of the cascade's true odds (16.2%, 37.8%, 36%, 10%): with seven candidates no tier is capped.
The ±3σ bands for 500 rolls from those odds: **4 = [30, 70], 3 = [148, 212], 2 = [157, 221], 1 = [57, 105].**

### CH1R — CHRONOS'S TOOLTIP, WHOLE, AND THE SLOT-0 POOLS OVER 500 ROLLS, FOR THIS STACK

CH1 of `GATE-recovery-chronos.yml`, step for step: an iron chestplate, Chronos III in slot 0, then an iron helmet (the
control).

- **`HELDID slot=<n> item=iron_chestplate`**; the lore whole (EXECUTED): **`Chronos III`, `""`, `Gear Score: 100`,
  `Defense: 16`, `Cooldown Reduction: 30%`, `""`, `Set Bonus (4 pieces):`, `+100 Max Health`, `""`, `Honest plate. It has
  no opinion about who wears it.`, `""`, `Common Chestplate`**; the `Cooldown Reduction` value aqua.
- `rpg enchant show`: `"Iron Chestplate -- 1 slot(s)"`, **`  Slot 0: [*chronos III]`**, **`  active: chronos III (-30%
  Cooldowns)`**.
- `rpg enchant pool`: **`Pool: growth, mana_bank, mana_battery, protection, recovery, soul_bank, unbreaking`**, **`Unique
  pool: `**, **`Weapon pool: chronos`**.
- `rpg enchant rollstats 500`: **`ROLLSTATS iron_chestplate element=none rolls=500 weaponPool=1 uniquePool=0
  normalPool=7`**; **`slot 0 (weapon): 0=0 1=500 2=0 3=0 4=0`**; **`slot 1 (unique): 0=500 …`**; slots 2 and 3 in the
  bands above; the same true-odds line.
- **The control, an iron helmet:** `HELDID … item=iron_helmet`; **`Pool: growth, mana_bank, mana_battery, protection,
  recovery, soul_bank, unbreaking`**; **`Weapon pool: `**; **`ROLLSTATS iron_helmet element=none rolls=500 weaponPool=0
  uniquePool=0 normalPool=7`**, **`slot 0 (weapon): 0=500 …`**; slots 2 and 3 in the bands.

## WHAT ONLY THE BOOT CAN SHOW

- **A PARSE IS NOT A RUN.** R0f proves each command can be READ by the server; it cannot prove a command does what its
  row intends: that the drop kills remove what the row meant (their replies are not predicted), that a selector finds
  the zombie it names, or that an `item replace` moves the piece. **Only the rows' own lines show that.**
- That the gain, the cap and the clamp read as predicted on his own character, on the real server.
- That the counter is on his bar and reads 1/30 (SO3R's ask: his screen).
- **And what the boot cannot show either, OWED:** souls kept through death, relog and restart (unit-held); the Undead
  base 20 (no row can set the element); the bar at max 0 (his screen); a summon's kill (no row stages a summon); the
  setups' `distance=..64` mob sweeps and summoner SM8C's wolf kill reaching past the pad's box (the seat will rule).

## CC'S CALLS (this gate's)

1. **G3's path: the console check, not a parse at selftest load.** READ: the Paper API offers parse-without-execute only
   through `io.papermc.paper.command.brigadier.Commands.getDispatcher()`, which exists inside the lifecycle COMMANDS event
   (`RpgPlugin`, outside the selftest package), and `io.papermc.paper.command.brigadier.CommandSourceStack` is an
   interface with no public factory: a source to parse against would need a server-internals cast (banned) or a captured
   live source. That is more than the selftest package, so the seat's rule says the booting step instead.
2. **Each vanilla command wrapped as `execute if entity @s run …` from the console**, so the check executes NOTHING (no
   gamerule, time, summon or kill is changed by it), with the absolute coordinates the seat asked for in place of `~`.
3. **`say PARSECHECK BEGIN` / `END` around the batch**, the positive control that the console was read (a parse check
   whose silence means "passed" needs a line that proves it ran).
4. **The five never-sent `/rpg` forms run from the console as they are** (each refuses a non-player first, READ); the 20
   others are marked as parsed by the boot of 08e7d273, by a count over that boot's log.
5. **RC1R and CH1R run after the souls rows** (each stages itself; the order reads nothing across rows).
6. **The console is fed from a file through `tail -f`** (no config change, no RCON).

## R0b, RUN BEFORE COMMIT

On `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this tree (2026-11-29 00:11, `./mvnw -o -q package -DskipTests`):
**`GATE-souls-2-r0b.ps1` 7 `PRESENT` / 0 `ABSENT`, then 2 `ABSENT` / 0 `PRESENT`, then 2 `PRESENT` (13 lines);
`GATE-souls-r0b.ps1` 22 / 0, 6 / 0, 2 / 0, unchanged.** **Its control, the jar deployed for the boot of `08e7d273`:**
7 `ABSENT`, 2 `ABSENT`, and of the controls `soul_bank.yml`'s `value_by_level` PRESENT (that file shipped then) and
`SO1R:` ABSENT. **One figure was corrected while running it:** the prediction first read "11 lines"; the script prints
13 (its two separator lines). This is a reading of jars on this machine; R0b proper is the deployed jar's.
