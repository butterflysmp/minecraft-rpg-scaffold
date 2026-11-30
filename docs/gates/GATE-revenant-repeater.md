# GATE — THE REVENANT REPEATER: NO QUIVER, A SOUL A SHOT, A HOMING WISP; AND UM4R (2026-11-29)

**Status: NOT RUN.** From the review seat's brief of 2026-11-29 (K1 to K3, R1 to R6). The scenario is
`paper/src/main/resources/selftest/GATE-revenant-repeater.yml`. The stack, in order, each branch on the one before:
`docs/undead-melee-merge-notes` (#362), `feat/gate-tooling-2` (K1, K2), `feat/revenant-repeater` (R1 to R6), and this
gate's branch, `feat/revenant-repeater-gate`, last. **Every prediction below was written before any boot.** No boot
without Ben's own "ready" and the seat's approval of this gate from origin. The queue, the lint, the safety shape, UM4R's
staging and the parse table are held by `RevenantRepeaterGateCommandTest`; every figure is EXECUTED in
`RevenantRepeaterGateArithmeticTest`; the mechanisms are unit-held in `RevenantRepeaterContentTest`,
`RevenantShotCostTest`, `RevenantWispHomingTest`, `SwingTickReadLintTest` and `RowStartDropClearTest`.

**GAME MODE: SURVIVAL.** **Every row is AUTO** (the seat's D1, 2026-11-29: RR5 was Ben's held fire, and is now driven);
**RR5 asks ONE question**, of what he watched.

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest revenant-repeater
```

- Typed ALONE. Its setup takes him to the pad; he may stand anywhere when he types it.
- **He presses nothing.** In RR5 he watches the driver's six presses, then answers **ONE question** (below). Then `/stop`.
- Rows set his class to ranger (`class:`), and UM4R picks the Undead Melee cell, two fragments and an aspect in his
  Build screen; the run's restore puts his builds (`builds=`), his class and his souls (`souls=`) back. Nothing is asked
  of his ground, position, inventory, builds or accessories.

**How long it runs (an ESTIMATE, the sum of the scenario's `wait:` steps, 861 ticks, not a measurement;
`awk '/^  - wait:/{s+=$3} END{print s}'` over the scenario, recounted 2026-11-29 after D1; 966 before it, when RR5
waited 200 for his hands):** about 43 seconds, plus each row's CLEAN and his one answer.

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, in blocks; dy 0 is the floor's level, his feet stand at dy 1,
his eye at dy 2.62. **Every row begins at F** (the row-start clean teleports him to the pad's stand point, READ in
`GATE-undead-melee.md`) and faces east. A summon at `~d ~ ~e` stands at his feet + (d, e).

**The two boxes.** The pad's INTERIOR: **x −2.5 .. 45.5, z −13.5 .. 13.5** (`SelfTestPadShape` X1, X2, Z1, Z2). The
`preflight: "-2 -12 40 12"` (**CC'S CALL: GATE-souls-2's `30` widened east to `40`**, so the wisp's whole flight is
measured; the setup is otherwise souls-2's step for step): **x −2.5 .. 40.5, z −12.5 .. 12.5**. Every reach lies in both.

**THE WISP'S REACH** (READ, `ProjectileFlight.step`): one traced segment a tick, `elapsed` 0 to 25, expiring after the
26th: **26 × 1.25 = 32.5 blocks** of path from his eye. **Its seek is a BOX of half-extent 6 round the wisp** (READ,
`PaperCombatWorld.combatantsNear` is `World#getNearbyEntities(center, 6, 6, 6)`), so the furthest a seek can look is
x 32.5 + 6 = **38.5**, z **−6 .. 6** off a straight flight.

| row | what | where, from F | reach, from F | interior? | preflight? |
|---|---|---|---|---|---|
| all | him | F (0, 0), facing east | | yes | yes |
| RR2, RR3, RR6 | `t`, `d`, `k` | (8, 0) | the wisp stops in it at x ≈ 7.7 | yes | yes |
| RR4 | `h` (zombie) | (16, 4) | | yes | yes |
| RR4 | `m` (zombie), never reached | (16, 9) | the missing wisp flies to **x 32.5**; its seek box to **x 38.5, z −6 .. 6** | yes | yes |
| RR4 | `c` (cow, passive), `p` (zombie) | (6, −3), (16, 4) | | yes | yes |
| RR5 | `w`; him at F, his view set east (yaw −90, pitch 0) one tick before each of the six presses | (14, 4) | four wisps, each stopped in `w`; the two refused presses fire nothing | yes | yes |
| any | a wisp that hits nothing | | x ≤ 32.5 (and its impact visual there); seek to x 38.5 | yes | yes |
| UM4R | `z`; Sunder's dash and its two landing bursts (half-extent 3.0 and 3.0) | (6, 0); he lands near x 5.7 | **x 2 .. 9, z −3 .. 3** | yes | yes |

**VERTICAL.** The seek box reaches 6 below the wisp: from his eye (dy 2.62) to dy −3.4, below the floor (one layer of
stone at Y 200). It only CHOOSES bodies; it places and reads no block. As in `GATE-undead-melee.md` (accepted there by
the seat because the pad stands at Y 200, G1), and **"area reaches below the pad" stays OWED for the seat to rule
generally.**

## SAFETY — 0.000 (S-1 TO S-3)

- **NO row wounds him.** No `rpg damage`, no `damage`, no `kill @s`, no SPAWN (asserted).
- **Every mob is a frozen body a row summons itself**: ten `summon` steps, nine zombies and one cow, each `NoAI:1b` and
  tagged `selftest` (asserted). At night (18000) none burns.
- **His own shots**: a wisp's trace ignores its caster (READ, `ProjectileFlight.step`: `world.castRay(position, next,
  caster.id(), …)`); MOB side only. UM4R's Sunder: no fall damage by its own rule, and a burst never hits its caster
  (READ in `GATE-undead-melee.md`).
- **No S-1 term to execute**: no dealer prices damage to him. **THE SUM: 0.000.**

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for the four branches, equal to what the seat diffed; CI green on each
   by `headSha`. `git status --porcelain` prints nothing; `git rev-parse HEAD` equals `feat/revenant-repeater-gate`'s.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-revenant-repeater`:
   `run\world`, `run\plugins\Rpg` with their file and copy counts; his player `.dat` with its bytes; **his build file's
   and accessory file's bytes and hash; his profile's `archetypeId`, element and `souls` key.** His build file's bytes
   before the boot EQUAL its bytes after /stop.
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

