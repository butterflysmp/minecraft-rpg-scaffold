# THE RANGER REWORK, STEP 1 OF 2: THE READS

**Status:** reads only. Written 2026-12-05. **No weapon code, no boot, nothing decided.** Every line is READ (bytecode,
source, an asset or this repo's own code, quoted by class and member), INFERRED (reasoned from READ facts, naming
which), or UNVERIFIED (saying what would settle it). No proposed route uses NMS.

**The instruments.** Server: `run/versions/26.3/paper-26.3.jar`, mojang-mapped, `Implementation-Version:
26.3-273-f9a9898`, `Build-Number: 273` (READ from its manifest). API: `paper-api-26.3.build.273-stable.jar` and its
`-sources.jar`. Client: `.minecraft/versions/26.3/26.3.jar` (Ben's launcher, dated 2026-12-04, unobfuscated; it was
absent when `reads-26.3.md` was written, so its client rows were UNVERIFIED and these are the first client reads on
26.3). `javap` from `~/.jdks/openjdk-26.0.1`. Our code at `24486e51` (the tip of #451).

**Who read what.** R2, R4, R5 and R8 were read by CC directly. R1 and R3 were read by a delegated agent, and CC
re-read its two most load-bearing claims itself (the zoom's `Items.BOW` check and `bow.json`'s `scale`); both held.
R6 and R7 were read by a second delegated agent; see each section for what CC re-checked.

## BEN'S WORDS, 2026-12-05 (relayed by the seat, verbatim)

> "I have a new weapon i'd like to make as well as a rework for the Ranger weapon system"

> "There's a big problem with the Ranger class right now. All of it's weapons function slightly differently and the
> quiver system is just simply not where I want it to be" / "I want it to feel as vanilla as possible" / "I want every
> ranger weapon type to be identical in function with stats and abilities defining the differences."

> "I'd like for bows to retain their Quiver system ideally and still have their vanilla draw. I'd also really like if
> it's possible to make bows draw time quicker or slower. As for crossbows, i'd like them to have Magazines instead of
> Quivers. The difference is Magazines have larger capacity typically and faster reload times. The slingshot will be a
> new type of Ranged weapon, it will function similarly to the crossbow but it doesn't have a quiver or a magazine, and
> it's function changes slightly with different ammo types."

> "the dragon's plume \"tap fire\" is a way of making our arrows simulate the decreased damage that comes from a less
> than full charge from a vanilla bow shot. If there's a way to make this more realistic i'd like that too"

On the Slingshot's 0.6 s wind-up:

> "I'd like for it to play an animation similar to the bow's but for 0.6s and then it can fire when released. If this
> cannot be done, I would be okay with a fires every 0.6s like the boltor."

His answers to the seat's questions: crossbows fire one per right-click from the magazine ("A"); reload is "Left
Click"; "Quiver and Magazines are reloaded via real arrows. Once they are loaded, shots are consumed from them"; the
short bows become real draw bows ("Yes"); a Slingshot released early fires "no shot at all". Slingshot ammo: "Copper,
Iron, and Gold nuggets". Slingshot: common, Ranger, crafted 2x2: empty, string / stick, leather.

## THE SHORT ANSWERS

- **Can a bow's draw time vary per weapon? ONLY ON THE SERVER, plus the pull frames.** The force curve is fixed at 20
  ticks in vanilla, and no item data component or Paper API changes it. Our server can compute its own force from how
  long he held, and a per-weapon pack model can make the bow's pull frames finish at that weapon's time. **His
  first-person arm and his zoom stay on vanilla's 20 ticks**: on a 12-tick bow he would see the full pull frames and
  get a full-power shot at 0.6 s, while his arm is about half drawn and the zoom keeps closing until 1.0 s (R1).
- **Can the Slingshot have a 0.6 s wind-up that fires on release? YES**, on a non-bow item carrying the `consumable`
  component with the BOW use animation. It needs no arrow, it reports the hold length at release
  (`PlayerStopUsingItemEvent.getTicksHeldFor()`), and an early release consumes nothing. The same caveats apply: the
  first-person arm follows the 20-tick bow curve and there is no zoom. A bow material is the worse route, because a
  survival player cannot start drawing a bow with no arrow in his inventory (R3).

## R1. BOW DRAW TIME PER ITEM

**The server decides force on a fixed 20-tick curve, and nothing on the item changes it.**

- READ, `BowItem.MAX_DRAW_DURATION = 20` (also `reads-26.3.md` B005).
- READ, `BowItem.getPowerForTime(int)`: `i2f; ldc 20.0f; fdiv`, then `(x*x + x*2) / 3.0f`, clamped to `1.0f`. It is
  static and takes no stack.
- READ, `BowItem.getUseDuration(stack, entity)`: `ldc 72000; ireturn`. No component is read.
- READ, `BowItem.releaseUsing`: held ticks are `getUseDuration - remaining`; it returns with no shot when power is below
  `0.1d`; otherwise it calls `shoot(..., power * 3.0f, 1.0f, crit = power == 1.0f, ..., power)`.
- READ, `BowItem.use` and `getUseAnimation` (always `ItemUseAnimation.BOW`) read no component.

**No data component changes draw speed.** READ, the agent's walk of `DataComponents` on 26.3: the use-adjacent ones are
`USE_EFFECTS`, `CONSUMABLE`, `USE_COOLDOWN`, `MINIMUM_ATTACK_CHARGE`, `KINETIC_WEAPON`, `PIERCING_WEAPON`,
`BLOCKS_ATTACKS`, `ATTACK_ANIMATION`, `INTERACT_ANIMATION`. `UseEffects` carries `canSprint`, `interactVibrations`,
`speedMultiplier`; `UseCooldown` carries `seconds`, `cooldownGroup`. INFERRED from the field names and from
`LocalPlayer` reading `UseEffects.canSprint`: `speedMultiplier` is movement while using, not draw speed.

**The client has three separate clocks, and only one can be moved.**

| what he sees | where it is decided (26.3 client) | per weapon? |
|---|---|---|
| the bow's pull frames | READ, `assets/minecraft/items/bow.json`: `condition` on `minecraft:using_item`, then `range_dispatch` on `minecraft:use_duration` with `"scale": 0.05` and thresholds `0.65` and `0.9` (CC re-read this). READ, `RangeSelectItemModel` multiplies the property by its `scale` field; `UseDuration` is ticks held. | **YES**, INFERRED: `scale` lives in the item-model JSON, so a pack model reached by our `item_model` component can set `1/N` for an N-tick draw. Per MODEL, not per stack, which matches our one model per weapon. |
| the zoom (FOV) | READ, `AbstractClientPlayer.getFieldOfViewModifier`: `getstatic Items.BOW`, `getTicksUsingItem`, `ldc 20.0f`, `ldc 0.15f` (CC re-read this). | **NO.** Fixed at 20 ticks, and only for an item that IS `minecraft:bow`. |
| the first-person arm pull | READ by the agent, `FirstPersonHandsAndItemsRenderer.submitArmWithItem`: `/ 20.0f`, then `(f*f + 2f) / 3`, clamped, with a shake past `0.1`. INFERRED that this is the BOW branch, from the formula. | **NO.** Fixed at 20 ticks for any item with the BOW animation. |
| the third-person pose | READ, `AvatarRenderer` maps `ItemUseAnimation.BOW` to `ArmPose.BOW_AND_ARROW`. | no timing |

**Every route, and what each costs:**

1. **Server-side force, ours.** Read the hold at release and price the shot from a per-weapon draw time. The lever is
   already in this repo: the Plume reads `PlayerStopUsingItemEvent.getTicksHeldFor()` and clears the active item so
   vanilla's release never runs (R3, R5). Or keep vanilla's shot and rescale at `EntityShootBowEvent`, whose force is
   vanilla's 20-tick curve (R2). Cost: event work only, no packets.
2. **A pack model per weapon** with `use_duration` `scale` set to `1/N`. Cost: one items JSON per draw speed. It moves
   the pull frames only.
3. **The arm and the zoom: no route without faking use state** (packets) or a client mod. Neither is proposed.

**What he would see at N = 12 with routes 1 and 2 (INFERRED from the reads above):** the frames are full and the shot
is full power at tick 12; the arm is about 52% drawn (f = 0.6 gives (0.36 + 1.2) / 3 = 0.52, computed by hand, not
executed); the zoom keeps closing until tick 20. For N above 20 the arm and zoom finish first, while the frames and
the power keep building. **Every claim about how that feels is UNVERIFIED** until he holds one.

## R2. THE FORCE

**What `EntityShootBowEvent.getForce()` is on 26.3: READ.**

- `BowItem.releaseUsing` passes `getPowerForTime(heldTicks)` as the last argument of `shoot` (`fload 8` at offset 126).
- `ProjectileWeaponItem.shoot`'s tenth parameter reaches `CraftEventFactory.callEntityShootBowEvent(..., fload 10, ...)`
  at offset 167, which constructs `EntityShootBowEvent(..., float force, boolean)`.
- So the force is **`min(1, (x*x + 2x) / 3)` with x = held ticks / 20**, the same number vanilla uses for the arrow's
  speed (`power * 3.0f`) and its critical flag (`power == 1.0f`).
- **Below 0.1 there is no event at all**, because `releaseUsing` returns first. The first tick that shoots is 3, with a
  force of 0.1075 (measured on 26.1.2 in `PLAN-dragons-plume.md` §3.1; the method is unchanged on 26.3,
  `reads-26.3.md` B006). Full force (1.0) is at 20 ticks.
- A crossbow's force is the constant 1 (`VanillaShot.chargeScale`'s javadoc, READ on 26.1.2; `performShooting` is SAME
  in fact on 26.3, C100).

