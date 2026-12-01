# PLAN — SIX ACCESSORIES MARKED AS DEV ITEMS, SLATED FOR DELETION (`feat/dev-accessories`, D1 to D5)

**Status: BUILT, NOT BOOTED.** Written 2026-11-30 on `feat/dev-accessories`, stacked on `docs/mana-necklace-merge-notes`
(#373), from the seat's brief of 2026-11-30 (*"BRIEF: SIX ACCESSORIES MARKED AS DEV ITEMS, SLATED FOR DELETION. First piece
of the next stack. NOT A BOOT APPROVAL."*). **The gate rows below are predictions only.** They go into the stack's ONE gate
branch, which comes last and is not opened until Ben's next piece is briefed.

**Ben, verbatim, his spelling (2026-11-30):** *"First I'd like to mark the following accessories as dev items and slated for
deletion: Keen Charm, Ward Charm, Mending Charm, Brawler's Guantlet, Fletcher's Quiver, and Sage's Scroll."* The fifth is the
shipped *"Brawler's Gauntlet"* (`brawlers_gauntlet`).

**THE SIX:** `keen_charm`, `ward_charm`, `mending_charm`, `brawlers_gauntlet`, `fletchers_quiver`, `sages_scroll`.
**THE THREE, UNTOUCHED:** `mana_necklace`, `healing_tome`, `blink_tome`.

## 1. WHAT WAS BUILT, RULING BY RULING

| ruling | what the branch does | the test that holds it |
|---|---|---|
| **D1** the mark is declared in the file | `AccessoryDefinition` gains a 12th component, `boolean devItem`; the older constructors pass `false`. Each of the six files declares **`dev_item: true`** at its foot, under a dated comment quoting Ben. `AccessoryLoader` reads it; anything but a boolean refuses the file by name. **The ids do not change.** | `DevItemTest` (core, 3); `DevAccessoriesTest.d1_*` (3) |
| **D2** dev servers only | `AccessoryLoader(log, maxMana, enchants, devServer)`: off a dev server a `dev_item` file is parsed, then NOT registered, and ONE INFO line names every such id: **`Dev-only accessories not loaded (not a dev server): [brawlers_gauntlet, fletchers_quiver, keen_charm, mending_charm, sages_scroll, ward_charm]`**. `RpgPlugin` passes the same `devServer` boolean (`Boolean.getBoolean(SelfTestGuard.DEV_PROPERTY)`, read once) that `EnchantLoader` and `LootLoader` take. | `DevAccessoriesTest.d2_*` (2) |
| **D3** not obtainable by play | `LootLoader` takes `AccessoryLoader.devItems()` and refuses a WHOLE file BY NAME for a pool naming one, in `sources:` and `dev_sources:` alike, before its unknown-item check: **`source '<s>' pool <r> names '<id>', a dev item slated for deletion: no loot table may name one (the seat's D3, 2026-11-30)`**. The six leave `cascade.yml`'s dev example source (content, not a frozen gate). | `DevAccessoriesTest.d3_*` (3); `LootLoaderTest.theShippedDevExample…` (pools re-pinned) |
| **D4** what he sees | `AccessoryLore` appends ONE line, `AccessoryLoreLines.DEV_ITEM_LINE` = **`Dev item`**, dark grey (`#555555`), not italic, **below the rarity footer**, for a dev item only. **SEAT PLACEHOLDER 2026-11-30, OPEN FOR BEN** (wording, colour, place). | `DevAccessoriesTest.d4_*` (2); `GoldenLoreTest`; `ManaNecklaceGateArithmeticTest.theTooltips_MN1_MN4_MN6` |
| **D5** the deletion is owed | Section 4 below, and the pointer in `docs/NEXT.md`. **Nothing deleted.** | none: docs |

**Golden tooltips:** `golden-lore.txt` went from **1266** lines to **1272**: **6 insertions, 0 deletions**
(`git diff --numstat`), one `"Dev item" color=#555555 … I=F` line at the foot of each of the six. Every other line, the three
untouched accessories' included, is byte for byte unchanged.

**THE MUTATIONS, ONE PER RULE (2026-11-30, on the working tree before `0ef5d30c`).** Each was a single-site `perl` edit of
a literal string from a pristine scratchpad copy. Every one read `sites before=1; marker present=1; original gone=0`, with the
line count unchanged and the byte delta equal to the replacement's length change. Each was restored by `cp`, `cmp` read
identical, and `git grep MUT_D` afterwards counted 0. Run: `DevAccessoriesTest, DevItemTest, GoldenLoreTest,
ManaNecklaceGateArithmeticTest, LootLoaderTest` (28 tests).

| mutation | edit | red (the first failing assertion each) |
|---|---|---|
| **D1** the mark never read | `AccessoryLoader.parse`: `s.getBoolean("dev_item", false)` → `false` | 6 red: `d1_theSixDeclareTheMark…` *"brawlers_gauntlet declares dev_item: true ==> expected: <true> but was: <false>"*; both `d2_*`, `d4_each…`, `ManaNecklaceGateArithmeticTest`, `GoldenLoreTest` |
| **D2** dev items load everywhere | `AccessoryLoader.loadAll`: `if (!devServer)` → `if (false)` | 1 red: `d2_offADevServer…` *"only the three load; log: [] ==> expected: <[blink_tome, mana_necklace, healing_tome]> but was: <[brawlers_gauntlet, …"* |
| **D3** loot ignores the mark | `LootLoader.pools`: `if (devItem.test(item))` → `if (false)` | 2 red: `d3_aLootTable…` *"refused whole, dev=true"*; `d3_aDevSource…` (the file loaded with 2 sources) |
| **D3b** the by-name refusal only when the item is loaded (the off-dev axis, which D3's loop stopped short of) | `… && itemRarity.apply(item).isPresent()` | 1 red: `d3_aLootTable…` *"Refusing loot 't' … names an unknown item 'keen_charm'"*: it named "unknown", not "dev item" |
| **D4** the line never added | `AccessoryLore.appendDevItemLine`: `if (accessory.devItem())` → `if (false)` | 3 red: `d4_each…` *"brawlers_gauntlet ==> expected: <Dev item> but was: <Rare Accessory>"*; `ManaNecklaceGateArithmeticTest`; `GoldenLoreTest` |
| **D4b** the line on every accessory | the same, → `if (true)` | 4 red: `d4_each…` (the line above is no longer the unmarked tooltip), `d4_theThreeCarryNoDevItemLine` *"blink_tome"*, `ManaNecklaceGateArithmeticTest` (the necklace's T(I)), `GoldenLoreTest` |

**Not held by any test: `RpgPlugin` passing `devServer` to the loader** (wiring; CC's call 7). R0c's 9 on a dev server is its
only reading.

**Nothing else about the six changes:** stats, slots, classes, materials, rarities, flavour, the stats-sheet lines
(`AccessoryLoreLines.sheetLine` is not touched; `Keen Charm: +5% Crit Chance` is still pinned in
`ManaNecklaceGateArithmeticTest`).

## 2. WHAT WAS READ, EACH MARKED

- **THE DEV WEAPONS' PRECEDENT (READ: `GATE-remove-dev-weapons.md`; `.claude/rules/standing-decisions.md`, the BOLTOR entry;
  `hunters_bow.yml` and `emberblade.yml` at `988f82d8`):** **neither a flag nor a prefix.** The four were marked *slated for
  deletion* in PROSE only: Ben's words in a plan, the standing decision's prose, and later a `(deleted 2026-11)` comment on
  every surviving mention. Their files declared nothing and the loader treated them as any weapon until the files were
  deleted. **So there was no flag name or shape to follow**, and D1's declared flag stands, for D1's reason (the `dev_`
  prefix would rename ids that frozen gates and a frozen scenario name). The flag is named **`dev_item`** (CC's call).
- **THE DEV-SERVER TEST (READ, `RpgPlugin.onEnable`):** `boolean devServer = Boolean.getBoolean(SelfTestGuard.DEV_PROPERTY)`,
  read ONCE before the content loads; `EnchantLoader` (its `dev_` files), `LootLoader` (`dev_sources:`), `/rpg mining`,
  `/rpg loot` and the selftest guard all take that value. `AccessoryLoader` now takes it too. ONE notion of "dev".
- **WHAT AN UNKNOWN ACCESSORY ID DOES TODAY (READ, our source) — what a dev item becomes off a dev server:**
  - **Carried** (inventory): at login `GearRefresher.refresh` tries the accessory registry last; an `accessory_id` that names
    no loaded accessory takes `RefreshVerdict.Dangling`, the item is **left untouched**, and `warnOnce` logs **`Refresh: item
    carries unknown gear id '<id>' -- left untouched; its content file is missing or renamed`** at most once per id per
    server life.
  - **Worn** (accessory slot): `Accessories.decode` finds no definition, so the slot **contributes nothing**. The equipment
    screen shows a **barrier, `Unreadable item` / `Kept, not deleted. Contributes nothing.`**, and refuses every gesture
    with **`That slot holds an item this server cannot read. It is kept, and cannot be moved.`** (`EquipmentMenu`, the B20
    rule); the stats sheet prints **`Slot <n>: unreadable (kept, contributes nothing)`** (`AccessoryLoreLines.unreadableLine`).
    **The item is never deleted, and it returns to working the moment it is on a dev server again.** That is "the visible
    hole" rule, applied as it stands; no new handling was written.
  - **Placed into a slot from the cursor:** refused with **`'<id>' has no content file loaded.`** (`EquipmentMenu.definitionOf`).
  - **`/rpg give <id>`** off a dev server: **`Unknown weapon, shield, armor, tool or accessory: <id>`** (red;
    `RpgCommand.give`, which resolves the five registries in order). On a dev server it gives it, as before.
- **WHETHER ANYTHING OBTAINABLE NAMES ONE OF THE SIX (READ):**
  - **Loot: YES, and removed.** `content/loot/cascade.yml`'s `dev_sources: dev_example_not_a_drop` named all six (rare:
    `brawlers_gauntlet`, `fletchers_quiver`, `sages_scroll`; uncommon: `keen_charm`, `mending_charm`, `ward_charm`). It is
    CONTENT, loaded only on a dev server, and rolled only by `/rpg loot roll`; it was not obtainable by play, but D3 says
    *"any loot table"*, so the six left it (CC's call, flagged in section 5). Its pools are now rare `[locust]`, uncommon
    `[boltor, cursed_emerald, lapis_staff, withered_shortbow]`; legendary and common unchanged. **No real source exists**
    (`sources: {}`).
  - **Recipes: NO, and none can.** `RpgPlugin` builds the craft index from weapons, shields, armour and tools only
    (`allGear`), so a recipe whose `mints:` names an accessory resolves to nothing; `AccessoryDefinition.craftResult()` is
    always empty (ruling A3). No shipped recipe names one (8 recipe files, `git grep`).
  - **Smithing: NO** (`SmithingLoader` resolves weapons only). **Trades: NO** (no trade content; `RpgListeners.onAccessoryTrade`
    blocks a minted accessory at a merchant). **Build defaults: NO** (kits were removed; pools name abilities, fragments and
    aspects, never accessories). **No other content file names any of the six by id** except the six themselves and the
    cascade comment that records their removal.
  - **So the by-name refusal is added to the loot loader only**: the one loader that can name an accessory.

## 3. THE GATE ROWS — PREDICTED NOW, CARRIED BY THE STACK'S ONE GATE BRANCH

**Game mode SURVIVAL. Nothing here hurts him.** No ask is needed.

### R0c — the loaded counts, on a dev server

- The `Loaded … accessories` count is **9** (a dev server loads the six), as on every boot since the Mana Necklace.
- **NO** `Dev-only accessories not loaded` line on this boot.
- No `Refusing loot` line; `Loaded loot 'cascade': … 1 sources [dev_example_not_a_drop]` (that line prints tiers, not pools,
  so it is **unchanged** by the pool edit; `LootLoaderTest` pins it verbatim).
- **The line a non-dev server would print**, which no boot here can read because every gate boots a dev server, is held by
  `DevAccessoriesTest.d2_offADevServer_theSixAreNotLoaded_andOneLineNamesThem`, verbatim:
  `Dev-only accessories not loaded (not a dev server): [brawlers_gauntlet, fletchers_quiver, keen_charm, mending_charm,
  sages_scroll, ward_charm]`, and three accessories loaded.

### DA1 (AUTO) — the six give on the pad with the new last line; the Keen Charm worn, its stat unchanged; the necklace without it

Staging: his RPG level 1, `clear_inventory`, `clear_state`, `accessory: clear`, class **mage**, wait 6. For each of the six:
`rpg give <id>`, `hold: <id>`, `dump: held`. Then the Keen Charm `accessory: equip 1`, `rpg stats`, `accessory: clear`. Then
`rpg give mana_necklace`, `hold`, `dump: held`.

Predicted `HELD` lines (lore from `golden-lore.txt` at this branch, each ending in the new line):

| id | material | name | lore, whole |
|---|---|---|---|
| `brawlers_gauntlet` | `NETHERITE_SCRAP` | `Brawler's Gauntlet` | `"+25% Crit Damage"`, `"+3 Melee Damage"`, `"-10 Max Mana"`, `"Melee class accessory"`, `""`, `"Heavy on the hand, heavier on the mind."`, `""`, `"Rare Accessory"`, **`"Dev item"`** |
| `fletchers_quiver` | `SHULKER_SHELL` | `Fletcher's Quiver` | `"+5% Crit Chance"`, `"+3 Ranged Damage"`, `"-0.20/5s Health Regen"`, `"Ranger class accessory"`, `""`, `"Fletched for the draw, not the march."`, `""`, `"Rare Accessory"`, **`"Dev item"`** |
| `keen_charm` | `ECHO_SHARD` | `Keen Charm` | `"+5% Crit Chance"`, `"Universal accessory"`, `""`, `"It finds the gap for you."`, `""`, `"Uncommon Accessory"`, **`"Dev item"`** |
| `mending_charm` | `ECHO_SHARD` | `Mending Charm` | `"+0.50/5s Health Regen"`, `"Universal accessory"`, `""`, `"Slow, and never stops."`, `""`, `"Uncommon Accessory"`, **`"Dev item"`** |
| `sages_scroll` | `PRISMARINE_CRYSTALS` | `Sage's Scroll` | `"+20 Max Mana"`, `"+3 Magic Damage"`, `"-3% Crit Chance"`, `"Mage class accessory"`, `""`, `"The margins are full of someone else's corrections."`, `""`, `"Rare Accessory"`, **`"Dev item"`** |
| `ward_charm` | `ECHO_SHARD` | `Ward Charm` | `"+3 Defense"`, `"Universal accessory"`, `""`, `"A little of the blow goes elsewhere."`, `""`, `"Uncommon Accessory"`, **`"Dev item"`** |

- The Keen Charm worn: `STAGE accessory equip slot=1 id=keen_charm … stored=keen_charm`; the `rpg stats` reply carries
  **`  Keen Charm: +5% Crit Chance`**, unchanged (`ManaNecklaceGateArithmeticTest`).
- The Mana Necklace: lore **T(I)** exactly as GATE-mana-necklace MN1 read it: `"Mana Bank I"`, `""`, `"Mana: +10"`,
  `"Universal accessory"`, `""`, `"A deep blue stone on a fine chain."`, `"It holds what you spend."`, `""`, `"Common
  Accessory"`, with **no** `"Dev item"` line.
- **What this row does NOT read:** the colour of the line (`dump: held` prints text; dark grey is held by `GoldenLoreTest`
  and `DevAccessoriesTest.d4_*`, and read by Ben's eye only if he looks), and anything off a dev server.
- **Carried note for whoever writes the gate branch:** the frozen `GATE-mana-necklace.yml` MN6 dumps the Keen Charm, and a
  RE-RUN of it would now print one more lore line than that gate's MN6 predicted. The gate is frozen and was read on
  `f6aa7940`; nothing in it is edited.

## 4. SLATED FOR DELETION (Ben, 2026-11-30) — THE ACCOUNT

**This is the account; `docs/NEXT.md` carries the pointer.** Counts by `git grep` on this branch's working tree, tracked
files only, by id OR display name unless said. **(files / lines)**. The two new test files of this branch
(`DevItemTest`, `DevAccessoriesTest`) exist only for the mark and go with the deletion; they are not in the counts.

### 4.1 Per accessory, by id (`git grep -F <id>`)

| id | tests (java) | test resources | frozen gates | frozen scenarios | plans | main java (all comments) | content (outside its own file) |
|---|---|---|---|---|---|---|---|
| `keen_charm` | 4 / 6 | 1 / 1 | 1 / 5 | 1 / 2 | 3 / 4 | 1 / 1 | 1 / 1 (the cascade comment) |
| `ward_charm` | 5 / 8 | 1 / 1 | 2 / 2 | 0 / 0 | 2 / 2 | 0 / 0 | 4 / 4 (`keen_charm`/`mending_charm` "See ward_charm.yml", `fragment_ward.yml`, the cascade comment) |
| `mending_charm` | 3 / 5 | 1 / 1 | 0 / 0 | 0 / 0 | 4 / 5 | 1 / 1 | 1 / 1 (the cascade comment) |
| `brawlers_gauntlet` | 3 / 4 | 1 / 1 | 3 / 12 | 0 / 0 | 5 / 8 | 0 / 0 | 1 / 1 (the cascade comment) |
| `fletchers_quiver` | 3 / 4 | 1 / 1 | 5 / 14 | 0 / 0 | 3 / 4 | 1 / 1 | 1 / 1 (the cascade comment) |
| `sages_scroll` | 4 / 11 | 1 / 1 | 3 / 12 | 0 / 0 | 1 / 2 | 2 / 2 | 1 / 1 (the cascade comment) |

### 4.2 By file, by id or display name

- **Frozen gate documents (9 files, 43 lines):** `GATE-accessories-a.md` 12, `GATE-accessories-b.md` 6,
  `GATE-crystal-shard-staff.md` 5, `GATE-mana-necklace.md` 6, `GATE-remove-dev-weapons.md` 5, `GATE-build-fragments.md` 3,
  `GATE-melee-cell.md` 3, `GATE-build-stone.md` 2, `GATE-mob-scaling-2.md` 1.
- **Frozen scenario files (1 file, 3 lines):** `selftest/GATE-mana-necklace.yml` (MN6: `rpg give keen_charm`, `hold:
  keen_charm`, and its comment). It still runs on a dev server; after the deletion it names an id that does not ship.
- **Plans (9 files, 27 lines):** `PLAN-build-system.md` 9, `PLAN-melee-class.md` 5, `PLAN-level-bonuses.md` 4,
  `PLAN-broken-bottle.md` 2, `PLAN-legacy-port.md` 2, `PLAN-mana-battery.md` 2, `PLAN-dragon-fight.md` 1,
  `PLAN-nexus-polish.md` 1, `PLAN-weapon-tiers.md` 1. (Plus this file.) `docs/NEXT.md`: 0 before this branch.
- **Tests (12 java files, 43 lines):** `AccessoryLoaderTest` 8, `SelfTestAccessorySlotsTest` 7, `UniqueSlotContentTest` 6,
  `AccessoryLoreLinesTest` 5, `ManaNecklaceGateArithmeticTest` 5, `AccessoryFixtures` 3, `StoneIdentityTest` 2,
  `EquipmentMenuAccessoryLogTest` 2, `NexusStatsLoreTest` 2, `AccessoryNegativesTest` 1, `AccessoryEnchantsPaperTest` 1,
  `SelfTestWeaponIdsTest` 1. **Test resources:** `golden-lore.txt`, one block per accessory (6).
- **Main java (8 lines, all comments or javadoc):** `AccessoryLoreLines` 2 (`sheetLine`'s javadoc examples),
  `StatSourceBound` 1, `WeaponDefinition` 1, `Keys` 1, `AccessoryLoader` 1 (its schema javadoc), `LootLoader` 1 (its schema
  javadoc), `EquipmentMenu` 1. **No code names any of the six.**

### 4.3 Code that exists only for them (READ unless marked)

- **`AccessoryNegatives` and the 4x drawback bound:** the only shipped accessories with a negative modifier are the three
  class items (`brawlers_gauntlet` `max_mana -10`, `fletchers_quiver` `health_regen -0.04`, `sages_scroll` `crit_chance
  -0.03`). After the deletion **no shipped content exercises it.** `StatSourceBound` itself is shared with
  `FragmentDefinition` (fragments are positive-only, so they contribute zero negative sources), and its javadoc's worked
  measurement is on two of the six.
- **Accessory `class_damage` and its merge:** only the three class items carry `class_damage` (no fragment may: refused by
  `FragmentDefinition`). `AccessoryContributions.classGrants`, merged into `ClassDamageModifierItems`' equipped grants
  (`PlayerHealthSystem`), loses its last shipped user. **The class-damage system itself stays**: equipped items can carry a
  grant (`ClassDamageModifierItems.equippedGrants`) and `RpgCommand` has a class-damage boost command (`classDamageBoost`).
- **`AccessoryType` `gauntlet`, `quiver`, `scroll`:** used by exactly these three files; `tome` (the two tomes) stays.
- **Four of `AccessoryDefinition.MATERIALS`' six:** `echo_shard` (the three charms), `netherite_scrap` (gauntlet),
  `shulker_shell` (quiver), `prismarine_crystals` (scroll) are used by these six only; `book` and `lapis_lazuli` stay.
- **The `dev_item` mark itself** (this branch): with no dev item left it has no user. Whether it stays as the convention for
  the next dev item is the seat's call.

### 4.4 What the deletion will need the seat to rule on

1. **How frozen scenarios that wear them are retired.** `GATE-mana-necklace.yml` MN6 gives and wears the Keen Charm. The
   precedent (`GATE-remove-dev-weapons`) re-pointed live scenario steps to a shipped item and retired rows, and added
   `SelfTestWeaponIdsTest`, whose exception list pins the gate that names deleted weapons on purpose. **There is no
   accessory twin of that guard**: whether one is added, and whether MN6 is retired, re-pointed, or left naming a deleted id.
2. **Whether the code in 4.3 is deleted with them or kept as engine** (negatives, accessory class damage, three type
   tokens, four materials): each would become a path no shipped content reaches.
3. **The tests that pin the six as ruled roster** (`AccessoryLoaderTest`'s headline, `SelfTestAccessorySlotsTest`,
   `UniqueSlotContentTest`, `AccessoryNegativesTest`): rewritten onto fixtures, or deleted with the rule they hold.
4. **Comments in main code that use them as examples** (8 lines): marked `(deleted 2026-11)` as the dev weapons' were, or
   rewritten to a shipped id.
5. **What a player holding one gets afterwards** is already ruled by the visible-hole rule above (kept, contributes
   nothing, never deleted); that is the same as off a dev server today.

## 5. CC'S CALLS (each small, each listed)

1. **The flag's name: `dev_item: true`**, at the foot of each file under its dated comment; record component `devItem`.
2. **The six left the dev example loot source**, rather than exempting `dev_sources:` from D3. D3 reads *"any loot table"*;
   the source is dev-only, so no player could ever have rolled one. Their removal leaves every rarity with a pool except
   epic and exotic, as before.
3. **D3's refusal runs before the unknown-item check**, so off a dev server it still names the dev mark rather than
   "unknown item". It refuses the WHOLE file, the loot loader's existing failure shape.
4. **No by-name refusal in recipes or smithing**: neither can name an accessory (section 2), so the guard would be
   unreachable (the reachable-surface rule).
5. **A malformed dev file is still named as malformed off a dev server** (parsed first, then held back).
6. **The `dev_item` refusal for a non-boolean** (`dev_item: maybe`), because a mark that silently read false would put a dev
   item in front of players.
7. **The shorter `AccessoryLoader` constructors load as a dev server does** (every file): they are the tests' shape, and
   `RpgPlugin` is the one caller that passes the marker. The wiring is not unit-testable; R0c's 9 is its reading on a dev
   server, and no reading exists off one.
8. **The tooltip line is added in BOTH tooltip builders** (plain and enchantable), so a future enchantable dev item would
   carry it too. No shipped enchantable accessory is a dev item.
9. **`ManaNecklaceGateArithmeticTest`'s Keen Charm assertion gains the one line** (a unit test, not the frozen gate), with a
   comment that the frozen MN6 predicted the six above it.
10. **`docs/NEXT.md` carries a pointer, not a second account** (CLAUDE.md: when one rule must appear twice, one copy is the
    pointer and one the account). The brief asked for "one list" in both; the six names and the rulings owed are in both.

## 6. OPEN FOR BEN

- **The line itself: "Dev item", dark grey, last** (D4, SEAT PLACEHOLDER): wording, colour, place.
- **When the deletion happens**, and what replaces the class slot's only melee and ranger items (the two tomes are mage).
  After the deletion **no melee or ranger class accessory ships, and the Mana Necklace is the only universal one.**
