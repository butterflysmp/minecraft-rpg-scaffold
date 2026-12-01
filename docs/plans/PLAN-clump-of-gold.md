# PLAN — THE CLUMP OF GOLD (One of Us, Growth, Recovery), AND AN ABILITY HIT'S PROVOCATION (`feat/clump-of-gold`)

**Status: BUILT, NOT BOOTED.** Written 2026-11-30 on `feat/clump-of-gold`, stacked on `feat/accessory-multi-enchant` (#375,
`d32dbd29`), from the seat's brief *"THE CLUMP OF GOLD (One of Us, Growth, Recovery), AND THE STACK'S ONE GATE"*, its
AMENDMENT, and the two rulings on CC's stops (G2a to G2f and G5 extended; P1 to P6). The stack's one gate is
`feat/accessory-stack-gate`, after this.

## Ben, verbatim (spelling his)

- *"2. Bring the Clump of Gold over reworked"*
- *"1. First column, One of Us - Piglins wont attack you unless provoked, Piglins Brutes won't attack you unless provoked,
  level 3 Gain Fire Resistance when near Piglins. Second Column, Growth, Third Column Recovery / 2. See #1 / 3. Any slot,
  Raw Gold, Loot only"*
- His amendment: *"I also have an amendment to it. Swap the Fire Resistance with the Piglin brutes"*
- Still in force: *"3. No, only the first column enchant starts"*.
- NOT STATED: the rarity; what "provoked" is (ruled G2b: the server's own state); how near "near" is (16, placeholder);
  Growth's and Recovery's numbers on an accessory (armor's own, placeholder).

**ONE OF US, AS BUILT** (each level keeps the ones below): **I** piglins do not START attacking him unless provoked; **II**
the vanilla Fire Resistance effect while a living piglin or piglin brute is within 16 blocks of him; **III** piglin brutes
do not START attacking him unless provoked. **So at level II a brute still attacks him, and a brute within 16 blocks still
gives him Fire Resistance.** The brief's sentence is reworded per P5: **an ability hit provokes the piglin or brute it
hits, for 600 ticks, by P1.**

## 1. WHAT WAS BUILT, RULING BY RULING

| ruling | the code | the test |
|---|---|---|
| **G1** an accessory enchant may be a BEHAVIOUR, a declared property of the effect; accessory-only | `EnchantEffect.accessoryBehaviour()` (ONE_OF_US alone) and `onAccessory()`; `EnchantDefinition` gate `ACCESSORY_ONLY`; `EnchantLoader.gearClass` admits `class: accessory` for such an effect only (A4 stands for every other); `AccessoryLoader` E2 check reads `onAccessory()`. **Pool membership (READ): by `class:`; `EnchantRoll.normalPoolFor` returns nothing for an ACCESSORY held class (ruling A4), so `class: accessory` keeps it out of every pool.** | `ClumpOfGoldCoreTest.g1_*`; `ClumpOfGoldPaperTest.g1_*` (every GearClass's pool, with a control that it is in the roster); `EnchantLoaderTest.classAccessoryIsRefusedWithTheA4Message_forEveryEffect` (now exempts exactly one, with a control) |
| **G2** One of Us (amended levels) | core `OneOfUs` (levels, kinds, provoked, the START verdict, lines, the fire decision); paper `OneOfUsGuard` (a named rule of the ONE `TargetGuard`, bound as `TargetGuard.all(blinkTomes, oneOfUs)`, asked at the one listener `onHiddenTarget`; the Fire Resistance pass on the reconcile loop) | `OneOfUsTest` (a row per level, provoked, the fire pass); `ClumpOfGoldPaperTest.g2_*` (the REAL guard on proxy piglins and brutes) |
| **G2b** provoked = his being the mob's `ANGRY_AT`, or `UNIVERSAL_ANGER` | `OneOfUs.provoked`, read off `Mob.getMemory` at the moment | `provokedIsTheServersState_*`; paper g2 rows |
| **G2f** trace | `ONEOFUS refuse` once per mob per change of verdict; `ONEOFUS allow ... provoked=true by=angry_at\|universal_anger`; `ONEOFUS fire player= near= on\|off tick=` | gate rows |
| **P1** an ability hit records `ANGRY_AT`, at the one targeting seam | `MobTargets.set(mob, target, guard, provocation)` (records FIRST, then asks the guard); `Provocation` (a Late, on `AdapterContext`); `AbilityAnger.record`, kinds `instanceof PiglinAbstract` only | `ClumpOfGoldPaperTest.p1_*` (kinds, order, hidden attacker, the call sites); `AbilityAngerTest.p1_*` |
| **P2** vanilla's length after the LAST hit; clear only if it still names him; one pending clear per mob | core `AngerLedger` (`VANILLA_ANGER_DURATION_TICKS` = 600, READ from `PiglinAi`/`PiglinBruteAi.ANGER_DURATION`; generations, because the `Scheduler` has no cancel); `AbilityAnger` schedules with `onEntityLater` | `AngerLedgerTest.p2_*`; `AbilityAngerTest.p2_*` |
| **P3** no anger left behind | `AbilityAnger.onRemoved` (UNLOAD clears now; DEATH and any other cause drop), `onWorldUnload`, `onDisable` (before the save: READ, `stopServer` disables plugins first), and `onLoaded` for the crash path (the `Keys.angerMark` PDC marker, saved with the mob); `RpgListeners` `EntityRemoveEvent`, `WorldUnloadEvent`, `EntitiesLoadEvent` | `AbilityAngerTest.p3_*` |
| **P6** trace | `ANGER set mob= kind= player= until=`; `ANGER clear mob= player= reason=expired\|unload\|disable\|died\|replaced-by-other` (+ `removed`, `load`: CC'S CALLS 6, 7) | `AbilityAngerTest` reads each line |
| **G3** Growth and Recovery as wearer stats, one function with armor | `EnchantEffect.MAX_HEALTH` / `HEALTH_REGEN` declare their stats; `WearerStatEnchants` arms (Growth's seam; `HealthRegen.perSecondFromPerFiveSeconds` then its seam); `GrowthModifierItems` and `RecoveryModifierItems` now call it; `AccessoryLore` shows `"Health: +N"` and `"Health Regen: +N/5s"` as armor does | `ClumpOfGoldPaperTest.g3_*` (values executed against armor's old expressions; neither scan copies the seam); `RecoveryModifierItemsTest` re-pinned |
| **G4** the Clump | `content/accessories/clump_of_gold.yml`; `raw_gold` joins `AccessoryDefinition.MATERIALS` with its READ | `ClumpOfGoldPaperTest.g4_*` (shape, tooltip at mint and raised, worn stats and sheet parts); the roster pins move 9 to 10, recounted by `ls content/accessories/*.yml \| wc -l` |
| **G5** raw gold not inert; no mob picks up an accessory | `AccessoryVanillaUses.refusesPickup`, `refusesFurnace`; `RpgListeners.onAccessoryPickedUp`, `onAccessoryFurnaceBurn`, `onAccessoryFurnaceSmelt` | `ClumpOfGoldPaperTest.g5_*` (rules with a plain-item control; the listeners ask them) |
| **G6** prices and the table, unchanged | none: the M4 path | `ClumpOfGoldPaperTest.g6_*` |

**Shipped counts that moved, each recounted from its own command:** accessories 9 to 10 (`ls content/accessories/*.yml |
wc -l`); enchant files 31 to 32 (`ls content/enchants/*.yml | wc -l`, five pins); enchants naming no element or weapon 15
to 16 (`grep -L -E '^(element|weapon):' content/enchants/*.yml | wc -l`).

### THE MUTATIONS (2026-11-30, on the working tree)

Each was a literal edit read from the environment (no delimiter can break it) of a needle counted at exactly 1, from a
pristine scratchpad copy, restored by `cp` and checked by `cmp`; `-Dmaven.test.failure.ignore=true` so paper ran against a
mutated core. Afterwards no `MUTX` in `core/src` or `paper/src` (the one hit is `ProfileServiceTest`'s own word, the control).

| mutation | edit | red (first assertion) |
|---|---|---|
| G1-BEHAVIOUR | `ONE_OF_US(null, true)` → `false` | `g1_exactlyOneOfUsIsAnAccessoryBehaviour` *"expected <[ONE_OF_US]> but was <[]>"*; one_of_us no longer loads (11 shipped-count rows), the Clump with it |
| G1-A4 | the loader's exception admits every effect | `classAccessoryIsRefusedWithTheA4Message_forEveryEffect` *"DURABILITY: refused for the A4 REASON"* |
| G2-SWAP (II and III back) | `FIRE_RESISTANCE_FROM = 3`, `BRUTES_FROM = 2` | **`levelII_fireResistance_andABruteStillAttacks`** *"Fire Resistance at II"*; **`g2_levelII_aBruteStillChoosesHim`**; the lines row; the table cell at II |
| G2B-PROVOKED | ANGRY_AT counts whoever it names | `provokedIsTheServersState` *"expected <UNIVERSAL_ANGER> but was <ANGRY_AT>"*; `g2_levelI` *"angry at someone else: still refused for him"* |
| G2-GUARDLEVEL (first try) | the guard's early `neutral(kind, level)` return → level 3 | **DID NOT BITE.** `refusesStart` repeats the level check with the real level, so the early return is not load-bearing for the verdict (it only skips the memory reads). Re-aimed: |
| G2-GUARDLEVEL2 | both the early return and `refusesStart` → level 3 | `g2_levelII_aBruteStillChoosesHim`; `g2_levelI` *"a brute DOES choose him at I"*; `g2_lockedOrAbsent` *"no Clump: vanilla"* |
| G2-FIREOURS | REMOVE whenever present | `theFirePass_*` *"a potion's stays when none is near"* |
| P1-ORDER | the hit form sets the target before recording | `p1_theHitFormRecordsTheProvocationBeforeTheGuardIsAsked` *"<[provoked, guard]> but was <[guard, provoked, guard]>"* (the replacement contains the original, so the marker grep's "original left" read 1 by construction: the red and the byte delta are the evidence) |
| P1-KINDS | `instanceof PiglinAbstract` → `instanceof Mob` | `p1_recordsAngerOnlyOnPiglinsAndBrutes` *"not widened"* |
| P2-GENERATION | `expire` ignores the generation | `AngerLedgerTest.p2_aNewHitRestarts…` *"the replaced clear does nothing"*; `AbilityAngerTest.p2_aNewHitRestarts…` *"expected <…0001> but was <null>"* |
| P3-UNLOAD | an UNLOAD drops without clearing | `AbilityAngerTest.p3_*` *"unload: cleared before it can be saved"* (the first try did not compile, `mvn exit=1`: a broken edit, discarded and redone) |
| G3-NOCONVERT | Recovery's arm skips the conversion | `g3_*` *"Recovery 1 ... expected <0.2> but was <1.0>"*; the worn row; `RecoveryModifierItemsTest` |
| G4-COLUMN2 | the Clump's column 2 `growth` → `mana_bank` | `g4_theShippedClump` *"One of Us, Growth, Recovery, in that order"*, the tooltip and worn rows (the first try, a two-line swap, OVERREACHED: its second substitution matched the line the first wrote, reddening for "growth twice"; discarded) |
| G5-PICKUP | refuse a player too | `g5_theRules_*` *"a player picks one up"* |

**What no unit test holds:** the Fire Resistance pass's Bukkit calls (`addPotionEffect`, `getNearbyEntities`; its decision
is `OneOfUs.fireAction`, held); `RpgListeners`' three G5 handlers and four P3 handlers (their rules are held; their
registration is the gate's); `EntityRemoveEvent` firing BEFORE the entity is saved on unload (UNVERIFIED: the load-time
marker closes the path either way). G6 has no mutation of its own: it is the M4 path, held by #375's `M4-READKEEPS`.

## 2. READS (javap on `run/versions/26.1.2/paper-26.1.2.jar`, MANIFEST `26.1.2-74-e4e17fc`; each marked)

- **How the server decides piglin neutrality — READ.** `PiglinSpecificSensor` fills `NEAREST_TARGETABLE_PLAYER_NOT_WEARING_GOLD`
  only with a player for whom `PiglinAi.isWearingSafeArmor` is false (the four armor slots against `piglin_safe_armor`).
  `PiglinAi.findNearestValidAttackTarget`: `ANGRY_AT`, then universal anger, then a nemesis, then that memory.
- **The seam used — READ.** `StartAttacking` raises a cancellable `EntityTargetLivingEntityEvent` (CLOSEST_PLAYER) before
  writing `ATTACK_TARGET`; a cancel returns false and the brain tries again next tick. No seam ENDS a fight: both fight
  activities stop only when `findNearestValidAttackTarget` stops returning him; `Mob.setTarget` writes a field the brain
  never reads; no `MemoryKey` exposes `ATTACK_TARGET`.
- **How a brute targets — READ.** `PiglinBruteAi.findNearestValidAttackTarget`: `ANGRY_AT`, the nearest visible attackable
  player, a nemesis. Same `StartAttacking` event; one target refused by cancelling it.
- **What provokes a brute — READ unless marked.** His hit on it: `PiglinBruteAi.wasHurtBy` → `PiglinAi.maybeRetaliate` →
  `setAngerTarget`, `setMemoryWithExpiry(ANGRY_AT, him, 600)`, and `broadcastAngerTarget` to its `NEARBY_ADULT_PIGLINS`. His
  hit on a piglin beside it: **INFERRED** (that piglin's `maybeRetaliate` broadcasts to its `NEARBY_ADULT_PIGLINS`; its
  sensor lists visible brutes, but which list feeds that memory was not proved). Chests, barrels, ender chests, shulker
  boxes, gold blocks: **NEVER** (`angerNearbyPiglins` collects `Piglin.class` only; Paper's `piglinsGuardChests` gates the
  chest case). 600 ticks for both kinds. An ability hit: by P1, the hit mob only, 600 ticks after the last.
- **`getTarget()` for brain mobs — READ.** NOT null for a piglin or brute while it attacks: `AbstractPiglin.getTarget()`
  reads the brain's `ATTACK_TARGET`. The Blink Tome's javadoc already says so (READ there too) and that `setTarget(null)`
  cannot clear it (`BLINK KEPT`).
- **Is an API-written memory saved — READ.** `ANGRY_AT` is registered with `UUIDUtil.CODEC`; `CraftLivingEntity.setMemory`
  calls `Brain.setMemory(type, value)` with no expiry.
- **What Fire Resistance covers in our damage path — READ.** `LivingEntity.hurtServer` returns early for an `is_fire`
  source with the effect, BEFORE `handleEntityDamage` raises the Bukkit event, so `VanillaDamagePolicy` never sees it and
  our store never moves: lava, fire blocks, burning (our `Fire` status sets vanilla fire ticks), campfire, magma
  (`hot_floor`), fireballs. NOT covered: Scorch (our 20-tick clock), fire-element weapon and ability hits (our store), a
  ghast fireball's explosion (an `explosion` type). Nothing was built for it.
- **Every vanilla use of raw gold — READ.** Smelting and blasting (`gold_ingot_from_*_raw_gold`): the furnace guard (a
  cancelled `FurnaceBurnEvent` skips lighting and fuel; a cancelled `FurnaceSmeltEvent` returns before the input is taken).
  The 3x3 `raw_gold_block` recipe: the existing crafting guard. `piglin_loved`: the pickup guard (`PiglinAi.pickUpItem`
  raises a cancellable `EntityPickupItemEvent` first). NOT uses: `raw_gold.json` takes the block; the block tags name the
  block. A hand-over: refused by vanilla (`mobInteract` takes only `isBarterCurrency`: the gold ingot and a Paper-API set
  our code never fills).
- **What piglins do in the overworld — READ.** They zombify after `AbstractPiglin.CONVERSION_TIME = 300` ticks unless
  `setImmuneToZombification(true)`; a zombified piglin is outside One of Us. Hoglin hunting and gold admiring are their own
  behaviours, untouched.
- **Growth's and Recovery's numbers, and the health rule on unequip — READ.** Growth +10 / +20 / +30 max health; Recovery
  +1 / +2 / +3 health regen per 5 s. An accessory's max health and health regen merge into the same one reconcile as
  armor's, so `HealthState`'s rule holds: raising max leaves current health; lowering max clamps current down to it.
- **Our mobs on piglin bodies — READ, none** (`git grep -i piglin` over content: 0; the same search finds `zombie` in
  `mobs/phage.yml`).
- **Which hits reach P1 — READ.** `BukkitCombatant.applyNow`'s aggro: ability hits; a summon's hit credited to him; a
  Scorch or Ignite tick he applied (`EntityScorchSink.applyDamage`), each restarting the 600; the sweep's secondary victims
  (vanilla would anger them anyway); the dev `/rpg damage`. Melee is untouched.

## 3. CC'S CALLS

1. Fire Resistance: a 220-tick ambient effect, refreshed below 210, on the 5-tick reconcile pass; it never falls to the
   200-tick mark where vanilla's HUD blinks an icon, and it is removed within one pass (5 ticks) of the last piglin or brute
   leaving 16 blocks. A potion's Fire Resistance is never touched, and none of ours is added over it.
2. The guard's verdict trace is kept per mob and dropped when the mob is removed.
3. `TargetGuard.all` composes the named rules; `OneOfUsGuard.hides` is false (it never hides him from our own mob abilities).
4. `MobTargets.set` keeps its three-argument form for the selftest's `mob_target` (a staging command, not a hit); only the
   hit path records.
5. A HIDDEN (blinked) attacker's hit records no anger, as it turns no mob on him today.
6. P6 gains `reason=removed` (a removal that is neither a death nor an unload: despawn, discard, a piglin zombifying).
7. P6 gains `reason=load` (the crash path: a mob loaded with our marker and no pending clear).
8. The marker key is `anger_mark`: `StoneIdentityTest` forbids any key named `ability_*`.
9. `one_of_us.yml`'s icon is `gold_ingot`; the Clump's flavour is CC's words.
10. One of Us's tooltip lines are gold, as a behaviour's name is.

## 4. OPEN FOR BEN (and the placeholders)

- **A mob already attacking him when he puts the Clump on keeps attacking** until vanilla ends that fight (G2c).
- **A refused piglin targets nobody**, where vanilla, with him in gold, would move on to a farther player without gold (G2e).
- **A spell hit riles one; a sword hit riles the group** (P4: vanilla passes melee anger to nearby adult piglins and
  brutes; an ability hit angers only the mob it hit). OWED: passing it on.
- **What provokes a brute:** his hit on it (or a piglin beside it, INFERRED); never a chest or gold block. 30 seconds.
- **What Fire Resistance does not cover:** Scorch, fire-element hits, a ghast fireball's explosion.
- **No mob picks up any accessory now** (G5 extended): a piglin will not take a dropped Clump, and a zombie will not take a
  dropped Mana Necklace or Tome. Visible for the three real accessories too.
- The rarity (common), "near" (16 blocks), Growth's and Recovery's numbers (armor's), the flavour, the icon, and every
  tooltip and table line for One of Us ("Piglins are neutral", "Fire Resistance near Piglins", "Piglin Brutes are neutral").
- **2026-12-01, RULED, OFF THIS LIST: the rarity is UNCOMMON.** Ben, verbatim: *"One side note before the next slice, I'd
  like to increase the rarity of the Clump of Gold to Uncommon"*. Built in `feat/clump-uncommon` (section 6). The line
  above, written when it was a placeholder, is kept as written.

## 5. OWED (a boot or a restart only)

- A chunk unload, a world unload and a server stop each applying a pending clear (`AbilityAngerTest` holds the component;
  that `EntityRemoveEvent` fires on unload before the save is UNVERIFIED, and the load-time marker closes it either way).
- A crash between an autosave and the clear (`onLoaded`, unit-held).

## 6. THE CLUMP BECOMES UNCOMMON (`feat/clump-uncommon`, 2026-12-01, the seat's small brief; stacks on `feat/tomes-gate`)

Ben, verbatim: *"One side note before the next slice, I'd like to increase the rarity of the Clump of Gold to Uncommon"*.
He chose to keep stacking: the tomes do not merge yet; the stack's next gate carries tomes-2's rows and the row below.

**C1, BUILT:** `clump_of_gold.yml` `rarity: common` -> `rarity: uncommon`; the "SEAT PLACEHOLDER" comment replaced by Ben's
words with the date. Nothing else in the file changed (`+2 -2`).

**C2, READ: what an accessory's rarity drives.** Every reader of `.rarity()` in `core` and `paper`:
- **The name's colour** (`WeaponItems.displayName` through `RarityColors.of`): COMMON white -> **UNCOMMON green**.
- **The tooltip's rarity line** (`GearLore.appendRarityFooter`, from `AccessoryLore`): `"Common Accessory"` [white] ->
  **`"Uncommon Accessory"` [green]**.
- **Loot pools** (`LootLoader.pools`): a pool lists its items by hand and may name only items of its own rarity. **No loot
  file names the Clump** (`content/loot/cascade.yml` does not), so nothing moves; a pool that named it would now have to be
  the uncommon one.
- **A PRICE: none.** The anvil prices by the TARGET's rarity (`AnvilTransfer`: `AnvilCost.xpPoints(rarity)`), and **refuses
  every accessory first** (`AnvilMenu`, ruling A4: `AccessoryRefusals.ANVIL`), so an accessory's rarity never reaches it.
  The enchanting table's prices read no rarity. **Ben asked for a rarity, and only a rarity moves.**

**C3, RE-PINNED:** `ClumpOfGoldPaperTest.g4_theShippedClump` (the rarity, now UNCOMMON with Ben's words) and
`g4_theTooltip_atMint_andRaised` (the footer, at mint and at III: `+3 -3`). **One row retired:**
`AccessoryStackGateArithmeticTest.theClumpTooltip_CG1` executed frozen GATE-accessory-stack CG1's `"Common Accessory"`; its
prediction stays true of that gate's head, so the row is retired with the reason in the class's javadoc (as #380 retired
BT1's). The golden lore holds no Clump (`grep -c "Clump of Gold" golden-lore.txt` = 0). **Frozen and NOT edited:**
`GATE-accessory-stack.md` (its C(1) tail, CG1, CG5 and its readings, which predicted and read "Common Accessory").

**C4:** `ClumpUncommonRowTest.c4_theShippedClumpIsUncommon`, with its mutation (the file put back to `common`).

### THE ROW FOR THE STACK'S NEXT GATE (predicted here; the gate is not opened)

**CU1 — THE CLUMP'S TOOLTIP WHOLE AT MINT, UNCOMMON.** AUTO, no ask. Staged: his level, `clear_inventory`, `clear_state`,
`accessory: clear`, a class; `rpg give clump_of_gold`, held; `dump: held`, twice from two gives.
- Each: **`HELD clump_of_gold RAW_GOLD x1 name="Clump of Gold" [white, green] italic`** (the HELD line's `effectiveName`
  wrapper around the mint's **`"Clump of Gold" [green]`**), lore, whole and in order: `"One of Us I" [gray]`, `"" []`,
  `"Piglins are neutral" [gold]`, `"Universal accessory" [gray]`, `"" []`, `"A lump of gold still in its rock." [gray]
  italic`, `"Piglins know their own." [gray] italic`, `"" []`, **`"Uncommon Accessory" [green]`**. The two identical.
- EXECUTED: `ClumpUncommonRowTest.theNextGatesRow_theTooltipWholeAtMint` (the mint's name and the lore).
