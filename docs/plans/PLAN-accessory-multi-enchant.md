# PLAN — SEVERAL GUARANTEED ENCHANTS ON AN ACCESSORY; MANA BATTERY JOINS THE MANA NECKLACE (`feat/accessory-multi-enchant`, M1 to M8)

**Status: BUILT, NOT BOOTED.** Written 2026-11-30 on `feat/accessory-multi-enchant`, stacked on `feat/dev-accessories`
(#374, `4794df0f`), from the seat's brief of 2026-11-30 (*"BRIEF: ACCESSORIES MAY CARRY SEVERAL GUARANTEED ENCHANTS; MANA
BATTERY JOINS THE MANA NECKLACE. Stacks on #374. NOT A BOOT APPROVAL."*). **The gate rows in section 4 are predictions
only.** They go into the stack's ONE gate branch, which is not opened until Ben's Clump of Gold is designed and built.

## Ben, verbatim, in order (spelling his)

- *"I want to do two things  1. Add Mana Battery to the Lapis Necklace  2. Bring the Clump of Gold over reworked"*
- Asked whether "Lapis Necklace" is a rename, whether both enchants are active at once, whether Mana Battery starts at I,
  whether each is upgraded separately, and whether two is the limit: *"1. Yes i meant the Mana Necklace / 2. Yes, First
  Column Mana Bank, second Mana Battery / 3. No, only the first column enchant starts / 4. Lift the cap generally"*
- **NOT STATED:** whether each enchant is upgraded separately. The seat ruled YES (M4). **The Clump of Gold is not designed
  and nothing of it is built.**

## 1. WHAT WAS BUILT, RULING BY RULING

| ruling | the code | the test that holds it |
|---|---|---|
| **M1** several enchants, in order, up to the table's column count; the same id twice refused; MAX_ENCHANTS removed | `AccessoryDefinition`: `MAX_ENCHANTS` and its refusal REMOVED; the count is checked against `EnchantRoll.SLOTS` (4), which `EnchantMenuLayoutTest` already holds equal to the table's `EnchantMenuLayout.SLOTS`: no second number; a repeated id refused by name. `guaranteedEnchant()` replaced by `enchantable()`. `AccessoryLoader.parseEnchants` skips its registry checks past the same count, so the definition's refusal names the file | `AccessoryMultiEnchantTest` m1_* (4); `AccessoryMultiEnchantPaperTest` m1_* (2); `AccessoryEnchantsPaperTest.e1_theSameEnchantTwiceIsRefused…` (replaces the two-entries row) |
| **M2** entry 1 starts at 1..max; every later entry starts at 0 (LOCKED); both refused by name quoting Ben | `AccessoryEnchant` allows `starts_at` 0..3; `AccessoryDefinition` refuses entry 1 at 0 and a later entry above 0. `GuaranteedEnchant.minted(list)`: one slot per entry, a locked entry is one candidate at level 0 with `EnchantSlot.NONE` (gear's locked shape; no new state) | m2_* (4 core, 1 paper); `m8_theShippedNecklace…` |
| **M3** every unlocked slot active at once | `EnchantState.effective()` already lists each slot's active candidate; `Accessories.wornEnchants` (extracted, public, pure) sums each stat over the whole state and gives one sheet entry per ACTIVE enchant; `AccessoryContributions.of` already carried a map of stats per slot | m3_* (core 2, paper 1) |
| **M4** each column unlocked and levelled on its own, by the existing path and prices | No table change but the read: `EnchantMenu.stateOf` reads through `AccessoryItems.honoured(list, …)`. A locked cell is `EnchantClickIntent.UNLOCK` (level I and active in one click, `applyCandidateClick`), at `EnchantCost.xpPoints(1, power)` | `m4_*` (4): the intent, the prices, every reachable state KEPT by the read, a click in one column never moving the other, AT_MAX at III and free |
| **M5** the stored state honoured slot by slot | `GuaranteedEnchant.read(list, stored, maxLevelOf)`: per declared entry, the stored slot is kept only if it is one candidate, the declared id, a level from `starts_at` to the cap, and active exactly when that level is 1 or more; otherwise THAT slot reads as minted. Fewer stored slots: the missing ones minted; extra ones dropped. The one-entry overloads delegate | `m5_*` (3): the seat's table, and every stored level 0..3 in both slots against caps 1..3 |
| **M6** Mana Battery as a wearer stat; one function and one conversion for armor and the accessory | `EnchantEffect.MANA_REGEN` declares `AccessoryStat.MANA_REGEN`; `WearerStatEnchants.contribution` gains the MANA_REGEN arm, `ManaRegen.contribution(ManaRegen.perSecondFromPerFiveSeconds(bonus))`, armor's scan's old expression moved, not copied; `ManaBatteryModifierItems` now calls it. HEALTH_REGEN stays undeclared | `m6_*` (core 1, paper 2: the value at I/II/III equals the old armor expression executed, locked gives no source, and neither caller copies the conversion); `ManaBatteryModifierItemsTest` re-pinned to the new shape |
| **M7** the tooltip, the table, the sheet | `AccessoryLore`: a MANA_REGEN arm, armor's own line (`"Mana Regen: +N/5s"`, `ArmorLoreLines.manaBatteryValue`). The top block lists ACTIVE enchants only (unchanged `EnchantLore.lines`). `AccessoryLoreLines.sheetBlock` gives ONE LINE PER ACTIVE ENCHANT under the accessory's name. `SelfTestSnapshot.accessoryName` prints every declared enchant (`mana_necklace(mana_bank=3,mana_battery=0)`), and one enchant prints exactly as before | `m7_*` (core 1, paper 1, `AccessoryMultiEnchantSnapshotTest` 1) |
| **M8** the necklace | `mana_necklace.yml`: `mana_bank starts_at 1`, `mana_battery starts_at 0`. Nothing else in it moves | `m8_*` (2); `ManaNecklaceContentTest.n1_bensNecklace_asShipped` re-pinned |

**Untouched, and green on this branch:** `GATE-mana-necklace.md` and its two test classes (`ManaNecklaceGateArithmeticTest`
5, `ManaNecklaceGateCommandTest` 7), `golden-lore.txt` (the eight are not enchantable), armor's `mana_battery.yml` and
`mana_bank.yml`, every frozen gate and scenario, #374's files.

### THE MUTATIONS, ONE PER RULE (two where a rule has two independent parts), 2026-11-30, on the working tree

Each was a single-site literal edit (`perl` reading the needle and replacement from the environment, so no delimiter can
break it) of a needle counted at **exactly 1** in the file first, from a pristine scratchpad copy. Every one read **marker
present 1, original left 0** (M8's two-line edit: 2 and 0), line delta 0. Each was restored by `cp`; `cmp` read identical;
`git grep MUTX` over `core`, `paper/src` afterwards: none. Run with `-Dmaven.test.failure.ignore=true` so paper's rows also ran
against a mutated core (the first pass without it stopped the reactor at core, and is not counted). Classes run:
`AccessoryMultiEnchantTest, AccessoryEnchantsTest, AccessoryMultiEnchantPaperTest, AccessoryEnchantsPaperTest,
ManaNecklaceContentTest, AccessoryMultiEnchantSnapshotTest, ManaBatteryModifierItemsTest, ManaNecklaceGateArithmeticTest`
(M7 and M8: also `DevAccessoriesTest`).

| mutation | edit | red (first failing assertion each) |
|---|---|---|
| **M1-CAP** | `AccessoryDefinition`: `> …EnchantRoll.SLOTS) {` → `SLOTS + 1` | 2: `m1_asManyEntries…` *"Expected IllegalArgumentException… nothing was thrown"*; paper `m1_theLoaderTakesTwo…` *"no skip line: []"* |
| **M1-DUP** | `if (!seen.add(…))` → `if (false && …)` | 3: `m1_theSameEnchantTwice…`; `e1_theSameEnchantTwiceIsRefused…`; paper `m1_theLoader…` (line 120, the duplicate half) |
| **M2-LATER** | `if (i > 0 && e.startsAt() != 0)` → `if (false && …)` | 2: `m2_everyLaterEntryMustStartLocked…`; paper `m2_theLoaderRefusesALaterEntry…` |
| **M2-MINT** | `GuaranteedEnchant.mintedSlot`: `int level = e.startsAt();` → `Math.max(1, e.startsAt())` | 8: `m2_theMintedState…`; `m5_theSeatsTable` *"old necklace at III"*; `m5_never…` *"cap 1 stored 0/2"*; paper `m3_…` *"fresh … expected <{MAX_MANA=10.0}> but was <{MAX_MANA=10.0, MANA_REGEN=0.2}>"*; `m4_columnTwo…` *"expected <UNLOCK> but was <LEVEL_UP>"*; `m6_…` *"locked: no source"*; `m7_theTooltip…`; `m8_theShipped…` |
| **M3-FIRSTONLY** | `Accessories.wornEnchants`: `for (… : declared)` → `declared.subList(0, 1)` | 1: paper `m3_aWornNecklace…` *"expected <{MANA_REGEN=0.6, MAX_MANA=30.0}> but was <{MAX_MANA=30.0}>"* |
| **M4-READKEEPS** (the read undoes a column-2 purchase) | `GuaranteedEnchant.read`: `out.add(honours(…) ? …)` → `out.add(i == 0 && honours(…) ? …)` | 5: paper `m4_everyStateTheClicksCanReach…` *"1/1 is kept"*; paper `m3_…`; core `m5_aLegalTwoSlotState…`, `m5_never…`, `m5_theSeatsTable` (*"level 9"*) |
| **M5-WHOLESTATE** (the one-slot rule back: any bad slot mints all) | the same line → `if (!honours(…)) return minted(declared); out.add(slot);` | 3: `m5_theSeatsTable` *"old necklace at III"*; `m5_never…`; paper `m3_…` *"expected <{MAX_MANA=30.0}> but was <{MAX_MANA=10.0}>"* (an old III necklace would lose its III) |
| **M6-NOCONVERT** | `WearerStatEnchants`: `ManaRegen.contribution(ManaRegen.perSecondFromPerFiveSeconds(bonus))` → `ManaRegen.contribution(bonus)` | 3: paper `m6_theOneFunction…` *"level 1 ==> expected <0.2> but was <1.0>"*; paper `m3_…` (the sheet text); `ManaBatteryModifierItemsTest` *"the one conversion, then the one seam, in the shared function"* |
| **M7-TOOLTIP** | `AccessoryLore`: the MANA_REGEN arm's `if` → `if (false)` | 1: `m7_theTooltip…` (the `"Mana Regen: +1/5s"` row) |
| **M7-SHEET** | `AccessoryLoreLines.sheetBlock`: `for (… : perEnchant)` → `perEnchant.subList(0, 1)` | 1: core `m7_theSheetHasOneLinePerActiveEnchant…` |
| **M7-STOREDNAME** | `SelfTestSnapshot.enchantedName`: `i < enchantIds.size()` → `i < 1` | 1: `AccessoryMultiEnchantSnapshotTest` *"expected <mana_necklace(mana_bank=3,mana_battery=0)> but was <mana_necklace(mana_bank=3)>"* |
| **M8-CONTENT** | `mana_necklace.yml`: the `mana_battery` entry commented out (2 lines) | 7: `ManaNecklaceContentTest.n1_bensNecklace_asShipped`; paper `m8_theShipped…`, `m4_theTableTakes…` *"two columns"*, and 4 errors in rows that build a two-slot state |

**What no mutation above holds, said plainly:** M4's click arithmetic itself (intent, target level, price, the deduction)
is the shared table path, untouched here and held by `EnchantClickIntentTest`, `EnchantChargeTest` and the merged gates; this
branch's tests drive the MODEL transitions the menu's `UNLOCK` and `LEVEL_UP` arms run (`withLevel`, `withActive`), not the
menu's `applyCandidateClick` (it needs a `Player`). The render of column 2 (raw 12) is not unit-held: gate row 3 reads it.

## 2. WHAT WAS READ, EACH MARKED

- **The table's column count — READ.** `EnchantMenuLayout.SLOTS = 4` (paper), held equal to `EnchantRoll.SLOTS = 4` (core)
  by `EnchantMenuLayoutTest` (*"the roll makes more slots than the table shows"*). The definition reads `EnchantRoll.SLOTS`
  because core cannot see paper. Column N's first cell is `rawSlotFor(N-1, 0)`: **10, 12, 14, 16** (`(1 + 0) * 9 + 1 + 2 * slot`;
  10 and 12 pinned by `EnchantMenuLayoutTest`).
- **The locked state — READ.** `EnchantSlot(List.of(new EnchantCandidate(id, 0)), EnchantSlot.NONE)`: what `addCandidate`
  builds and the roll offers on gear. `EnchantSlot` forbids a locked candidate active, so "active at level 0" cannot be held
  by the model at all. **No new state.**
- **The unlock price to I — READ and EXECUTED.** `EnchantClickIntent.of` on a locked candidate is `UNLOCK`;
  `EnchantCharge.targetLevel(UNLOCK, 0)` is 1; `EnchantCost.xpPoints(1, 0)` = **352** at bookshelf power 0 (II **910**,
  III **2920**; at power 30: 246, 637, 2044). The menu's UNLOCK arm is `withLevel(slot, c, 1).withActive(slot, c)`: one click
  unlocks AND activates. Reply: `"Unlocked " + name + " I and made it active for " + cost + " XP." + effect`.
- **How gear shows a locked candidate — READ.** On the ITEM'S TOOLTIP: **not at all.** `EnchantLore.lines` iterates
  `state.effective()`, which skips a slot with nothing active; so a locked Mana Battery is absent from the necklace's
  tooltip, as a locked candidate is absent from a weapon's. In the TABLE: a locked cell is named bare (`EnchantLoreLines.label`
  at level 0), dark grey, its effect described at I, and its last line `"Locked. Click to unlock at I -- <price> XP."`
  (`EnchantMenu.candidateIcon`); its icon is the enchant's own (`redstone_block` for Mana Battery), locked or not.
- **The regen conversion, and where armor used it — READ.** `ManaRegen.perSecondFromPerFiveSeconds(x) = x /
  StatsSheetLines.RATE_WINDOW_SECONDS` (5). Before this branch armor used it in exactly one place,
  `ManaBatteryModifierItems.desiredModifiers` (`ManaRegen.contribution(ManaRegen.perSecondFromPerFiveSeconds(bonus))`); the
  display-side uses (`ArmorLoreLines.manaBatteryValue`, `EnchantEffectLine`) are formatters, not the modifier. That expression
  now lives in `WearerStatEnchants` and both the armor scan and `Accessories.wornEnchants` call it.
- **The codec, before M5's rule — READ.** `EnchantCodec.decode` clamps every stored level to 0..3 and repairs an active
  index on a locked candidate to nothing-active. **So the seat's "level 9" row cannot reach `GuaranteedEnchant.read` as 9:
  it arrives as 3.** For Mana Battery (cap 3) a blob's `mana_battery=9:0` is therefore honoured as **III**, at the cap and
  not above it; against an enchant whose cap is below 3 the clamped 3 reads as minted. **See OPEN FOR THE SEAT.**
- **The accessory sheet's regen part — READ.** `AccessoryLoreLines.modifier(MANA_REGEN, …)` is the accessories' existing
  form, `"+3/5s Mana Regen"`; armor's tooltip reads `"Mana Regen: +3/5s"`, the table's cell `"+3 Mana Regen/5s"`. Three
  existing formatters, each reused where it already applied; none was written here.
- **Mana regen reaches the reconcile from an accessory — READ.** `PlayerHealthSystem` passes
  `fromAccessories.sources(AccessoryStat.MANA_REGEN)` into the mana-regen reconcile beside armor's Mana Battery
  (`ManaTransition`), so the stat needed no wiring; a locked Battery writes no source (`ManaRegen.boosts` is `> 0`).

## 3. CC'S CALLS

1. **The column cap is read from `EnchantRoll.SLOTS`** in core, not `EnchantMenuLayout.SLOTS` (paper, unreachable from core);
   the existing equality test is what makes it the table's number. No constant is named for it.
2. **M2's two refusals live in `AccessoryDefinition`**, beside E1's, so a test can hold them without a server; the loader
   surfaces the definition's message, as it did for E1.
3. **`guaranteedEnchant()` was removed**, not kept: every caller now handles the list, so nothing can silently read entry 1
   alone. `enchantable()` replaces its `isPresent()` uses.
4. **The one-enchant `minted`/`read`/`level` overloads stay**, delegating to the list forms; the merged gate's tests use them.
5. **`AccessoryEnchantsTest.e6`'s "a second slot" row now reads the declared slot KEPT and the extra dropped** (M5); it read
   as minted under E6.
6. **A slot kept by `read` is returned as the same object when nothing changed** (`assertSame` rows).
7. **Each STAT is summed over the whole state, each SHEET LINE's value over its own enchant.** Two enchants sharing an effect
   would sum on the stat (as armor sums a piece) and each show its own number; no shipped accessory has that.
8. **The sheet gives one line per active enchant** (*"one source line per active enchant"*), each `"<Name>: <Enchant> <N>,
   <value>"`; a locked enchant has no line.
9. **The tooltip keeps armor's layout:** every active enchant's name in the top block, then each stat line, both in column
   order; a locked enchant shows nothing (the READ above).
10. **`stored=` prints every declared enchant in column order, a locked one as `=0`**; one enchant prints exactly as the
    merged gate read it.
11. **`ManaBatteryModifierItems` was routed through the shared function** (M6's "share one function"); its numbers are
    unchanged (executed against the old expression), and `ManaBatteryModifierItemsTest` was re-pinned to the new shape.
12. **`mana_necklace.yml`'s comments** were rewritten to name both entries; nothing but the second entry was added.

## 4. THE GATE ROWS, PREDICTED (for the stack's one gate branch; NOT a gate file)

**Staging, every row (as `GATE-mana-necklace.md` did):** his RPG level 1, `clear_inventory`, `clear_state`, `accessory:
clear`, class **mage**, wait 6. The table is the Nexus `/enchanting` screen: **bookshelf power 0**, every price full. Every
wallet staged at 0 points.

**THE TOOLTIP T(a, b)** (EXECUTED, `m7_theTooltip…`): `a` Mana Bank's level, `b` Mana Battery's (0 = locked).
- **T(1, 0)** = `"Mana Bank I"`, `""`, `"Mana: +10"`, `"Universal accessory"`, `""`, `"A deep blue stone on a fine chain."`,
  `"It holds what you spend."`, `""`, `"Common Accessory"`. **Byte-identical to the merged gate's T(I).**
- **T(a, b ≥ 1)** = `"Mana Bank <a>"`, `"Mana Battery <b>"`, `""`, `"Mana: +<10a>"`, `"Mana Regen: +<b>/5s"`, then the same
  five lines. (T(2,1) and T(3,3) are pinned whole in the test.)

**THE SHEET'S MANA REGEN LINE:** the binding prediction is RELATIVE: **R** is the `Mana Regen` line read in the same row with
nothing worn, and Mana Battery at `b` adds exactly **b.00/5s** (EXECUTED: `perFiveSecondsBonus` of the one function's value
reads `"<b>/5s"` at 1, 2, 3). **INFERRED, not executed for this staging:** R = `  Mana Regen   5.00/5s` (`StatsSheetTest`'s
bare reading; `mana_battery.yml`'s EXECUTED table "bare 5.00/5s"). **OWED to the gate branch:** an arithmetic test executing
the four sheet strings for this staging.

### Row 1 (AUTO) — three fresh necklaces, identical; Mana Bank I active; Mana Battery locked; the tooltip whole

Three times `rpg give mana_necklace`, `hold`, `dump: held`: **`HELD mana_necklace LAPIS_LAZULI x1 name="Mana Necklace"`, lore
T(1, 0)**, the three byte-identical after the timestamp. **No** `Mana Battery`, no `Locked`, no `Mana Regen` line on the item.

### Row 2 (AUTO) — worn fresh: max mana +10; mana regen exactly as with nothing worn

1. Held: `MANA … max=100.000`; `rpg stats`: no `Accessories` line; its `Mana Regen` line = **R**.
2. `accessory: equip 1`: **`STAGE accessory equip slot=1 id=mana_necklace tick=<t> stored=mana_necklace(mana_bank=1,mana_battery=0)`**;
   **`MANA … max=110.000`**; `rpg stats`: `Accessories`, then **exactly one** line **`  Mana Necklace: Mana Bank I, +10 Max
   Mana`**; `Mana Regen` **= R, unchanged**.

### Row 3 (AUTO + the ONE ASK) — at the table: both columns; each unlocked and levelled on its own

1. 16 levels. The necklace into the table: `SLOT 4 LAPIS_LAZULI name="Mana Necklace"`, lore T(1, 0);
   **`SLOT 10 LAPIS_LAZULI name="Mana Bank I"`**, lore `"+10 Max Mana"`, `""`, `"Active on this item."`, `"Click to raise its
   level -- 910 XP."`; **`SLOT 12 REDSTONE_BLOCK name="Mana Battery"`** (dark grey), lore `"+1 Mana Regen/5s"`, `""`, `"Locked.
   Click to unlock at I -- 352 XP."`; **no other candidate cell** (14, 16 and every lower row filler) and **no empty marker**
   (`No weapon enchant`, `No unique enchant` absent).
2. At **15** levels (315 points), click 12: **`Mana Battery costs 352 XP; you have 315.`**; SLOT 10 and 12 unchanged; `xp
   query` **15 / 0**.
3. At **16** levels (352), click 12: **`Unlocked Mana Battery I and made it active for 352 XP. (+1 Mana Regen/5s)`**; SLOT 12
   `"Mana Battery I"` (green), lore `"+1 Mana Regen/5s"`, `""`, `"Active on this item."`, `"Click to raise its level -- 910
   XP."`; **SLOT 10 unchanged** (`Mana Bank I`); SLOT 4 lore T(1, 1); `xp query` **0 / 0**.
4. At 25 (910), click 12: **`Mana Battery is now II for 910 XP. (+2 Mana Regen/5s)`**; SLOT 10 unchanged; 0 / 0. At 40
   (2920), click 12: **`Mana Battery is now III for 2920 XP. (+3 Mana Regen/5s)`**; SLOT 12 has no price line (AT_MAX); 0 / 0.
5. At 25, click **10**: **`Mana Bank is now II for 910 XP. (+20 Max Mana)`**; **SLOT 12 unchanged** (`Mana Battery III`).
6. At 5 levels, click 12: **`Mana Battery is already at its maximum.`**; 5 / 0 (nothing charged).
7. Between purchases (each a separate staging, the necklace worn and the sheet read): **max mana does not move** with Mana
   Battery's level (110 at Mana Bank I), and **Mana Regen reads R + 1.00, R + 2.00, R + 3.00 /5s** at I, II, III.
8. **THE ONE ASK:** *"Did the table show Mana Bank in the first column and Mana Battery in the second, and did Mana Battery
   unlock?"* PREDICTED: yes. Its Ben half is what his client DREW; the AUTO half above is the server's slots.

### Row 4 (AUTO) — both at III worn; off; on again

Self-staged: a fresh necklace bought to Mana Bank III and Mana Battery III at the table on its own wallets.
1. `STAGE accessory equip slot=2 … stored=mana_necklace(mana_bank=3,mana_battery=3)`; **`MANA … max=130.000`**; `rpg
   stats`: **`  Mana Necklace: Mana Bank III, +30 Max Mana`** and **`  Mana Necklace: Mana Battery III, +3/5s Mana Regen`**;
   Mana Regen **R + 3.00/5s**.
2. Unequipped (`/gear`, shift-click raw 28): `max=100.000`; Mana Regen **R**; `HELD …` lore T(3, 3).
3. `accessory: equip 3`: **`stored=mana_necklace(mana_bank=3,mana_battery=3)`**; `max=130.000`; both sheet lines; R + 3.00.

### Row 5 (AUTO) — unchanged: armor's Mana Battery, and the Healing Tome

1. An iron chestplate: `Pool: growth, mana_bank, mana_battery, protection, recovery, soul_bank, unbreaking` (as MN6 read);
   Mana Battery III staged by the dev command; HELD lore **`"Mana Battery III"`** and **`"Mana Regen: +3/5s"`**; worn: Mana
   Regen **R + 3.00/5s**; taken off: R.
2. The Healing Tome: its `HELD` lore **byte-identical to `golden-lore.txt`** at this branch; worn: `  Healing Tome: Radiant
   Pulse`; it is not enchantable (`/enchanting` refuses it with `AccessoryRefusals.ENCHANT`).

### Row 6 — DA1 from `PLAN-dev-accessories.md`, as written there

## 5. OPEN FOR BEN, AND THE PLACEHOLDERS

- **The tooltip's wording and order with two enchants** (both names on top, then both stat lines; a locked one not shown).
  SEAT PLACEHOLDER 2026-11-30.
- **The sheet: one line per active enchant**, `"Mana Necklace: Mana Battery III, +3/5s Mana Regen"`. SEAT PLACEHOLDER.
- **Three spellings of one number exist already and are each reused where they applied:** tooltip `"Mana Regen: +3/5s"`
  (armor's), table cell and reply `"+3 Mana Regen/5s"`, sheet `"+3/5s Mana Regen"` (the accessories'). Whether he wants one.
- **Two necklaces worn: each contributes each of its active enchants** (E5's placeholder, unchanged).
- **The Clump of Gold:** not designed; nothing built.

## 6. OPEN FOR THE SEAT

- **M5's "level 9" row.** The codec clamps before the rule runs (READ above), so a blob claiming Mana Battery at 9 is honoured
  as III. That satisfies "never a level above the cap"; whether it counts as "an unlocked enchant conjured from a bad read" is
  the seat's to rule. Making it read as minted means changing `EnchantCodec`'s clamp (persistence code every enchanted item
  uses), which no ruling covers, so it was NOT done. The test pins today's behaviour and says why.
