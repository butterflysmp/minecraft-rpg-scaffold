# GATE — ENCHANTABLE ACCESSORIES AND THE MANA NECKLACE (E1 TO E7, N1, N2, 2026-11-30)

**Status: NOT RUN.** From the review seat's brief of 2026-11-30. Ben, verbatim: *"Let's bring the Mana Necklace over"* and
*"I want to change how accessories work fundamentally. I want them to become enchantable, but instead of a select pool
they have random enchants from, each accessory has only guaranteed enchants. The Mana Necklace has Mana Bank to start."*
The scenario is `paper/src/main/resources/selftest/GATE-mana-necklace.yml`. The stack, in order, each branch on the one
before: `docs/homing-aim-merge-notes` (#369), `feat/accessory-enchants` (E1 to E7), `feat/mana-necklace` (N1, N2), and this
gate's branch, `feat/mana-necklace-gate`, last. **Every prediction below was written before any boot.** No boot without
Ben's own "ready" and the seat's approval of this gate from origin. The queue, the lint, the safety shape, the one ask,
MN3's wallets, MN5's controls and the parse table are held by `ManaNecklaceGateCommandTest`; every printed figure is
EXECUTED in `ManaNecklaceGateArithmeticTest` (on the SHIPPED content). The plan: `docs/plans/PLAN-accessory-enchants.md`.

**GAME MODE: SURVIVAL.** **Every row is AUTO**: every click and press is driven; he presses nothing. **MN3 asks ONE
question**, of what he watched at the table.

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest mana-necklace
```

- Typed ALONE. Its setup takes him to the pad; he may stand anywhere when he types it.
- **He presses nothing.** In MN3 he watches the enchanting table (a gold TELL line says when), then answers **ONE
  question**. Then `/stop`.
- Rows set his class (mage), his RPG level (1; MN3 and MN4 10, the Enchanting station's), his vanilla XP bar (MN3, MN4), and his
  accessory slots; the run's restore puts back his builds, class, souls, accessories (with their stored levels), XP bar and
  inventory. Nothing is asked of his ground, position, inventory, builds, accessories or hands.

**How long it runs (an ESTIMATE, the sum of the scenario's `wait:` steps, 550 ticks, not a measurement;
`awk '/^  - wait:/{s+=$3} END{print s}'` over the scenario, 2026-11-30):** about 28 seconds, plus each row's CLEAN and his
one answer.

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, in blocks. **Every row begins at F** (the row-start clean
teleports him to the pad's stand point). **No row places, reads or summons anything in the world**: no mob, no block, no
press. The vanilla views MN5 opens (a workbench and a smithing table) are opened BY THE API at his feet, with no block
(`HumanEntity#openWorkbench(location, true)`, `#openSmithingTable(location, true)`). The pad's INTERIOR is **x −2.5 ..
45.5, z −13.5 .. 13.5** (`SelfTestPadShape`); the `preflight: "0 -2 2 2"` (GATE-mana-battery's) is **x −0.5 .. 2.5, z −2.5 ..
2.5**.

| row | what | where, from F | interior? | preflight? |
|---|---|---|---|---|
| all | him | F (0, 0) | yes | yes |
| MN5 | the two vanilla views (no block) | at F | yes | yes |

## SAFETY — 0.000 (S-1 TO S-3)

- **NO row wounds him.** No `rpg damage`, no `damage`, no `kill @s`, no SPAWN, no summon, no press (asserted).
- **The one kill** is the setup's `kill @e[tag=selftest,distance=..64]`, which finds nothing (no row summons).
- **No S-1 term to execute**: no dealer prices damage to him. **THE SUM: 0.000.**

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for the four branches, equal to what the seat diffed; CI green on each by
   `headSha`. `git status --porcelain` prints nothing; `git rev-parse HEAD` equals `feat/mana-necklace-gate`'s.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-mana-necklace`: `run\world`,
   `run\plugins\Rpg` with their file and copy counts; his player `.dat` with its bytes; **his build file's and accessory
   file's bytes and hash; his profile's `archetypeId`, element and `souls` key.** His build file's and accessory file's
   bytes before the boot EQUAL their bytes after /stop.
5. **The world's saved difficulty**, read from the decompressed `level.dat`, before and after.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a): `tail -n +1 -f <scratchpad>/console.txt |
   ./scripts/dev-server.sh --refresh-content`. **The deployed jar's mtime and `run/logs/latest.log`'s first-line time are
   read and recorded BEFORE any other line** (the first precedes the second); the `Done` is read in that log.
9. R0 read on this boot's log, R0f included; **"R0 PASSED" in its own message, the moment the last R0 line is read, before
   any tally, and before he logs in.** His first `joined the game` time reported beside R0's; a join before ANY R0 line
   voids R0.
10. After his `/stop`: the clean-stop lines, no `java` process left; **the feeder stopped and read stopped (step 9a)**;
    his build file, accessory file and profile read again (the profile's `archetypeId` back to what step 4 read).

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/mana-necklace-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-mana-necklace-r0b.ps1` **11 `PRESENT`, 0 `ABSENT`; then 1 `ABSENT`, 0
  `PRESENT`; then 2 `PRESENT`** (16 lines, the two separators included); `docs/gates/GATE-homing-aim-r0b.ps1` **7 / 0, 1 /
  0, 2 / 0** and `docs/gates/GATE-revenant-repeater-r0b.ps1` **13 / 0, 4 / 0, 2 / 0**, both unchanged. Read offline before
  commit: see *R0b, RUN BEFORE COMMIT*.
- **D2's lines:** `SELFTEST RUN CAPTURED … accessories=[…] builds=[…] souls=<s>` and `SELFTEST RUN RESTORED …
  accessories=[…] … builds=[…] souls=<s>`, the two `accessories=` fields EQUAL, the two `builds=` fields EQUAL, the two
  `souls=` fields EQUAL, no `NOT-RESTORED`. **An enchantable accessory in either field prints with its stored level**
  (`mana_necklace(mana_bank=<n>)`, E6); every other accessory prints its bare id, as before.
- **R0c, RECOUNTED** (`ls content/<d>/*.yml | wc -l`, 2026-11-30: the stack adds ONE content file,
  `content/accessories/mana_necklace.yml`, and edits no other): `Loaded 13 abilities, 58 visuals, 5 statuses, 7 elements,
  31 enchants, 4 pools, 8 fragments, 7 aspects, 29 weapons, 1 shields, 28 armor, 5 tools, 9 accessories, 7 mobs, …`
  (**`9 accessories`, was 8**; pools, armor and tools as the boot of `432d8cd2` read them) and **`Mint-on-craft: 42 indexed,
  42 claiming, of 63 gear definitions`**, UNCHANGED (READ, `RpgPlugin`: the gear list is weapons, shields, armor and tools;
  accessories are not in it). **0** `WARN]: [Rpg]` (control: `INFO]: [Rpg] Loaded` 1 or more); none of `Refusing`,
  `Skipping`, `SEVERE`, `Exception`. **A `Skipping malformed accessory 'mana_necklace.yml'` line is an R0 failure.**
- **R0d:** exactly one **`[Rpg] Selftest: dev server, 637 scenarios across 70 gates [melee-cell, …, homing-aim,
  mana-necklace]`**. Recount: 70 files, 707 keys (`cat GATE-*.yml | grep -cE '^[A-Za-z0-9_-]+:'`), 70 setups, so 637.
  Control: homing-aim's 699 + this gate's 8 (its setup, MN1 to MN7) = 707. Controls: `630 scenarios` ABSENT, `69 gates`
  ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK (`booting.md` step 5a, W3's VERBATIM form):** with **0 players online**, after `Done` and BEFORE
  "R0 passed", every line of the console column below is appended to the console file, in order, between `say
  PARSECHECK BEGIN` and `say PARSECHECK END`. **PREDICTED:** `[Server] PARSECHECK BEGIN` and `END` both in the log; **the
  control row alone produces a parse error** (`Expected double` at the `~`, with `<--[HERE]`); no other line between
  BEGIN and END carries a parse error's tells (`Unknown or incomplete command`, `Incorrect argument`, `Expected`,
  `Invalid`, `<--[HERE]`). **Any parse error but the control's is an R0 failure: STOP, and Ben does not log in.** The
  wrapped vanilla rows print nothing; the player rows reply as a refusal of the console (`Players only.`, `No player was
  found`, or the command's own console refusal), which is a pass when it is no parse error. **A parse proves a command can
  be read, never that it does what its row intends.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (33), AND HOW EACH IS CHECKED

Counted from the file: `grep -oP '^\s+- cmd: ["'"'"']\K.*(?=["'"'"']\r?$)' GATE-mana-necklace.yml | sort -u | wc -l` = 33
(17 vanilla, 16 of ours: 14 `/rpg`, `enchanting` and `gear`; `ManaNecklaceGateCommandTest` asserts the 33). Every row is fed at R0f, whether or not an earlier boot
parsed its form. **New to this gate:** the `xp` forms (rows 27 to 33: `xp set @s <n> levels`, `xp set @s 0 points`, `xp
query @s levels|points`; GATE-mage-guaranteed sent `xp set @s 30 levels` and the two queries), `gear` (row 4), `rpg give
mana_necklace` (20), `rpg give keen_charm` (19), `rpg enchant candidate 0 mana_bank` (13), `rpg stats` (25).
`ManaNecklaceGateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` holds the table to the file.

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
| 11 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 12 | `rpg enchant active 0 0` | `rpg enchant active 0 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 13 | `rpg enchant candidate 0 mana_bank` | `rpg enchant candidate 0 mana_bank`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 14 | `rpg enchant clear` | `rpg enchant clear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 15 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 16 | `rpg enchant pool` | `rpg enchant pool`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 17 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 18 | `rpg give iron_chestplate` | `rpg give iron_chestplate`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 19 | `rpg give keen_charm` | `rpg give keen_charm`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 20 | `rpg give mana_necklace` | `rpg give mana_necklace`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 21 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 22 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 23 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 24 | `rpg playerxp set @s 10 levels` | `rpg playerxp set @s 10 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 25 | `rpg stats` | `rpg stats`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `time set 18000` | `execute if entity @s run time set 18000` |
| 27 | `xp query @s levels` | `execute if entity @s run xp query @s levels` |
| 28 | `xp query @s points` | `execute if entity @s run xp query @s points` |
| 29 | `xp set @s 0 points` | `execute if entity @s run xp set @s 0 points` |
| 30 | `xp set @s 25 levels` | `execute if entity @s run xp set @s 25 levels` |
| 31 | `xp set @s 39 levels` | `execute if entity @s run xp set @s 39 levels` |
| 32 | `xp set @s 40 levels` | `execute if entity @s run xp set @s 40 levels` |
| 33 | `xp set @s 5 levels` | `execute if entity @s run xp set @s 5 levels` |

<!-- PARSE-TABLE-END -->

## THE CLOCK

The server tick; a `wait: N` resumes exactly N ticks later; steps with no wait between them run in one tick. **No row
presses**, so no cast clock applies. **The accessory store's cache is set by the write itself** (`AccessoryService.write`),
and the reconcile pass runs every 5 ticks, so every max-mana reading is taken **10 ticks after** the equip or unequip that
moved it (two passes). **An unequip through `/gear` hands the item back only when the write SETTLES** (the storage thread,
then a hop to his own: `EquipmentMenu.unequip`), so each such row waits 10 before closing and 10 more before reading. A
`REPLY` belongs to the earliest unanswered command whose text it answers (P-R1).

## THE LINES (trace is on: the setup turns it on)

- **`HELD <id> <MATERIAL> x<n> name=<styled> lore=[<styled>; …]`** (`dump: held`): the item in his hand, as the server
  built it. Predicted below as the PLAIN text of the name and of each lore line, in order (each `styled` line also carries
  its colour, not predicted).
- **`SCREEN EnchantMenu title=…`, then `SLOT <raw> <MATERIAL> name=<styled> lore=[…]`** (`dump: menu`): every non-filler slot.
  The table's slots: **4** the input (the necklace itself), **7** the bookshelf readout ("Bookshelf Power 0/30"), **8** the
  info icon ("Enchanting"), **10** the first column's first cell (`EnchantMenuLayout.rawSlotFor(0, 0)` = 1 × 9 + 1), **48**
  Back (the `/enchanting` screen is the Nexus's, with a hub to go back to), **49** Close.
- **`MANA current=<c> max=<m> tick=<t>`** (`probe_mana`): the pool. **`max=` is the reading**; `current=` is not predicted
  (it regenerates at 0.05 a tick, `RpgPlugin.MANA_PER_TICK`; an equip is HEADROOM and an unequip CLAMPS, `ManaBank`), only
  that it is at most `max`.
- **`STAGE accessory equip slot=<s> id=<id> tick=<t> stored=<name>`**: the driver's store write. **`stored=` is NEW (this
  branch)**: the slot's stored item as the snapshot names it, **`mana_necklace(mana_bank=<n>)`** for an enchantable
  accessory (its honoured stored level), the bare id for any other.
- **`ACCESSORY menu unequip player=<him> slot=<s> item=<i> tick=<t>`**: the Equipment screen's own line (W4), at the store's
  acceptance.
- **`VANILLA use=<blue_dye|lapis_block|trim> input=<mana_necklace|lapis_lazuli> result=<MATERIAL xN[ trim=<m>]|none>`**
  (`vanilla_use`, NEW, this branch): the result slot of the real vanilla view after the inputs were placed, every listener's
  prepare verdict included.
- **The `rpg stats` reply**: REPLY lines; **its Accessories block** is `Accessories` and one line per occupied slot, indented
  two spaces. **No occupied slot: no Accessories block at all** (`AccessoryLoreLines.sheetBlock` returns nothing).
- **The table's chat replies** (REPLY): a level-up `Mana Bank is now <N> for <cost> XP. (+<v> Max Mana)`; a refusal
  `Mana Bank costs <cost> XP; you have <wallet>.`; at the cap `Mana Bank is already at its maximum.`
- **`xp query` replies** (REPLY): `<him> has <n> experience levels` and `<him> has <n> experience points` (the vanilla
  wording; **only the number is predicted**).
- `HELDID slot=<n> item=<id> …`, `DROPS cleared=<n> pad [...]` at each row start, `PAD …`, `PREFLIGHT ok …`: their shape only.

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST mana-necklace <row> START` and its `DONE`. **Every row stages itself:** his RPG
level (1; MN3 and MN4 10), `clear_inventory`, `clear_state`, `accessory: clear`, class
**mage**, a wait of 6 for the clear to settle. His armour was emptied by the setup and no row but MN6 wears any.

**THE NECKLACE'S TOOLTIP, AT LEVEL N (EXECUTED, `ManaNecklaceGateArithmeticTest.theTooltips_MN1_MN4_MN6`):** `"Mana Bank
<N>"`, `""`, `"Mana: +<10N>"`, `"Universal accessory"`, `""`, `"A deep blue stone on a fine chain."`, `"It holds what you
spend."`, `""`, `"Common Accessory"`. The name: `"Mana Necklace"`. **No modifiers block** (no green `+… Max Mana` line
above the slot line, the shape every other accessory has). Called **T(N)** below.

**THE SUMS (EXECUTED, `theMaxManaReadings_MN2_MN4_MN6_MN7`):** his base is **100** (`RpgPlugin.MAX_MANA`; his level adds no
max mana, `LevelBonus`: `MAX_MANA 0.0`). A worn necklace at N adds `value_by_level[N]` = **10 / 20 / 30** by the one function
armor uses (`WearerStatEnchants.contribution`); a carried or held one adds **0**.

### MN1 — THREE MINTS, EACH THE SAME: MANA BANK I, "MANA: +10", NO MODIFIERS BLOCK (E3, E7, N1)

- Three times: `HELDID … item=mana_necklace`, then **`HELD mana_necklace LAPIS_LAZULI x1 name="Mana Necklace"` with lore
  T(I)**. **The three HELD lines are IDENTICAL**, byte for byte (nothing is drawn: E3).
- **Not** `Mana Bank II` or `III`, and no `Locked`: it comes ACTIVE at I.

### MN2 — CARRIED 100, WORN 110 AND NAMED ON THE SHEET, TAKEN OFF 100 (E5)

1. Held in his hand: **`MANA … max=100.000`**; the `rpg stats` reply carries **no** `Accessories` line.
2. `STAGE accessory equip slot=1 id=mana_necklace tick=<t> stored=mana_necklace(mana_bank=1)`; **`MANA … max=110.000`**;
   the `rpg stats` reply carries **`Accessories`** and **`  Mana Necklace: Mana Bank I, +10 Max Mana`**.
3. `/gear`, then `DRIVE shift-click InventoryClickEvent SHIFT_LEFT MOVE_TO_OTHER_INVENTORY top slot=19 mana_necklace x1`
   (accessory slot 1 is raw 19, `EquipmentMenuLayout.ACCESSORY_SLOTS`); **`ACCESSORY menu unequip player=<him> slot=1 …`**.
4. **`MANA … max=100.000`**; `DRIVE hold … item=mana_necklace` (it is back in his inventory); the `rpg stats` reply carries
   **no** `Accessories` line.

### MN3 — AT THE TABLE: ACTIVE AT I, II FOR 910, III REFUSED AT 2727, III FOR 2920, NOTHING PAST III; THE ONE ASK (E4)

The `/enchanting` screen (the Nexus's; **bookshelf power 0**, so every price is the full price, `EnchantCost.xpPoints(level,
0)`). **THE WALLETS AND PRICES (EXECUTED, `theTablesPricesAndWallets_MN3`):** 25 levels = **910** = II's price; 39 levels =
**2727**, below III's **2920**; 40 levels = **2920**; 5 levels = **55**. Every wallet is staged at 0 points, so every
`xp query` reply is a whole level and 0 points.

1. `xp query`: **25** levels, **0** points. The TELL line.
2. After the necklace is shift-clicked into the table (`DRIVE shift-click … bottom slot=<s> mana_necklace x1`):
   - `SCREEN EnchantMenu …`; **`SLOT 4 LAPIS_LAZULI name="Mana Necklace"`, lore T(I)**;
   - **`SLOT 10 LAPIS_LAZULI name="Mana Bank I"`, lore `"+10 Max Mana"`, `""`, `"Active on this item."`, `"Click to raise
     its level -- 910 XP."`**;
   - **no other candidate cell** (raw 12, 14, 16, 19 … 43 are filler) and **no empty marker** ("No weapon enchant", "No
     unique enchant" ABSENT);
   - slot 7 `"Bookshelf Power 0/30"`, slot 8 `"Enchanting"`, slot 48 Back, slot 49 Close.
3. The click (`DRIVE click … slot=10 …`): REPLY **`Mana Bank is now II for 910 XP. (+20 Max Mana)`**; SLOT 10 **`"Mana Bank
   II"`, lore `"+20 Max Mana"`, `""`, `"Active on this item."`, `"Click to raise its level -- 2920 XP."`**; SLOT 4 lore
   T(II). `xp query`: **0** levels, **0** points.
4. At 39 levels, the click: REPLY **`Mana Bank costs 2920 XP; you have 2727.`**; SLOT 10 and SLOT 4 **unchanged from step
   3** (II); `xp query`: **39** levels, **0** points (nothing charged).
5. At 40 levels, the click: REPLY **`Mana Bank is now III for 2920 XP. (+30 Max Mana)`**; SLOT 10 **`"Mana Bank III"`, lore
   `"+30 Max Mana"`, `""`, `"Active on this item."`** (no price line: AT_MAX); SLOT 4 lore T(III). `xp query`: **0**, **0**.
6. At 5 levels, the click: REPLY **`Mana Bank is already at its maximum.`**; SLOT 10 and 4 unchanged (III); `xp query`:
   **5** levels, **0** points (nothing charged).
7. Closed: the necklace comes back (`returnEverything`); **`HELD mana_necklace LAPIS_LAZULI x1 name="Mana Necklace"`, lore
   T(III)**.
8. **THE ONE ASK** (3600 ticks): `ASK 1 … Did the enchanting table show the Mana Necklace with Mana Bank, and did it go from
   I to II and then to III? -> <his words, verbatim>`. **PREDICTED: "yes".** The brief's example asked "from I to II"; CC'S
   CALL: the row also buys III, so the question names both steps. **Its Ben half is what the table SHOWED** (the AUTO half
   reads the server's slots, never what his client drew).

### MN4 — THE LEVEL SURVIVES UNEQUIP AND RE-EQUIP (E6), SELF-STAGED

**Self-staged (the lint's SELF_STAGED: no row chains):** a fresh necklace, bought to III at the table on its own wallets,
II on 25 levels (910) and III on 40 (2920), with no watch pauses; the dump after the second click shows **SLOT 10 `"Mana Bank
III"`** as MN3's step 5 does. Then:

1. **`STAGE accessory equip slot=2 id=mana_necklace tick=<t> stored=mana_necklace(mana_bank=3)`**; **`MANA … max=130.000`**;
   the `rpg stats` reply carries **`  Mana Necklace: Mana Bank III, +30 Max Mana`**.
2. `/gear`, the shift-click on raw **28** (slot 2); `ACCESSORY menu unequip … slot=2 …`; **`MANA … max=100.000`**;
   **`HELD mana_necklace …`, lore T(III)** (still III in his hand).
3. **`STAGE accessory equip slot=3 … stored=mana_necklace(mana_bank=3)`**; **`MANA … max=130.000`**; the sheet line as in 1.
4. `accessory: clear`.

### MN5 — LAPIS SAFETY: EVERY USE A ROW CAN STAGE, THE NECKLACE REFUSED AND PLAIN LAPIS ACCEPTED BESIDE IT (N2)

Six lines, in this order (EXECUTED shapes; the materials are the recipes' own results, READ in the jar's data):

| line | predicted |
|---|---|
| `VANILLA use=blue_dye input=mana_necklace result=` | **`none`** (`onPrepareCraft`: CONTAINS_GEAR) |
| `VANILLA use=blue_dye input=lapis_lazuli result=` | **`BLUE_DYE x1`** (`recipe/blue_dye.json`), the control |
| `VANILLA use=lapis_block input=mana_necklace result=` | **`none`** (the necklace and eight plain lapis) |
| `VANILLA use=lapis_block input=lapis_lazuli result=` | **`LAPIS_BLOCK x1`** (nine plain lapis), the control |
| `VANILLA use=trim input=mana_necklace result=` | **`none`** (`onAccessorySmithing`, NEW) |
| `VANILLA use=trim input=lapis_lazuli result=` | **`IRON_CHESTPLATE x1 trim=lapis`** (coast template, iron chestplate, plain lapis), the control |

Then `HELDID … item=mana_necklace`: **his necklace is still in his hand** (the driver used a copy and emptied every input
before closing). **If a control reads `none`, the row is VOID, not a pass**: the view's prepare did not run, so its
necklace line read nothing.

### MN6 — UNCHANGED: THE KEEN CHARM, AND ARMOR'S MANA BANK (E1, E2; Ben: "Leave them alone for now"; armor not stated)

1. **`HELD keen_charm ECHO_SHARD x1 name="Keen Charm"`, lore `"+5% Crit Chance"`, `"Universal accessory"`, `""`, `"It finds
   the gap for you."`, `""`, `"Uncommon Accessory"`** (the golden's, `golden-lore.txt`, unchanged on this stack).
2. `STAGE accessory equip slot=1 id=keen_charm … stored=keen_charm` (a bare id: it declares no enchant); the `rpg stats`
   reply carries **`  Keen Charm: +5% Crit Chance`**.
3. The iron chestplate: `HELDID … item=iron_chestplate`; REPLY **`Pool: growth, mana_bank, mana_battery, protection,
   recovery, soul_bank, unbreaking`** (as GATE-recovery-chronos's CH1R and GATE-souls-2 read it; `ArmorPoolsTest`); with
   Mana Bank III staged by the dev command, its HELD lore carries **`"Mana Bank III"`** and **`"Mana: +30"`**.
4. Worn: **`MANA … max=130.000`**; taken off: **`MANA … max=100.000`**.

### MN7 — TWO NECKLACES WORN: EACH CONTRIBUTES (E5, OPEN FOR BEN)

1. `STAGE accessory equip slot=1 … stored=mana_necklace(mana_bank=1)`, then `slot=2 … stored=mana_necklace(mana_bank=1)`.
2. **`MANA … max=120.000`**; the `rpg stats` reply carries **`  Mana Necklace: Mana Bank I, +10 Max Mana` TWICE** (slots 1
   and 2).
3. After `accessory: clear`: **`MANA … max=100.000`**.

## WHAT ONLY THE BOOT CAN SHOW

- That the reconcile loop merges a worn necklace's value into max mana (E5's wiring: `Accessories.contributions` into
  `PlayerHealthSystem`'s one max-mana reconcile). Unit tests reach `AccessoryContributions` and the one function, never a
  live pool.
- That `/rpg give` mints the guaranteed state and its tooltip (`AccessoryItems.mint` needs a server), and that the table's
  click re-mints it at the new level.
- That a real vanilla view's prepare event reaches our guards (MN5), and that its controls are accepted.
- What Ben's client DRAWS at the table: MN3's Ben half.

## OWED (rows a boot cannot stage here, listed, not skipped)

- **The level across a RELOG, a SERVER STOP AND START, and a DEATH with keep inventory (E6).** Each reloads the same
  `accessories/<uuid>` file, whose slot text is the WHOLE item (`VaultCodec.encode` of `serializeAsBytes`, READ); the worn
  read takes the level off that item (`AccessoryEnchantsPaperTest.e6_*`); a missing or unreadable level reads as starts_at
  (`AccessoryEnchantsTest.e6_*`). Death does not touch the accessory store. **Unit-held.**
- **Carried in a CHEST (E5).** Only the store is read for accessories (`Accessories.contributions`), and nothing else reads
  a max-mana enchant off anything but the four armor slots (`e5_notWhileHeld_*`). **Unit-held**; MN2 stages "held".
- **The vanilla enchanting table's fuel slot (N2).** The table BLOCK is hijacked, so the vanilla menu never opens
  (`ManaNecklaceContentTest.n2_theVanillaEnchantingTableNeverOpens_*`); no verb right-clicks a block. **Unit-held.**
- **The 2x2 grid and the crafter (N2).** The same `onPrepareCraft` (the 2x2 too) and `onCrafterCraft` verdict MN5 reads on
  the workbench. **Unit-held.**

## THE STACK'S EARLIER GATES: WHAT E1 TO E7, N1 AND N2 MOVE THAT THEY READ (the stacked-gate rule)

Grepped 2026-11-30 over `docs/gates/*.md` for each thing the stack changes that a row reads:

- **R0c's `8 accessories`** (every gate since the Blink Tome's): **`9 accessories`** on a boot of this head. Restated above.
- **The `STAGE accessory equip` line** (GATE-healing-tome.md, GATE-blink-tome.md, GATE-mana-battery.md): on a boot of this
  head it ENDS with ` stored=<id>` (their accessories print their bare id). Every field they predicted is unchanged and in
  the same order; the line is longer.
- **"Accessories cannot be enchanted."** (GATE-accessories-a.md, GATE-healing-tome.md, GATE-blink-tome.md): UNCHANGED for
  every one of the eight (the table and `/rpg enchant` still refuse them in those words).
- **Armor's Mana Bank** (its pool line, its tooltip, its +10 / 20 / 30): unchanged values by the same function (MN6).
- **The R0d count** (`630 scenarios across 69 gates`): `637 across 70` on this head. Restated above.

## READS (READ / INFERRED / UNVERIFIED)

- **READ (javap, `paper-26.1.2.jar`, build 74):** `TransientCraftingContainer.setItem` calls `menu.slotsChanged` at once;
  `CraftingMenu.slotsChanged` runs the grid's recompute through its `ContainerLevelAccess` and calls
  `CraftEventFactory.callPreCraftEvent`; `ItemCombinerMenu`'s input container's `setChanged` calls `slotsChanged`, which
  calls `createResult`, whose lambda calls `CraftEventFactory.callPrepareSmithingEvent`. **INFERRED:** a view opened by
  `openWorkbench(location, true)` / `openSmithingTable(location, true)` has a live `ContainerLevelAccess` (the controls in
  MN5 are what verify it).
- **READ:** every runtime use of lapis lazuli (the plan's N2 table): the enchanting fuel, blue dye, lapis block, the
  `trim_materials` tag; the cleric's trade gives lapis, never takes it.
- **READ:** `/enchanting` opens the Nexus enchant screen at bookshelf power 0, gated at RPG level 10 (`NexusStationGate`);
  `/gear` opens the Equipment screen, level 1; its accessory slots are raw 10, 19, 28, 37.
- **READ:** the table's prices (`EnchantCost`: the full price of the TARGET level in XP points; I 352, II 910, III 2920 at
  power 0) and its messages (`EnchantMenu.applyCandidateClick`, `feedbackFor`).
- **INFERRED:** the `xp query` reply's wording (vanilla's translation, `commands.experience.query.levels` /
  `.points`); only its number is predicted.

## CC'S CALLS

- **A new verb, `vanilla_use`**, for MN5: the brief's "each vanilla use a row CAN stage" needed a vanilla view no verb
  opened. It builds its inputs (a COPY of the hand) and empties them before closing, so his inventory is never spent.
- **`shift_click` matches an accessory id** (into the table, out of the Equipment screen).
- **The `STAGE accessory equip` line gains ` stored=`**, and **`accessoryName` prints an enchantable accessory's level**
  (`mana_necklace(mana_bank=3)`), so CAPTURED, RESTORED, PAD and STAGE lines carry it (E6). The eight print as before.
- **MN3's question names I to II and II to III** (the brief's example named only I to II).
- **MN4 buys its own III** (a second 910 + 2920 on staged wallets): the lint's SELF_STAGED refuses a chained row, and a
  first draft that chained it on MN3 was refused by `ManaNecklaceGateCommandTest.lintClean_everyRule`.
- **MN3 waits 40 ticks between clicks** so Ben can see each level before the next.

## OPEN FOR BEN (every placeholder, one list)

- **Two necklaces worn: each contributes (+60 at III).** E5, SEAT PLACEHOLDER 2026-11-30.
- **Where the one enchant sits in the menu: the FIRST column.** E4, SEAT PLACEHOLDER 2026-11-30 (the plan says why).
- **The tooltip's wording and order** ("Mana Bank I", a blank, "Mana: +10", "Universal accessory", flavour, footer), and its
  **glint**. E7, SEAT PLACEHOLDER. *The brief quoted "Max Mana: +10"; armor shows "Mana: +10", and E7 says "the way armor
  shows one".*
- **The stats sheet's line**: "Mana Necklace: Mana Bank II, +20 Max Mana". SEAT PLACEHOLDER.
- **The necklace's flavour**: "A deep blue stone on a fine chain." / "It holds what you spend." SEAT PLACEHOLDER (CC's words).
- **The smithing refusal is silent** (the result stays empty), as the crafting guards are.

## R0b, RUN BEFORE COMMIT

**Read offline, 2026-11-30, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` (3077644 bytes, 01:48:12), built by `./mvnw clean
package` from this branch's working tree (on `12a7759b`, the gate's files uncommitted), the full suite green in the same
run.** Not the deployed jar: the boot reads that one.

- `GATE-mana-necklace-r0b.ps1`: **11 PRESENT, 0 ABSENT; then 1 ABSENT, 0 PRESENT; then 2 PRESENT**, 16 lines. As predicted.
- `GATE-homing-aim-r0b.ps1`: **7 / 0, 1 / 0, 2 / 0**, 12 lines. Unchanged.
- `GATE-revenant-repeater-r0b.ps1`: **13 / 0, 4 / 0, 2 / 0**, 21 lines. Unchanged.

## READINGS — THE BOOT OF `f6aa7940`, 2026-11-30 (written after the run; nothing above this heading was edited)

**R0 PASSES. MN1 to MN7 all PASS on every named field; no row is VOID.** Ben's one answer (MN3), verbatim: **"yes"**.
**One defect in this gate's own prose, not in the build:** MN1 predicts a `HELDID … item=mana_necklace` line three times,
and MN1's scenario never asks for one (it has `hold` and `dump: held`, no `held_id`), so no `HELDID` line exists in MN1.
The hand is carried by `DRIVE hold … item=mana_necklace` instead. Recorded here for the seat to rule; MN1's subject (three
identical HELD lines at T(I)) reads as predicted.

### THE CHECKLIST, TICKED

1. The seat's boot approval of `f6aa7940dbec` (2026-11-30); Ben's own word, "ready".
2. The heads on origin equal the seat's list: #369 `8733fec2`, #370 `40eb2b18`, #371 `12a7759b`, #372 `f6aa7940`; CI
   success, push and pull_request, on `40eb2b18`, `12a7759b`, `f6aa7940` by `headSha`. `git status --porcelain` empty;
   `HEAD` = `f6aa7940dbece795e63367751f3f3e744bd3b05f`.
3. `java.exe count: 0`.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-11-30-pre-mana-necklace` (a new folder): `run\world files=193
   copy=193`, `run\plugins\Rpg files=214 copy=214`; his player `.dat` 6227 bytes; build file 775 bytes sha256
   `ECE78D65EC2486CB…`; accessory file 95 bytes `FF48C3A3E4FB4DD8…` (`"entries": []`); profile 354 bytes
   `E25760089F8900A9…`, `archetypeId=mage elementId=fire souls=9 lifetimeXp=712611`. His XP bar (the `.dat`): `XpLevel
   114`, `XpP 0.2108295`, `XpTotal 6122`.
5. Saved difficulty `normal` (the decompressed `level.dat`), before and after.
6. `config line 12:   dev-pack-on-join: true`; no `run\rpgfight`.
7. "Booting now" sent in its own message, with "do NOT log in until I tell you R0 passed"; the boot ran on Ben's next
   message ("ok").
8. Boot as `tail -n +1 -f <scratchpad>/console.txt | ./scripts/dev-server.sh --refresh-content`; **deployed jar 02:40:34**
   (3077653 bytes), **`latest.log` first line 02:40:35**, read first; `Done (7.312s)` at 02:40:42.
9. R0 read by 02:41:16 with 0 `joined the game` lines; **"R0 PASSED" sent in its own message before he logged in. His first
   join: 02:46:57.**
10. After `/stop` (02:47:44; `Saving players` 02:47:44, `All dimensions are saved` 02:47:45, through `Awaiting termination
    of I/O pool`): `java.exe count: 0`. The feeder stopped with step 9a's `kill` (the boot's background task then
    reported its exit); step 9a's count printed **`0`**. Build file 775 bytes `ECE78D65EC2486CB…` and accessory file 95
    bytes `FF48C3A3E4FB4DD8…`, **both byte-identical** to step 4. Profile 354 bytes `E35944C288018BF9…`,
    `archetypeId=mage elementId=fire souls=9 lifetimeXp=712611`: it differs from the backup **only** in
    `lastSeenEpochMillis` (the quit save; `Compare-Object` prints that one line each way). **His XP bar after: `XpLevel
    114`, `XpP 0.2108295`, `XpTotal 6122`, EQUAL to the backup's.**

### R0 — PASS

- R0a `[Rpg] Build: f6aa7940`.
- R0b on the deployed jar: `GATE-mana-necklace-r0b.ps1` **11 PRESENT / 0 ABSENT, 1 ABSENT / 0 PRESENT, 2 PRESENT / 0
  ABSENT** (16 lines); `GATE-homing-aim-r0b.ps1` 7 / 1 / 2 (12 lines) and `GATE-revenant-repeater-r0b.ps1` 13 / 4 / 2
  (21 lines), unchanged.
- R0c `… 9 accessories …`; `Mint-on-craft: 42 indexed, 42 claiming, of 63 gear definitions`; `WARN]: [Rpg]` 0 (control
  `INFO]: [Rpg] Loaded` 7); `Refusing`, `Skipping`, `SEVERE`, `Exception` 0 each.
- R0d one `[Rpg] Selftest: dev server, 637 scenarios across 70 gates […, mana-necklace]`; `630 scenarios` 0, `69 gates` 0.
- R0e `FIGHTWORLD sweep … folders=0`; `deleting` 0, `orphan` 0.
- **R0f — PASS**, 0 players online, 34 lines fed between BEGIN and END (the control and the table's 33), logged at
  02:41:16: **the control alone failed to parse** (`Expected double` / `…dz=4]<--[HERE]`). Tells: `Unknown or incomplete
  command` 0, `Incorrect argument` 0, `Invalid` 0, `Expected` 1, `<--[HERE]` 1. The 16 player rows replied `Players
  only.` x13, `Run this as a player.` x1, `No player was found` x2 (16). *(The parse output is logged in the same tick as,
  and BEFORE, the `say PARSECHECK BEGIN` line; the slice read was the log's lines 84 to 104.)*
- D2's lines: `RUN START mana-necklace rows=7 selftest=f6aa7940`; `CAPTURED … class=mage accessories=[-,-,-,-] … souls=9`
  and `RESTORED xp=712611 cell=mage/fire gamemode=SURVIVAL … difficulty=NORMAL … vanilla_xp=114+0.211 … souls=9
  accessories=[-,-,-,-]`, **the two `builds=` fields EQUAL** (compared as strings, 216 characters); 0 `NOT-RESTORED`;
  `RUN FINISHED`.
- The setup: `SOULS clamp player=BaronVonYeetus before=9 after=0 max=0` (the only one); `PAD stood at=104.50 201.00 -3.50
  yaw=-90.000 pitch=0.000`; `PREFLIGHT ok box=0..2 east -2..2 south air=30/30 floor solid=15/15`; `DIFFICULTY found=NORMAL
  set=NORMAL`; `ITEMS cleared=0`, `ACCESSORIES cleared=0 pad [-,-,-,-]`; `SELF customHP=100.000/100.000`.

### THE ROWS

T(N) is the tooltip above. Every row's START/DONE pair is present (MN1 18 ticks, MN2 57, MN3 396, MN4 82, MN5 26, MN6 58,
MN7 40). No menu event but the driver's appears in the log, and every SCREEN dump is the predicted one: no row is VOID.

| row | named field | read | verdict |
|---|---|---|---|
| MN1 | the three `HELD mana_necklace LAPIS_LAZULI x1 name="Mana Necklace"` lines | lore T(I) each; **byte-identical** after the timestamp (`sort -u` of the three: 1 line); no II, III or `Locked` | **PASS** (the `HELDID` clause: the prose defect above) |
| MN2 | held: `MANA … max=` / sheet | `max=100.000`; no `Accessories` block | **PASS** |
| | worn: `STAGE … stored=` / `MANA` / sheet | `slot=1 id=mana_necklace … stored=mana_necklace(mana_bank=1)`; `max=110.000`; `Accessories`, `  Mana Necklace: Mana Bank I, +10 Max Mana` | |
| | off: unequip / `MANA` / hand / sheet | `shift-click … top slot=19 mana_necklace x1`; `ACCESSORY menu unequip player=BaronVonYeetus slot=1 item=mana_necklace`; `max=100.000`; `DRIVE hold … item=mana_necklace`; no `Accessories` block | |
| MN3 | step 1 wallet | `25` levels, `0` points; the TELL | **PASS** |
| | step 2 dump | SLOT 4 T(I); **SLOT 10 `"Mana Bank I"`, `"+10 Max Mana"`, `""`, `"Active on this item."`, `"Click to raise its level -- 910 XP."`**; slots present 4, 7 (`Bookshelf Power 0/30`), 8 (`Enchanting`), 10, 48, 49 and no other; no empty marker | |
| | step 3 click | `Mana Bank is now II for 910 XP. (+20 Max Mana)`; SLOT 10 `"Mana Bank II"`, `"+20 Max Mana"`, …, `"Click to raise its level -- 2920 XP."`; SLOT 4 T(II); wallet `0` / `0` | |
| | step 4 click at 39 | `Mana Bank costs 2920 XP; you have 2727.`; SLOTS 10 and 4 unchanged (II); wallet `39` / `0` | |
| | step 5 click at 40 | `Mana Bank is now III for 2920 XP. (+30 Max Mana)`; SLOT 10 `"Mana Bank III"`, `"+30 Max Mana"`, `""`, `"Active on this item."` (no price line); SLOT 4 T(III); wallet `0` / `0` | |
| | step 6 click at 5 | `Mana Bank is already at its maximum.`; SLOTS 10 and 4 unchanged (III); wallet `5` / `0` | |
| | step 7 closed | `HELD mana_necklace LAPIS_LAZULI x1 name="Mana Necklace"`, T(III) | |
| | **the ASK** | `ASK 1 question="Did the enchanting table show the Mana Necklace with Mana Bank, and did it go from I to II and then to III?" answer="yes" ticks=125`; chat `<BaronVonYeetus> yes` 02:47:31 | |
| MN4 | the self-staged buy | `Mana Bank is now II for 910 XP. (+20 Max Mana)`, `Mana Bank is now III for 2920 XP. (+30 Max Mana)`; SLOT 10 `"Mana Bank III"` | **PASS** |
| | equip slot 2 | `stored=mana_necklace(mana_bank=3)`; `max=130.000`; `  Mana Necklace: Mana Bank III, +30 Max Mana` | |
| | off | `shift-click … top slot=28`; `ACCESSORY menu unequip … slot=2 item=mana_necklace`; `max=100.000`; HELD T(III) | |
| | equip slot 3 | `stored=mana_necklace(mana_bank=3)`; `max=130.000`; the sheet line as in slot 2; then `accessory clear cleared=1` | |
| MN5 | the six `VANILLA` lines, in order | `blue_dye`/necklace `none`; `blue_dye`/lapis **`BLUE_DYE x1`**; `lapis_block`/necklace `none`; `lapis_block`/lapis **`LAPIS_BLOCK x1`**; `trim`/necklace `none`; `trim`/lapis **`IRON_CHESTPLATE x1 trim=lapis`** (every control accepted) | **PASS** |
| | the hand after | `HELDID slot=0 item=mana_necklace offhand=empty` | |
| MN6 | the Keen Charm | `HELD keen_charm ECHO_SHARD x1 name="Keen Charm"`, `"+5% Crit Chance"`, `"Universal accessory"`, `""`, `"It finds the gap for you."`, `""`, `"Uncommon Accessory"`; `stored=keen_charm`; `  Keen Charm: +5% Crit Chance` | **PASS** |
| | armor's pool and value | `HELDID … item=iron_chestplate`; `Pool: growth, mana_bank, mana_battery, protection, recovery, soul_bank, unbreaking`; HELD lore `"Mana Bank III"`, `"Mana: +30"`; worn `max=130.000`, off `max=100.000` | |
| MN7 | two worn | `slot=1 … stored=mana_necklace(mana_bank=1)`, `slot=2 … stored=mana_necklace(mana_bank=1)`; `max=120.000`; `  Mana Necklace: Mana Bank I, +10 Max Mana` **twice**; after `accessory clear cleared=2`, `max=100.000` | **PASS** |

### OBSERVED, NOT PREDICTED

- **Ben typed `/weather clear` (02:47:02) before `/gamemode survival`**, outside the instructions. No row reads the
  weather, and the run does not capture or restore it, so the world is left clear.
- **19 `MOBREMOVE <uuid>` lines** (one at 02:47:07, eighteen at 02:47:15), outside any row's lines and with no selftest
  entity spawned (every `LEFTOVER living=0`). INFERRED, not read: the nameplate manager logging the mobs around his
  login spot (-109, 63, 15) as their chunks unloaded once the setup moved him to the pad.
- `current=` in every `MANA` line sits above 100 by the regeneration since the equip (100.300, 100.450, 100.350, 100.550),
  at most `max`, as THE LINES say; not predicted.
- RESTORED reads `spawn_mobs=false spawn_phantoms=true time=1000`; CAPTURED prints no gamerules, so this run has no line
  to compare them against.

### OPEN FOR BEN, ADDED (the seat's boot approval, 2026-11-30; written here because nothing above this heading is edited)

- **`RpgListeners.onAccessorySmithing` refuses ANY accessory in ANY smithing slot, the eight included**, not only the
  necklace in the trim's material slot. Today no accessory has a smithing use, so nothing is lost; whether that breadth
  stands is Ben's call.

## THE SEAT'S RULING ON THE READINGS, 2026-11-30 (appended after the merge; nothing above was edited)

The seat verified from origin: master `928290b3aea2`; #369 `8733fec2a1bc`, #370 `40eb2b18cb36`, #371 `12a7759be695`, #372
`ff59041d27e7` (the readings commit, +106 / -0 in this file only, on `f6aa7940dbec`); the readings head's tree
`9ec79a9a306caab9fa89eec7baf585388cd01b9f`; each head an ancestor of the next; 0 carriage returns; 0 words deleted.

- **R0 PASS** ("R0 PASSED" sent before his join; the control alone failed to parse). **MN1 to MN7 PASS, no row VOID.**
  Ben's one answer (MN3): "yes".
- **MN1's stray clause** (a `HELDID` line predicted three times that the row's steps never request) is a defect in the
  gate's PROSE, which the seat approved without catching. The row's instrument (three HELD dumps, byte-identical, Mana Bank
  I, "Mana: +10") read as predicted: **MN1 is PASS; the clause is recorded as a prose defect, not a miss.**
- **Observed, accepted:** Ben's `/weather clear` before the run (weather is not captured or restored; no reading uses it).
- **NOT accepted as explained: the 19 `MOBREMOVE` lines outside every row. A guess is not a reading.** Owed item 1 of the
  merge approval; READ below.

## THE MERGE OF #369 TO #372, 2026-11-30

Ben, verbatim: **"good to merge"**, with the seat's merge approval of the same day. Origin read before the first squash:
master `928290b3aea2`; original tips #369 `8733fec2a1bc`, #370 `40eb2b18cb36`, #371 `12a7759be695`, #372 `ff59041d27e7`,
all as the seat listed, recorded before the first squash. Bottom-up, each squash bound by `--match-head-commit`, each PR's
checks read on that head immediately before (`build` COMPLETED SUCCESS, push and pull_request), each rebase `--onto` from
the ORIGINAL tip with patch ids equal and the tree equal, each next PR retargeted to master before its base was deleted.

| PR | squashed head | squash | check-absorbed.sh |
|---|---|---|---|
| #369 | `8733fec2` (no rebase) | `868379fc` | control PASS; ABSORBED at `868379fc` |
| #370 | `4c22eb73` (from `40eb2b18`, 1 commit, tree `10ff7e77`) | `f715dd02` | control PASS; ABSORBED at `f715dd02` |
| #371 | `8e56ac5e` (from `12a7759b`, 1 commit, tree `60f532b2`) | `601cdd0e` | control PASS; ABSORBED at `601cdd0e` |
| #372 | `f6e5b51f` (from `ff59041d`, 2 commits) | `d762c452` | control PASS; ABSORBED at `d762c452` |

**`origin/master^{tree}` = `9ec79a9a306caab9fa89eec7baf585388cd01b9f`, the readings head's tree.** #372's squash subject
carries no "(NOT RUN)". No CI run was re-run. The four branches are deleted; `git ls-remote --heads origin` lists master
alone. CI on master `d762c452`: `build` push, completed, success. **Merge defects: none found**; every step went as written, and no STOP was raised.

## OWED ITEM 1, READ: THE 19 `MOBREMOVE` LINES (2026-11-30, after the merge)

- **What writes the line (READ, source):** `MobNameplateManager.onMobRemove` logs `MOBREMOVE <uuid>` when its trace is on,
  and is called only from `RpgListeners.onEntityRemove`, on Paper's `EntityRemoveFromWorldEvent` for any non-player
  `LivingEntity`: a death, a despawn, a chunk unload, a `/kill`, or anything else that takes an entity out of the world.
  The selftest's setup turns the trace on (`SelfTestDrivers`, `DRIVE trace on=true` at 02:47:05) and restores it at the
  end (`SelfTestSnapshot`), so every removal anywhere on the server from 02:47:05 on was logged. **The line names a
  removal from the world, never a kill.**
- **Which bodies, and where they are now (READ, his world's entity files, by UUID).** A scan of every chunk of
  `dimensions/minecraft/overworld/entities/*.mca` for each UUID's 16 bytes, after the stop and in the backup (control:
  every chunk read decompressed and carried a `minecraft:` id, 699 and 700 chunks):
  - **18 of 19** (the 02:47:15 burst) **are saved in his world after the stop**, in the same chunks as in the backup, all
    in regions `r.-1.-1` and `r.-1.0`, chunks x -19..-8, z -4..12: the ring around his login spot (-109, 63, 15; chunk
    -7, 0). One sits one chunk over (-16, 6 to -17, 6): it walked while loaded. **They were unloaded, not removed: the
    setup moved him about 213 blocks to the pad at 02:47:05, and these chunks unloaded about 10 s later.**
  - **1 of 19** (02:47:07, `80abfe53…`, the bee seeded at 02:47:06 `at=218.02 67.12 105.36`, chunk 13, 6) **is gone from the
    entity file** (the backup has it there; the chunk has no entity data after the stop). **In the block file of the same
    chunk, a `bee_nest` / `beehive` held 2 stored bees (`entity_data` x2) in the backup and 3 after.** INFERRED: the bee
    entered its nest; the setup sets `time 18000` (night), when bees go home. A stored bee keeps no UUID, so the identity
    is inferred from the chunk, the species and the counts, not read.
- **Did the selftest remove bodies outside the pad's box? No, on this reading.** No body of his world was destroyed; the
  setup's own sweep (`kill @e[tag=selftest,distance=..64]`) killed nothing (`SETTLED dying=0`), and it ran at 02:47:05, before
  any of the 19 lines; every one of the 19 was over 200 blocks from the stand (the bee `stand_d=206.55`), outside that
  64-block radius. Tags were not read.
