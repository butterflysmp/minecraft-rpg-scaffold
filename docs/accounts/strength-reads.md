# READS FOR STRENGTH, THE JUMP ATTACK AND FRACTURE

**Status:** written 2026-12-08 on the `str/*` stack, from the seat's brief of the same day. Nothing here was read on a
running server. Each entry is marked **READ** (the jar and the method named), **INFERRED** or **UNVERIFIED**. Every
server read is of `run/versions/26.3/paper-26.3.jar`, whose manifest reads `Implementation-Version: 26.3-273-f9a9898`
and `Specification-Version: 26.3.build.273-stable`, the build `pom.xml` pins (`paper.version 26.3.build.273-stable`).
The tool is `javap -c -p` from `C:\Users\Neb91\.jdks\openjdk-26.0.1\bin`.

Each PR adds the reads it uses: `str/a-strength` the first two sections, `str/b-jump-attack` the rest.

## ST1: HOW MANA ARRIVES, AND WHAT STRENGTH MIRRORS

**READ (our code), `core/.../combat/ManaArrival.java` and `paper/.../health/HealthArrivals.java`.** Mana arrives in
two causes, `JOIN` and `RESPAWN` (`HealthArrival.Cause`). `HealthArrivals.begin` opens a window at the register and, at
a respawn, clears his saved mana; the first reconcile pass that has his profile, accessories and build behind it writes
`ManaArrival.resolve(target, max, registered, now)`: his SAVED mana at a join (or full when none is saved), FULL at a
respawn, plus the window's net change, clamped to 0..max. One `MANA ARRIVAL` line is logged per restore.

