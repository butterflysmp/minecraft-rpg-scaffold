# PLAN: enchantable accessories (guaranteed enchants only) and the Mana Necklace

**Status: BUILT, NOT BOOTED.** The seat's brief of 2026-11-30, stacked on #369 (`docs/homing-aim-merge-notes`,
`8733fec2`). Three branches, each on the last:

| branch | what |
|---|---|
| `feat/accessory-enchants` | E1 to E7, the mechanism. No new accessory |
| `feat/mana-necklace` | N1, N2, the content and its lapis guard |
| `feat/mana-necklace-gate` | `GATE-mana-necklace.md`, its r0b script, its arithmetic test. The one gate branch |

> **2026-11-30, LATER: E1's one-enchant cap (`MAX_ENCHANTS`) and E6's whole-state read are SUPERSEDED** by the seat's M1 and
> M5 (Ben: *"Lift the cap generally"*); the account is `PLAN-accessory-multi-enchant.md`. The rows below are the record.

## Ben, verbatim, in order (spelling his)

- "Let's bring the Mana Necklace over"
- "I want to change how accessories work fundamentally. I want them to become enchantable, but instead of a select pool
  they have random enchants from, each accessory has only guaranteed enchants. The Mana Necklace has Mana Bank to start."
- His answers to the nine questions: "1. It comes with Mana Bank 1 and you can upgrade it to 2 and 3 / 2. We'll come back
  to this later / 3. The enchants are the only thing right now. I might change my mind later / 4. Leave them alone for
  now / 5. Same numbers / 6. Any class / 7. Common / 8. Loot only / 9. Lapis Lazuli material"
- NOT STATED: whether Mana Bank still rolls on armor. The seat leaves armor UNCHANGED, and it is.

## The rulings and where each is held

| ruling | the code | the test (and its mutation, run and reported in the PR) |
|---|---|---|
| **E1** one declared enchant, in the accessory's file; more refused quoting Ben; with modifiers or a behaviour refused quoting Ben; a loaded id; `starts_at` 1..`max_level` | `AccessoryEnchant`, `AccessoryDefinition` (`enchants`, `MAX_ENCHANTS`), `AccessoryLoader.parseEnchants` | `AccessoryEnchantsTest` e1_*, `AccessoryEnchantsPaperTest` e1_* |
| **E2** only an effect that is a plain wearer stat; a declared property of the EFFECT | `EnchantEffect.wearerStat()` (MAX_MANA alone), the loader's refusal | e2_* in both |
| **E3** minted active at `starts_at`, one slot, one candidate, nothing drawn | `EnchantState.guaranteed`, `GuaranteedEnchant.minted`, `AccessoryItems.mint` | e3_* |
| **E4** the same level-up click and XP price; stops at `max_level`; the table takes it | `AccessoryTable`, `EnchantMenu` (`enchantableAccessory`, `stateOf`) | e4_* |
| **E5** worn only, through the accessory contribution path, one function for armor and accessory, a named sheet source | `WearerStatEnchants.contribution` (called by `ManaBankModifierItems` and `Accessories`), `AccessoryContributions.of(..., enchantStats)`, `AccessoryLoreLines.sheetLine` | e5_* |
| **E6** the level survives; missing or unreadable reads as `starts_at`, never above | `GuaranteedEnchant.read`, `AccessoryItems.remint`/`honoured`; the store keeps the whole item | e6_* |
| **E7** the tooltip shows the enchant the way armor does, no modifiers block | `AccessoryLore.build(accessory, state, enchants)` | e7_* |

## READS (2026-11-30, at `8733fec2`)

- **READ: the enchant state, and "active from mint" fits it.** `EnchantState` is slots of candidates with an active
  index; a candidate at level 1 or more is unlocked and `activeIndex 0` makes it active. So one slot, one candidate at
  `starts_at`, active, is a plain state. It is BUILT (`EnchantState.guaranteed`), never reached through `withLevel` and
  `withActive`: no unlock is faked. No new state was needed.
