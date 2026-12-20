# PLAN — THE CASCADING LOOT SYSTEM

> **Ben, 2026-11-19 (PLAN-dragon-fight.md section 1, entry h, answer 2), verbatim:** "A Cascading loot system is used for
> deciding the rarity of drops given out to players. It works like this. First the rarest rarity is rolled. then if
> that doesn't land, the next rarest rarity is rolled and so on. In our world today, that would look something like
> this: Exotic 1% then Legendary 3% then Epic 8% then Rare 12% and so on. Numbers are place holders. We can tune these
> numbers to specific drop sources but this is the over arching system."

> **Ben, 2026-11-19, answering the seat's four questions** (1: a rarity that lands with no item at that source, a miss
> and keep rolling, or give the next rarity down outright; 2: equal chance or weights within a rarity; 3: uncommon 20%
> and common 40% below rare; 4: the wiring order, a dev roll command, then mob drops, then the fight's reward, then
> chests), verbatim:
>
> "1. If a rarity lands but that source has no item general skip that rarity. We can dive into the possibilities here
> later.
> 2. Yes equally likely across every item. I might want to add a way to favor your odds towards a specific item though.
> 3. That's fine
> 4. That's fine"
>
> **SEAT READINGS, each the seat's (2026-11-19):**
> - (1) is the rule as built (a miss; the next tier is rolled as usual). It is now **BEN'S**, no longer flagged.
> - (2) the uniform pick is **BEN'S**. A way to favour one item is a **FUTURE** feature, recorded and not built:
>   `PoolPick` stays the one place it would go.
> - (3) uncommon 20% and common 40% are accepted "for now".
> - (4) the wiring order is **RULED**.

**Status:** the core rule and its content loader are BUILT on `feat/loot-cascade` (branched from master `868df417`).
**Nothing in the game uses it.** No boot, no gate. Written 2026-11-19 from the seat's queue, item 5.

## 1. WHAT EXISTS TODAY (READ, `master` at `868df417`)

The sweep was a read-only search over `core/`, `storage/` and `paper/src/main` and the content YAML. The facts below
were then spot-checked against `git show master:`.

### 1.a The rarities

`core/.../weapon/Rarity.java` is an enum, in this order: **`COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, EXOTIC`**.
- **Order is the declaration order** (ordinal). There is no rank field and no YAML list. Until this branch no code
  compared rarities.
- `Rarity.fromName` is a case-insensitive name match, null on a miss.
- **Each rarity carries:**
  - a colour (`paper/.../weapon/RarityColors.of`: white, green, blue, dark purple, gold, aqua);
  - an anvil cost (`core/.../anvil/AnvilCost.levelFor`: 10, 16, 25, 40, 60 and 90 levels);
  - its title-cased name in the lore footer (`GearLore.appendRarityFooter`) and the display name's colour.
- **It does not enter** the gear score (`GearScore`: "RARITY DOES NOT ENTER ANY OF THIS") or the enchant roll.
- **The content's `rarity:` key** (every loader defaults to `common`):
  - **weapons:**
    - common: flint_staff, ironblade, short_bow
    - uncommon: boltor, cursed_emerald, hunters_bow, lapis_staff, withered_shortbow
    - rare: ember_staff, emberblade, locust
    - legendary: blaze_kings_staff, dragons_breath, dragons_plume
    - exotic: quiver_stone, volley_stone
  - **armour:** chainmail, golden, iron and leather common; diamond and netherite uncommon.
  - **the shield, and every tool:** common.
  - **accessories:** keen, mending and ward charms uncommon; brawler's gauntlet, fletcher's quiver and sage's scroll
    rare.
- **No content is EPIC today.** Mobs have no rarity. *(2026-11-21: `knell_beam` is the first epic item, feat/knell-beam. It joins NO pool, by Ben's word "It will be a dragon drop later", so every pool's epic tier is still empty.)*

### 1.b Every place a player is given an item, or something drops

- **`/rpg give <id>`** (`RpgCommand.give`): mint, then the enchant roll, then the gear-score roll, then `addItem`. It
  refuses a full inventory. **Random:** the two rolls, `ThreadLocalRandom`.