- **R0a:** `[Rpg] Build: <sha>`, `feat/revenant-repeater-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-revenant-repeater-r0b.ps1` **13 `PRESENT`, 0 `ABSENT`; then 4 `ABSENT`,
  0 `PRESENT`; then 2 `PRESENT`** (21 lines, the two separators included); `docs/gates/GATE-undead-melee-r0b.ps1` **16 /
  0, 3 / 0, 2 / 0**, unchanged. Read offline before commit: see *R0b, RUN BEFORE COMMIT*.
- **D2's lines:** `SELFTEST RUN CAPTURED … builds=[…] souls=<s>` and `SELFTEST RUN RESTORED … souls=<s> … builds=[…]`,
  the two `builds=` fields EQUAL and the two `souls=` fields EQUAL, no `NOT-RESTORED`.
- **R0c, RECOUNTED from the content directories** (`ls content/<d>/*.yml | wc -l`, 2026-11-29; the stack adds 1 weapon
  and 3 visuals and nothing else the line counts): `Loaded 13 abilities, 58 visuals, 5 statuses, 7 elements, 31 enchants,
  4 pools, 8 fragments, 7 aspects, 29 weapons, 1 shields, 28 armor, 5 tools, 8 accessories, 7 mobs, …` (pools, shields,
  armor and tools as the boot of `1f93b036` read them; no branch here moves them) and **`Mint-on-craft: 42 indexed, 42
  claiming, of 63 gear definitions`** (EXECUTED, `BootCountLinesTest`: the Repeater claims no craft). **0** `WARN]:
  [Rpg]` (control: `INFO]: [Rpg] Loaded` 1 or more); none of `Refusing`, `Skipping`, `SEVERE`, `Exception`.
