# GATE — HOMING SHOTS AIM AT THE BODY, NOT THE FEET (H1 TO H3, 2026-11-29)

**Status: NOT RUN.** From the review seat's brief of 2026-11-29 (H1 to H3). Ben, verbatim: *"I have an issue with the
homing weapons we've built so far. They are home to the feet of the target and it doesn't look good."* The scenario is
`paper/src/main/resources/selftest/GATE-homing-aim.yml`. The stack, in order, each branch on the one before:
`docs/revenant-repeater-merge-notes` (#366), `feat/homing-aim` (H1 to H3), and this gate's branch,
`feat/homing-aim-gate`, last. **Every prediction below was written before any boot.** No boot without Ben's own "ready"
and the seat's approval of this gate from origin. The queue, the lint, the safety shape, the souls rule and the parse
table are held by `HomingAimGateCommandTest`; every printed figure is EXECUTED in `HomingAimGateArithmeticTest`; the
flights are EXECUTED in `HomingAimPointTest.theGatesFlights` (the server's box shapes and seek box, his eye 1.62 above
the bodies' feet).

**GAME MODE: SURVIVAL.** **Every row is AUTO**: he presses nothing. **HA5 asks ONE question**, of what he watched.

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest homing-aim
```

- Typed ALONE. Its setup takes him to the pad; he may stand anywhere when he types it.
- **He presses nothing.** In HA5 he watches four driven shots, then answers **ONE question** (below). Then `/stop`.
- Rows set his class (ranger; HA2 mage); the run's restore puts his builds (`builds=`), his class and his souls
  (`souls=`) back. Nothing is asked of his ground, position, inventory, builds or accessories.

**How long it runs (an ESTIMATE, the sum of the scenario's `wait:` steps, 582 ticks, not a measurement;
`awk '/^  - wait:/{s+=$3} END{print s}'` over the scenario, 2026-11-29):** about 29 seconds, plus each row's CLEAN and his
one answer.

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, in blocks; dy 0 is the floor's level, his feet stand at dy 1,
his eye at dy 2.62. **Every row begins at F** (the row-start clean teleports him to the pad's stand point) and faces east
(yaw −90, pitch 0, set one tick before every press). A summon at `~d ~ ~e` stands at his feet + (d, e), on his floor.

**The two boxes.** The pad's INTERIOR: **x −2.5 .. 45.5, z −13.5 .. 13.5** (`SelfTestPadShape`). The `preflight: "-2 -12 40
12"` (GATE-revenant-repeater's, step for step: the setup is that gate's whole): **x −2.5 .. 40.5, z −12.5 .. 12.5**.
Every reach lies in both.

**THE REACHES** (READ, `ProjectileFlight.step`: one traced segment a tick, expiring after the last; the seek a BOX of
half-extent `search_radius` round the shot, `PaperCombatWorld.combatantsNear` = `World#getNearbyEntities(c, r, r, r)`):
- **The Repeater**: 26 × 1.25 = **32.5** blocks of path; its seek box to **x 38.5, z −6 .. 6** off a straight flight.
- **The Living Lantern**: 80 × 0.35 = **28.0** blocks of path; its seek box to **x 35.0, z −7 .. 7**.

| row | what | where, from F | reach, from F | interior? | preflight? |
|---|---|---|---|---|---|
| all | him | F (0, 0), facing east | | yes | yes |
| HA1 | `h` (zombie) | (16, 4) | the wisp stops in it (≈ 13 ticks) | yes | yes |
| HA2 | `l` (zombie); the Lantern's shot | (12, 4) | the shot stops in it (≈ 36 ticks); a miss to x 28.0, its seek to x 35.0, z −7 .. 7 | yes | yes |
| HA3 | `b` (BABY zombie) | (16, 4) | the wisp stops in it | yes | yes |
| HA4 | `m` (zombie), never reached | (16, 9) | the missing wisp flies to **x 32.5**; its seek box to **x 38.5, z −6 .. 6** | yes | yes |
| HA4 | `c` (cow, passive), `p` (zombie) | (6, −3), (16, 4) | | yes | yes |
| HA5 | `w` (zombie); four wisps, each stopped in it | (14, 4) | | yes | yes |

**VERTICAL.** The seek box reaches 6 (the Lantern's 7) below the shot: from his eye (dy 2.62) to dy −3.4 (−4.38), below
the floor (one layer at Y 200). It only CHOOSES bodies; it places and reads no block. As in `GATE-revenant-repeater.md`,
**"area reaches below the pad" stays OWED for the seat to rule generally.** Every body stands on his floor, so every aim
point is between dy 1.15 (a cow's middle: 1 + 0.7; not aimed at, it is never chosen) and dy 1.975 (a zombie's), below
his eye.

## SAFETY — 0.000 (S-1 TO S-3)

- **NO row wounds him.** No `rpg damage`, no `damage`, no `kill @s`, no SPAWN (asserted).
- **Every mob is a frozen body a row summons itself**: seven `summon` steps, five adult zombies, one baby zombie and one
  cow, each `NoAI:1b` and tagged `selftest` (asserted). At night (18000) none burns.
- **His own shots**: a shot's trace ignores its caster (READ, `ProjectileFlight.step`: `world.castRay(position, next,
  caster.id(), …)`); the homing pick skips players (`MobHostility.PvpPath.HOMING_PICK`). The Lantern's fire burns the body
  it hits, never him: its payload lands on the struck body.
- **No S-1 term to execute**: no dealer prices damage to him. **THE SUM: 0.000.**

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for the three branches, equal to what the seat diffed; CI green on each
   by `headSha`. `git status --porcelain` prints nothing; `git rev-parse HEAD` equals `feat/homing-aim-gate`'s.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-homing-aim`: `run\world`,
   `run\plugins\Rpg` with their file and copy counts; his player `.dat` with its bytes; **his build file's and accessory
   file's bytes and hash; his profile's `archetypeId`, element and `souls` key.** His build file's bytes before the boot
   EQUAL its bytes after /stop.
5. **The world's saved difficulty**, read from the decompressed `level.dat`, before and after.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a): `tail -n +1 -f <scratchpad>/console.txt |
   ./scripts/dev-server.sh --refresh-content`. The `Done` matched to a log newer than THIS boot's deployed jar.
9. R0 read on this boot's log, R0f included; **"R0 PASSED" in its own message, before he logs in.** His first `joined
   the game` time reported beside R0's.
10. After his `/stop`: the clean-stop lines, no `java` process left; **the feeder stopped and read stopped (step 9a)**;
    his build file, accessory file and profile read again (the profile's `archetypeId` back to what step 4 read).

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/homing-aim-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-homing-aim-r0b.ps1` **7 `PRESENT`, 0 `ABSENT`; then 1 `ABSENT`, 0
  `PRESENT`; then 2 `PRESENT`** (12 lines, the two separators included); `docs/gates/GATE-revenant-repeater-r0b.ps1`
  **13 / 0, 4 / 0, 2 / 0**, unchanged (21 lines). Read offline before commit: see *R0b, RUN BEFORE COMMIT*.
- **D2's lines:** `SELFTEST RUN CAPTURED … builds=[…] souls=<s>` and `SELFTEST RUN RESTORED … souls=<s> … builds=[…]`,
  the two `builds=` fields EQUAL and the two `souls=` fields EQUAL, no `NOT-RESTORED`.
- **R0c, UNCHANGED FROM `GATE-revenant-repeater.md`'s and RECOUNTED** (`ls content/<d>/*.yml | wc -l`, 2026-11-29: the stack
  adds and removes no content file; its one content edit is a comment in `crystal_shard_staff.yml`): `Loaded 13
  abilities, 58 visuals, 5 statuses, 7 elements, 31 enchants, 4 pools, 8 fragments, 7 aspects, 29 weapons, 1 shields, 28
  armor, 5 tools, 8 accessories, 7 mobs, …` (pools, armor and tools as the boot of `32238adb` read them) and
  **`Mint-on-craft: 42 indexed, 42 claiming, of 63 gear definitions`**. **0** `WARN]: [Rpg]` (control: `INFO]: [Rpg]
  Loaded` 1 or more); none of `Refusing`, `Skipping`, `SEVERE`, `Exception`.
- **R0d:** exactly one **`[Rpg] Selftest: dev server, 630 scenarios across 69 gates [melee-cell, …, revenant-repeater,
  homing-aim]`**. Recount: 69 files, 699 keys (`cat GATE-*.yml | grep -cE '^[A-Za-z0-9_-]+:'`), 69 setups, so 630.
  Control: revenant-repeater's 693 + this gate's 6 (its setup, HA1 to HA5) = 699. Controls: `625 scenarios` ABSENT, `68
  gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK (`booting.md` step 5a, W3's VERBATIM form):** with **0 players online**, after `Done` and BEFORE
  "R0 passed", every line of the console column below is appended to the console file, in order, between `say
  PARSECHECK BEGIN` and `say PARSECHECK END`. **PREDICTED:** `[Server] PARSECHECK BEGIN` and `END` both in the log; **the
  control row alone produces a parse error** (`Expected double` at the `~`, with `<--[HERE]`); no other line between
  BEGIN and END carries a parse error's tells (`Unknown or incomplete command`, `Incorrect argument`, `Expected`,
  `Invalid`, `<--[HERE]`). **Any parse error but the control's is an R0 failure: STOP, and Ben does not log in.** The
  wrapped vanilla rows print nothing; the player rows reply as a refusal of the console (`Players only.`, `No player was
  found`), which is a pass when it is no parse error. **A parse proves a command can be read, never that it does what its
  row intends.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (42), AND HOW EACH IS CHECKED

Counted from the file: `grep -oP '^\s+- cmd: ["'"'"']\K.*(?=["'"'"']\r?$)' GATE-homing-aim.yml | sort -u | wc -l` = 42 (25
vanilla, 17 `/rpg`). Every row is fed at R0f, whether or not an earlier boot parsed its form. New to this gate: rows 24
(`rpg give living_lantern`), 27 (`rpg mana refill`), 32 (`rpg souls set 2`), 35 (`l` at (12, 4)) and **39 (the baby,
`IsBaby:1b`)**. `HomingAimGateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` holds the table to the
file.

<!-- PARSE-TABLE-BEGIN -->

| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 2 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 3 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 4 | `item replace entity @s armor.chest from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.chest from entity @s weapon.mainhand` |
| 5 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 6 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 7 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 8 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 9 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 10 | `item replace entity @s weapon.offhand from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s weapon.offhand from entity @s weapon.mainhand` |
| 11 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 12 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 13 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 14 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 15 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 16 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 17 | `rpg critchance -1` | `rpg critchance -1`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 18 | `rpg enchant active 0 0` | `rpg enchant active 0 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 19 | `rpg enchant candidate 0 soul_bank` | `rpg enchant candidate 0 soul_bank`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 20 | `rpg enchant clear` | `rpg enchant clear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 21 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 22 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 23 | `rpg give iron_chestplate` | `rpg give iron_chestplate`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 24 | `rpg give living_lantern` | `rpg give living_lantern`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 25 | `rpg give revenant_repeater` | `rpg give revenant_repeater`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 27 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 28 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 29 | `rpg souls` | `rpg souls`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 30 | `rpg souls set 0` | `rpg souls set 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 31 | `rpg souls set 1` | `rpg souls set 1`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 32 | `rpg souls set 2` | `rpg souls set 2`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 33 | `rpg souls set 4` | `rpg souls set 4`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 34 | `summon cow ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,Tags:["c","selftest"]}` | `execute if entity @s run summon cow ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,Tags:["c","selftest"]}` |
| 35 | `summon zombie ~12 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["l","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~12 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["l","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 36 | `summon zombie ~14 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["w","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~14 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["w","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 37 | `summon zombie ~16 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["h","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~16 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["h","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 38 | `summon zombie ~16 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["p","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~16 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["p","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 39 | `summon zombie ~16 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:1b,Tags:["b","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~16 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:1b,Tags:["b","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 40 | `summon zombie ~16 ~ ~9 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["m","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~16 ~ ~9 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["m","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 41 | `time set 18000` | `execute if entity @s run time set 18000` |
| 42 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |

<!-- PARSE-TABLE-END -->

## THE CLOCK

The server tick; a `wait: N` resumes exactly N ticks later; steps with no wait between them run in one tick. **A
right-click's cast lands in the press's tick** (READ on the boot of `1f93b036`), so a press's `COOLDOWN start` carries
the press's tick, **T**. **A shot's first segment is traced on the launch frame** (READ, `ProjectileFlight.launch` calls
`step` inline), so a hit on segment `k` (0-based) prints `tick=T+k`: **a Repeater hit lies in T .. T + 25** (26
segments), **a Lantern hit in T .. T + 79** (80). The fixture's figures are given beside each (EXECUTED,
`HomingAimPointTest.theGatesFlights`); the boot's are a reading inside the range. A `REPLY` belongs to the earliest
unanswered command whose text it answers (P-R1).

## THE LINES (trace is on: the setup turns it on)

- **THE NEW LINE (H3), on every homing hit, under trace (`CombatWorld.traceNamed`, mobtrace):** **`HOMING hit
  shooter=<him> victim=<kind> aimY=<a> feetY=<f> height=<h> hitY=<y> tick=<t>`**, every height to three places.
  - `victim` is the struck body's type, as PLAYERHIT names it (`zombie`; a baby zombie is a `zombie`).
  - **`aimY`, `feetY`, `height` are the STRUCK body's snapshot**, captured by the hit's own trace on that tick:
    `bodyAimPoint().y()`, `position().y()` and the bounding box's height (`BukkitCombatant`:
    `entity.getBoundingBox().getHeight()`). `aimY = feetY + height × 0.5`.
  - **`hitY` is THE IMPACT: the `RayHit`'s point**, which `PaperCombatWorld.castRay` takes from the trace's
    `RayTraceResult.getHitPosition()` at `RAY_SIZE` 0 (READ): where this tick's segment ENTERS the body's box (INFERRED
    from Bukkit's box ray trace; the fixture models exactly that). It is NOT the aim point: a shot turning toward the
    middle meets the box's face on its way there.
  - Only a shot with a seek prints it, and only on a body the sides table admits (a hit, not a pass).
- **The aim figures, EXECUTED with the server's heights** (READ, javap: a zombie `sized(0.6f, 1.95f)`, a baby zombie
  `scalable(0.49f, 0.99f)`; the box's height is `(y + (double) h) − y`), at his feet's y of **201.00** (the boot of
  `32238adb`: `PAD stood at=104.50 201.00 -3.50`):
  - **a zombie: `aimY=201.975 feetY=201.000 height=1.950`**, hitY in **(201.4875, 202.950]**;
  - **a baby zombie: `aimY=201.495 feetY=201.000 height=0.990`**, hitY in **(201.2475, 201.990]**.
  - **THE BAND, stated as the seat asked:** hitY INSIDE the body (at most its top) and NEARER THE MIDDLE THAN THE FEET
    (above `feetY + height/4`). **If the pad's `PAD stood` y is not 201.00, every figure moves with it: aimY = feetY +
    0.975 (a baby, + 0.495), the band likewise.**
  - **THE BAND IS A CONTROL, EXECUTED:** a shot steered at the FEET (the code before H1) meets the zombie at **0.121**
    above its feet (`HomingAimPointTest.control_aShotSteeredAtTheFeetLandsBelowTheBand`), outside the band.
- `REPLY "SOULS player=<him> current=<c> max=<m> harvesting=<h> seeded=true"`.
- `COOLDOWN start player=<him> key=<key> base=<b> reduction=<r> ticks=<t> kind=<weapon> tick=<t>`; the Repeater's key
  **`revenant_repeater/right_click`**, the Lantern's **`living_lantern/right_click`**, both `kind=weapon` (READ,
  `CooldownReduction.Kind.WEAPON`: "every weapon trigger's cooldown, any class: a staff").
- `PLAYERHIT … source=<key> target=<uuid> zombie element=<e> sent=<s> crit=false triggerScore=100`.
- `PROBE tag=<x> … <kind> customHP=<h>/<max> … d=<distance>`; `HELDID slot=<n> item=<id> offhand=<id>`; `DROPS
  cleared=<n> pad [...]` at each row start (not predicted beyond its shape).

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST homing-aim <row> START` and its `DONE`. **Every row stages itself:** level 1,
`clear_inventory`, `clear_state` (cooldowns cleared), `accessory: clear`, his class (**ranger**; HA2 **mage**), his
armour and off hand emptied, a full heal; **crit staged away** (`rpg critchance -1`, the gold nugget in the off hand); the
weapon given into an empty hand, held, **score 100**, `rpg enchant clear`. The Repeater rows wear **Soul Bank III** (an
iron chestplate, `soul_bank` level 3, active): **max 30**.

**THE SUMS, every term named (EXECUTED):**
- The Repeater: `sent = (38 × 100/100) × enchant 1 + class 0 + level-1 weapon bonus 0, × charge 1 × crit 1 = 38.000`.
- The Lantern: `sent = (45 × 100/100) × enchant 1 + class 0 + level-1 weapon bonus 0, × charge 1 × crit 1 = 45.000`.
- Bodies: every zombie `max_health 300` → **1500.000**, the baby included (INFERRED: no baby-specific seed; a search for
  `isBaby`, `isAdult` and `Ageable` in main code finds none); the cow → **50.000** (EXECUTED, `MobScaling.maxHealth`). A
  zombie's defence is 0 (READ, SO7R), so a body falls by `sent`.

**THE SOULS RULE (the seat, 2026-11-29, after the Repeater gate's three unpredicted clamps):** every Repeater row ends
with `rpg souls set 0` and a `rpg souls` read (**`… current=0 …`**), so **no `SOULS clamp` line at the start of HA2, HA3,
HA4 or HA5** (READ, `SoulsTransition.reconcile`: a clamp only when the stored souls sit ABOVE the new max). **At HA1's
start, a `SOULS clamp … before=<s> after=0 max=0` line if and only if D2's `CAPTURED … souls=<s>` is above 0** (his own
souls, before the run, against the max 0 the clear leaves); none if it is 0.

### HA1 — THE REPEATER, A ZOMBIE 4 OFF THE LINE: HIT IN THE MIDDLE OF ITS BODY (H1)

- **`… current=1 max=30 harvesting=1 …`**; `PROBE tag=h … zombie customHP=1500.000/1500.000 … d=16.492`.
- **ONE `COOLDOWN start … key=revenant_repeater/right_click base=16 reduction=0 ticks=16 kind=weapon tick=T`.**
- **ONE `HOMING hit shooter=<him> victim=zombie aimY=201.975 feetY=201.000 height=1.950 hitY=<y> tick=<t>`**, **y in
  (201.4875, 202.950]** (the fixture: 202.023), **t in T .. T + 25** (the fixture: T + 13).
- **ONE `PLAYERHIT … source=revenant_repeater/right_click target=<h> zombie element=undead sent=38.000 crit=false
  triggerScore=100`.** After: `h` **1462.000/1500.000**; **`… current=0 max=30 …`**; then `souls set 0`, **`… current=0
  …`**.

### HA2 — THE LIVING LANTERN, A ZOMBIE 4 OFF THE LINE: THE SAME AIM THROUGH THE SHARED STEER (H1)

**CC'S CALL: the Lantern, not the Plume.** It is the other shape the brief names, and it differs from the Repeater on
every axis the steer is fed: speed (0.35 against 1.25), reach (28.0 against 32.5), seek (7 against 6), class and resource
(a mage weapon on mana against a ranger weapon on souls), element (fire). Both reach `ProjectileFlight.steer` through
`CastExecutor`'s one projectile path, so the same aim on both shows the fix is in the shared code, not in a weapon. **The
Plume** would need a bow's draw and release driven, and its 15-block activation puts its turn far from the muzzle; it is
held in core (`HomingAimPointTest.thePlumeHitsAZombieOffTheLineInTheMiddleOfItsBody`: gravity 0.05, hit at 0.900 above
the feet, the band's) and OWED on a boot.
- `HELDID … item=living_lantern offhand=gold_nugget`; `rpg mana refill`; `PROBE tag=l … zombie
  customHP=1500.000/1500.000 … d=12.649`.
- **ONE `COOLDOWN start … key=living_lantern/right_click base=16 reduction=0 ticks=16 kind=weapon tick=T`.**
- **ONE `HOMING hit shooter=<him> victim=zombie aimY=201.975 feetY=201.000 height=1.950 hitY=<y> tick=<t>`**, **y in
  (201.4875, 202.950]** (the fixture: 202.006), **t in T .. T + 79** (the fixture: T + 36).
- **ONE `PLAYERHIT … source=living_lantern/right_click target=<l> zombie element=fire sent=45.000 crit=false
  triggerScore=100`.**
- **`l` is NOT probed after**: fire's burn (EC7R2 read `932.500/1000.000` at +60: the 45 and one burn of 22.5) moves its
  health after the hit, so the hit is read by its two lines alone. Any status or `DOTTICK` line on `l` is fire's, not
  read. No souls line in the row (none is sent).

### HA3 — A SHORT BODY: A BABY ZOMBIE, HIT AT ITS OWN MIDDLE, NOT FLOWN OVER (H1)

- **`… current=1 max=30 …`**; `PROBE tag=b … zombie customHP=1500.000/1500.000 … d=16.492`.
- **ONE `COOLDOWN start … key=revenant_repeater/right_click … kind=weapon tick=T`.**
- **ONE `HOMING hit shooter=<him> victim=zombie aimY=201.495 feetY=201.000 height=0.990 hitY=<y> tick=<t>`**, **y in
  (201.2475, 201.990]** (the fixture: 201.564), **t in T .. T + 25** (the fixture: T + 13). His eye is at 202.620, 0.63
  above the baby's top: the wisp descends into it.
- **ONE `PLAYERHIT … target=<b> zombie element=undead sent=38.000 crit=false triggerScore=100`.** After: `b`
  **1462.000/1500.000**; **`… current=0 …`**; then **`… current=0 …`**.

### HA4 — CHOOSING IS UNCHANGED: 9 OFF IS NOT REACHED; A NEARER PASSIVE COW IS NEVER CHOSEN (H2)

- **`… current=2 max=30 …`**.
- `m` at (16, 9): `PROBE tag=m … 1500.000/1500.000 … d=18.358`; `COOLDOWN start … key=revenant_repeater/right_click`;
  **NO `HOMING hit` line and no PLAYERHIT naming `m`** in that shot's 30 ticks; `m` **1500.000/1500.000** (9 − 0.3 > 6:
  outside the seek box, as `GATE-revenant-repeater.md` RR4 read it).
- `c` (cow) at (6, −3) and `p` at (16, 4): `PROBE tag=c … cow customHP=50.000/50.000 … d=6.708`, `PROBE tag=p … d=16.492`;
  `COOLDOWN start …`; **ONE `HOMING hit shooter=<him> victim=zombie aimY=201.975 feetY=201.000 height=1.950 hitY=<y>
  tick=<t>`**, y in (201.4875, 202.950], t in T .. T + 25; **NO `HOMING hit` line with `victim=cow`**, no PLAYERHIT naming
  `c`; **ONE PLAYERHIT `target=<p> … sent=38.000`**. After: `c` **50.000/50.000**, `p` **1462.000/1500.000**.
- **TWO `COOLDOWN start … key=revenant_repeater/right_click`** in the row; after: **`… current=0 …`** (2 − 2); then
  **`… current=0 …`**.

### HA5 — FOUR DRIVEN SHOTS AT A STANDING ZOMBIE; THE ONE ASK (H1)

AUTO: he presses nothing and is told nothing; no `tell:`, no `hold_only:`. **Four presses at T, T + 20, T + 40, T + 60**
(the cooldown is 16, so each fires), his view set one tick before each.
- `HELDID … item=revenant_repeater offhand=gold_nugget`; **`… current=4 max=30 …`**; `PROBE tag=w … 1500.000/1500.000 …
  d=14.560`.
- **FOUR `COOLDOWN start … key=revenant_repeater/right_click base=16 reduction=0 ticks=16 kind=weapon`, at T, T + 20,
  T + 40, T + 60.**
- **FOUR `HOMING hit shooter=<him> victim=zombie aimY=201.975 feetY=201.000 height=1.950 hitY=<y> tick=<t>`**, each y in
  (201.4875, 202.950] (the fixture: 202.023), the i-th (0 to 3) t in **T + 20i .. T + 20i + 25** (the fixture: T + 20i +
  12; each lands before the next press).
- **FOUR PLAYERHITs `target=<w> zombie element=undead sent=38.000 crit=false triggerScore=100`.** After, 30 ticks past the
  last press: `w` **1348.000/1500.000** (1500 − 4 × 38, EXECUTED); **`… current=0 …`**; then **`… current=0 …`**.
- **THE ASK, 3600 ticks, in the seat's words:** *"Did the wisps fly into the zombie's body instead of its feet?"*
  **PREDICTED: yes.** Answer logged verbatim; anything but a yes or a no, or none, is NOT STATED.

## WHAT ONLY THE BOOT CAN SHOW

- **Where the wisp is SEEN to meet the body** (HA5's ask): the trail is drawn at each segment's start (READ,
  `ProjectileFlight.step`), so the last puff sits up to one segment short of the impact; the client renders it.
- That the server's box entry (`getHitPosition`) is the fixture's: a reading inside the band, not its exact figure.
- That the bounding box's height on the server prints as the arithmetic predicts (`1.950`, `0.990`).
- That the Lantern's slow shot (≈ 36 ticks in flight) reaches `l` as the fixture's does.

## OWED (rows a boot cannot stage here, listed, not skipped)

- **The Dragon's Plume on a boot** (a bow's draw and release; core-held, above).
- **The Crystal Shard Staff and Airburst Flames' bursts on a boot.** Both steer through the same `ProjectileFlight.steer`
  (READ: `CastExecutor` builds their `Seek`s, `seekOf` and the burst's), so H1 reaches them; neither is staged here, and
  `CrystalShardCatchAngleTest`'s catch angles were measured with bodies at the shard's own height (aim = feet = centre:
  unchanged by H1), so **the staff's catch angle from a real eye height under the new aim is UNMEASURED.**
- **A tall body** (an enderman, the Ender Dragon: its parts resolve to the dragon, `LiveTargets.resolve`, whose box height
  the aim halves): the aim point moves far up such a body; not staged.
- **A body above or below him**, and **a moving body**: every body here stands frozen on his floor.
- **Mob shots** (the Phalanx's): unchanged, by the brief (H3; see READS).
- **Area reaches below the pad**, for the seat to rule generally.

## THE STACK'S EARLIER GATES: WHAT H1 TO H3 MOVE THAT THEY READ (the stacked-gate rule)

- **R0d's counts** move (restated above); R0c's do not (no content file is added or removed). Every earlier gate's R0 is
  FROZEN and is not edited.
- **The aim moves no field of any earlier row's lines.** Which body is chosen, the damage, the cooldown and the souls
  are unchanged (H2); whether a hit lands could move only if a shot's turn no longer reached its body, and the
  Repeater's grid reads the same band under the new aim in the server's geometry
  (`HomingAimPointTest.theRepeatersTurnStillReachesEveryOffsetZeroToSix_underTheNewAim`).
- **A NEW LINE appears in every earlier gate that lands a homing hit with trace on**: `HOMING hit …`, beside its
  PLAYERHIT. Swept, 2026-11-29: `grep -lE 'revenant_repeater|living_lantern|dragons_plume|crystal_shard_staff|airburst'
  paper/src/main/resources/selftest/GATE-*.yml` names **12** gates besides this one (breacher-rework, breacher,
  crystal-shard-staff, enchant-columns, focused-beam, knell-beam, living-lantern, loot-roll, mage-guaranteed,
  revenant-repeater, summoner, true-tooltips); some only give or show the weapon. **Whether any of their predictions
  counts EVERY line in a row was NOT searched.** On a re-run of one of them, a `HOMING hit` line is H3's, not a row's
  failure. Not re-run here.
- **The one content edit is a comment** (`crystal_shard_staff.yml`): no tooltip, pool or table line moves, and the golden
  lore is unchanged (the full suite runs `GoldenLoreTest` green on the branch).
- Swept by the greps named; not swept beyond them.

## READS (READ / INFERRED / UNVERIFIED)

- **Body height in the snapshot — READ: it was not carried.** `CombatantSnapshot` held the feet (`position`) and
  `eyeHeight`, no height; **H1 adds `bodyHeight`**, read by `BukkitCombatant.snapshot` from
  `entity.getBoundingBox().getHeight()` on the body's own thread; NaN from every older constructor (the feet).
- **The sight line's end point — READ: the EYE, not the feet.** `ProjectileFlight.nearestMob` traces
  `lineOfSightClear(from, candidate.state().sightPoint())`, and `sightPoint()` is `position + (0, eyeHeight, 0)`. **No
  finding**: it already ends on the body, and H2 leaves it.
- **Which body is chosen — READ, unchanged:** `nearestMob` measures `candidate.state().position().distanceSquared(from)`,
  the feet (pinned by `HomingAimPointTest.theChoiceIsStillMeasuredToTheFeet`).
- **MobShot's aim point — READ: the target's EYE.** `MobShooter` launches at `vec(target.getEyeLocation())` and steers
  each step at `vec(s.target.getEyeLocation())`; `MobShot`'s javadoc: *"Every aim point is a body's EYE"*. Already a body
  point, not the feet: **left as it is** (H3). It is not H1's middle (a player's eye is 1.62 of 1.8): OPEN FOR BEN below.
- **"The impact" — READ / INFERRED:** `ProjectileFlight.step` hands `onImpact` the `RayHit`'s `point()`;
  `PaperCombatWorld.castRay` builds it from `RayTraceResult.getHitPosition()`, `RAY_SIZE` 0 (READ); that position is
  where the segment enters the entity's bounding box (INFERRED, Bukkit's box ray trace; UNVERIFIED in the jar).
- **The bodies' sizes — READ (javap, the pinned server jar):** zombie `0.6 × 1.95`, baby zombie `0.49 × 0.99` (not half a
  zombie), cow `0.9 × 1.4`, silverfish `0.4 × 0.3`.
- **The Lantern's cooldown kind — READ:** `CooldownReduction.Kind.WEAPON` covers every weapon trigger, a staff included.

## CC'S CALLS

- The Living Lantern as the second shape (HA2, above); the baby zombie as the short body (a silverfish is core-held:
  `shortBodiesAreHitAtTheirOwnMiddle`).
- HA5's presses 20 apart, so every press fires and each wisp lands before the next is loosed (one HOMING line a shot,
  unambiguous).
- The ask in the seat's words exactly, with no options appended.
- Every Repeater row ends at 0 souls (the seat's rule, the second of its two forms).
- The trace's form: `traceNamed`'s two-party line (the shooter's name, the body's kind, the server's tick), under
  mobtrace; the victim's snapshot at the hit for aimY, feetY and height; three places.

## OPEN FOR BEN (every placeholder, one list)

- **`AIM_FRACTION` 0.5**, the middle of the body (the seat's placeholder): one constant for every homing shot.
- **Whether mob shots follow H1**: the Phalanx's shot aims at his EYE today (READ), not his middle.
- The ask's wording (the seat's).

## R0b, RUN BEFORE COMMIT

`powershell -File docs\gates\GATE-homing-aim-r0b.ps1 -JarPath paper\target\rpg-0.1.0-SNAPSHOT.jar` on a local `./mvnw
clean package` of this branch's working tree (the full suite green on it: core 2868 run, 1 skipped; storage 108; paper
2554), 2026-11-29: **7 PRESENT / 0 ABSENT; 1 ABSENT / 0 PRESENT; 2 PRESENT** (12 lines), and
`GATE-revenant-repeater-r0b.ps1` **13 / 0, 4 / 0, 2 / 0** (21 lines). Both as predicted. (A reading of a local build, not
of a boot.) **The one ABSENT needle's positive control:** the same text is in master's `crystal_shard_staff.yml`
(`git show master:… | grep -cF` prints 1; the branch's prints 0), so its absence is the edit's, not the needle's.

## READINGS — THE BOOT OF `432d8cd2`, 2026-11-29 (written after the run; nothing above this heading was edited)

**R0 PASSES. HA1 to HA5 all PASS, every field as predicted.** Ben's one answer (HA5): **"yes"**. His feet read **y
201.00** (`SELF … at=104.50 201.00 -3.50`), so every printed figure stands as written.

### THE CHECKLIST, TICKED

1. The seat's approval of `432d8cd21746` (2026-11-29); Ben's own word, "ready".
2. The four heads on origin equal the seat's list: master `33cc5da169b6`, #366 `d70d615e3e51`, #367 `a6a56cc959c3`, #368
   `432d8cd21746`; CI `build` success, push and pull_request, on `d70d615e`, `a6a56cc9`, `432d8cd2` by `headSha`. `git
   status --porcelain` empty; `HEAD` = `432d8cd21746e2d2ace4a868bb32d586a01c00a9`.
3. `java.exe count: 0`; feeders (`tail`) 0.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-11-29-pre-homing-aim`: `run\world files=193 copy=193`,
   `run\plugins\Rpg files=214 copy=214`; his player `.dat` 6241 bytes; build file 775 bytes sha256 `ECE78D65EC2486CB…`;
   accessory file 95 bytes `FF48C3A3E4FB4DD8…`; profile 354 bytes `8FCA18CA39F0F775…`, `archetypeId=mage elementId=fire
   souls=0`.
5. Saved difficulty `normal` (the decompressed `level.dat`), before and after.
6. `config line 12:   dev-pack-on-join: true`; no `run\rpgfight`.
7. "Booting now" sent in its own message, with "do NOT log in until I tell you R0 passed"; the boot ran on Ben's next
   message ("ok").
8. Boot as `tail -n +1 -f <scratchpad>/console.txt | ./scripts/dev-server.sh --refresh-content`; deployed jar 22:19:30;
   `latest.log` first line 22:19:31; `Done (6.655s)` at 22:19:37. *(CC's first wait loop tested a jar name that does not
   exist, fell through at once, and read the previous boot's log (first line 09:12:29, `Build: 32238adb`, 625/68). Those
   lines were recognised as the morning's by their times and voided before any verdict; every R0 line below is from the
   22:19:31 log. An instrument defect, the trap step 5 names.)*
9. R0 read by 22:20:12 with 0 `joined the game` lines. **His first join: 22:20:18, BEFORE "R0 passed" was sent** (it went
   out after the parse check's tally). Dated note, 2026-11-29: every R0 line, R0f included, predates his join by 6 s or
   more; the warning not to log in had been sent; the "R0 passed" message was late, CC's omission in pace. The readings
   are offered under the 2026-11-18 ruling (`GATE-fight-arena.md`), for the seat to confirm.
10. After `/stop` (`Saving players` 22:23:04, `All dimensions are saved` 22:23:05, through `Awaiting termination of I/O
    pool`): `java.exe count: 0`. Feeders before: 1; stopped with step 9a's `kill`; then step 9a's count printed **`0`**.
    Build file 775 bytes `ECE78D65EC2486CB…` and accessory file 95 bytes `FF48C3A3E4FB4DD8…`, **both byte-identical** to
    step 4. Profile 354 bytes `E25760089F8900A9…`, `archetypeId=mage elementId=fire`: it differs from the backup in
    `lastSeenEpochMillis` (the quit save), **`souls` 0 → 9 and `lifetimeXp` 712601 → 712611**, both from his own play
    BEFORE the run (below); D2 restored what it captured. His player `.dat` 6227 bytes.

### R0 — PASS

- R0a `[Rpg] Build: 432d8cd2`.
- R0b on the deployed jar: `GATE-homing-aim-r0b.ps1` **7 PRESENT / 1 ABSENT / 2 PRESENT** (12 lines);
  `GATE-revenant-repeater-r0b.ps1` 13 / 4 / 2 (21 lines), unchanged.
- R0c `Loaded 13 abilities, 58 visuals, 5 statuses, 7 elements, 31 enchants, 4 pools, 8 fragments, 7 aspects, 29
  weapons, 1 shields, 28 armor, 5 tools, 8 accessories, 7 mobs, …`; `Mint-on-craft: 42 indexed, 42 claiming, of 63 gear
  definitions`; `WARN]: [Rpg]` 0 (control `INFO]: [Rpg] Loaded` 7); `Refusing`, `Skipping`, `SEVERE`, `Exception` 0 each.
- R0d one `[Rpg] Selftest: dev server, 630 scenarios across 69 gates [melee-cell, …, revenant-repeater, homing-aim]`;
  `625 scenarios` 0, `68 gates` 0.
- R0e `FIGHTWORLD sweep … folders=0`; `deleting` 0, `orphan` 0.
- **R0f — PASS**, 0 players online, 45 lines fed in order (BEGIN, the control, the table's 25 wrapped vanilla and 17
  player rows, END), extracted from the table's console column: **the control alone failed to parse** (`Expected double`
  / `…dz=4]<--[HERE]`). Tells in the slice: `Unknown or incomplete command` 0, `Incorrect argument` 0, `Invalid` 0,
  `Expected` 1, `<--[HERE]` 1. The wrapped vanilla rows printed nothing; the player rows replied `Players only.` x15, `Run
  this as a player.` x1, `No player was found` x1. `[Server] PARSECHECK BEGIN` and `END` both logged at 22:20:12.
- D2's lines: `CAPTURED … souls=9` and `RESTORED … souls=9`, **the two `builds=` fields EQUAL** (compared as strings,
  216 characters); 0 `NOT-RESTORED`; `RESTORED … cell=mage/fire … difficulty=NORMAL … accessories=[-,-,-,-]`. The run:
  `RUN START homing-aim rows=5 selftest=432d8cd2`, `RUN FINISHED`.
- **The souls rule's HA1-start line, as predicted for a capture above 0:** `SOULS clamp player=BaronVonYeetus before=9
  after=0 max=0 tick=3384`; no other `SOULS clamp` line in the log.
- The setup: `PAD stood at=104.50 201.00 -3.50 yaw=-90.000 pitch=0.000`; **`PREFLIGHT ok box=-2..40 east -12..12 south
  air=2150/2150 floor solid=1075/1075`**; `DIFFICULTY found=NORMAL set=NORMAL`; `ITEMS cleared=1 pad [rotten_flesh x1]`.

### THE ROWS

Every HOMING line reads `shooter=BaronVonYeetus victim=zombie`. Every PLAYERHIT is `… zombie element=undead sent=38.000
crit=false triggerScore=100` (`source=revenant_repeater/right_click`) unless named otherwise; its target is the probed
body's UUID. **The fraction** is (hitY − feetY) / height, EXECUTED: where the impact sits up the body.

| row | COOLDOWN tick T | HOMING hit line (aimY feetY height hitY tick) | t − T | fraction | PLAYERHIT | body before → after |
|---|---|---|---|---|---|---|
| HA1 `h` | 3478 | `aimY=201.975 feetY=201.000 height=1.950 hitY=202.023 tick=3492` | 14 | 0.5246 | `target=7f606d7b…` 38.000 | 1500.000 → **1462.000** |
| HA2 `l` | 3549 (`living_lantern`) | `aimY=201.975 feetY=201.000 height=1.950 hitY=202.004 tick=3586` | 37 | 0.5149 | `source=living_lantern/right_click target=77f669c2… element=fire sent=45.000` | 1500.000 → not probed (fire) |
| HA3 `b` | 3694 | `aimY=201.495 feetY=201.000 height=0.990 hitY=201.564 tick=3708` | 14 | 0.5697 | `target=3b8a608b…` 38.000 | 1500.000 → **1462.000** |
| HA4 `p` | 3840 | `aimY=201.975 feetY=201.000 height=1.950 hitY=202.023 tick=3854` | 14 | 0.5246 | `target=f4e7979f…` 38.000 | 1500.000 → **1462.000** |
| HA5 `w` #0 | 3925 | `… hitY=202.023 tick=3938` | 13 | 0.5246 | `target=b9d63414…` | |
| HA5 `w` #1 | 3945 | `… hitY=202.023 tick=3958` | 13 | 0.5246 | `target=b9d63414…` | |
| HA5 `w` #2 | 3965 | `… hitY=202.023 tick=3978` | 13 | 0.5246 | `target=b9d63414…` | |
| HA5 `w` #3 | 3985 | `… hitY=202.023 tick=3998` | 13 | 0.5246 | `target=b9d63414…` | 1500.000 → **1348.000** |

(HA5's cells elide `aimY=201.975 feetY=201.000 height=1.950`, which each line carries.) Every `COOLDOWN start` reads
`base=16 reduction=0 ticks=16 kind=weapon`. **8 `HOMING hit` lines in the log, 8 PLAYERHITs, every hitY inside its band.**

- **HA1 — PASS.** `HELDID slot=0 item=revenant_repeater offhand=gold_nugget`; `current=1 max=30 harvesting=1`; `PROBE
  tag=h … customHP=1500.000/1500.000 … d=16.492 dy=0.000`; one COOLDOWN, one HOMING (hitY 202.023 in (201.4875,
  202.950]; the fixture's figure exactly), one PLAYERHIT; after `1462.000/1500.000`; `current=0`; `souls set 0`,
  `current=0`.
- **HA2 — PASS.** `HELDID slot=0 item=living_lantern offhand=gold_nugget`; `Mana refilled to 100.`; `PROBE tag=l …
  1500.000/1500.000 … d=12.649`; one COOLDOWN (`living_lantern/right_click`), one HOMING (hitY 202.004 in the band; the
  fixture read 202.006), one PLAYERHIT `element=fire sent=45.000`. Two `DOTTICK … status=scorch … sent=22.500` on `l`
  after (fire's, not read, as written). No souls line.
- **HA3 — PASS.** `current=1`; `PROBE tag=b … 1500.000/1500.000 … d=16.492`; one COOLDOWN, **one HOMING at the baby's own
  middle: aimY=201.495 height=0.990**, hitY 201.564 in (201.2475, 201.990] (the fixture's figure exactly), one
  PLAYERHIT; after `1462.000/1500.000` (the baby's seed equals the adult's, as INFERRED); `current=0`, `current=0`.
- **HA4 — PASS.** `current=2`. `m`: `PROBE tag=m … 1500.000/1500.000 … d=18.358`; COOLDOWN at 3779; **no HOMING line and
  no PLAYERHIT between it and the next press**; `m` `1500.000/1500.000` after. `c` and `p`: `PROBE tag=c … cow
  customHP=50.000/50.000 … d=6.708`, `PROBE tag=p … d=16.492`; COOLDOWN at 3840; one HOMING (`victim=zombie`; the
  PLAYERHIT's target is `p`'s UUID); **0 lines with `victim=cow`, 0 PLAYERHITs naming `c` or `m`**; after `c`
  `50.000/50.000`, `p` `1462.000/1500.000`. Two COOLDOWNs in the row; `current=0`, `current=0`.
- **HA5 — PASS.** `HELDID slot=0 item=revenant_repeater offhand=gold_nugget`; `current=4`; `PROBE tag=w …
  1500.000/1500.000 … d=14.560`; **four COOLDOWNs at T, T + 20, T + 40, T + 60** (3925, 3945, 3965, 3985); four HOMING
  lines, the i-th at T + 20i + 13, each before the next press; four PLAYERHITs; after `1348.000/1500.000`; `current=0`,
  `current=0`. **THE ASK:** `ASK 1 question="Did the wisps fly into the zombie's body instead of its feet?" answer="yes"
  ticks=67`. **Ben: "yes".**

### OBSERVED, NOT PREDICTED

- **Every hit landed one tick later than the fixture's figure** (T + 14 against T + 13; the Lantern's T + 37 against
  T + 36; HA5's T + 20i + 13 against + 12), inside every predicted range. The same one-tick offset in all eight; not
  explained here. *(A reading for the seat, not a miss: the prediction was the range.)*
- **The fraction sits above one half on every body** (0.5246, 0.5149, 0.5697): a shot coming down from his eye (202.620)
  and turning toward the middle meets the box's face before the middle, so the impact is at or above it, as THE LINES
  say (`hitY` is where the segment enters the box, INFERRED; the fixture models that and read the same figures).
- **His own play before the run** (22:20:23 to 22:22:26, between his join and `/rpg selftest homing-aim`): `/gamemode
  survival`, then `/rpg souls set 30`, `/rpg spawn knell` (died 22:21:37), `/give … cooked_beef 54`, `/rpg spawn knell
  500` (died 22:22:02). That is where `CAPTURED … souls=9`, the profile's `souls=9` and `lifetimeXp +10` came from; the
  gate's HA1-start clamp took the 9 to 0 as predicted, and D2 restored 9.

## THE SEAT'S RULING ON THE READINGS, 2026-11-29 (appended after the merge; nothing above was edited)

- **R0 PASS** (R0f: the control alone failed to parse). **HA1 to HA5 PASS**, every hitY inside its band (fractions
  0.5246, 0.5149, 0.5697, 0.5246, and 0.5246 four times). Ben's one answer (HA5): **"yes"**.
- **BEN JOINED AT 22:20:18, BEFORE "R0 passed" WAS SENT. THE READINGS STAND**, on the recorded facts: every R0 line, the
  parse check's BEGIN and END included, was logged by 22:20:12 with 0 `joined the game` lines before it; the run itself
  was typed after his login. What the order rule protects (R0 read with nobody online, and no reading taken before his
  login) held. **What was breached is the message order, and it is recorded as such, not waved away.** The rule for the
  next boot is in `.claude/rules/booting.md`, the dated note of 2026-11-29 at its end.
- **Observed and accepted, no miss:** every hit one tick later than the fixture's figure, inside the predicted window
  (**OWED: explain the one tick**); impacts a little above the middle (the shot meets the box's face first); Ben's own
  play before the run (souls 9 captured, 9 restored).
- **The faulty first wait loop** (a jar name that does not exist; the morning's log read and voided) is the **fourth**
  time a previous boot's log was nearly read. Its named step is in the same `booting.md` note.

## THE MERGE OF #366 TO #368, 2026-11-29

Ben, verbatim: **"good to merge"**, with the seat's merge approval of the same day. Origin read before the first squash:
master `33cc5da169b6`; original tips #366 `d70d615e3e51`, #367 `a6a56cc959c3`, #368 `a8a466451e69`, all as the seat
listed. Bottom-up, each squash bound by `--match-head-commit`, each PR's checks read on that head immediately before
(`build` COMPLETED SUCCESS, push and pull_request), each rebase `--onto` from the ORIGINAL tip (recorded before the first
squash) with patch ids equal and the tree equal, each next PR retargeted to master before its base was deleted.

| PR | squashed head | squash | check-absorbed.sh |
|---|---|---|---|
| #366 | `d70d615e` (no rebase) | `b970da90` | control PASS; ABSORBED at `b970da90` |
| #367 | `e59bce9f` (from `a6a56cc9`, 2 commits) | `39448ddd` | control PASS; ABSORBED at `39448ddd` |
| #368 | `5210daf2` (from `a8a46645`, 2 commits) | `928290b3` | control PASS; ABSORBED at `928290b3` |

**`origin/master^{tree}` = `1bed24adbc697bcfb329c26ca14f1ec050702558`, the readings head's tree.** #368's squash
subject carries no "(NOT RUN)". No CI run was re-run. **Merge defects: none found**; every step went as written, and no
STOP was raised.

## NOTE, 2026-12-04: HA3'S FIGURES ARE 26.1.2'S GEOMETRY (appended; nothing above is edited; no new row)

The update to 26.3 (the seat's P3). **HA3's predicted and read figures stand as they were, for 26.1.2:**
`height=0.990`, `aimY=201.495`, and the band 201.2475 to 201.990.

**On 26.3 the baby zombie is 0.98 tall.** READ, javap, `Zombie.<clinit>` of the 26.3 server jar (Paper 26.3 build 273):
`BABY_DIMENSIONS = scalable(0.49f, 0.98f)`, eye height 0.775 unchanged. 26.1.2 read `0.99f`.

**Re-executed for 26.3** in `HomingAimGateArithmeticTest` (branch `test/homing-baby-0.98`):
`aimY=201.490 feetY=201.000 height=0.980`, and the band 201.2450 to 201.980. The test reads the figures by running the
same expressions at `0.98f`.

**Our code holds no 0.99.** Homing aim reads the body's height live (`CombatantSnapshot.bodyHeight`, from the entity's
box), so only these figures move. **HA3's 0.564 hit still lies inside the 26.3 band.** Nothing above is re-run or
re-ruled.