- **Crafting** (`InventoryCraft.commitCraft`, the one output for the grid and Quick Craft): a recipe claimed by a gear
  definition is minted and rolled as `/rpg give` is; others are the vanilla result. Recipes are registered by
  `RecipeRegistrar` from `content/recipes/` and gear's `craft_result:`.
- **Mining** (`MiningService.onBroke`): a broken patch pays `raw_iron` by `addItem`, the overflow dropped at his feet.
  **Random:** the per-spot amounts (`PayoutRule.roll`), the spot count (`SpotLayout.roll`) and the vein size
  (`SizeRoll.roll`, weighted).
- **Mob deaths:** ordinary mobs keep **vanilla's drops and XP**; nothing of ours adds or clears drops. A Phalanx shot
  drops nothing. Mob equipment never drops (drop chance 0).
- **The dragon fight's win:** vanilla's drops and XP are suppressed (a SEAT PLACEHOLDER). **No item is given.**
- **A player's death:** inventory kept, nothing dropped.
- **The Nexus star and the Ability Stone:** re-minted into their locked slots on join and respawn. Not random, not loot.
- **Hand-backs, not new items:** menus returning held items (`MenuSafety.give`), the vault's `take`, the anvil and the
  enchant menu re-minting in place.
- **Searched for and not found:** chests or `LootGenerateEvent`, kits, starter items, rewards, quests, `getDrops().add`,
  `setDrops`.

### 1.c Anything already called a loot table, a drop table, a pool or a roll

- **No loot table, drop table or drop chance exists**, in code or content.
- "Loot" appears only in comments (`WeaponDefinition`: "rarity parameterizes a loot roll in Phase 4"; `EnchantRollItems`
  and `GearScoreItems`: "a loot drop, a starter kit, a quest reward").
- **The other "pools" are not item pools:**
  - `EnchantRoll.poolFor` pools ENCHANT IDS for a gear class, picked uniformly without replacement;
  - the build pools (`PoolDefinition`, `PoolLoader`) pool a cell's abilities, fragments and aspects;
  - `ResourcePool` is mana.
- **The only weighted draw** is inline in mining's `SizeRoll.roll` (integer weights, walked down). **There is no generic
  weighted-random helper in core**; every other draw is uniform.

## 2. THE RULE, AS BUILT (core, `io.github.butterflysmp.rpg.core.loot`)