**How `bow.yml`'s "x force" reads it today: READ, our code.** `VanillaShots.onShot` stamps `event.getForce()` on the
arrow (`ShotStamp.of(weapon.id(), force, ...)`). At the hit, `VanillaShots.land` calls `CastExecutor.landVanillaShot`
with `VanillaShot.chargeScale(stamp.force())`, which is the force clamped to [0, 1] (NaN and negatives give 0). It
becomes the charge term of the hit's sum, `Caster.of(caster, chargeScale)`. `bow.yml` marks the linear "14 x force" as
a SEAT PLACEHOLDER of 2026-11-22.

**Could every bow use the `shot` trigger as `bow.yml` does?** READ, `WeaponDefinition.validateShot`: `shot` is allowed
on material `bow` or `crossbow`, with a `type: vanilla` cast only, and never beside `right_click` or `draw`. So any
`material: bow` weapon *loads* with it. INFERRED, `CastExecutor.landVanillaShot` runs the whole `on_hit` list through
`detonate`, so knockback, literals and visuals ride a `shot` hit like any other. **What a `shot` bow gives up is
everything on the CAST side**, because the arrow is vanilla's, not ours: our `speed`, `gravity`,
`max_lifetime_ticks`, `body`, `trail`, `spread`, `homing` and `on_cast` never run. The Short Bow and the Withered
Shortbow author all of those today (R8).

**What `dragons_plume` loses or keeps if its three tap bands become the real force.** Its yml authors, beyond damage
bands (READ, `dragons_plume.yml`):

| behaviour | authored as | with the real force |
|---|---|---|
| three tap bands, 9 / 17 / 26 literal damage | `tap1`, `tap2`, `tap3`, held 3-8 / 9-14 / 15-19 ticks (`DrawRelease.bandFor`) | replaced by a continuous scale |
| per-band arrow speed | 0.5 / 1.3 / 2.2 | vanilla's own `power * 3.0` already slows a partial draw; the seat chooses whose |
| a tap cooldown | `cooldown_ticks: 8` on each band (R15, PROPOSED, NOT RULED) | must be re-decided or dropped |
| the charged shot | `draw:` at 20+ ticks: `weapon_damage` (34, so Power reaches it), speed 2.5, gravity 0.05, lifetime 120 | a 1.0-force shot; whether it stays ours or becomes vanilla's is a fork |
| **1, 3 or 5 arrows** from holding past full draw | `DrawCharge`: steps at 20 / 36 / 52 ticks, two arrows per step, capped by rounds | not a force behaviour at all; the force caps at 1 |
| homing on the charged shot | `lerp 0.65`, `activation_blocks 15`, `search_radius 10` (INHERITED, unjudged) | ours only; a vanilla arrow does not home |
| the inert real-arrow body | `body: arrow`, no pickup, no stick (`PaperCombatWorld.spawnBoltMarker`) | ours only |
| the trail | `trail: dragons_plume_trail` on all four casts | ours only |
| the release sounds | `on_cast` visuals: `dragons_plume_cast_draw`, `_tap1`, `_tap2`, `_tap3` | ours only |
| the charge-tick sound | `PlumeDraw`'s `block.note_block.hat`, one per step (ruled 2026-09-14) | unaffected by the force |
| the off-hand arrow and its notice | R5's workaround; `PlumeNotice.noArrow` | unaffected: still needed while the material is `bow` (R3) |
| a quiver of 25, reload 60 | `quiver_size`, `reload_ticks` | unaffected |
| no "Attack Speed" line | no `cooldown_ticks` on `draw:` | unaffected |

