# THE SLINGSHOT: THE READS, AND S8'S STOP (2026-12-06)

**The account of the Slingshot stack's reads** (the seat's brief of 2026-12-06, PRs 1 to 8 on `docs/ranger-rework-notes`).
Every READ here was taken on the 26.3 server jar `run/versions/26.3/paper-26.3.jar` (Paper 26.3 build 273) or the pinned
`paper-api-26.3.build.273-stable` (its sources jar), with `javap` from `~/.jdks/openjdk-26.0.1`. INFERRED marks what was
reasoned, not read.

## BEN'S WORDS (recorded exactly, as the brief relayed them)

2026-12-05: *"Slingshot, Ranger weapon, I'm not sure what material to set it to but It will be skinned and i'd like it to
have a wind up animation that takes 0.6s."* / *"The right click is the attack it throws a projectile"* / *"Common, Crafted
with the recipe below: S = Stick T = String L = Leather XT / SL"* (X is empty; he confirmed) / released early: *"no shot
at all"*.

2026-12-06, on the fast bows: *"1. They felt great. I want to try a longer draw time like 2s"* and, on which bow: *"For the
first question just add a dev weapon for it and we will remove it later"*.

On the Nexus always on, the displaced item moving to his inventory or dropping: *"2. Yes, there's no live server yet so it
doesn't matter"*.

On the Slingshot:

> "1. Slingshots have a base damage that scales with gear score
> 2. Ammo also has a base damage that scales with the gear score of the weapon used to fire it
> 3. Slingshots have a variety of ammo types.
> 4. I want to give ammo both rarities and stats. The following stats: Damage, and Power
> 5. Damage adds a flat damage rate
> 6. Power determines the velocity applied to the ammo when fired."

> "1. Gold Nugget: +75% Power; +12 Damage
> 2. Copper Nugget: +100% Power; +6 Damage
> 3. Iron Nugget: +100% Power; +8 Damage
> 4. Egg: +150% Power; +3 Damage; Has a chance to spawn a baby chicken
> 5. Snowball: +150% Power; +4 Damage
> 6. Amethyst Shard: +125% Power; +9 Damage; +10% Crit Chance
> 7. Dyes: +100% Power; Can Dye Sheep
> 8. Flint: +200% Power; +4 Damage" / "I'll have more ammo types later"

Asked whether damage is (base + ammo) scaled by the weapon's score: *"1. Yes"*. On Power: *"2. 0% is the normal speed, the
ammo carries the base 100%"* / *"3. 100% should be about a full drawn bow"*. On the order (off hand if it holds ammo, else
the first ammo from the left of the hotbar): *"4. Thats fine"*. *"5. A dye does not deal damage when shot. Dyes should also
only be shot when in the off hand"*. *"6. Everything is common for now. The tool tip should say \"Rarity\" Ammo"*. On where
stats show, (a) on the item itself: *"7. A"*.

## S8, THE AMMO TOOLTIP: THE READ, AND THE STOP

**The criterion the brief set:** build only a route whose READ shows that a marked and an unmarked item stack together,
and that no vanilla recipe, trade or mechanic changes.

### (i) Writing lore onto the item's own data (the arrival path, or any other)

- **Stacking, READ: it FAILS.** `ItemStack.isSameItemSameComponents` is `getItem().is(...)` and then
  `Objects.equals(components, components)` (offsets 2 to 44). Lore is a component, so a nugget carrying our lore and one
  that does not are two different stacks, in every inventory, hopper and chest.
- **And an unmarked population always exists.** The arrival path sees only items reaching a PLAYER's inventory
  (`PlayerInventorySlotChangeEvent`, `RpgListeners.onInventorySlotChange`). Mob drops lying in hoppers, chest loot,
  smelting results, villager inventories and dispensers never pass through it. Marking every creation site instead is an
  unbounded list.
- **Recipes, READ: unaffected.** `Ingredient.test(ItemStack)` is `ItemStack.is(Holder)`, the item alone.
- **Trades, READ: unaffected where the trade names no components.** `ItemCost.test` is `is(item)` and
  `DataComponentExactPredicate.test` of the components the trade itself names. INFERRED that no vanilla trade for these
  eight items names a lore component; not checked trade by trade.
- **Smelting, fuel, feeding, breeding, dispensing:** INFERRED unaffected (keyed on the item, or on components lore does
  not touch). Not read one by one, because the stacking failure above already decides the route.

**Verdict: (i) is not buildable under the criterion.**

### (ii) A display-only rewrite: outbound item packets rewritten per viewer

- **Stacking and every mechanic: unaffected by construction.** The server's items are never written; only what each
  client is shown carries the lines.
- **Its cost.** This repo rewrites no outbound item packet today (`paper/**/packet/` holds four listeners, none on items).
  It needs a PacketEvents listener on every packet that carries a stack shown with a tooltip: container contents, a slot
  update, the cursor item, the player-inventory set, and merchant offers. That is a FULL PR (`gate-tiers.md` list 1,
  reason 3), and a threading question for the seat: the rewrite runs on a Netty I/O thread; computing lore from an
  immutable material-to-lines map built at load touches nothing Bukkit, but it WRITES the outgoing packet, which
  `CLAUDE.md`'s "read the packet, compute, cancel" does not name.