- **`CascadeTable`:**
  - Tiers run rarest to commonest (`Rarity`'s order), each a rarity once and a chance in [0, 1].
  - A roll draws once per tier, in order. A tier lands when its draw is below its chance. The first to land is the
    rarity; none landing is "nothing".
  - **SEAT READING, flagged:** only the LAST tier may be guaranteed (1.0); a guaranteed tier above another is refused,
    because the tiers below it could never land.
  - The random source is passed in as a `DoubleSupplier`, never a static.
- **The true odds** (`CascadeTable.trueOdds`): each tier's chance times the product of the misses above it, and
  nothing's. For Ben's four numbers:
  - exotic 1.000%, legendary 2.970%, epic 7.682%, rare 10.602% (all computed);
  - **nothing 77.746%**.
- **The item** (`CascadeLoot.roll`): a source gives, per rarity, a pool of item ids.
  - **SEAT PLACEHOLDER, flagged for Ben:** the pick within a rarity is UNIFORM. `PoolPick.UNIFORM` is one rule, so
    weights replace it in one place.
    - **BEN'S, 2026-11-19:** "Yes equally likely across every item". A way to favour one item is a FUTURE feature, and
      `PoolPick` is where it would go.
  - **SEAT READING, flagged:** a rarity that lands with an EMPTY pool for that source FALLS THROUGH. It counts as a miss
    and the next tier is rolled as usual, rather than giving nothing, and the result lists each rarity that fell
    through. (The alternative reading, "the next tier is given outright", is not built.)
    - **The seat, 2026-11-19:** it stays as built and stays FLAGGED. Ben has been asked which reading he wants; the
      other is built only on his word.
    - **BEN'S, 2026-11-19:** "If a rarity lands but that source has no item general skip that rarity". This is the rule
      as built. **No longer flagged.**

## 3. THE CONTENT (`content/loot/*.yml`, `LootLoader`)

- **The layout (CC's proposal, flagged):**
  - one `default:` cascade;
  - `sources:` by id, each with optional `tiers:` (its own chances; absent, the default's) and `pools:` (per rarity,
    item ids).
- **Refused whole, by name and reason:**
  - a chance outside [0, 1];
  - an unknown rarity;
  - tiers out of rarity order or repeated;
  - a guaranteed tier above another;
  - an unknown item id (one no gear registry has);
  - **an item under a pool whose rarity is not that item's own** (the seat's mechanism ruling, 2026-11-19: a pool holds
    only items of its own rarity; added in `51798a1b`);
  - a missing `default:`.
- **The Loaded line** prints each default tier's written chance and its true odds, and nothing's:
  `Loaded loot 'cascade': default exotic 1.00% (truly 1.000%), legendary 3.00% (truly 2.970%), …; 0 sources []`.
- **Shipped: ONE table, `content/loot/cascade.yml`.**
  - Ben's placeholders: exotic 1%, legendary 3%, epic 8%, rare 12%.
  - Below them, SEAT PLACEHOLDERS: uncommon 20%, common 40%, not guaranteed.
  - Its true odds, computed: 1.000, 2.970, 7.682, 10.602, 15.549 and 24.879%; nothing 37.318%.
  - **No source.**

## 4. WHAT EACH EXISTING DROP SOURCE WOULD TAKE TO WIRE (a proposed order, for Ben; none is built)

1. **A dev command first** (`/rpg loot roll <source> [n]`): roll a source n times and print the tier counts against
   the true odds. It reads the system on a server with no gameplay change.
   - **BUILT 2026-11-19 (the seat's queue, item 6), NOT BOOTED.** `/rpg loot roll <source|default> [count]` (at most
     100,000) and `/rpg loot odds <source|default>` are dev only, and give nothing. The tally is pure in core
     (`LootTally`, `LootRolls`).
   - A dev-only example source, `dev_example_not_a_drop`, sits under `dev_sources:` and loads only on a dev server.
     Every dev source starts `dev_`, and no real one may.
   - Its gate is `GATE-loot-roll.md`, which boots with a later stack after #219's rebase.
2. **A mob drop**: the next hostile mob to drop gear. It needs an `EntityDeathEvent` hook that adds an item, minted
   then rolled (enchants, gear score) as `/rpg give` is, and an answer to "which mobs, and does vanilla's drop stay".
3. **The dragon fight's win**: today it suppresses vanilla's drops and gives nothing. It needs a source per fight
   (Ben's "specific drop sources"), and a ruling on who receives it: each participant, or one drop.
4. **Chests** (none exist): a `LootGenerateEvent` hook, or our own containers.
5. **Mining**: it pays a material, not gear, so a cascade there would be a second payout, not a replacement.
6. **Crafting and `/rpg give`**: not loot (the player chose the item). No cascade.

**Every wiring needs:**
- the mint and roll path `/rpg give` already uses;
- a test of the hook;
- a gate.

**And every source needs its pools written in content**, each item listed under its own rarity: the loader refuses
any other (the seat's ruling, 2026-11-19).

**NO CONTENT IS EPIC TODAY** (READ, section 1.a). A pool holds only items of its own rarity, so every source's epic
pool is empty, and **an epic that lands falls through at EVERY source, until an epic item exists.** Under Ben's
placeholders that is the 7.682% of rolls that land epic. Under the empty-pool reading as built, they go on to roll
rare and below.

*(2026-11-21, feat/knell-beam: "no content is epic today" is no longer true. `knell_beam` is epic. It joins no pool, so the fall-through above is unchanged until an epic item is put in a pool.)*

## 5. OPEN, FOR BEN

**Asked by the seat, 2026-11-19, and ANSWERED by Ben the same day** (his words at this file's head):
- the empty-pool reading: a skip, as built, now Ben's;
- equal chance within a rarity: Ben's. Favouring one item is a future feature;
- the tiers below rare, uncommon 20% and common 40%: accepted "for now";
- what to wire first: the order in section 4 is RULED, a dev roll command first.

**Still open:** the guaranteed-last-tier reading; the content layout.

**Recorded:** no content is EPIC today, so an epic that lands falls through at every source until an epic item exists
(section 4). *(2026-11-21: an epic item now exists, `knell_beam`, and is in no pool; the fall-through still holds at every source.)*

**Not merging yet** (the seat, 2026-11-19): #219 waits until the fight stack (#216, #217, #218) is merged. Then it is
rebased onto master, and the next gate's R0c predicts its Loaded line.

## 6. THE FIRST WIRED SOURCE: THE DRAGON FIGHT'S REWARD (F11, `u4/g-dragon-reward`, 2026-12-18)

*An addition; nothing above is rewritten. The fight side is `PLAN-dragon-fight.md` section 6.15.*

Section 4's step 3, wired (Ben, 2026-11-18: "we will keep one guaranteed item per player but I want to build a
cascading loot table system for all drops, not just this fight"). The "Status" line and sections 1.b, 3 and 4 above
("Nothing in the game uses it", "No source", "No item is given") were true at `868df417` and are not true from this PR.

- **`cascade.yml` gains ONE real source, `dragon_fight`:** its own tiers, legendary 0.02, epic 0.13, rare **1.0**
  (SEAT PLACEHOLDERS 2026-12-18, the old game's odds); pools epic `[knell_beam, whisper_of_the_void]`, rare
  `[voidren_eye]`, no legendary pool. It is the first source with a GUARANTEED last tier, the case `CascadeTable`'s
  "only the last tier may be guaranteed" reading was written for.
- **The empty legendary pool falls through** (Ben's "general skip that rarity"): the table's true odds are 2.000 /
  12.740 / 85.260%, and what is GIVEN is epic 13.000% and rare 87.000% (EXECUTED, `FightRewardContentTest`).
- **Its first epic pool.** Section 4's "an epic that lands falls through at EVERY source" no longer holds at this source.
  The dev example still has no epic pool.
- **The Loaded line** now ends `; 1 sources [dragon_fight]` (live) and `; 2 sources [dragon_fight,
  dev_example_not_a_drop]` (dev). It still prints only the default's tiers.
- **A source is now READ by content outside this folder:** `content/fights/dragon.yml`'s `reward.source`, checked by
  `FightLoader` against the loaded tables (not loaded, a dev source, or able to give nothing are refused by name; core's
  `FightRewards.alwaysGives`).
- **Still open:** the content layout (section 5). The guaranteed-last-tier reading is now relied on by a shipped source.

**2026-12-18, later the same day (F11 amendment 2): the pool is Ben's.** Word for word: "The Dragons Plume will join the
reward pool". The source's pools are now legendary `[dragons_plume]`, epic `[knell_beam, whisper_of_the_void]`, rare
`[voidren_eye]`. The bullets above that say "no legendary pool" and "the empty legendary pool falls through" are the first
build's, kept as the record. **Nothing falls through at this source any more**, so what is given equals the table's own
true odds, **EXECUTED** (`FightRewardContentTest`): legendary 2.000%, epic 12.740%, rare 85.260%; per item dragons_plume
2.000%, knell_beam 6.370%, whisper_of_the_void 6.370%, voidren_eye 85.260%. The fall-through is still executed, on a
fixture source (`FightRewardsTest`). `dragons_plume` is now named by two sources on a dev server (this one and
`dev_example_not_a_drop`) and by one on a live server. The Loaded line does not move.

**2026-12-18, later still (F11 amendment 3): the Voidren Eye is epic.** Ben, word for word: "A quick fix for update 4,
Voidren Eye should be Epic rarity." The paragraph above is amendment 2's, kept as the record. The Eye moved to the epic
pool (a pool holds only items of its own rarity), the rare pool went, and with it the rare tier: the source is now
legendary 0.02, epic **1.0**, the epic the guaranteed last tier (a SEAT PLACEHOLDER 2026-12-18, OPEN FOR BEN, forced by
`FightLoader`'s always-gives check, not Ben's number). This is the first shipped source whose guaranteed last tier is not
rare. What is given, **EXECUTED** (`FightRewardContentTest`): legendary 2.000%, epic 98.000%; per item dragons_plume
2.000%, knell_beam 32.667%, whisper_of_the_void 32.667%, voidren_eye 32.667%. The Loaded line does not move.

*2026-12-19 (update 5): the Voidren Eye weapon (`voidren_eye`) is deleted and leaves the epic pool, which holds knell_beam, whisper_of_the_void and skreel_spear (added 2026-12-18), 32.667% each, EXECUTED (`FightRewardContentTest`); the tiers do not move.*