**What Strength mirrors:** the two causes, and the respawn's target, FULL. **What it does not:** a saved target, the
window and its net, the line. Strength is never saved (the seat's assumption, OPEN FOR BEN: "he starts full at login,
and it is not saved"), so there is nothing to restore and nothing for a window to carry. Full is written by DROPPING his
Strength entry (`ResourcePool.clear(owner, "strength")`), because the pool reads an absent Strength as its max
(`ResourcePool.absentValue`; only souls start empty). `StrengthStamps.onArrival` does it in `RpgListeners.onJoin` and
`onPlayerRespawn`.

**READ (our code): the pool outlives a death.** `RpgListeners.onQuit` calls `resources.clear(playerId)` and nothing on
the death or respawn path clears the pool, so without the respawn drop he would respawn with the Strength he died with.
At a join the quit has already dropped it; the drop at join says so rather than relying on it.

## ST3: ONE CLICK IS ONE SWING EVENT

**READ, `ServerGamePacketListenerImpl.handlePunch` (26.3):** it returns at offset 22 if `ServerPlayer.isImmobile()`;
otherwise it fires its left-click `PlayerInteractEvent`, then constructs `PlayerArmSwingEvent(player, HAND)` at offset
289 and calls it (offset 307); if it was cancelled it returns (313); otherwise it calls `ServerPlayer.swing` (339) and
`resetAttackStrengthTicker` (347). **One punch packet raises one `PlayerArmSwingEvent`.** The attack on an entity is a
separate packet and a separate path (`Player.attack`, below), so it raises no second swing event.

**Cited, not re-read here:** that the client sends ONE punch per press (an attack, a block's first hit, or a miss in
air) and one per tick while a held button mines a block. Source: `WeaponLeftClickListener`'s javadoc and
`docs/accounts/reads-26.3.md` S1 (`Minecraft.startAttack`, `Minecraft.continueAttack`).

**So the stamp's seam is `WeaponLeftClickListener.onSwing`**, which that event and the selftest's `swing` verb both
reach. A swing at a block stamps, once per tick while mining (CC'S CALL; the alternative is in the report).

**INFERRED: a driven `attack` does not stamp.** `Player#attack` raises no `PlayerArmSwingEvent` (the gate rules:
"`Player#attack` skips ... the arm-swing packet"). A cast it lands still restarts the wait, because the spend writes the
pool at that tick (`ResourcePool.tryConsume`; `StrengthRegenTest.aSpendRestartsTheWaitAsAStampDoes`).

## JA2: VANILLA'S CRITICAL VERDICT, AND WHERE IT REACHES US

**READ, `net.minecraft.world.entity.player.Player.attack`:** the hit is critical when all three hold, in this order:
`getAttackStrengthScale(0.5f)` (offset 91) is above `0.9f` (165); `canCriticalAttack(target)` (232); and the world's
Paper setting `disablePlayerCrits` (263) is off. On a crit it calls `DamageSource.critical()` (283) and multiplies the
damage by `1.5f` (290).

**READ, `Player.canCriticalAttack(Entity)`:** `fallDistance > 0` (offset 1), not `onGround()` (10), not
`onClimbable()` (17), not `isInWater()` (24), not `isMobilityRestricted()` (31), not `isPassenger()` (38), the target
`instanceof LivingEntity` (45), and not `isSprinting()` (52). **A falling, non-sprinting, fully charged hit.**

**READ, `org.bukkit.craftbukkit.event.CraftEventFactory`:** the damage event's construction reads
`DamageSource.isCritical()` (offsets 291 and 796) and passes it as the last argument of
`EntityDamageByEntityEvent.<init>(Entity, Entity, DamageCause, DamageSource, Map, Map, boolean)`.
**READ, paper-api 26.3.build.273-stable:** `EntityDamageByEntityEvent` declares `public boolean isCritical()`.

**So the verdict reaches us as one boolean, at the event where our melee hit is priced** (`RpgListeners.onPlayerMeleeAttack`).
JA2 uses `event.isCritical()` and re-derives nothing. No NMS.

**JA4, the vanilla ×1.5 lands on nothing of ours. INFERRED from our code:** it multiplies vanilla's damage, and
`onPlayerMeleeAttack` replaces vanilla's damage with the token before our payload lands. The token's own tests hold that.

## FR3: KNOCKBACK V, OUR EFFECT, AND WHY THE SEAT MUST RULE (A STOP)

**READ, `data/minecraft/enchantment/knockback.json` in the server jar:** effect `minecraft:knockback`, type
`minecraft:add`, `linear` with base `1.0` and `per_level_above_first` `1.0`; `max_level` `2`. **So level V (above
vanilla's maximum, reachable only by command) adds `5.0`.**

**READ, `Player.attack`:** the extra knockback is `getKnockback(target, source)`, plus `0.5` when sprinting, applied
through `causeExtraKnockback`. `getKnockback` is the `ATTACK_KNOCKBACK` attribute modified by the enchantment
(`EnchantmentHelper.modifyKnockback`), divided by `2`. **So Knockback V gives an extra strength of `5.0 / 2 = 2.5`.**
**UNVERIFIED: the player's own `ATTACK_KNOCKBACK` base**, which is not read here. The `2.5` assumes it is `0`; any
base adds half of itself.

**READ, `LivingEntity.knockback(double, double, double, ...)`:** the strength is scaled by `1 − knockback resistance`;
the new velocity is `(old.x/2 − n.x·s, onGround ? min(0.4, old.y/2 + s) : old.y, old.z/2 − n.z·s)`, with `n` the
normalised direction.

**READ, `LivingEntity.dealDefaultKnockback`:** every hurt applies a base push of `0.4` (`ldc2_w 0.4000000059604645d`).
**READ of our code:** `onCombatKnockback` lets an `ENTITY_ATTACK` push through when `meleeHits.landedThisTick`, so
**vanilla's base push already lands on our melee hits, Fracture's included.**

**READ of our code, THE CONTRADICTION:** `CastExecutor.landBasicMelee` detonates at `target.state().position()`. The
Knockback arm in `EffectApplier` takes its direction as `position − origin`, which is zero there. `BukkitCombatant.applyKnockback`
normalises and adds only when `lengthSquared() > 0`. **A knockback effect on a melee hit therefore throws nothing.**
**EXECUTED:** `MeleeKnockbackDirectionTest.aMeleeKnockbackGetsAZeroDirection`: the arm runs with strength `2.5` and
direction `(0, 0, 0)`; control, the hit landed (`1000 → 956`).

**So FR3 ("a knockback ... direction: the existing effect's") cannot be built as written.** By the brief's STOP rule
the seat rules it, not CC. `bone_club.yml` authors no knockback, and its description drops "and it hurls the target
back" (CC'S CALL, so the tooltip does not promise a push it does not give). Two ways the seat might rule, neither built:
(a) give `landBasicMelee` the attacker as the origin, which changes the meaning of every knockback it lands (none
ships today: `git grep -l "type: knockback"` over the shipped content lists eight `class: ranger` weapons and three
abilities, `ember_step` and `sunder` (`type: dash`) and `void_slash` (`type: melee` with no `weapon_damage`, so not
vanilla-driven and never landed by `landBasicMelee`)); or (b) a separate push away from the attacker for Fracture
alone.

## A SUSPICION WITHDRAWN: THE VANILLA-SHOT PATH

`CastExecutor.landVanillaShot` also detonates at the victim's own position, so a knockback in a `shot` trigger would
receive a zero direction too. **No shipped weapon binds a `shot` trigger** (a grep of `^  shot:` across the shipped
weapons matched nothing; control: the same form, `^  draw:`, matched 5 files). The bows' `knockback 0.1` is on their
`draw` trigger, a projectile of ours that detonates at its own position. **Latent, not live.** Recorded here so the
first weapon that binds `shot` with a knockback reads it.

## K1: FR3 RULED (THE SEAT, 2026-12-09), AND WHAT CHANGED

**Ruled:** neither (a) nor (b) above, but K1: only the knockback of a hit landed by `landBasicMelee` changes direction,
to the LEVEL line from the attacker's feet to the victim's feet; when they coincide on the level (a squared level distance
under `1.0E-5`, vanilla's own threshold in `LivingEntity.knockback`, CC'S CALL), the attacker's facing on the level;
never zero (`MeleeKnockback.LAST_RESORT`, +Z, reached by no production aim). The detonation still happens at the
victim's position, so the visual, the damage and every other effect are unchanged, and every other knockback keeps
position minus origin. `landVanillaShot`'s latent zero (above) is untouched.

**EXECUTED:** `MeleeKnockbackDirectionTest`, rewritten 2026-12-09: the FR3 evidence test above,
`aMeleeKnockbackGetsAZeroDirection`, is now `aMeleeKnockbackPushesFromTheAttackersFeetToTheVictimsOnTheLevel`
(`(0.6, 0, 0.8)`, the visual still at the victim), with the coincident case, the last resort, and a projectile's
knockback as the control (position minus the impact point, with its downward part).

## K2: THE THROW'S STRENGTH, READ AGAINST VANILLA'S KNOCKBACK V

Read 2026-12-09, the same jar and tool as above.

**READ: a player's base `ATTACK_KNOCKBACK` is `0.0`. FR3's UNVERIFIED is closed.** `Player.createAttributes` does not
add it; `LivingEntity.createLivingAttributes` adds `Attributes.ATTACK_KNOCKBACK` with no value (offsets 111 and 114,
`AttributeSupplier$Builder.add(Holder)`), so it takes the attribute's default, and `Attributes` registers
`attack_knockback` as `RangedAttribute("attribute.name.attack_knockback", 0.0, 0.0, 5.0)` (offsets 102 to 115). Our code
sets none: `git grep -i attack_knockback` over `*.java` and `*.yml` matched nothing (control, `ATTACK_DAMAGE`: 30 files).
**So Knockback V's extra is `(0.0 + 5.0) / 2 = 2.5`.**

**READ: `Player.causeExtraKnockback` passes its strength to `LivingEntity.knockback` unchanged** (offset 21, `fload_2`).
The two halvings are `getKnockback`'s `/ 2` (offset 43) and `knockback`'s `old / 2`; there is no third. **READ:
`LivingEntity.knockback` scales the strength by `1 - KNOCKBACK_RESISTANCE` first** (offsets 0 to 11).

**READ: THE ORDER. Vanilla's base push lands first, then ours, then the body's first move.**
- Ours: `BukkitCombatant.applyKnockback` runs in `PaperScheduler.onEntity`, which is `entity.getScheduler().run`;
  `FoliaEntityScheduler.run` is `runDelayed(..., 1L)` (offset 4). `EntityScheduler.schedule` files the task at
  `tickCount + max(1, delay)` (offsets 47 to 55); `executeTick` increments `tickCount` and runs that tick's list
  (offsets 42 to 102). **So our push runs at the victim's NEXT `executeTick`, not inside the damage event.**
- `MinecraftServer.tickChildren` calls every `EntityScheduler.executeTick` (offset 81) BEFORE `ServerLevel.tick`
  (offset 431), where bodies `travel`.
- The attack: `ServerGamePacketListenerImpl.handleInteract` calls `PacketUtils.ensureRunningOnSameThread`, which
  hands the packet to `MinecraftServer.packetProcessor()` (`scheduleIfPossible`). That queue is drained by
  `runAllTasksAtTickStart` (offsets 59 and 79) and `pollTask` (offset 4), both outside `tickServer`. Inside the attack,
  `dealDefaultKnockback` (in `hurtServer`, offset 456) pushes `0.4000000059604645` away from the attacker's position.
- **INFERRED, not read:** that nothing else writes the victim's velocity between that push and the next
  `executeTick`. What is read is that no packet is handled inside the level tick, not every other writer.

**The target, from these reads, from rest, on the ground, no resistance, the attacker facing the victim:** vanilla's
Knockback V hit leaves `0.4` (base), then `0.4 / 2 + 2.5 = 2.7` (the extra), lift `min(0.4, 0.4 / 2 + 2.5) = 0.4`
(INFERRED: the body is still `onGround`, which only `move` updates). **The seat's 2.700 is right.** Our push adds and
does not halve, so Fracture leaves `0.4 + s`; **`s = 2.3`**, lift `0.4` (ours adds none). **EXECUTED,
`FractureThrowTest.fracturesThrowLeavesTheLevelSpeedOfVanillasKnockbackFive`, on the shipped `bone_club.yml`: vanilla
`2.700000002980232`, Fracture `2.700000005960464`; lift `0.4` both.** In the order NOT read (ours first), the same 2.3
would leave `1.550000005960464` (`theStrengthIsAuthoredForTheOrderRead`).

**READ, AND OPEN FOR BEN: our push does not read knockback resistance.** `KnockbackPush.added` (the sum moved out of
`applyKnockback` unchanged) adds direction × strength to the velocity and nothing else. **Fracture throws a resistant mob
as far as any other**, less only the part of vanilla's base push that the resistance takes. EXECUTED at resistance 0.5
(`ourPushIgnoresKnockbackResistance`): vanilla's Knockback V `1.350000001490116`, Fracture `2.500000002980232`.

## K4: A NoAI MOB DOES NOT MOVE UNDER A VELOCITY, AND THE THROW'S TRAVEL (READ, 2026-12-09)

All READ by javap on `run/versions/26.3/paper-26.3.jar` (manifest `26.3-273-f9a9898`) unless marked.

- **NoAI stops the move, not the velocity.** `LivingEntity.aiStep` calls `travel` only when `canSimulateMovement()` and
  `isEffectiveAi()` are both true, and `Mob.isEffectiveAi` returns false when the mob is NoAI. Every `Entity.move` call
  in `LivingEntity` (7) lies inside a `travel*` method; `Mob` and the zombie's class chain contain none. **So a NoAI
  zombie keeps a velocity we set and never travels by it.** GATE-strength's thrown bodies (j2, j3a, j4) therefore keep
  their AI, with `attack_damage` 0 and `movement_speed` 0 (the pad rule).
- **The zombie's knockback resistance is 0:** `Attributes` registers `knockback_resistance` with default `0.0`; the
  zombie's `createAttributes` chain (`Zombie` → `Monster.createMonsterAttributes` → `Mob.createMobAttributes` →
  `LivingEntity.createLivingAttributes`) sets no value for it; `Zombie.handleAttributes` adds a random bonus, called from
  two places only: `finalizeSpawn`, which an NBT summon skips (`SummonCommand`, offsets 121 to 166: `finalizeSpawn` is
  called only when the NBT argument is absent), and `lambda$new$1`, which passes `EntitySpawnReason.CONVERSION` (a
  zombie made by converting another mob; the pad has no water to drown one).
- **The travel.** `travelInAir`: the level velocity is multiplied by `blockFriction × 0.91` on a tick that began on the
  ground and `0.91` in the air, the vertical by `(v − gravity) × 0.98`, after the move. Block friction defaults to
  `0.6f` (`BlockBehaviour$Properties.<init>`, offset 35; stone sets none); `gravity` defaults to `0.08`; the
  `friction_modifier` and `air_drag_modifier` default to `1.0`, which leaves those constants as they are.
- **Collision is swept:** `Entity.collide` builds its collider list over `getBoundingBox().expandTowards(move)`.
- **NOT READ: where the DRIVEN attack's push lands against the body's first move.** The selftest's `attack` runs inside
  his `EntityScheduler.executeTick`; `MinecraftServer` snapshots every scheduler (`getAllSchedulers`) and runs them in
  turn, so our push (`runDelayed(..., 1)` on the zombie's scheduler) runs in this tick's pass or the next, depending on
  whether the zombie's scheduler was in the snapshot and after his. `GateStrengthNumbersTest.throwModel` carries both
  orders: SG2's Δx at 22 ticks **13.459** (ours first) or **18.780** (one move on vanilla's push first); SG3 (a)'s
  **1.994**. The gate binds only "SG2's farther", which holds under both.

## T1: THE LIFT'S FALL, AND WHY 5 TICKS MISSES THE MARGIN (READ, 2026-12-09; A STOP)

READ by javap on `run/versions/26.3/paper-26.3.jar` (manifest `26.3-273-f9a9898`), and where marked CLIENT, on Ben's
`.minecraft/versions/26.3/26.3.jar`. EXECUTED where marked.

- **The server ignores his movement until he acknowledges the teleport.** `ServerGamePacketListenerImpl.internalTeleport`
  sets `awaitingPositionFromClient` (offset 165) and sends `ClientboundPlayerPositionPacket`. `handleMovePlayer` calls
  `updateAwaitingTeleport` (offset 155), which returns true while `awaitingPositionFromClient` is set; then only the
  packet's rotation is taken (`absSnapRotationTo`, 173) and its position, `onGround` and fall are dropped.
  `handleAcceptTeleportPacket` clears it (154) and calls `handlePlayerPositionChange` with the acknowledgement's own
  position and `onGround` **false** (offsets 157 to 180). That position is where the server already put him, so the
  move is zero and the fall is unchanged: **after the acknowledgement he reads `onGround=false`, `fall=0.000`.**
- **The fall grows only from a move down.** `handlePlayerPositionChange` calls `ServerPlayer.doCheckFallDamage` with the
  move (2193); `Entity.checkFallDamage` subtracts a negative `dy` from `fallDistance` (offsets 7 to 22). **So `fall` is
  above 0 from the first position packet after the acknowledgement that moved him down, and not before.**
- **The lift keeps his client's own vertical speed.** `TeleportCommand.getRelatives` adds `Relative.direction(xRel,
  yRel, zRel)` (offset 18): `~ ~2 ~` makes `DELTA_X`, `DELTA_Y` and `DELTA_Z` relative. `Entity.teleportTo(..., cause)`
  builds the `TeleportTransition` with `Vec3.ZERO` as its movement (offset 18), and the listener's
  `teleport(PositionMoveRotation, Set, cause)` passes that and the same relatives on when the event leaves the
  destination alone (offsets 186 to 196, 252 to 255). CLIENT: `ClientPacketListener.handleMovePlayer` applies it by
  `PositionMoveRotation.calculateAbsolute(of(player), change, relatives)`, whose delta is the current delta plus the
  packet's for a relative axis (`calculateDelta`, offsets 0 to 19); CLIENT `Entity.getKnownMovement` is
  `getDeltaMovement` for a player not carrying a rider. **So his vertical speed after the lift is what it was before
  it, plus 0.**
- **A grounded client carries −0.0784.** CLIENT: `Entity.move` calls `restituteMovementAfterCollisions` on a vertical
  collision; with the collision below and `−vy ≤ getEffectiveGravity()` it sets `vy` to `0` (offsets 102 to 140);
  `travelInAir` then sets `vy` to `(vy − gravity) × 0.98f` (the server jar's `travelInAir`, offsets 122 to 128 and 225).
  EXECUTED: `(0 − 0.08) × 0.9800000190734863 = −0.0784000015258789`.
- **The fall, EXECUTED** (`T1Fall`, scratch, gravity `0.08`, drag `(double) 0.98f`; each tick moves by the speed it
  starts with, then applies gravity and drag; he lands when the next move would cover the rest of the 2 blocks):

  | start speed | fall-tick 1 | 2 | 3 | 4 | 5 | 6 | lands on |
  |---|---|---|---|---|---|---|---|
  | −0.0784 (grounded, READ) | 0.078 | 0.234 | 0.464 | 0.768 | 1.145 | 1.593 | **tick 7** |
  | 0 (for comparison) | 0.000 | 0.078 | 0.234 | 0.464 | 0.768 | 1.145 | tick 8 |

- **In server ticks from the lift (tick 0), with no lag:** the acknowledgement and his first fall-tick's packet can both
  be handled before tick 1, so **the earliest tick at which `fall > 0` and `onGround=false` can read is 1**; his
  landing packet comes six client ticks later, so **the earliest tick at which he reads landed is 7**. NOT READ: his
  client's lag; each tick of it moves both figures one tick later.
- **THE MARGIN.** An attack at tick 5 is 4 ticks after the earliest falling tick and **2 ticks before the landing**,
  under the 3 the seat's T1 asks for. **STOPPED, not built:** the lifts in SG2, SG3 (b) and SG3 (c) still wait 2 ticks.
  With one tick of lag the figures are 3 and 3. The seat rules the number.

## U2: THE 3-BLOCK LIFT, EXECUTED, AND A STOP: HIS HEAD ENTERS A CELL NOTHING READS (2026-12-09)

The seat's amendment 3 ruled a lift of 3 blocks and a wait of 5. EXECUTED (`U2Lift`, scratch), with T1's READ: a carried
speed of −0.0784, gravity `0.08` and drag `(double) 0.98f`.

- **The landing:** a 3-block fall lands on **fall-tick 9**, which is not below 8.
- **The margins for an attack at tick 5:**
  - with no lag: 4 after the earliest falling tick (1) and 4 before the landing;
  - with one tick of client lag: 3 and 5.
- **The fall's price:** `floor((3.0 + 1.0E-6 − 3.0) × 1.0 × 1.0) = 0`, with the attributes READ in the gate. Each of the
  three falls is 0 and the sum is 0.

**THE STOP: the lift puts him partly above the air the pad builds.**
- READ, `SelfTestPadShape`: the pad builds AIR from dy 1 to dy `RIM_HEIGHT` 4 above its floor. `kindAt` returns null
  above dy 4, so the cell at dy 5 is not a pad cell. `SelfTestPreflight` reads only dy 0 and 1 from his feet.
- He stands at dy 1. Lifted 3, his feet are at dy 4.0, his eyes at dy 5.62 (eye height 1.62) and the top of his body
  at dy 5.8. **His eyes and head are in the dy 5 cell, which no step builds, clears or reads.**
- If the world holds a block there, the lift puts his head in it. That would be a SAFETY term (being inside a block)
  that nothing prices. NOT READ: what the dev world holds at the pad's y 205.
- U2 is not built. The lifts stay at 2 and the waits at 2.

**Figures for the seat's ruling** (EXECUTED; dy from the pad's floor, his feet start at dy 1):

| lift | lands on fall-tick | margins at tick 5, no lag | with 1 tick of lag | eyes at dy | top at dy |
|---|---|---|---|---|---|
| 2.0 | 7 | 4 / 2 | 3 / 3 | 4.62 | 4.80 |
| 2.2 | 8 | 4 / 3 | 3 / 4 | 4.82 | 5.00 |
| 2.38 | 8 | 4 / 3 | 3 / 4 | 5.00 | 5.18 |
| 3.0 | 9 | 4 / 4 | 3 / 5 | 5.62 | 5.80 |

## A4: THE 2.15 LIFT, RULED (THE SEAT'S AMENDMENT 4, 2026-12-09), EXECUTED, AND HIS BOX READ

**Ruled:** the lift is 2.15 blocks and the wait to the witness and attack is 5 ticks, in SG2, SG3 (b) and SG3 (c). The
U2 STOP above stands as recorded; the seat named the error as its own (the lift was ruled without the pad's height).

**READ, his box** (javap on `run/versions/26.3/paper-26.3.jar`, manifest `26.3-273-f9a9898`): `Avatar.<clinit>` sets
`STANDING_DIMENSIONS = EntityDimensions.scalable(0.6f, 1.8f).withEyeHeight(1.62f)` (offsets 21 to 48). `scalable`
multiplies it by the `scale` attribute, which `Attributes` registers as `RangedAttribute("attribute.name.scale", 1.0,
0.0625, 16.0)` (offsets 827 to 841). Our code writes `SCALE` only on mobs and summons (`MobBodyApplier`), never on him.
**INFERRED, not read on Ben:** that his own `scale` is the default; no step of the gate sets or reads it. U2's 1.62 and
1.8, used without a source there, are these.

**EXECUTED** (`Lift215`, scratch; then held in the repo by
`GateStrengthNumbersTest.theLiftsClock_landsOnFallTickEight_andTheAttackIsMidFall_onTheFilesLiftAndWait`, on the file's
own lift and wait), with T1's READ: a carried speed of `(0 − 0.08) × (double) 0.98f = −0.0784000015258789`, gravity
`0.08`, drag `(double) 0.98f`:

| fall-tick | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
|---|---|---|---|---|---|---|---|---|
| fallen | 0.0784 | 0.2336 | 0.4642 | 0.7685 | 1.1451 | 1.5926 | 2.1096 | 2.6946 |

- **The landing:** 2.1096 < 2.15 after 7, so the 8th move covers the rest: **fall-tick 8**, as the seat computed.
- **The margins for an attack at tick 5:** with no lag, **4** after the earliest falling tick (1) and **3** before the
  landing (8); with one tick of client lag, **3** and **4**.
- **His height at the lift** (dy from the pad's floor; his feet start at dy 1): feet **3.15**; eyes
  `1 + 2.15 + (double) 1.62f` = **4.770000004768372**; the top of his box `1 + 2.15 + (double) 1.8f` =
  **4.9499999523162845**, below the top face of the pad's highest air cell, dy `RIM_HEIGHT + 1` = 5.0. Held by
  `GateStrengthCommandTest.everyLift_keepsHisWholeBoxInsideThePadsAir`.
- **SAFETY:** `floor((2.15 + 1.0E-6 − 3.0) × 1.0 × 1.0) = −1` for each of the three falls, so each prices **0** and the
  sum is **0.000** (`GateStrengthNumbersTest.safety_theThreeFalls_eachPricedByTheFallFunction_sumZero`, parsing each lift
  from the file).
- **For comparison, from the same run:** a 2.3 lift also lands on fall-tick 8, and its box top, 5.099999952316284, is
  above 5.0 (the V2 mutation's figure).

## SG3A: WHAT AN IN-PLACE TP WRITES TO HIS onGround, AND WHAT NEXT WRITES IT TRUE (READ, 2026-12-10; NOT SOURCED)

**The question (the seat's brief of 2026-12-10, PART A).** SG3 (a) read `SELF … onGround=false fall=0.000` one tick after
its in-place `tp @s ~ ~ ~ -90 0`, where P0, 40 ticks after the last tp, read `onGround=true`. SOURCED meant: the method and
offsets on the teleport path that leave `onGround` false, AND a showing that nothing writes it true before his client's
next accepted movement packet.

**The instrument.** `javap -c -p` (`C:\Users\Neb91\.jdks\openjdk-26.0.1\bin\javap.exe`) on the classes of
`run/versions/26.3/paper-26.3.jar` (manifest `Implementation-Version: 26.3-273-f9a9898`, `Build-Number: 273`), extracted to
the scratchpad. Where marked CLIENT: Ben's `.minecraft/versions/26.3/26.3.jar`. Offsets are bytecode offsets in the named
method. Nothing here is remembered.

### THE HALF THAT IS SOURCED: THE FALSE AT THE PROBE ONE TICK AFTER THE TP

1. **The tp writes true.** `TeleportCommand.performTeleport`: 190 `teleportTo`; 233 `getDeltaMovement`, 242
   `setDeltaMovement` (his speed multiplied by (1, 0, 1): its y zeroed); 246 `iconst_1`, 247 `Entity.setOnGround(Z)`, for a
   `LivingEntity` that is not fall-flying.
2. **His client acknowledges and sends nothing else** (CLIENT): `ClientPacketListener.handleMovePlayer` (the
   `ClientboundPlayerPositionPacket` handler), 45 to 76, sends `ServerboundAcceptTeleportationPacket` only.
3. **The acknowledgement writes false.** `ServerGamePacketListenerImpl.handleAcceptTeleportPacket`: 154 clears
   `awaitingPositionFromClient`; 178 `iconst_0`, 179 `iconst_0`, 180 `handlePlayerPositionChange(DDDFFZZ)V`: its
   `onGround` argument is `false`. In `handlePlayerPositionChange` that argument is local 9: 1164 `ServerPlayer.move`;
   1171 `iload 9`, 1173 `putfield ServerPlayer.onGround`; 2163 `iload 9` … 2169 `setOnGroundWithMovement`. The early
   returns at 730, 909 and 1120 need a moved position or a cancelled jump; the jump branch (961 to 1078) is skipped when
   dy is 0.
4. **The one `doTick` between the tp and the probe writes nothing.** `Entity.move`: 641 reads the move's `y`, 644
   `Math.abs`, 648 `dcmpl` with 0, 657 `istore 10`; 661 `ifne 671` or 665 `isLocalInstanceAuthoritative`, 668 `ifeq 732`:
   on a move of zero y by an entity whose instance is not authoritative, the block that stores `verticalCollision` (690),
   `verticalCollisionBelow` (715) and calls `setOnGroundWithMovement` (729) is skipped. On the server a player is not
   authoritative: `Player.isClientAuthoritative` returns true, so `isLocalInstanceAuthoritative` is false there.

### THE HALF THAT IS NOT: "NOTHING WRITES IT TRUE BEFORE HIS NEXT MOVEMENT PACKET"

**Not shown, and the READ points the other way.** The server simulates his movement every tick:
`ServerGamePacketListenerImpl.tickPlayer` 50 calls `doTick`, then 83 `absSnapTo(firstGood)`; `ServerPlayer.doTick` 22 calls
`Player.tick`; `LivingEntity.tick` 178 calls `aiStep`; `aiStep` 616 to 632 calls `travel` when `canSimulateMovement` and
`isEffectiveAi` (`Player.getMoveSimulationType` is `AUTHORITATIVE_SIDE_AND_SERVER`, so `canSimulateMovement`'s case 3 is
true on the server; `Player.isEffectiveAi` is true there). `travel` reaches `travelInAir`, which applies gravity at 125 to
128 on the server, then `handleRelativeFrictionAndCalculateMovement` 30 calls `move`. **Once that move's y is non-zero**
(gravity on his zeroed speed, from the second `doTick` after the tp), `Entity.move` takes the block of step 4 and 729
stores `verticalCollisionBelow`: **true**, for a move into the floor. `Player.tick` 12 to 24 writes `setOnGround(false)`
only for a spectator or a passenger.

**INFERRED, not READ: that move's non-zero y.** No write of his speed was found on the acknowledgement's path
(`handlePlayerKnownMovement` 23 is `setKnownMovement`, not `setDeltaMovement`), so his speed after step 1's zeroing is the
server's own gravity. A write elsewhere would change that.

**So the READ sources the false one tick after the tp, and does not source that it lasts until his next movement packet: on
this reading the server's own simulation writes true from the second tick.** SG3 (a)'s probe was one tick after the tp, so
its reading is consistent with steps 1 to 4; the clause the seat named, "nothing writes it true before his client's next
accepted movement packet", is what the READ could not show. **NOT SOURCED** (`GATE-strength.md`, *PART A's READ*:
**SG3 (a): OPEN, the READ did not source it**).