- **R0d:** exactly one **`[Rpg] Selftest: dev server, 625 scenarios across 68 gates [melee-cell, …, undead-melee,
  revenant-repeater]`**. Recount: 68 files, 693 keys (`cat GATE-*.yml | grep -cE '^[A-Za-z0-9_-]+:'`), 68 setups, so
  625. Control: undead-melee's 685 + this gate's 8 (its setup, RR1 to RR6, UM4R) = 693. Controls: `618 scenarios`
  ABSENT, `67 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK (`booting.md` step 5a, W3's VERBATIM form):** with **0 players online**, after `Done` and BEFORE
  "R0 passed", every line of the console column below is appended to the console file, in order, between `say
  PARSECHECK BEGIN` and `say PARSECHECK END`. **PREDICTED:** `[Server] PARSECHECK BEGIN` and `END` both in the log; **the
  control row alone produces a parse error** (`Expected double` at the `~`, with `<--[HERE]`); no other line between
  BEGIN and END carries a parse error's tells (`Unknown or incomplete command`, `Incorrect argument`, `Expected`,
  `Invalid`, `<--[HERE]`). **Any parse error but the control's is an R0 failure: STOP, and Ben does not log in.** The
  wrapped vanilla rows print nothing; the player rows reply as a refusal of the console (`Players only.`, `Run this as a
  player.`, `No player was found`), which is a pass when it is no parse error. **A parse proves a command can be read,
  never that it does what its row intends.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (48), AND HOW EACH IS CHECKED

Counted from the file: `grep -oP '^\s+- cmd: ["'"'"']\K.*(?=["'"'"']\r?$)' GATE-revenant-repeater.yml | sort -u | wc -l`
= 48 (27 vanilla, 21 `/rpg` or `/build`). Every row is fed at R0f, whether or not an earlier boot parsed its form. `RevenantRepeaterGateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim`
holds the table to the file.

<!-- PARSE-TABLE-BEGIN -->

| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `build` | `build`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 2 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 3 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 4 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 5 | `item replace entity @s armor.chest from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.chest from entity @s weapon.mainhand` |
| 6 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 7 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 8 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 9 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 10 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 11 | `item replace entity @s weapon.offhand from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s weapon.offhand from entity @s weapon.mainhand` |
| 12 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 13 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 14 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 15 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 16 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 17 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 18 | `rpg critchance -1` | `rpg critchance -1`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 19 | `rpg enchant active 0 0` | `rpg enchant active 0 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 20 | `rpg enchant candidate 0 soul_bank` | `rpg enchant candidate 0 soul_bank`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 21 | `rpg enchant clear` | `rpg enchant clear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 22 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 23 | `rpg enchant pool` | `rpg enchant pool`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 24 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 25 | `rpg give iron_chestplate` | `rpg give iron_chestplate`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `rpg give revenant_repeater` | `rpg give revenant_repeater`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 27 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 28 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 29 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 30 | `rpg souls` | `rpg souls`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 31 | `rpg souls set 0` | `rpg souls set 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 32 | `rpg souls set 1` | `rpg souls set 1`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 33 | `rpg souls set 10` | `rpg souls set 10`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 34 | `rpg souls set 19` | `rpg souls set 19`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 35 | `rpg souls set 25` | `rpg souls set 25`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 36 | `rpg souls set 4` | `rpg souls set 4`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 37 | `rpg souls set 5` | `rpg souls set 5`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 38 | `summon cow ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,Tags:["c","selftest"]}` | `execute if entity @s run summon cow ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,Tags:["c","selftest"]}` |
| 39 | `summon zombie ~14 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["w","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~14 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["w","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 40 | `summon zombie ~16 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["h","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~16 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["h","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 41 | `summon zombie ~16 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["p","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~16 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["p","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 42 | `summon zombie ~16 ~ ~9 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["m","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~16 ~ ~9 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["m","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 43 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["z","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["z","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 44 | `summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["d","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["d","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 45 | `summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["k","selftest"],attributes:[{id:"minecraft:max_health",base:1.0}],Health:1.0f}` | `execute if entity @s run summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["k","selftest"],attributes:[{id:"minecraft:max_health",base:1.0}],Health:1.0f}` |
| 46 | `summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["t","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` | `execute if entity @s run summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["t","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}` |
| 47 | `time set 18000` | `execute if entity @s run time set 18000` |
| 48 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |


<!-- PARSE-TABLE-END -->

## THE CLOCK

The server tick; a `wait: N` resumes exactly N ticks later; steps with no wait between them run in one tick. **A
right-click's cast lands in the press's tick; a swing's lands ONE TICK AFTER it** (READ on the boot of `1f93b036`, UM3
against UM4; K1's lint, `READ_IN_SWING_TICK`, holds every row here to it). A hit, a death and its `SOULS gain` line carry
the hit's tick or one after (a RANGE). A reconcile pass runs within 5 ticks of an `item replace`; each `rpg souls` after
a staging change follows a `wait: 10`. A `REPLY` belongs to the earliest unanswered command whose text it answers
(P-R1). **Mana a tick after a spend carries a tick of regeneration** (0.05, `RpgPlugin.MANA_PER_TICK`; EXECUTED).

## THE LINES (trace is on: the setup turns it on)

- `REPLY "SOULS player=<him> current=<c> max=<m> harvesting=<h> seeded=true"`; `SOULS gain player=<him> victim=<kind>
  harvesting=<h> before=<b> after=<a> max=<m> tick=<t>`.
- `COOLDOWN start player=<him> key=<key> base=<b> reduction=<r> ticks=<t> kind=<weapon|active> tick=<t>`; the
  Repeater's key is **`revenant_repeater/right_click`**.
- `PLAYERHIT … source=revenant_repeater/right_click target=<tag> zombie element=undead sent=<s> crit=false
  triggerScore=100`.
- `PROBE tag=<x> … <kind> customHP=<h>/<max> … d=<distance>`; `MANA current=<c> max=<m> tick=<t>`; `HELDID slot=<n>
  item=<id> offhand=<id>`; the DUMP's lore lines; the `rpg enchant pool` replies `Pool:`, `Unique pool:`, `Weapon pool:`.
- **K2's new row-start line, after CLEAN and LINGER:** `DROPS cleared=<n> pad [<type> x<k>, …]`. Not predicted per row
  beyond its shape (a zombie's loot can roll none); RR2's first is **`DROPS cleared=0 pad []`** (RR1 kills nothing).

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST revenant-repeater <row> START` and its `DONE`. **Every row stages itself:**
level 1, `clear_inventory`, `clear_state` (cooldowns cleared), `accessory: clear`, **`class: ranger`** (UM4R: the Undead
Melee cell), his armour and off hand emptied, a full heal; **crit staged away** (`rpg critchance -1`, the gold nugget in
the off hand); the Repeater given into an empty hand, held, **score 100**, `rpg enchant clear`. **THE SUM, every term
named (EXECUTED):** `sent = (38 × 100/100) × enchant 1 + class 0 + level-1 weapon bonus 0, × charge 1 × crit 1 =
38.000`. A zombie's defence is 0 (READ, SO7R), so a body falls by `sent`. Bodies: `max_health 300` → **1500.000**,
`max_health 1` → **5.000**, the cow → **50.000** (EXECUTED, `MobScaling.maxHealth`). **Soul Bank III** (an iron
chestplate, `soul_bank` level 3, active, worn) gives **max 30**. Undead applies **no status** (`undead.yml`): **no status
line** in any row.

### RR1 — THE TOOLTIP WHOLE; HIS SOULS WITH IT HELD; THE POOLS (R1, R3, R6)

- `HELDID … item=revenant_repeater offhand=gold_nugget`.
- **The DUMP's lore, whole** (EXECUTED, `RevenantRepeaterContentTest.theTooltipWhole_beside_theBoltors`): **`Undead`,
  `Gear Score: 100`, `""`, `Ranged Damage: 38`, `Attack Speed: 1.3`, `+1 Soul Harvesting`, `""`, `It holds no bolts.`,
  `It fires what it has kept.`, `""`, `Rare Ranged Weapon`.** **No `Quiver:` line, no reload line** (the Boltor's reads
  `Quiver: --/8`; no weapon tooltip carries a reload line: reload time is a stats-sheet line, gated on `hasQuiver`).
- **`… current=0 max=0 harvesting=1 seeded=true`** (the Repeater's own harvesting in his main hand; no Soul Bank).
- **`Pool: power, unbreaking`**, **`Unique pool: `**, **`Weapon pool: `** (EXECUTED; the Boltor's `Pool: deft_hands,
  expanded_quiver, power, unbreaking`: the two quiver enchants alone are filtered, by `requires: quiver` and `requires:
  reload`).

### RR2 — AT 0 SOULS NOTHING FIRES AND NO COOLDOWN STARTS; ONE SOUL FIRES AT ONCE; AT MAX 0 THE SAME (R2)

- **`… current=0 max=30 harvesting=1 …`**; `PROBE tag=t … zombie customHP=1500.000/1500.000 … d=8.000`.
- **The press at 0 souls: REFUSED.** No `COOLDOWN start … key=revenant_repeater/right_click`, no PLAYERHIT; **`…
  current=0 …`**; `t` **1500.000/1500.000**. **What he is shown: NOTHING** (READ, `RpgListeners`'s right-click path: the
  Repeater's shot is a basic attack, `DamagePayload.isBasicAttack`, so `firesABasicAttack` returns before the
  `InsufficientResource` arm's chat line; no sound, no visual: `on_cast` runs only on a cast).
- `rpg souls set 1` (**`… current=1 max=30 …`**); the press, AT ONCE, no cooldown cleared: it FIRES, the reading that the
  refusal started none. **ONE `COOLDOWN start player=<him> key=revenant_repeater/right_click base=16 reduction=0
  ticks=16 kind=weapon tick=<t>`**; **ONE `PLAYERHIT … target=<t> zombie element=undead sent=38.000 crit=false
  triggerScore=100`**; **`… current=0 max=30 …`**; `t` **1462.000/1500.000**.
- The chestplate off: **`… current=0 max=0 harvesting=1 …`**; `clear_state`; the press: **no `COOLDOWN start`, no
  PLAYERHIT**; `… current=0 …`; `t` **1462.000/1500.000**. **In the whole row: exactly ONE `COOLDOWN start …
  key=revenant_repeater/right_click`.**

### RR3 — ONE SHOT AT 5 SOULS (R2, R4)

- **`… current=5 max=30 …`**; `PROBE tag=d … 1500.000/1500.000 … d=8.000`.
- **`COOLDOWN start … key=revenant_repeater/right_click base=16 reduction=0 ticks=16 kind=weapon`**, in the press's tick;
  **`PLAYERHIT … target=<d> zombie element=undead sent=38.000 crit=false triggerScore=100`**; no status line. After:
  **`… current=4 …`**; `d` **1462.000/1500.000**.

### RR4 — THE SEEK: 4 OFF IS REACHED, 9 OFF IS NOT, A NEARER PASSIVE COW IS NEVER CHOSEN (R4)

Three shots, 41 ticks apart (each `wait: 30`, then the next body's `wait: 10` and the turn's `wait: 1`), so each starts off cooldown. **EXECUTED in the
server's box shape** (`RevenantWispHomingTest.theGatesBodies`, `FakeWorld.boxSearch`).
- **`… current=10 max=30 …`**.
- `h` at (16, 4): `PROBE tag=h … 1500.000/1500.000 … d=16.492`; **`PLAYERHIT … target=<h> … sent=38.000`**; `h`
  **1462.000/1500.000**.
- `m` at (16, 9): `PROBE tag=m … d=18.358`; **no PLAYERHIT naming `m`**; `m` **1500.000/1500.000** (9 − 0.3 > 6).
- `c` (cow) at (6, −3) and `p` at (16, 4): `PROBE tag=c … cow customHP=50.000/50.000 … d=6.708`, `PROBE tag=p … d=16.492`.
  The cow is inside the wisp's box from the muzzle, nearer than `p`, and PASSIVE (`MobHostility.PvpPath.HOMING_PICK`,
  U1): **no PLAYERHIT naming `c`**, `c` **50.000/50.000**; **`PLAYERHIT … target=<p> … sent=38.000`**, `p`
  **1462.000/1500.000**.
- **THREE `COOLDOWN start … key=revenant_repeater/right_click`**; after: **`… current=7 …`**.

### RR5 — DRIVEN: FOUR SOULS, FOUR SHOTS 16 TICKS APART, AN EARLY PRESS AND A LAST PRESS THAT FIRE NOTHING; THE ONE ASK (R2, R5)

**AUTO** (the seat's D1, 2026-11-29; **rewritten in place before any boot**, as the seat directed: it was never approved).
He presses nothing and is told nothing; no `tell:`, no `hold_only:`. Staged as before: max 30 (Soul Bank III), **4
souls**, the frozen `w` off the aim line at (14, 4). **His view is set one tick before EACH press** (`tp @s ~ ~ ~ -90 0`,
`wait: 1`, then `use: right_click`). **T is the first press's tick.** A right-click's cast and its cost land IN the press's
tick (THE CLOCK); each souls reading is still taken a tick after its press.

| press | tick | souls before | cooldown | PREDICTED |
|---|---|---|---|---|
| P0 | **T** | 4 | ready (the row's `clear_state`) | **FIRES**: `COOLDOWN start … key=revenant_repeater/right_click base=16 reduction=0 ticks=16 kind=weapon tick=T`; souls 3 |
| P1 | **T + 8** | 3 | 8 of 16 left | **REFUSED, on cooldown**: no `COOLDOWN start`, no soul spent, nothing shown (a basic attack's refusal is silent) |
| — | T + 9 | | | **`rpg souls`: `… current=3 max=30 …`** |
| P2 | **T + 16** | 3 | ready at exactly + 16 (EXECUTED, `RevenantShotCostTest.heldFire_…`: presses 16 apart both fire) | **FIRES**, `… tick=T+16`; souls 2 |
| P3 | **T + 32** | 2 | ready | **FIRES**, `… tick=T+32`; souls 1 |
| P4 | **T + 48** | 1 | ready | **FIRES**, `… tick=T+48`; souls 0 |
| P5 | **T + 64** | 0 | ready (16 since P4) | **REFUSED, 0 souls**: no `COOLDOWN start`, nothing spent, nothing shown |
| — | T + 65 | | | **`rpg souls`: `… current=0 max=30 …`** |

- Before: `HELDID … item=revenant_repeater offhand=gold_nugget`; **`… current=4 max=30 …`**; `PROBE tag=w …
  1500.000/1500.000 … d=14.560`.
- **In the row: exactly FOUR `COOLDOWN start … key=revenant_repeater/right_click base=16 reduction=0 ticks=16
  kind=weapon`, at T, T + 16, T + 32, T + 48, each 16 after the last; none at T + 8 or T + 64.** **FOUR PLAYERHITs
  `target=<w> zombie element=undead sent=38.000 crit=false triggerScore=100`** (14 out, 4 off: inside the band;
  EXECUTED in the box shape for (16, 4), and (14, 4) is nearer). **Souls 4 → 3 → 3 → 0.**
- After, 30 ticks past P5 (every wisp landed: 14.6 blocks at 1.25 is 12 ticks): **`w` 1348.000/1500.000** (1500 − 4 ×
  38, EXECUTED).
- **THE ASK, 3600 ticks:** *"Did the shots look like green wisps that curved toward the zombie, with no arrow? (yes / no /
  not sure)"* **PREDICTED: yes.** Answer logged verbatim; "not sure" or none is NOT STATED. The look is a SEAT PLACEHOLDER.

### RR6 — A KILL WITH THE REPEATER PAYS ONE SOUL BACK (R3)

- **`… current=5 max=30 …`**; `PROBE tag=k … customHP=5.000/5.000 … d=8.000`.
- `COOLDOWN start … key=revenant_repeater/right_click …`; **`PLAYERHIT … target=<k> … sent=38.000`**; **`SOULS gain
  player=<him> victim=zombie harvesting=1 before=4 after=5 max=30 tick=<t>`** (the engine's credited kill; the
  Repeater's +1 in his main hand). After: **`… current=5 …`** (5 − 1 + 1).

### UM4R — THRASH SPENDS 20 SOULS AND 0 MANA; PLAIN SUNDER 30 MANA AND 0 SOULS (K3; GATE-undead-melee UM4, re-read)

UM4's steps, with the two causes of its FAIL AS WRITTEN removed: **Soul Bank III worn beside Soul Vessel, so max 50 and
every `souls set` (19, 25, 25) is within it**; **each mana reading taken 2 ticks after the swing** (its cost lands at
T + 1). Predictions restated in full.
- The cell, Soul Vessel and Reaper; Soul Bank III worn: **`… current=0 max=50 harvesting=1 …`**. Thrash into Aspect 1.
  `PROBE tag=z … 1500.000/1500.000 … d=6.000`.
- `rpg souls set 19`: **`… current=19 max=50 …`**. **Left at 19: REFUSED**: `MANA current=100.000` at T and **`MANA
  current=100.000` at T + 2**; no `COOLDOWN start … key=sunder`; no `LANDING`; **`… current=19 …`**; `z`
  **1500.000/1500.000**.
- `rpg souls set 25`: **`… current=25 max=50 …`**. **Left:** `MANA current=100.000` at T, **`MANA current=100.000` at
  T + 2** (**Thrash spends no mana**: a spend would read 70.050); **`COOLDOWN start … key=sunder base=240 reduction=0
  ticks=240 kind=active tick=T+1`**; `LANDING … source=sunder how=LANDED slam=true at=…`; on `z`, **`PLAYERHIT …
  element=kinetic sent=20.000 crit=false`** then **`PLAYERHIT … element=undead sent=200.000 crit=false`**. After **`…
  current=5 …`** (**20 souls spent**); `z` **1280.000/1500.000**.
- `return:`; Aspect 1 emptied; `clear_state`; a fresh `z` (`1500.000/1500.000`); `rpg souls set 25` (**`… current=25 …`**).
  **Left:** `MANA current=100.000` at T, **`MANA current=70.050` at T + 2** (EXECUTED: 30 spent at T + 1, one tick of
  0.05 back); `COOLDOWN start … key=sunder base=240 …`; **ONE PLAYERHIT on `z`, `element=kinetic sent=20.000`**, no
  undead one; **`… current=25 …`** (**no souls spent**); `z` **1480.000/1500.000**.

## WHAT ONLY THE BOOT CAN SHOW

- The wisp as drawn (RR5's ask): particles only, dark green and soul, no arrow, no item; the cast and impact sounds.
- That RR5's driven presses reach the same press path a click does from the Bukkit event down (`verification.md`, AN
  AUTO READING: the driver never witnesses the input decode), and that four wisps in flight at once each reach `w`.
- That the wisp, leaving his eye 1.62 above a zombie's feet and steering at the feet, meets the body's box before the
  floor (INFERRED: a pursuit path falls to its target only at the target; the box is 1.95 tall). The unit fixture flies
  at the bodies' height.
- That the server's seek box (it also meets a body's own box, so it reaches 6.3 off a line, where the fixture's centres
  reach 6.0) chooses as the fixture does at 4 and 9 off.
- K2's `DROPS` line on live loot (the unit test holds the bound and the wiring).

## OWED (rows a boot cannot stage here, listed, not skipped)

- **HELD FIRE UNDER A REAL HELD RIGHT-CLICK IS NOT READ BY THIS GATE** (the seat's D1, 2026-11-29). RR5 drives six single
  presses; whether a held button delivers one press every 16 ticks on the Repeater is the client's input, which no
  driver reaches. **OWED, with the earlier held-fire grid finding** (`PLAN-recovery-chronos.md` section 2.9: held fire on
  the 4-tick grid swallows Chronos on fast weapons), **for the seat to rule how a hold is ever driven.** The Repeater's
  16 is on the grid (a held 14 was measured firing every 16, `GATE-living-lantern.md` HF1R3), so a hold is INFERRED to
  fire every 16.

- **The HUD's quiver field absent while he holds the Repeater**: the action bar is client-rendered, and no instrument
  here reads it. Unit-held: `StatsBarSystem.heldMagazine` filters on `hasQuiver`, which is false
  (`RevenantRepeaterContentTest.itLoadsWithBensNumbers_andNoQuiver`). Ben sees it in RR5 while he watches, but is not asked.
- **The particle count Ben's client receives**: the server sends normal-range particles (READ, `PaperCombatWorld.particles`:
  `spawnParticle(…, longDistance=false)`; the trail and impact author no `long_distance`), so players within the vanilla
  range (INFERRED 32 blocks) are sent them.
- **Chronos on the Repeater** (kind WEAPON): unit-held by `ChronosCooldownTableTest` (`base=16 I=14 II=13 III=11`); no
  Chronos chestplate is staged here.
- **A direct hit on a passive body in the wisp's way** (an AIMED hit, which lands): the projectile path admits it
  (READ, `ProjectileFlight.step`'s `PvpPath.PROJECTILE`); not staged here (RR4's cow stands off the line).
- **Area reaches below the pad**, for the seat to rule generally (as in `GATE-undead-melee.md`).

## THE STACK'S EARLIER GATES: WHAT K1, K2 AND R1 TO R6 MOVE THAT THEY READ (the stacked-gate rule)

- **R0c's and R0d's counts** move (restated above). Every earlier gate's R0 is FROZEN and is not edited.
- **K1** adds a lint finding, not a run behaviour: `undead-melee` is named in `SWING_READ_RULE_PREDATES`; no other gate
  is flagged (`SwingTickReadLintTest`, the scan).
- **K2** adds the `DROPS` line at every pad gate's row start and removes dropped items and orbs there. Swept: `grep -cE
  '^\s+- (probe_items|probe_entities):'` over the 26 pad gates' scenarios finds 5 gates; four probe `item_display` (not
  an `Item`, never a drop), and **`GATE-blast-fungus.yml` BF8 probes `item 32` after its row-start clean**, predicting
  no chunk body: a fused body is never a drop (`rowDrop` keeps it), so its witness is unchanged, and any zombie loot it
  could have counted is now gone. Not re-run here.
- **R1 to R6** add one weapon: every pool, tooltip and table row of another weapon is unchanged (`UniqueSlotContentTest`'s
  every-gear snapshot gains only the Repeater's row; the golden lore only its two renderings).
- Swept by the greps named; not swept beyond them.

## READS (READ / INFERRED / UNVERIFIED)

- **No-quiver loading, tooltip and HUD — READ.** `WeaponDefinition.NO_QUIVER` (0) is the declared absent state; the
  vanilla crossbow ships in it. The tooltip's `Quiver:` line, the HUD field (`StatsBarSystem.heldMagazine`) and the
  stats sheet's quiver and reload lines all gate on `hasQuiver()`. No class-ranger assumption of a quiver was found.
- **The refusal under held fire — READ.** `AbilityService.resolve`: `tryConsume` fails, `InsufficientResource`, no cooldown
  stamped, nothing consumed. `RpgListeners`: a basic attack's refusal returns before the chat arm, so he is shown
  nothing, every tick, with no sound.
- **The homing fields and turn rate — READ / EXECUTED.** `lerp` (the share of the turn toward the target each tick),
  `activation_blocks` (straight flight before seeking; 0: from the muzzle), `search_radius` (the half-extent of the box
  searched round the wisp each tick, re-chosen every tick, the nearest visible hostile). Turn rate **0.45**, CC'S CALL:
  the grid in `RevenantWispHomingTest`.
- **The mage shot's drawing path — READ.** A `type: projectile` with no `body` and no `item` spawns no marker
  (`ProjectileFlight.launch`), and draws its `trail` each tick after the first; `on_cast` and `on_hit` visuals run at the
  muzzle and the impact (and at the range's end: `expired` → `at(null, point)` → the `Visual` arm). Nothing in the path
  is class-gated (the Living Lantern's shape).
- **Particle counts — EXECUTED from the files.** Trail 4 a tick (1 SOUL, 3 DUST) on up to 25 ticks: **at most 100 a
  shot**; impact 18 (6 SOUL, 12 DUST); cast 0 (two sounds). **At most 118 a shot; at the 16-tick cadence (1.25 shots a second), at
  most 147.5 a second** (a hit stops the trail early).
- **The enchant exclusion — READ.** `EnchantRollItems.has` builds `Has(hasReload, hasQuiver)`; `expanded_quiver`
  `requires: quiver`, `deft_hands` `requires: reload`; the pool filter is `Requires.metBy`.
- **K1's flagged gates — EXECUTED.** One: `undead-melee`.

## CC'S CALLS

- The preflight widened east to 40 (the wisp's 32.5 and its seek's 38.5 measured).
- Turn rate 0.45 (the grid); knockback 0.1 (the standing ruling reaches a travelling ranged weapon; the Short Bow's
  strength).
- The three visuals' every particle, colour and sound key (seat placeholders).
- RR4's offsets: 4 in, 9 out, the cow at (6, −3) off the line on the far side; probes at reach 20.
- RR5 (D1): presses at T, T + 8, T + 16, T + 32, T + 48, T + 64; the early press at the cooldown's half; the souls read
  a tick after the early press and after the last; one gate, one ask.
- UM4R reads mana at T + 2, not T + 1 (the cast and the read would share T + 1 in an order not read).
- K1's reading set: `probe_mana` and a bare `rpg souls`; a `swing` only (not `attack`: no reading shows its tick).
- K2's line `DROPS cleared=<n> pad [...]`, its own line after LINGER; off the pad, none.

## OPEN FOR BEN (every placeholder, one list)

- **Soul Harvesting +1 on the Repeater** (R3, the seat's placeholder; he did not answer).
- **"Attack Speed: 1.3"** on the tooltip: the ruled 16 ticks is 1.25 a second, shown to one decimal; he asked 1.2.
- The wisp's speed 1.25, range 32 (32.5), seek 6, turn 0.45, activation 0.
- The flavor: "It holds no bolts." / "It fires what it has kept."
- The trail (SOUL ×1, DUST `[40, 120, 50]` size 1.3 ×3), the impact (SOUL ×6, DUST `[20, 90, 30]` size 1.6 ×12,
  `entity.vex.death`), the cast sound (`entity.vex.charge` at 0.7, `particle.soul_escape` at 1.2).
- Knockback 0.1.

## R0b, RUN BEFORE COMMIT

`powershell -File docs\gates\GATE-revenant-repeater-r0b.ps1 -JarPath paper\target\rpg-0.1.0-SNAPSHOT.jar` on a local `./mvnw clean
package` of this branch's working tree, 2026-11-29: **13 PRESENT / 0 ABSENT; 4 ABSENT / 0 PRESENT; 2 PRESENT** (21
lines), and `GATE-undead-melee-r0b.ps1` **16 / 0, 3 / 0, 2 / 0**. Both as predicted. (A reading of a local build, not
of a boot.) **Re-read 2026-11-29 after D1** on a fresh `./mvnw clean package -DskipTests` of the new tree (the full suite
had just run green on it): the same figures, 21 and 23 lines.

## READINGS — THE BOOT OF `32238adb`, 2026-11-29 (written after the run; nothing above this heading was edited)

**R0 PASSES. RR1 to RR6 and UM4R all PASS, every field as predicted.** Ben's one answer (RR5): **"yes"**.

### THE CHECKLIST, TICKED

1. The seat's approval of `32238adba615` (2026-11-29); Ben's own word, "ready".
2. The five heads on origin equal the seat's list; CI `build` success, push and pull_request, on `6e082258` (#362),
   `cbbd27fa` (#363), `4d777a40` (#364), `32238adb` (#365) by `headSha` (#365's pull_request run passed on its second
   attempt: the first died fetching the Maven wrapper, before any test). `git status --porcelain` empty (three
   line-ending-only files, 0 content diff, were saved and restored from HEAD first); `HEAD` =
   `32238adba6155e49dd4e2aefb83b3ed54fdf8700`.
3. `java.exe count: 0`.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-11-29-pre-revenant-repeater`: `run\world files=193
   copy=193`, `run\plugins\Rpg files=210 copy=210`; his player `.dat` 5795 bytes; build file 775 bytes sha256
   `ECE78D65EC2486CB…`; accessory file 95 bytes `FF48C3A3E4FB4DD8…`; profile 354 bytes `C51DD4C447F32899…`,
   `archetypeId=mage elementId=fire souls=0`.
5. Saved difficulty `normal` (the decompressed `level.dat`'s `difficulty_settings`), before and after.
6. `config line 12:   dev-pack-on-join: true`; `rpgfight exists: False`.
7. "Booting now" sent in its own message; the boot ran on Ben's next message ("ok").
8. Boot 09:11:38 as `tail -n +1 -f <scratchpad>/console.txt | ./scripts/dev-server.sh --refresh-content`; deployed jar
   09:12:28 (after the boot's start); `latest.log` first line 09:12:29; `Done (8.264s)` at 09:12:36.
9. R0 read at 09:13:35 with 0 `joined the game` lines; "R0 passed" sent in its own message. **His first join:
   09:21:33**, after R0.
10. After `/stop` (09:24:17; `Saving worlds`, `All dimensions are saved`, through `Awaiting termination of I/O pool`):
    `java.exe count: 0`. Feeders before: 1; stopped with step 9a's `kill`; then step 9a's count printed **`0`**. Build
    file 775 bytes `ECE78D65EC2486CB…` and accessory file 95 bytes `FF48C3A3E4FB4DD8…`, **both byte-identical** to step
    4. Profile 354 bytes `8FCA18CA39F0F775…`: the ONLY difference from the backup is `lastSeenEpochMillis` (the quit
    save); `archetypeId=mage elementId=fire souls=0`. His player `.dat` 6241 bytes.

### R0 — PASS

- R0a `[Rpg] Build: 32238adb`.
- R0b on the deployed jar: `GATE-revenant-repeater-r0b.ps1` 13 PRESENT / 4 ABSENT / 2 PRESENT (21 lines);
  `GATE-undead-melee-r0b.ps1` 16 / 3 / 2 (23 lines). *(CC's first tally of the second script read a jar path of `18`:
  PowerShell's `$j` and `$J` are one variable, so the tally overwrote the path. An instrument defect; re-run alone.)*
- R0c `Loaded 13 abilities, 58 visuals, 5 statuses, 7 elements, 31 enchants, 4 pools, 8 fragments, 7 aspects, 29
  weapons, 1 shields, 28 armor, 5 tools, 8 accessories, 7 mobs, …`; `Mint-on-craft: 42 indexed, 42 claiming, of 63 gear
  definitions`; `WARN]: [Rpg]` 0 (control `INFO]: [Rpg] Loaded` 7); `Refusing`, `Skipping`, `SEVERE`, `Exception` 0 each.
- R0d one `[Rpg] Selftest: dev server, 625 scenarios across 68 gates [melee-cell, …, revenant-repeater]`;
  `618 scenarios` 0, `67 gates` 0.
- R0e `FIGHTWORLD sweep … folders=0`; `deleting` 0, `orphan` 0.
- **R0f — PASS**, 0 players online, 51 lines fed in order (BEGIN, the control, the table's 27 wrapped vanilla and 21
  player rows, END): **the control alone failed to parse** (`Expected double` / `…dz=4]<--[HERE]`). Tells in the slice:
  `Unknown or incomplete command` 0, `Incorrect argument` 0, `Invalid` 0, `Expected` 1, `<--[HERE]` 1. The wrapped
  vanilla rows printed nothing; the player rows replied `Players only.` x19, `Run this as a player.` x1 (`build`), `No
  player was found` x1 (`rpg playerxp set @s 1 levels`). `[Server] PARSECHECK BEGIN` and `END` both logged at 09:13:35.
- D2's lines: `CAPTURED … souls=0` and `RESTORED … souls=0`, **the two `builds=` fields EQUAL** (compared as strings,
  216 characters); 0 `NOT-RESTORED`; `RESTORED … cell=mage/fire … accessories=[-,-,-,-]`; `BUILDS restore write settled
  ok=true`. The run: `RUN START revenant-repeater rows=7 selftest=32238adb`, `RUN FINISHED`.
- The setup: `PAD stood at=104.50 201.00 -3.50 yaw=-90.000 pitch=0.000`; **`PREFLIGHT ok box=-2..40 east -12..12 south
  air=2150/2150 floor solid=1075/1075`**; `ITEMS cleared=3 pad [rotten_flesh x3]` (an earlier run's loot, as G2 read).

### THE ROWS

F is `104.50 201.00 -3.50`. Every PLAYERHIT below is `source=revenant_repeater/right_click … zombie element=undead
sent=38.000 crit=false triggerScore=100` unless named otherwise; its target is the probed body's UUID. No status or DOT
line in any row (the only `status=` lines in the log are the resource pack's, after the run).

- **RR1 — PASS.** `DROPS cleared=0 pad []`; `HELDID slot=0 item=revenant_repeater offhand=gold_nugget`; **the lore
  whole: `"Undead"; "Gear Score: 100"; ""; "Ranged Damage: 38"; "Attack Speed: 1.3"; "+1 Soul Harvesting"; ""; "It holds
  no bolts."; "It fires what it has kept."; ""; "Rare Ranged Weapon"`** (no quiver line, no reload line); `current=0
  max=0 harvesting=1`; **`Pool: power, unbreaking`**, **`Unique pool: `**, **`Weapon pool: `**.
- **RR2 — PASS.** `DROPS cleared=0 pad []`; `current=0 max=30 harvesting=1`; `t` 1500.000/1500.000 d=8.000. The press at
  0: **no COOLDOWN start, no PLAYERHIT**; `current=0`; `t` 1500.000. `souls set 1` gives `current=1 max=30`; the press
  at once: **`COOLDOWN start … key=revenant_repeater/right_click base=16 reduction=0 ticks=16 kind=weapon tick=11114`**;
  ONE PLAYERHIT on `t` (`e1bb4942`); `current=0 max=30`; `t` **1462.000/1500.000**. Chestplate off: `current=0 max=0
  harvesting=1`; the press: **no COOLDOWN start, no PLAYERHIT**; `t` 1462.000. **One COOLDOWN start in the row.**
- **RR3 — PASS.** `current=5 max=30`; `d` 1500.000 d=8.000; `COOLDOWN start … base=16 … kind=weapon tick=11240`; ONE
  PLAYERHIT on `d` (`037cba7c`); **`current=4`**; `d` **1462.000/1500.000**.
- **RR4 — PASS.** `current=10 max=30`. `h` 1500.000 d=16.492; `COOLDOWN start … tick=11325`; PLAYERHIT on `h`
  (`7d30b6dd`); `h` **1462.000**. `m` 1500.000 d=18.358; `COOLDOWN start … tick=11386`; **no PLAYERHIT**; `m`
  **1500.000**. `c` (cow) **50.000/50.000** d=6.708 and `p` 1500.000 d=16.492; `COOLDOWN start … tick=11447`; PLAYERHIT
  on `p` (`6efb8982`), **none on `c`**; after, `c` **50.000/50.000**, `p` **1462.000**. Three COOLDOWN starts;
  **`current=7`**.
- **RR5 — PASS.** `current=4 max=30`; `w` 1500.000 d=14.560. **The four COOLDOWN starts: ticks 11532, 11548, 11564,
  11580** = **T, T + 16, T + 32, T + 48** (T = 11532), each `base=16 reduction=0 ticks=16 kind=weapon`; **none at
  T + 8 (11540) or T + 64 (11596)**, where the steps press (six `DRIVE use … yaw=-90.000 pitch=0.000` lines). **The press
  at exactly T + 16 FIRED.** Four PLAYERHITs, all on `w` (`570cf1e7`). `current=3` read after the early press;
  `current=0 max=30` after the last; `w` **1348.000/1500.000**. **THE ASK: `answer="yes" ticks=79`**, verbatim.
  Predicted yes.
- **RR6 — PASS.** `current=5 max=30`; `k` 5.000/5.000 d=8.000; `COOLDOWN start … tick=11761`; PLAYERHIT on `k`
  (`0efecea1`); **`SOULS gain player=BaronVonYeetus victim=zombie harvesting=1 before=4 after=5 max=30 tick=11768`**;
  **`current=5`**.
- **UM4R — PASS.** `DROPS cleared=4 pad [experience_orb x3, rotten_flesh x1]` (the earlier rows' kills: K2 at work);
  `CELL class=melee element=undead`; `Saved: Fragment 1 = Soul Vessel`, `Fragment 2 = Reaper`; **`current=0 max=50
  harvesting=1`**; `Saved: Aspect 1 = Thrash`; `z` 1500.000 d=6.000.
  - At 19 (`current=19 max=50`): **`MANA current=100.000` tick=11884, `MANA current=100.000` tick=11886** (T + 2); no
    COOLDOWN start, no LANDING; `current=19`; `z` 1500.000.
  - Thrash at 25 (`current=25 max=50`): **`MANA 100.000` tick=11890, `MANA 100.000` tick=11892**; **`COOLDOWN start …
    key=sunder base=240 reduction=0 ticks=240 kind=active tick=11891`** (T + 1); `LANDING … how=LANDED slam=true
    at=110.21 201.00 -3.50`; **PLAYERHIT `element=kinetic sent=20.000`** then **`element=undead sent=200.000`**;
    **`current=5`**; `z` **1280.000/1500.000**. **Thrash spent 20 souls and 0 mana.**
  - Plain (`Saved: Aspect 1 = (empty)`; a fresh `z` 1500.000; `current=25`): **`MANA 100.000` tick=11985, `MANA 70.050`
    tick=11987**; `COOLDOWN start … key=sunder base=240 … tick=11986`; `LANDING … at=110.08 201.09 -3.50`; **ONE
    PLAYERHIT `element=kinetic sent=20.000`**; **`current=25`**; `z` **1480.000/1500.000**. **Plain Sunder spent 30 mana
    and 0 souls.**

### OBSERVED, NOT PREDICTED

- **`SOULS clamp … max=0` at three row starts** (RR4 `before=4 after=0 tick=11278`, RR5 `before=7`, UM4R `before=5`):
  the row-start `clear_inventory` takes the Soul Bank chestplate off, so the souls the last row left clamp to the new max
  0 before the row stages its own. Every row then set its souls itself; no prediction reads a carried soul.
- `DROPS cleared=0` at RR1 to RR6's starts and `4` at UM4R's: no prediction read their counts beyond RR2's.

## THE SEAT'S RULING ON THE READINGS, 2026-11-29 (appended after the merge; nothing above was edited)

- **R0 PASS** (R0f: the control alone failed to parse). **RR1 to RR6 PASS. UM4R PASS.** Ben's one answer (RR5): "yes".
- **UM4R closes the re-read owed from `GATE-undead-melee.md` UM4:** Thrash 25 -> 5 souls with mana 100.000 -> 100.000 at
  T+2; plain Sunder mana 100.000 -> 70.050 with souls 25 -> 25.
- **The three unpredicted `SOULS clamp … max=0` lines at row starts are ACCEPTED as observed:** the row-start clear takes
  the Soul Bank piece off and Ben's ruling A clamps. No prediction read them. For later gates: a row that follows one
  which left souls predicts this line, or the row's own end sets souls to 0 first. Recorded as a dated note in
  `.claude/rules/verification.md`, under *A ROW BEGINS FROM A CLEARED COOLDOWN, OR SAYS WHY NOT*.

## THE MERGE OF #362 TO #365, 2026-11-29

Ben, verbatim: **"good to merge"**, with the seat's merge approval and addendum of the same day. Origin read before the
first squash: master `7e9428fcf318`; original tips #362 `6e0822589045`, #363 `cbbd27fa4863`, #364 `4d777a4026c2`,
#365 `4d61ee959f87`, all as the seat listed. Bottom-up, each squash bound by `--match-head-commit`, each PR's checks read
on that head immediately before (`build` COMPLETED SUCCESS, push and pull_request), each rebase `--onto` from the
ORIGINAL tip with patch ids equal and the tree equal, each next PR retargeted to master before its base was deleted.

| PR | squashed head | squash | check-absorbed.sh |
|---|---|---|---|
| #362 | `6e082258` (no rebase) | `0b8f84df` | control PASS; ABSORBED at `0b8f84df` |
| #363 | `b333f50c` (from `cbbd27fa`, 1 commit) | `90236d03` | control PASS; ABSORBED at `90236d03` |
| #364 | `dc80959a` (from `4d777a40`, 1 commit) | `51d69a51` | control PASS; ABSORBED at `51d69a51` |
| #365 | `30c1e1fd` (from `4d61ee95`, 3 commits) | `33cc5da1` | control PASS; ABSORBED at `33cc5da1` |

**`origin/master^{tree}` = `16cbc1690192d86c73d8657f94ee1eff19b1dfdb`, the readings head's tree.** No CI run was
re-run. **Merge defects: none found**; every step went as written, and no STOP was raised.