- **READ: the table's level-up path, its prices and bookshelves.** `EnchantMenu.applyCandidateClick`:
  `EnchantClickIntent.of` (UNLOCK if locked, ACTIVATE if not active, LEVEL_UP below the enchant's cap, AT_MAX at it),
  `EnchantCharge.targetLevel`, `EnchantCost.xpPoints(target, bookshelfPower)`, the wallet is
  `XpCurve.totalPoints(level, exp)`, the deduction last. **The price is the full price of the TARGET level, in XP POINTS**
  (`BASE_LEVELS {16, 25, 40}` converted by `XpCurve.totalForLevel`). Executed (`e4_thePricesAreTheSharedRule`):
  at bookshelf power 0, I 352, II 910, III 2920; at power 30, I 246, II 637, III 2044. **Bookshelves** take
  `clampPower(power)` percent off (0..30, counted once when a real table opens; the Nexus `/enchanting` screen is power 0),
  floored. The necklace never pays I.
- **READ: whether the table took an accessory.** It did not: ruling A4, `acceptsInput` and `resolveGear` refused one with
  `AccessoryRefusals.ENCHANT`. It now takes one that declares an enchant and still refuses the eight, in the same words.
- **READ: what the UI shows for a one-slot item.** One slot renders in the FIRST column (`EnchantMenuLayout.rawSlotFor(0,
  0)`, raw slot 10) with no empty marker (a marker is painted only for an EMPTY slot 0 or 1). The cell's effect line would
  read "inert: an Armor enchant on an accessory" on the accessory's own class; it is read on the enchant's own class
  (`AccessoryTable.lineClass`), so "+10 Max Mana".
- **READ: how an equipped accessory is stored.** The WHOLE item: `EquipmentMenu` writes `VaultCodec.encode(taken)`,
  base64 of `serializeAsBytes()`, into `accessories/<uuid>` through `AccessoryService.write`, and
  `AccessoryEntry`/`PlayerAccessories` carry that text byte for byte. So the enchant blob (the item's PDC) rides with it,
  and **E6 needed no new stored field**. The selftest's H15 snapshot captures and restores that record (`replace`), so a
  run's CAPTURED and RESTORED lines carry the level.
- **READ: which effects qualify under E2.** `EnchantEffect.wearerStat()`'s javadoc carries the table: MAX_MANA qualifies;
  MAX_HEALTH has the same shape and is NOT declared (CC'S CALL: nothing asks for it, and it would route Growth's armor scan
  through the shared function); the regens are per five seconds on the enchant and per second on the accessory stat;
  CRIT_CHANCE is a main-hand read in percent points; DEFENSE composes into the piece; MAX_SOULS is refused on accessories;
  the rest have no accessory stat or are behaviours.

## N1, THE MANA NECKLACE (`feat/mana-necklace`)

`content/accessories/mana_necklace.yml`: "Mana Necklace", common, `lapis_lazuli`, universal, `enchants: [{ id: mana_bank,
starts_at: 1 }]`, no modifiers, no behaviour, no recipe, no loot table. Mana Bank's file is unchanged, so +10 / +20 / +30
at I / II / III, and armor still rolls it (`ArmorPoolsTest`, untouched). Held by `ManaNecklaceContentTest`, which loads the
SHIPPED content with the SHIPPED enchants. `AccessoryLoaderTest`'s shipped-roster row now loads with the shipped enchants
and counts NINE; its eight pinned items are unchanged. `golden-lore.txt` is unchanged: `GoldenLoreTest` loads with no
enchants, so it renders the eight exactly as before and skips the necklace, whose whole tooltip is pinned in
`ManaNecklaceContentTest` instead (CC'S CALL).

## N2, LAPIS IS NOT INERT: EVERY USE, AND WHAT CLOSES IT (READ, the 26.1.2 build 74 server jar, 2026-11-30)

**The instrument.** `jar xf` of `run/versions/26.1.2/paper-26.1.2.jar` (MANIFEST `Implementation-Version: 26.1.2-74-e4e17fc`,
`paper.version` 26.1.2.build.74-stable); `grep -rl lapis_lazuli data/minecraft` (24 files); `grep -rl LAPIS_LAZULI` over
every `net/minecraft` and `org/bukkit/craftbukkit` class (13); `javap -c -p` on each runtime one. The `net/minecraft/data/**`
hits are the data generators (they write the JSON read below) and do not run on a server.

| use | READ | closed by |
|---|---|---|
| vanilla enchanting table fuel | `EnchantmentMenu$3.mayPlace` is `stack.is(Items.LAPIS_LAZULI)`; `EnchantmentMenu` reads its fuel the same way | the ENCHANTING_TABLE block is hijacked (`RpgListeners.hijackedBlocks`); no code of ours calls `openEnchanting`; our `EnchantMenu.inputSlots()` is `{INPUT_SLOT}`, no fuel slot. It takes the necklace as the item being enchanted (E4) |
| blue dye | `recipe/blue_dye.json`, shapeless, one lapis | `CraftMatrixScreen.isGear` knows `accessory_id`; `onPrepareCraft` (2x2 and table) and `onCrafterCraft` refuse CONTAINS_GEAR |
| lapis block | `recipe/lapis_block.json`, 3x3 | the same |
| armor trim material | `tags/item/trim_materials.json` lists it; the ten `*_smithing_trim` recipes take `#minecraft:trim_materials` as their addition | **NEW: `RpgListeners.onAccessorySmithing`** (`PrepareSmithingEvent`, HIGHEST, after `onPrepareSmithing`): any accessory input empties the result (`AccessoryVanillaUses.refusesSmithing`). The weapon listener before it left a plain base to vanilla, so this use was OPEN |
| villager | `villager_trade/cleric/2/emerald_lapis_lazuli.json` wants an emerald and GIVES lapis; `VillagerTrades` builds it with `TradeCost(EMERALD)` and the lapis as the result | not a use. `onAccessoryTrade` would refuse one anyway |
| `SmithingTemplateItem` | the template tooltip's empty-slot ICON list | display only, not a use |
| dyes, loom, collars, beacon, brewing, compost, fuel | no `lapis_lazuli` in any tag; no other runtime class names it | nothing to close |

**No use needed a guard outside the accessory package's existing one**, so no STOP: the smithing rule is one more row in
`AccessoryVanillaUses`, the shape the Healing Tome's trade and shelf rows took.

## OPEN FOR BEN, AND THE PLACEHOLDERS

- **The necklace's flavour**: "A deep blue stone on a fine chain." / "It holds what you spend." SEAT PLACEHOLDER
  2026-11-30 (CC's words), OPEN FOR BEN.
- **The smithing refusal is silent** (the result slot stays empty), as the crafting guards are. CC'S CALL, OPEN FOR BEN.

- **Two necklaces worn (E5): each contributes**, so two at III are +60. PLAN-accessories Q2 allows two of one universal.
  SEAT PLACEHOLDER 2026-11-30, OPEN FOR BEN.
- **Where the one enchant sits in the menu (E4)**: the FIRST column. SEAT PLACEHOLDER 2026-11-30, OPEN FOR BEN. The brief
  asked for the normal enchants' column unless a READ showed a better fit: putting it in column 3 needs two EMPTY slots
  before it, and those paint "No weapon enchant" and "No unique enchant" markers no ruling covers.
- **The tooltip's wording and order (E7)**: "Mana Bank I", a blank, "Mana: +10", "Universal accessory", flavour, footer.
  SEAT PLACEHOLDER, OPEN FOR BEN. **The brief quoted the effect line as "Max Mana: +10"; READ, armor shows "Mana: +10"**
  (`ArmorLoreLines.MAX_MANA_LABEL` is "Mana", the seat's T11/T13 wording). E7 says "the way armor shows one", so it is
  "Mana: +10".
- **The glint**: an enchantable accessory glints as an enchanted armor piece does (CC'S CALL, OPEN FOR BEN).
- **The stats sheet's line**: "Mana Necklace: Mana Bank II, +20 Max Mana". SEAT PLACEHOLDER, OPEN FOR BEN.

## CC'S CALLS

- A stored level BELOW `starts_at` reads as `starts_at` (`GuaranteedEnchant.read`); the table cannot make one.
- The table's info icon keeps its shared wording ("Click a candidate to unlock it, to make it active, or to level it.").
- `/rpg enchant` (the dev command) still refuses every accessory: the table is the one way to level one.
- The table reads an accessory's state through `GuaranteedEnchant.read` (via `AccessoryItems.honoured`), so a malformed
  blob is levelled from `starts_at`, and the re-mint writes the read result.
- `TooltipRedrawSitesTest` re-pinned 9 to 11, recounted from its own scan: the two new write sites are
  `AccessoryItems.mint` and `.remint`, each followed by `refreshLore`.

## OWED (a boot cannot stage these; unit-held)

- **Relog, server stop and start, death with keep inventory.** Each reloads the same `accessories/<uuid>` file whose
  text is the whole item (READ above), and the worn read takes the level off that item (`e6_*`). No row can stage them.
