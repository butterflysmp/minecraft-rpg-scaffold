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