**"More realistic", plainly.** The real force IS vanilla's own partial-draw curve, so pricing damage by it (as
`bow.yml` already does) is the literal form of what the tap bands imitate. Vanilla also scales the arrow's speed by it,
so a weak draw flies slower and drops sooner. Our projectiles could take the same curve from `getTicksHeldFor()`
without vanilla's arrow. Which one is the seat's (fork F4).

## R3. A NON-BOW ITEM WITH A BOW-STYLE USE ANIMATION

**Yes, through `CONSUMABLE`, and it is the only component that gives the BOW animation to a non-bow.** READ by the
agent:

- `Item.use` checks `CONSUMABLE` first, then `Consumable.startConsuming`. That checks only `FOOD` / `canEat`, and if
  `consumeTicks() > 0` it calls `startUsingItem` and returns `CONSUME`. **No ammunition is asked for.**
- `consumeTicks = (int)(consumeSeconds * 20f)`. `Item.getUseAnimation` returns `Consumable.animation()`;
  `Item.getUseDuration` returns `consumeTicks()`.
- Paper's `ItemUseAnimation` includes `BOW`; `Consumable.Builder` has `consumeSeconds`, `animation`, `sound` and
  `hasConsumeParticles`.
- The other use-starting components give fixed animations: `BLOCKS_ATTACKS` gives `BLOCK`, `KINETIC_WEAPON` gives
  `SPEAR`, both 72000 ticks.
- `PLAN-dragons-plume.md` §1.3 recorded the same route (C) on 26.1.2 and parked it, because the Plume's material was
  settled as `bow`.

**The release, READ:**

- `LivingEntity.releaseUsingItem` fires `new PlayerStopUsingItemEvent(player, item, getTicksUsingItem())`, then calls
  `ItemStack.releaseUsing`. The base `Item.releaseUsing` does nothing. **So an early release consumes nothing.**
- The event is not cancellable. It carries `getItem()` and `getTicksHeldFor()`, and fires for every item a player
  releases (INFERRED from the call site, which has no item check; its javadoc names a bow, food and a spyglass).
- `getTicksUsingItem = getUseDuration - remaining`, so **a 12-tick hold reports 12**. UNVERIFIED in play: whether
  latency moves it by a tick. That needs an in-game reading.
- Our Plume already depends on this event: `RpgListeners.onStopUsingItem` hands `getTicksHeldFor()` to
  `PlumeDraw.onRelease` (READ). `reads-26.3.md` B133 confirms the call order is unchanged on 26.3.
- READ: `updatingUsingItem` calls `stopUsingItem()` with **no event** when the held item changes (a hotbar switch). A
  switch away fires nothing.

**Running to completion consumes the item, so it must not complete.** READ: `updateUsingItem` → `completeUsingItem`
→ `PlayerItemConsumeEvent`. Uncancelled, `finishUsingItem` → `Consumable.onConsume` → `stack.consume(1, entity)`, and
at stack size 1 (a standing decision) the weapon is gone. Cancelled, the server calls `Consumable.cancelUsingItem`,
`forceHeldSlot` and `stopUsingItem`. So: a `consume_seconds` far longer than any hold, with the cancel as a backstop.

**Sound and particles, READ:** the consume sound starts after `0.21875 x consumeTicks`, then every 4 ticks; particles
need `hasConsumeParticles`. INFERRED: a long `consume_seconds` pushes the first sound late, and a silent sound covers
the rest. `SoundEvents.EMPTY` exists (READ); UNVERIFIED that its id is `minecraft:intentionally_empty`.

**What his client shows for a 12-tick hold (INFERRED from R1's reads):**

- pull frames full at tick 12, if the pack model sets `use_duration` `scale` to `1/12`;
- the first-person arm on the fixed 20-tick bow curve, about half drawn at tick 12, with the shake;
- `BOW_AND_ARROW` in third person;
- **no zoom**, because the zoom is keyed to `Items.BOW`;
- READ: `evaluateWhichHandsToRender` special-cases `Items.BOW` and `Items.CROSSBOW`. INFERRED: a non-bow item may draw
  the other hand differently from a real bow. UNVERIFIED until seen.

**The bow-material route, and what it must suppress. READ:**

- `BowItem.use` calls `getProjectile(stack)` and returns `FAIL` before `startUsingItem` when it is empty and the player
  is not `hasInfiniteMaterials()`. **A survival player with no arrow anywhere cannot start drawing**; creative can,
  because `Player.getProjectile` hands back `new ItemStack(Items.ARROW)` there. `reads-26.3.md` A155: SAME on 26.3.
- `PlayerReadyArrowEvent` can only refuse an arrow ("the server will try the next arrow"), never supply one, so it
  cannot fix the no-ammo case.
- Suppressing the vanilla shot: the Plume's lever (clear the active item inside `PlayerStopUsingItemEvent`, so
  `releaseUsing` never runs, no arrow is taken and none is fired) is READ and boot-witnessed (`PlumeDraw`'s javadoc,
  H-3). Cancelling `EntityShootBowEvent` stops the shot but **not** the spend: `draw()` takes the arrow before the
  event exists, and `shouldConsumeItem()` is read 0 times on the bow path (`PlumeDraw`, `reads-26.3.md` B129, B132).
- Cost: one arrow in his inventory, always, or the R5 off-hand workaround the Plume ships with.
- `LivingEntity.startUsingItem(EquipmentSlot)` forces a draw past the ammo gate, but its javadoc says the client stops
  using if right-click is held down, and it is `@ApiStatus.Experimental` (`PLAN-dragons-plume.md` §1.3 route B, READ
  on 26.1.2; not re-read on 26.3).

## R4. THE CROSSBOW ITEM AS A ONE-CLICK SHOOTER