- **Creative mode breaks it unless it is answered.** INFERRED (vanilla's creative protocol, not read here): a creative
  client sends the whole stack it holds back to the server, so the shown lore would be written into the item the moment
  a creative player moves one, and the marked/unmarked split of (i) returns. It needs an inbound rewrite that strips
  exactly our lines. And the creative tabs are built by the client from item ids, so they never show the lines at all.
- **What it cannot reach** (INFERRED): the creative tabs and the recipe book's ghost displays (built client-side), and a
  dropped item or an item frame (no tooltip to carry it).

**Verdict: (ii) passes the criterion in survival, and in creative only with an inbound strip; and it shows the lines in
some places and not others.** Which places must carry them is a choice of what a player sees that the brief does not
settle.

### (iii) The resource pack (no server data at all)

- A language override can RENAME an item for a player who has the pack: `item.minecraft.gold_nugget` read as, for
  example, "Gold Nugget (Common Ammo)". Data untouched, so stacking and mechanics are unaffected. It changes the NAME
  everywhere (not only where it is ammunition), adds no stats lines, and a player without the pack sees nothing.

### THE STOP: S8 alone. The rest of the stack does not wait on it. One sentence each:

- **(a)** Build (ii): a FULL PacketEvents PR with an inbound creative strip, showing "Common Ammo" and the stats wherever
  the server sends the item, and nowhere the client builds it.
- **(b)** Build (iii): pack-only item names reading "… (Common Ammo)", with no stats lines.
- **(c)** Show each ammunition's stats on the Slingshot's own tooltip instead of on the ammunition.
- **(d)** Leave the ammunition plain and show its stats in a menu (the Catalogue or the recipes screen).

## S6, THE EGG: VANILLA'S CHANCE, READ

`ThrownEgg.onHit`: `random.nextInt(8) == 0` decides hatching (offsets 16 to 34); then **always** `random.nextInt(32) == 0`
makes the count 4, else 1 (38 to 52); not hatching makes it 0 (53 to 58). With a player thrower, `PlayerEggThrowEvent`; then
`ThrownEggHatchEvent`; then per chick: `EntityType.create(level, TRIGGERED)`, `setBaby()`, `snapTo(egg x, y, z, yRot, 0)`,
the egg item's `CHICKEN_VARIANT` component, `fudgePositionAfterSizeChange` (a failure ends the loop), and
`addFreshEntity(chicken, SpawnReason.EGG)`; then the egg-break entity event (3) and discard.

**Reproduced by the API** (`SlingshotImpacts`): the two rolls (`AmmoImpacts.chicks`, 1 in 8 hatches one, 1 in 256
hatches four, executed over every pair in `AmmoImpactsTest`); baby chickens at the impact point; `SpawnReason.EGG`; the
variant read from a fresh stack of the spent egg's material by `DataComponentTypes.CHICKEN_VARIANT`, as `ThrownEgg` reads
its own item. **Not matched:** the two egg events (there is no thrown `Egg` to give them); the egg's yaw (0); the
position fudge; the egg-break particles; and a shot that runs out of flight lands where it stopped, which a vanilla egg
never does.

## S6, THE DYE: A HAND-HELD DYE'S CHECKS, READ

`DyeItem.interactLivingEntity`: the target is a `Sheep`, `isAlive()`, `!isSheared()`, the stack carries a `DYE`
component, and the sheep's colour differs; then `Level.playSound(player, sheep, DYE_USE, PLAYERS, 1, 1)`, a
`SheepDyeWoolEvent(sheep, colour, player)` (PASS if cancelled), `setColor` with **the event's** colour, and the stack
shrinks. **Reproduced by the API** (`AmmoImpacts.dyes`, `SlingshotImpacts.dye`): the same checks, the same event, the
event's colour, the sound. **Differs:** the sound is played to everyone, where vanilla plays it to all but the dyer (his
client predicted it; nothing predicts a shot). The dye is spent by the shot either way (S6), so no shrink here.

## F13, THE BASE AND THE WIND-UP

- **The consumable route, READ (the account `ranger-rework-reads.md`, R3):** `Item.use` checks `CONSUMABLE` first;
  `Consumable.startConsuming` starts the use with no ammunition check when `consumeTicks > 0`; letting go fires
  `PlayerStopUsingItemEvent` with the ticks held; running it to completion consumes the item. The mint sets an hour and a
  backstop cancels a completion.
- **The silent sound, READ 2026-12-06:** `SoundEvents.EMPTY` registers `"intentionally_empty"` (the static initialiser,
  offset 9735), so `minecraft:intentionally_empty` is no longer UNVERIFIED.
- **The base, `stick`:** no vanilla right-click use; a minted item is never a vanilla ingredient
  (`RpgListeners.onPrepareCraft`). **It has no durability** (the Slingshot never breaks), and **it is furnace fuel**
  (26.3 carries fuel as a `CookingFuel` data component; only accessories are refused by a furnace today), so a minted
  stick weapon can be burned. Both are the Flint Staff's existing case.
- **Without the pack**, the item names a model his client lacks: the missing-model cube (magenta and black), as the two
  short bows already show.

## S10, THE HOOK, READ

`ServerPlayer$2.slotChanged` is the player's own container listener, called from `broadcastChanges` for each changed slot;
it fires `PlayerInventorySlotChangeEvent` only when a listener is registered (`getRegisteredListeners().length`, offsets 30
to 37). **We already listen**: `RpgListeners.onInventorySlotChange` is the convert-on-arrival path, so the mirror rides it
with no new listener and no new per-tick pass. The event's `getSlot()` is converted against the OPEN screen
(`getOpenInventory().convertSlot`, the API's constructor), which is why the mirror asks of every slot change whether
either item carries rounds, not of the held slot alone.

## FINDINGS, NOT FIXED IN THIS STACK

- **`unbreaking` rolls on a stick weapon and grants nothing** (no durability): the Flint Staff and now the Slingshot. The
  eligibility half of NAME THE QUANTITY; the fix is a `requires: durability` on the enchant, a change to every weapon's
  pool.
- **A minted stick weapon can be burned as fuel** (above).
- **The blue and brown eggs** (26.x) are eggs too and are not ammunition: Ben said "Egg". OPEN FOR BEN.