**How the five right-click crossbows fire today (Boltor, Locust, Dragon's Breath, Breacher, Revenant Repeater), READ,
our code:**

1. `RpgListeners.onRightClick` (main hand, `RIGHT_CLICK_AIR` or `RIGHT_CLICK_BLOCK`) calls `WeaponFire.attempt(player,
   "right_click", ...)`. A weapon that binds `right_click` returns a result, and **the handler cancels the interact
   event whether the shot fired or was refused.**
2. Cancelling denies the item use. READ on 26.3, `ServerGamePacketListenerImpl.handleUseItem`: when
   `PlayerInteractEvent.useItemInHand()` is `DENY` (offsets 266-272), it calls `resyncUsingItem` (439), resends the
   held slot (`forceHeldSlotAndArmor`, 481) and returns at 484, **before** `ServerPlayerGameMode.useItem` (519). So
   vanilla's `CrossbowItem.use` never runs on the server: no charge, no load.
3. `WeaponFire.attempt` runs `Quivers.resolveForShot` (the quiver's turn), the cooldown, and the cast. A quiver weapon
   spends its rounds in `Quivers.spendRounds` after the cast commits.
4. The off hand: `RpgListeners.onWeaponCrossbowLoad` cancels `EntityLoadCrossbowEvent` for every minted crossbow except
   one vanilla drives (`VanillaShots.crossbowLoadCancelled`, keyed on the `shot` trigger).
5. Held right-click: the inputs land on a 4-tick grid (CLAUDE.md, the Boltor pointer), so a cooldown of 13 or 14 fires
   every 16.

**What his client shows. READ the parts, INFERRED the picture:**

- READ, client `CrossbowItem.use`: an uncharged crossbow calls `Player.getProjectile(stack)` and, **if he carries an
  arrow** (or is in creative), calls `startUsingItem` and returns `CONSUME`; with no arrow it returns `FAIL`.
- READ, server `LivingEntity.resyncUsingItem`: resends `DATA_LIVING_ENTITY_FLAGS` (the using-item flag) to him through
  `resendPossiblyDesyncedDataValues`.
- INFERRED: **carrying arrows, his client starts its own charging pull for about one round trip, then the server's
  "not using" stops it. Carrying none, nothing moves.** The crossbow is never charged, so the charged model and the
  crossbow-hold arm pose never show. UNVERIFIED: whether that flicker is visible at his ping. No gate has recorded what
  he sees on a right-click of a minted crossbow (searched `docs/gates`, `docs/plans`, `docs/accounts` for the charge
  pose, the arm pose and the charged model; the only hit is `GATE-q7.md`'s note that a crossbow has a load state).

**What changed on 26.3: nothing in fact on this path.** READ, `reads-26.3.md`: B138 (`handleUseItem` still fires the
interact event and checks `useItemInHand()` before `useItem`), B137 (`ServerPlayerGameMode.useItem`, SAME), C100
(`performShooting` still empties `CHARGED_PROJECTILES` before `shoot`), D099 (`EntityLoadCrossbowEvent` still
cancellable). The one change: `handleUseItem` now calls `swingAndResetAttackStrength` after a **successful** use
(offsets 529-559). A cancelled right-click returns at 484 and never reaches it (READ, the offsets above).

**`crossbow.yml`: vanilla charges, loads and shoots it.** No `right_click`, so the interact is not cancelled, and its
`shot` trigger makes `crossbowLoadCancelled` answer "load". Vanilla charges it for 25 ticks (READ on 26.1.2, the yml:
`floor(1.25 x 20)`) from his own arrows. At the shot, `VanillaShots.onShot` plans with `hasQuiver = false`: the shot
leaves untouched, its pickup left as vanilla set it, unless vanilla took the Nexus mirror, which cancels it. Our wear
is charged; the hit lands `shot`'s `weapon_damage` (37) at force 1. **Right-click starts the charge, release loads it,
and the next right-click fires**: vanilla's cycle.

**`revenant_repeater.yml`: no store at all.** A `right_click` with `cost: {resource: souls, amount: 1}` and
`cooldown_ticks: 16`. Below one soul the press is refused: no shot, no cooldown, no soul moves (the yml). It fires a
particle-only homing projectile (speed 1.25, gravity 0, lifetime 26, `lerp 0.45`, `search_radius 6`) with knockback
0.1. Its interact is cancelled like the other four, so its client behaves as above.

## R5. TODAY'S QUIVER, AS BUILT

**Where the count lives.** On the ITEM, in its persistent data (READ, `Keys`):

| key | type | meaning |
|---|---|---|
| `rpg:quiver_loaded` | INTEGER | rounds loaded now. Absent on a quiver weapon is a DEFECT (`UNSTAMPED`), never 0. Stamped full by `WeaponItems.mint`, carried across a re-mint. |
| `rpg:quiver_capacity` | INTEGER | the capacity it was last packed at (gear can raise it). Absent means the authored `quiver_size`. |
| `rpg:quiver_reload_started_at`, `rpg:quiver_reload_completes_at` | LONG | a running reload, both or neither. The start bounds the restart guard. |
| `rpg:quiver_reload_pending` | INTEGER | rounds the running reload will deliver, decided at its start |
| `rpg:quiver_paid_shot` | BYTE, on a projectile | a round paid for this arrow, so it can never be picked up (ruling B) |
| `rpg:vanilla_shot` | STRING, on a projectile | the `ShotStamp` of a vanilla-driven shot |
| the cooldown group `rpg:quiver_reload_<weapon id>` | a `use_cooldown` component | scopes the reload sweep to one weapon |

**When a round is spent.** READ, `Quivers`:

- **Our shots** (`right_click` weapons, the Plume's `draw`): `WeaponFire.attempt` calls `Quivers.resolveForShot` first.
  That settles a matured reload (and lets the shot through), refuses `EMPTY` or `RELOADING`, and stamps a missing
  count full with a warning. After the cast commits, `Quivers.spendRounds` takes the rounds the cast used (a Plume fan
  of 5 takes 5), writes the item back, refreshes his inventory and redraws the Nexus mirror.
- **Vanilla shots** (`bow`): `VanillaShots.onShot` → `Quivers.spendRoundOnShot`, one round (below).

**The left-click reload.** READ, `WeaponLeftClickListener.onArmSwing` (Paper's `PlayerArmSwingEvent`, main hand; on
26.3 the client's swing packet is gone): `Quivers.tryReloadHeldWeapon` first, and only if that starts nothing does the
swing fire a `left_click` trigger. `Quivers.beginReload`:

1. reads the state, the weapon's ammunition (`QuiverAmmo.ammoOf`: arrow unless the yml names another, e.g. the
   Breacher's `cobblestone`) and his supply (`QuiverAmmo.supply`);
2. refuses with no action when already reloading or full, settles a matured reload, refuses an unstamped item, and on
   `NO_AMMO` sends the no-ammo notice;
3. resolves the duration once (`ReloadTime.resolve`: authored `reload_ticks` with his reload-time bonus);
4. **takes the arrows from his inventory AT THE START** (`QuiverAmmo.consume`, ruling 3; an interrupted reload costs
   them). Plain `Material.ARROW` exactly: never tipped or spectral, never a minted item. It walks
   `getStorageContents()`, so **never the off hand**, and debits by the slot it recorded. Creative is free;
5. stamps the start, the deadline and the pending count on the item, and its cooldown group;
6. shows the hotbar sweep (`QuiverSweep.show`), books the cue (`QuiverReloadCue.schedule`), redraws the mirror.

**It settles** on whichever comes first: the cue task at the deadline (`settleMaturedReload`), or the next read that
decides from the magazine (a shot, a refusal, a draw, the sweep). The rule in `Quivers`' javadoc: every site that
decides from the magazine settles a matured reload first. `QuiversSignatureTest` pins who settles by name.

**What `WeaponDefinition` refuses** (READ):

- `quiver_size > 0` beside a `left_click` trigger: *"declares a quiver, which binds left_click to the reload, so it may
  not also declare a left_click trigger"*;
- `reload_ticks` without `quiver_size`, and `quiver_size` without `reload_ticks`;
- a blank `ammo`, or an `ammo` other than `arrow` with no quiver;
- `shot` beside `right_click` or `draw`, `shot` on a material other than `bow` or `crossbow`, `shot` with a cast that
  is not `type: vanilla`, and a `type: vanilla` cast under any other trigger.

**How the Nexus star shows rounds as arrows.** READ, `NexusMirror`: with the star on, the Nexus slot is redrawn from
`QuiverItems.loadedIn` of the weapon in his main hand, as an ARROW stack of that count. It is redrawn after a shot, a
reload's start and end, a held-item change, join, respawn, turning the star on, and every stats-bar beat (10 ticks).
It is put back to the star at quit and at disable, so no saved inventory ever holds the mirror. **Vanilla draws a bow
from those arrows** (`bow.yml`, Ben's idea): the mirror IS the ammunition vanilla's draw gate finds.

**What happens to his own arrows today, READ, `VanillaShot.of` and `VanillaShots.onShot`.** Vanilla picks one
projectile from the off hand, then the main hand, then slots 0 upward, and has already taken it when the shot event
fires (`draw()` before `shoot()`). Then:

| case | the shot | given back | round spent |
|---|---|---|---|
| bow in the off hand | cancelled | what vanilla took (not the mirror) | no |
| broken bow | cancelled | what vanilla took (not the mirror) | no |
| no quiver (the Crossbow) | leaves, vanilla's pickup | nothing; a mirror arrow cancels the shot | no |
| quiver at 0 | cancelled, the empty notice | what vanilla took (not the mirror) | no |
| quiver with rounds, it took a **plain arrow** of his | leaves, never picked up | **that arrow** | **one** |
| quiver with rounds, it took the **mirror** | leaves, never picked up | the Nexus item, if it was the last (`restoreTakenNexus`) | one |
| quiver with rounds, it took a **tipped or spectral** arrow | leaves, never picked up | **nothing** (SEAT PLACEHOLDER, OPEN FOR BEN) | one |

That is the meaning of *"each one taken is given back and a round spent"*: a plain arrow of his own is refunded, and
the quiver pays.

**What `QuiverSweep.reassert` is for.** READ, its javadoc: the sweep is vanilla's per-PLAYER item cooldown, keyed by
group, while the reload lives on the ITEM. The cooldown is not saved (neither `addAdditionalSaveData` nor
`readAdditionalSaveData` touches `ItemCooldowns`) and `ServerPlayer.restoreFrom` drops it. Two Plumes share one group.
So `reassert` re-derives the sweep from the item in his hand on a held-item change, on join and on respawn, and clears
the slot he left. A cooldown also BLOCKS the use: `ServerPlayerGameMode.useItem` returns `PASS` while it runs, so a
reloading bow does not draw (B137 on 26.3: SAME).

**What binds this behaviour (names only).**

- Gates: GATE-quiver, GATE-quiver-a2, GATE-quiver-ammo, GATE-quiver-feedback, GATE-expanded-quiver, GATE-deft-hands,
  GATE-q7, GATE-nexus, GATE-vanilla-bows, GATE-plume-draw, GATE-plume-release. 42 gate files mention "quiver" at all
  (`git grep -l -i quiver -- docs/gates`).
- Selftest scenarios naming a Ranger weapon: GATE-vanilla-bows.yml, GATE-breacher.yml, GATE-breacher-rework.yml,
  GATE-boltor-recipe.yml, GATE-revenant-repeater.yml, GATE-withered-shortbow.yml.
- Unit tests, core: QuiverTest, QuiverStateTest, QuiverSignatureTest, QuiverAmmoTest, QuiverCueTest, QuiverMirrorTest,
  QuiverSizeTest, QuiverSizePercentTest, ReloadTimeTest, ExpandedQuiverTest, WeaponQuiverDefinitionTest, WeaponAmmoTest,
  VanillaShotTest, VanillaShotTriggerTest, MirrorShotTest, DrawReleaseTest, CastExecutorVanillaShotTest,
  CastExecutorFanTest.
- Unit tests, paper: QuiversSignatureTest, QuiverAmmoTest, PerWeaponAmmoTest, QuiverReloadCarrySignatureTest,
  QuiverSizeModifierItemsTest, ExpandedQuiverModifierItemsTest, QuiverPercentWiringTest,
  ExpandedQuiverContentInvariantTest, DeftHandsContentInvariantTest, VanillaShotWiringTest, VanillaShotExemptionsTest,
  NexusMirrorWiringTest, VanillaBowsContentTest, BreacherContentTest, DragonsBreathContentTest,
  RevenantRepeaterContentTest, WeaponLeftClickListenerTest, WeaponLeftClickWiringTest.
- Wider: 67 test files match `Quiver|VanillaShot|quiver_size|quiverLoaded|DrawRelease` (`git grep -l` over
  `*/src/test/**/*.java`). The rest are tooltip, stat and accessory tests that read the quiver's size or reload as a
  stat.

## R6. ARROWS AS ITEMS

**The vanilla data's jar.** The server jar carries all of `data/minecraft/` (recipes, tags, enchantments, loot);
`run/cache/mojang_26.3.jar` has none. Every vanilla JSON fact below is from the server jar.

**(a) What counts as an arrow on 26.3. READ.**

- `data/minecraft/tags/item/arrows.json`: `["minecraft:arrow", "minecraft:tipped_arrow", "minecraft:spectral_arrow"]`
  (CC re-read this).
- `ProjectileWeaponItem.ARROW_ONLY` is `stack.is(ItemTags.ARROWS)`; `ARROW_OR_FIREWORK` adds `Items.FIREWORK_ROCKET`.
- `BowItem.getAllSupportedProjectiles` is `ARROW_ONLY`. `CrossbowItem` takes `ARROW_OR_FIREWORK` from a hand and
  `ARROW_ONLY` from the inventory. INFERRED: a crossbow takes a firework only from a hand.
- `Player.getProjectile`: the off hand, then the main hand, then inventory slots from 0. Each candidate goes through
  Paper's `PlayerReadyArrowEvent`. In creative (`hasInfiniteMaterials()`) it hands back a fresh arrow.
- `useAmmo` splits one from the stack. In creative, or for an extra multishot projectile, it takes nothing and marks
  the copy `INTANGIBLE_PROJECTILE`.

**(b) What our plugin does with arrows today. READ, `paper/src/main` and `content/`.**

- **Reloads:** `QuiverAmmo` is the only place ammunition is counted or taken: `Material.ARROW` exactly, never tipped
  or spectral, never a minted item, never the off hand, nothing in creative (R5). A weapon can name another item with
  `ammo:` (the Breacher's `cobblestone`).
- **On arrival:** the Nexus mirror (`NexusItems.mirror`, `NexusMirror`) is the only arrow we put in an inventory: an
  `ARROW` stack, max size 99, counting the loaded rounds. It is redrawn at join and respawn and put back to the star
  at quit. Nothing gives arrows at join.
- **On a shot:** `RpgListeners.onMirrorShot` cancels any bow shot that took the mirror with no quiver round paying
  for it. A quiver-paid arrow is `PickupStatus.DISALLOWED`. `onPlumeBodyPickup` cancels pickup of the Plume's bodies.
  `VanillaShots.consumableOf` sorts what vanilla took into `MIRROR`, `PLAIN_ARROW` or `OTHER`.
- **Dev instrument:** `QuiverSizeModifierItems.INSTRUMENT_MATERIAL = Material.SPECTRAL_ARROW`, which is why the reload
  matches plain arrows exactly.
- **Menus:** `Material.ARROW` is the Back and page icon in many menus.
- **Crafting:** no recipe of ours uses an arrow.
- **Drops:** no loot or mob drop of ours names an arrow, and a mob shot of ours never looses a vanilla arrow
  (`MobShooter`).

**(c) What touches ammunition in vanilla. Listed, not designed around. READ from the enchantment JSONs unless marked.**

- **Infinity:** `minecraft:ammo_use` set to 0, matching `minecraft:arrow` only. INFERRED: tipped and spectral are still
  used up.
- **Multishot:** `projectile_count` +2 per level, `projectile_spread` +10. The extra projectiles take no ammunition
  (`useAmmo` with `i > 0`) and are intangible.
- **Piercing** (`projectile_piercing`), **Quick Charge** (`crossbow_charge_time` -0.25 per level), **Flame**
  (`projectile_spawned`, ignite), **Power** (`damage`), **Punch** (`knockback`). None of these changes ammunition use.
- **Creative:** a free arrow, and none taken (above).
- **Picking an arrow back up:** an intangible copy cannot be picked up (INFERRED from the component's name). Ours sets
  `DISALLOWED` on a paid shot.
- **Dispensers:** `DispenseItemBehavior` names `ARROW`, `TIPPED_ARROW` and `SPECTRAL_ARROW`.
- **Loot:** arrows appear in 23 vanilla loot tables, among them skeleton, stray, bogged, parched, piglin bartering and
  the fletcher's gift.
- **Tipped effects and spectral glowing:** UNVERIFIED. `TippedArrowItem` and `SpectralArrow` were not read.
- **Our own enchants** reach the store too: Expanded Quiver (`requires: quiver`) and Deft Hands (`requires: reload`)
  (`crossbow.yml`'s comment, READ).

## R7. NUGGETS, AND THE SLINGSHOT'S RECIPE

**(a) All three nuggets exist on 26.3. READ.** `net.minecraft.world.item.Items` has `COPPER_NUGGET`, `IRON_NUGGET` and
`GOLD_NUGGET` (CC re-read the three fields). `org.bukkit.Material` has all three, and `Tag.ITEMS_METAL_NUGGETS`
exists. Each is registered as a plain item. INFERRED: no food, no consumable, no throw.

**(b) What claims them in vanilla. READ, the server jar's JSON.**

- **Tags:** each is in exactly one item tag, `minecraft:metal_nuggets` (`["minecraft:copper_nugget",
  "minecraft:iron_nugget", "minecraft:gold_nugget"]`, CC re-read). Its only user is `name_tag.json`: shaped, pattern
  `["X", "#"]`, `X` = `#minecraft:metal_nuggets`, `#` = paper.
- **Recipes naming a nugget.** CC re-ran this as a plain search of the 1,763 recipe files for "nugget"; it returned
  these 23:
  - **Copper:** `copper_chain`, `copper_ingot_from_nuggets`, `copper_lantern`, `copper_torch`, and its own
    `copper_nugget`, `_from_smelting`, `_from_blasting`.
  - **Iron:** `iron_chain`, `iron_ingot_from_nuggets`, `lantern`, `soul_lantern`, and its own three.
  - **Gold:** `firework_star`, `glistering_melon_slice`, `golden_carrot`, `golden_dandelion`,
    `gold_ingot_from_nuggets`, and its own three.
  - **All three:** `name_tag`.
- **Loot:** iron nuggets are in 5 chest tables and piglin bartering; gold nuggets in 15 tables, among them the
  zombified piglin's drop and nether gold ore.
- **A right-click use: none found.**
  - The agent searched the server's classes for the bytes `GOLD_NUGGET`, `IRON_NUGGET`, `COPPER_NUGGET` and
    `METAL_NUGGETS`, with `Items.class` as the positive control.
  - The only gameplay class that names any of them is `PiglinAi`, for the gold nugget, in `pickUpItem` and
    `wantsToPickup`. INFERRED: piglins pick up a dropped gold nugget.
  - Bartering takes the gold ingot only (`BARTERING_ITEM = Items.GOLD_INGOT`), and `piglin_loved.json` does not list
    the nugget.
- **Inside our plugin, READ:**
  - `CritModifierItems.CHANCE_MATERIAL = Material.GOLD_NUGGET`, a dev fixture. A throw keyed on the material alone
    would catch it, which is the spectral-arrow trap of R6 in another item.
  - `living_lantern.yml`'s recipe uses `iron_nugget`.
  - `fragment_ward.yml` uses `icon: iron_nugget`.

**(c) The Slingshot's 2x2 grid, `[empty, string] / [stick, leather]` and its mirror: NO CLASH FOUND.**

- **The instrument.** The repo's tag-aware instrument is `scripts/JarFacts.java`, kind `recipeuse`: every recipe that
  names an item or any tag holding it, nested tags followed. It answers *"who uses X"*. The agent ran it on the server
  jar for all nine items, and every one read SAME. **It cannot say whether a grid matches a recipe.** So the agent
  wrote a grid checker in the scratchpad, which is not committed: it follows nested tags, trims shaped patterns, tries
  the mirror, and checks three-ingredient shapeless recipes.
- **Its positive controls all matched:** `carrot_on_a_stick` (shaped, through the mirror), `fermented_spider_eye`
  (shapeless) and `mushroom_stew` (shapeless, through `#mushrooms`).
- **Its result, against the server jar's 827 shaped and 375 shapeless recipes:**
  - No shaped match in either orientation.
  - No shapeless match.
  - No vanilla 2x2 pattern has exactly one blank, out of 83 2x2 patterns.
  - String and stick are in no item tag. Leather is in `ignored_by_piglin_babies` and `repairs_leather_armor` only.
- **Special recipe types** (dye, repair, banner, firework, transmute and others): INFERRED from their schemas that
  none accepts this grid. Not executed one by one.
- **Our own recipes:** every recipe under `content/recipes/` is three wide or three tall, and none uses leather. Only
  `boltor.yml` and `breacher.yml` use string. `RecipeRegistrar` is the one place we add recipes.
- **This is an agent's reading with CC's spot-checks, not a committed instrument.** A `recipeclash`-style kind in
  `JarFacts.java` would make it re-runnable. It is not built here.
- **2026-12-06, the seat's F18 (a): BUILT, as `scripts/RecipeClash.java`** (a standalone tool beside `JarFacts`, not one
  of its kinds: `JarFacts` compares an OLD jar with a NEW one, and a grid check has one jar). Its three controls are the
  agent's (`carrot_on_a_stick` laid out mirrored, `fermented_spider_eye`, `mushroom_stew` through `#minecraft:mushrooms`);
  any control that misses prints `BLIND` and exits 3 with no verdict. It also reads our `content/recipes/*.yml`.
  **Its reading on the 26.3 server jar (`run/versions/26.3/paper-26.3.jar`):** 827 shaped and 375 shapeless vanilla
  recipes, 236 item tags, 9 content recipes; all three controls `MATCH`; the Slingshot's grid `" T" / "SL"` and its
  mirror `"T " / "LS"` each `NO CLASH`, exit 0. The other recipe types are counted and NOT checked (dye, the special
  crafting types, transmute, imbue, smithing, cooking, stonecutting, brewing), as before. Positive cases: a torch grid
  reads `CLASH: [minecraft:torch]` and the Boltor's grid `CLASH: [ours:boltor]`, exit 1. Both guards were watched fail:
  with the mirror removed the carrot control MISSES, and with tags unfollowed the stew control MISSES; each printed
  `BLIND` and exited 3.

## R8. THE TEN WEAPONS

READ, `paper/src/main/resources/content/weapons/<id>.yml` at `24486e51`. "Input" is what he presses; "store" is
`quiver_size` / `reload_ticks`; "interval" is the binding's `cooldown_ticks`.

| id | material | how it fires today | store | interval | draw | beyond a plain shot | gates that hold it |
|---|---|---|---|---|---|---|---|
| `bow` | bow | vanilla draw and release; `shot` trigger (`type: vanilla`) | 8 / 60 | none (the draw) | vanilla's, 20 ticks; damage 14 x force | vanilla's arrow; our wear; a vanilla bow converts on arrival; `ammo: arrow` | GATE-vanilla-bows (+ .yml) |
| `short_bow` | bow | right-click, instant; our projectile, `body: arrow` | 8 / 60 | 12 | none (right-click cancels the draw) | speed 3.0, gravity 0.05, lifetime 120, knockback 0.1 | GATE-legacy-a |
| `withered_shortbow` | bow | right-click, instant; our projectile, `body: arrow` | 8 / 60 | 16 | none | element wither (applies our Wither), speed 3.0, gravity 0.05, lifetime 120, knockback 0.1 | GATE-withered-shortbow (+ .yml) |
| `dragons_plume` | bow | vanilla draw read by `PlumeDraw`; release fires `draw` (20+ ticks) or `tap1`/`tap2`/`tap3` | 25 / 60 | taps 8 each (PROPOSED, NOT RULED); `draw` none | real draw, vanilla gate (off-hand arrow, R5) | 1/3/5-arrow charge steps; homing; `body: arrow`; trail; four release sounds; charge-tick sound; literal tap damage 9/17/26 | GATE-plume-draw, GATE-plume-release, GATE-plume-trail, GATE-plume-vanilla-body, GATE-release-sounds |
| `crossbow` | crossbow | vanilla charge (25 ticks), load and shoot; `shot` trigger | none | vanilla's cycle | vanilla charge | damage 37 x force (force 1); our wear; converts on arrival; his own arrows | GATE-vanilla-bows (+ .yml) |
| `revenant_repeater` | crossbow | right-click, our projectile, 1 soul per shot | none (souls) | 16 | none | particle-only homing wisp (lerp 0.45, radius 6), speed 1.25, gravity 0, lifetime 26, knockback 0.1, `soul_harvesting: 1`, cast and impact visuals | GATE-revenant-repeater (+ .yml) |
| `breacher` | crossbow | right-click, 4 cobblestone chunks | 2 / 60, `ammo: cobblestone` | 20 | none | spread 4 at 3 degrees, rotated 90; literal 40 damage; speed 3.0, gravity 0, lifetime 6; knockback 0.1; trail and visuals | GATE-breacher, GATE-breacher-rework (+ .yml each) |
| `boltor` | crossbow | right-click, a ray | 8 / 60 | 16 (RULED) | none | `type: ray`, range 96 (RULED), beam `boltor_beam`, cast visual; damage 19 (RULED) | GATE-boltor, GATE-boltor-recipe (+ .yml) |
| `locust` | crossbow | right-click, a ray | 12 / 60 | 12 | none | `type: ray`, range 96, beam `locust_beam`; element nature | GATE-locust |
| `dragons_breath` | crossbow | right-click, 7 arrows at once | 5 / 40 | 32 | none | spread 7 at 3 degrees; literal 9 fire damage each; speed 2.5, gravity 0.05, lifetime 120, `body: arrow`; trail; knockback 0.1 | GATE-dragons-breath |

The gate column names each weapon's own gate files. Other gates also mention these ids: the instrument was `git grep
-l -w <id> -- docs/gates`, and for `bow` and `crossbow` it also matches the plain English words, so those lists are
not counts.

## WHAT THE SEAT MUST CHOOSE

Every fork a read leaves open. Each option is one plain sentence. **Nothing here is decided.**

**F1. A bow's per-weapon draw time (R1).**
- (a) Our server prices the shot from the hold and a per-weapon pack model moves the pull frames; his arm and zoom stay on 20 ticks.
- (b) Every bow keeps vanilla's 20-tick draw, and bows differ only in stats.
- (c) Fake the use state with packets so the arm and zoom follow; this is a PacketEvents feature and a FULL PR.

**F2. Who fires a bow's arrow (R2, R3).**
- (a) Vanilla's arrow, through `shot`, as `bow.yml` does; our cast-side keys (speed, homing, trail, spread) cannot apply.
- (b) Our projectile, fired at release from the hold length, with vanilla's release cleared, as the Plume does.

**F3. The bow's ammunition gate (R3).**
- (a) Keep the bow material, and rely on the Nexus mirror (an arrow stack) or a real arrow on him to let the draw start.
- (b) Make bows a non-bow item with `consumable` and the BOW animation: no arrow needed, but no zoom and no `minecraft:bow` identity.
- (c) Force the draw with the experimental `startUsingItem`, which its own javadoc says fails while right-click is held.

**F4. How a partial draw is priced (R2).**
- (a) Damage scales with vanilla's force curve, continuously.
- (b) Damage keeps authored bands, like the Plume's 9 / 17 / 26.
- (c) Damage and arrow speed both follow the force curve, as vanilla's own arrow does.

**F5. The Plume's extras under "identical in function" (R2, R8).**
- (a) Its 1/3/5 charge, homing and trail become abilities any bow may author.
- (b) They stay unique to the Plume.
- (c) They are dropped.

**F6. The Short Bow and the Withered Shortbow (R8; Ben ruled they become real draw bows).**
- (a) They take F2's answer like every bow, and their instant right-click, 12- and 16-tick cooldowns go.
- (b) Their speed, gravity and knockback values carry over as stats, if F2 is (b).

**F7. The crossbow's look on a right-click (R4).**
- (a) Keep the crossbow material with its use cancelled: no charged model, and his client may start a brief charge pull when he carries arrows.
- (b) Put a `consumable` or other component on it so the client never predicts a charge (unread; needs its own read).

**F8. The vanilla Crossbow (`crossbow.yml`, R4).**
- (a) It becomes a magazine weapon like the others, one shot per right-click.
- (b) It keeps vanilla's charge-load-shoot cycle as the one exception.

**F9. Weapons with no store or another ammunition (R8).**
- (a) The Revenant Repeater stays soul-fed and outside the magazine type.
- (b) It gains a magazine.
- (c) The Breacher keeps `ammo: cobblestone`, against Ben's "reloaded via real arrows".
- (d) The Breacher reloads from arrows like every other crossbow.

**F10. When a reload takes the arrows (R5, ruling 3).**
- (a) At the start, as today, so an interrupted reload costs them.
- (b) At maturity.

**F11. Which arrows load a store (R5, R6).**
- (a) Plain arrows only, as today.
- (b) Tipped and spectral arrows also load, and the seat decides what their effects do.

**F12. Quiver and magazine in the data (R5).**
- (a) One store mechanism with two names on the tooltip, reusing the `quiver_*` keys.
- (b) Two mechanisms with their own keys, which is a saved-data change and a FULL PR.

**F13. The Slingshot's item (R3, R7).**
- (a) A non-bow material with `consumable` (BOW animation, a long `consume_seconds`, silent, no particles), its look from our pack.
- (b) A bow material, which needs an arrow on him to draw.
- (c) Ben's fallback: fires every 0.6 s like the Boltor, with no wind-up.

**F14. The Slingshot's release (R3).**
- (a) It fires on release at 12 ticks or more held, and nothing below 12 (Ben's "no shot at all").
- (b) It fires automatically the moment 12 ticks are reached.

**F15. The Slingshot's ammunition order and its "function changes" (R7).**
- (a) A fixed order across copper, iron and gold nuggets.
- (b) The nugget in a chosen slot (the off hand) decides.
- The per-nugget behaviour is Ben's to name and is not read here.

**F16. How a nugget is recognised as ammunition (R7).**
- (a) By material, which also catches the gold-nugget dev fixture (`CritModifierItems`).
- (b) By material, excluding any item that carries one of our keys, as `QuiverAmmo` excludes gear.

**F17. Vanilla enchantments on a Ranger weapon (R6).**
- (a) Infinity, Multishot and the others stay as they are today (converted weapons drop vanilla enchantments on arrival).
- (b) The seat names which, if any, may touch our stores.

**F18. The recipe-clash instrument (R7).**
- (a) The scratch grid checker becomes a `JarFacts` kind, so the clash result is re-runnable.
- (b) The agent's reading stands as recorded.

## STEP 2 (2026-12-05): BEN'S WORDS, AND WHAT BECAME DEAD (T9)

**Ben's words, relayed by the seat, verbatim:**

> On per-bow draw times with the arm and zoom left on 20 ticks (F1 a) or every bow at 20 ticks (F1 b): "1. We'll see if i
> like A"

> On the Revenant Repeater, asked "keep it soul-fed as the one exception, or give it a magazine like the rest?": "2. Yes"

The seat reads this as *stays soul-fed*. The question was the seat's own two-part wording, Ben has been told the reading,
and he may reverse it. Built soul-fed (`ranger_exception: soul_fed`).

> On the Breacher: "3. Keep cobblestone"

**T9: what the stack made dead, with its remaining callers. Nothing is removed.** Every item below is either still
called by shipped code or is a writer whose lines a frozen gate cites, and T9 says to leave it and say so.

| what | remaining callers (READ at the stack's tip, `git grep` over `paper/src/main` and `core/src/main`) | why it stays |
|---|---|---|
| the `shot` trigger: `WeaponDefinition.SHOT_TRIGGER`, `validateShot`, `vanillaShotTrigger()`, `CastSpec.Vanilla`, `AbilitySchema`'s `vanilla` cast | no shipped content binds it since PR F; code: `VanillaShots` (3 sites), `WeaponDefinition`, `CastExecutor` (2 arms), `WeaponLoreLines`, `ContentValidator`, `AbilitySchema` | still called; and `GATE-vanilla-bows.md`'s R0 cites `CastSpec$Vanilla.class` `Vanilla` and `bow.yml`'s `type: vanilla` |
| `VanillaShots.onShot`, `land`, `stamped`, `cancelsVanillaWear`, `mintedWeapon` (the vanilla-shot path) | `RpgListeners.onVanillaShot`, `onVanillaShotHit`, `onVanillaShotWeaponWear`, `onEnvironmentalDamage`; reach only a weapon that binds `shot`, which none now does | a frozen gate's cited writer: `GATE-vanilla-bows.md` reads `VANILLASHOT` and `CROSSBOWCHARGE` (`VanillaShots.class`) |
| the give-back of his own arrow (`VanillaShot.of`'s refund, the `PLAIN_ARROW` row of R5's table) | inside `VanillaShots.onShot` (above) | the same cited writer; and a draw-managed bow never reaches it, because the release is cleared before vanilla's `draw()` |
| `dragons_plume_cast_tap1/2/3.yml` (the three tap release sounds) | none: no binding names them since PR C | `GATE-release-sounds.md` (READ, frozen) names them |

**Still live, not dead:** `VanillaShots.crossbowLoadCancelled` (`RpgListeners.onWeaponCrossbowLoad`: now cancels every
minted crossbow's load, since all six bind `right_click`); `VanillaShots.restoreTakenNexus` and `RpgListeners.onMirrorShot`
(a plain, unminted vanilla bow that takes the Nexus mirror); `PlumeDraw.suppressManagedBowShot` (the loud guard, now every
bow's); `PlumeNotice.noArrow` (a draw vanilla refused for want of an arrow, F3's STOP).
