# RIDEABLE SUMMONS, THE BONE WHISTLE'S WOLF: THE READS (2026-12-08)

**The account of the reads the seat's brief of 2026-12-08 asked for before any rideable-summon design.** Nothing is
built. No world was opened and nothing was booted. Every READ here was taken on:

- the 26.3 server jar `run/versions/26.3/paper-26.3.jar` (`Implementation-Version: 26.3-273-f9a9898`, sha256
  `8f7a7e5b…88de8`, the same file `reads-26.3.md` names), Mojang-mapped;
- the 26.3 client jar `~/AppData/Roaming/.minecraft/versions/26.3/26.3.jar` (sha256 `4508d006…9a2d`), unobfuscated;
- the paper-api jar `paper-api-26.3.build.273-stable.jar` in `~/.m2`;
- the PacketEvents jar `packetevents-api-2.14.0.jar` in `~/.m2`;
- our own code at `116e05fc` (the base of this branch);

with `javap -c -p` from `~/.jdks/openjdk-26.0.1`. **READ** is read in those files; **INFERRED** is reasoned and not
read; **UNVERIFIED** is neither and says what would settle it. A server or client method is named by its class and
member; our code by file, method and line at `116e05fc`.

**An instrument fault, caught before anything was written from it.** The first client reads went through a dump cache
keyed by class name only, so `Wolf`, `Animal`, `Mob`, `Entity` and `LivingEntity` "from the client jar" returned the
server's copies. Every client fact below was then re-read from the client jar itself, into files keyed by jar. The
re-reads agreed with the server copies on each point used here.

## BEN'S WORDS, EXACTLY (2026-12-08, relayed by the seat)

> "I want to talk about a new feature for summoners, ridable summons."

> "The Existing Summons, starting with the Bone Whistle.
> 1. Getting on is a simple right click on the summon with a bare hand
> 2. You gain full control of the summon while riding it
> 3. Yes, the summon weapons gain larger use while riding them.
> 4. Not yet, we're starting just with the wolf of the Bone Whistle
> 5. you simply dismount it
> Extra note: Shift while riding it should dismount"

His 3 is **not ruled**: the seat has asked him what it means for the Bone Whistle. Nothing here reads a meaning into it.

**His further words, the same day (the seat's amendment; his "Elaborating" answers the seat's question about his 3):**

> "I would like to add that in addition to this work making the Bone Whistle wolf rideable, I would like to rework it
> slightly too. Some of the changes:
>
> 1. Change the Size of the wolf, slightly larger than normal wolves, say 1.5 blocks tall
> 2. Increase the health from 100 -> 160
> 3. Increase the damage from 20 -> 23
> 4. I'd also like to add visuals to it's bite and a new pounce attack. These would be can be controlled while riding it.
>
> Elaborating for your question
>
> 1. Left Click: Bite - Deals 23 damage in front of the wolf (this should have about the same properties as a sword's
>    sweep)
> 2. Jump: Leaps forward several blocks (This should jump about 6-8 blocks forward.)
>
> Side notes:
>
> 1. there should be a message any time you mount a summon to remind you of the key to dismount a summon. "Press Left
>    Shift to dismount" or something similar
> 2. Cooldown for the Bite attack is 2s and cooldown for the jump is 3s.
> 3. I want to change the element of the Bone Whistle to Kinetic
> 4. I want the wolf while autonomous to actually use the jump move to close the distance on targets."

**Two things these words leave open, and nothing here rules them:** whether the pounce deals damage, and how often the
wolf bites on its own.

## THE SHORT ANSWERS

- **A player CANNOT steer a wolf in vanilla, and nothing short of NMS changes that** (B1). A wolf with a player on it
  has no controlling passenger. The server keeps moving it by its own AI, our `SummonGoal` keeps running, and the
  player is carried.
- **His keys DO reach the server**, on the main thread, as Paper's `PlayerInputEvent` and as
  `Player.getCurrentInput()`. Both carry seven booleans: forward, backward, left, right, jump, sneak, sprint. The client
  sends them only when they change (B2). His look arrives every tick.
- **So "full control" must be built by us**, from those keys, moving the wolf through the API (B3). The client does not
  predict the wolf's movement; it shows what the server sends (B4).
- **Mounting needs one API call** (`addPassenger`). It refuses almost nothing when forced, and our wolf as spawned is
  accepted (A2). **Shift already dismounts in vanilla**, and that needs nothing of ours (C1).
- **While he rides, the wolf still fights by itself.** `SummonGoal` keeps acquiring targets and pathing to them. Idle,
  it calls `stopPathfinding()` on every run (E1).

- **The rework (G):**
  - 1.5 tall is `scale` 1.7647 (executed). It makes the pathfinder size the wolf 2 × 2 × 2 (G1).
  - A sword's sweep is vanilla's player attack and cannot be the bite. Our cone cast plus the summon's hit is the
    shape to build from (G2).
  - Vanilla gives a wolf nothing for his Space (G5), and the leap's launch is a table of executed figures (G4).
  - The element reaches only the wolf's hits and one enchant's eligibility, and it forces one test edit (G8).
  - A keybind component shows each player his own sneak key (G7).
  - The autonomous leap is a movement branch beside the goal's hit, not part of `decide` (G9).

## A. GETTING ON

### A1. What a bare-hand right-click on our wolf raises today

- **The client sends one interact packet per hand, main hand first, and stops at the first success.** READ, client
  `Minecraft.startUseItem`. It loops over `InteractionHand.values()`. For an entity under the crosshair it calls
  `MultiPlayerGameMode.interact`, which sends one `ServerboundInteractPacket(entityId, hand, location,
  isShiftKeyDown)` and then predicts `Player.interactOn` locally. On a `Success` it returns. Otherwise, if that hand
  holds an item, it calls `useItem` for it, and otherwise it moves on to the next hand.
- **The client predicts PASS for a bare hand on our wolf.** READ in the client jar: `Wolf.mobInteract`, not tame, goes to
  `TamableAnimal.mobInteract`. That resolves to `Animal.mobInteract`, and for a non-food item it calls
  `AgeableMob.mobInteract`. `Mob.mobInteract` returns `PASS` (READ). That `AgeableMob` adds nothing for an empty hand is
  INFERRED. So **with both hands empty, one click sends TWO packets, MAIN_HAND then OFF_HAND.** If the off hand holds
  something, the second packet is followed by a use of that item.
- **26.3's interact packet is one record.** READ: `ServerboundInteractPacket` has the fields `entityId`, `hand`,
  `location` and `usingSecondaryAction`. There is no INTERACT/INTERACT_AT split. `ServerGamePacketListenerImpl.handleInteract`
  raises ONE `PlayerInteractAtEntityEvent` per packet, with the packet's hand. That event declares no `HandlerList` of
  its own (READ, paper-api), so it reaches `PlayerInteractEntityEvent` listeners. **Per bare-hand click: two events,
  `HAND` then `OFF_HAND`.**
- **What we do with each, today** (READ, `RpgListeners`):
  - `onSummonInteract` (line 1469, NORMAL, `ignoreCancelled`) cancels every interact on a summon, both hands.
  - `onMintedItemEntityInteract` (line 1498) sees both and does nothing for an empty hand.
  - `onShotWatchInteract` (MONITOR) feeds the selftest's swing watch.
- **The attack-charge reset: none.** READ, `handleInteract`. A cancelled event returns at offset 508, before
  `interactOn`. `swingAndResetAttackStrength` is reached only after `interactOn` returns a `Success` that should swing.
  So today's click resets no charge. A cancel-and-mount design would not reset it either. An uncancelled interact would
  not, because the wolf answers PASS (the server's `Mob.mobInteract` PASS is INFERRED from the client's). The
  "a mount resets the charge" item in `reads-26.3.md` (section `OPEN FOR BEN: DROP, USE AND INTERACT NOW RESET THE
  ATTACK CHARGE`) covers a SUCCESSFUL vanilla mount, which this is not.

### A2. The call that seats a player on a mob

- **`Entity.addPassenger(passenger)`**, READ in `CraftEntity.addPassenger`, calls
  `passenger.getHandle().startRiding(vehicle, force=true, sendGameEvent=true)` and returns its boolean. It throws
  `IllegalArgumentException` for a null passenger and for an entity riding itself.
- **`Entity.startRiding(vehicle, force, event)` refuses (returns false)**, READ:
  - when he already rides this vehicle;
  - when the two are in different levels;
  - when `vehicle.couldAcceptPassenger()` is false. It is `true` in `Entity`, and no class on the wolf's chain
    overrides it (READ by member list: `Wolf`, `TamableAnimal`, `Animal`, `AgeableMob`, `PathfinderMob`, `Mob`,
    `LivingEntity`);
  - when the vehicle already rides him, directly or indirectly (the cycle walk);
  - when **`EntityMountEvent(passenger, vehicle)`** is cancelled. It is raised while the passenger is `valid`, and it is
    cancellable;
  - when a `VehicleEnterEvent` is cancelled, but that event is raised ONLY for a vehicle that is an
    `org.bukkit.entity.Vehicle`. **A wolf is not one**: READ, `CraftWolf implements Wolf`, and `Wolf` extends
    `Tameable`, `Sittable` and `CollarColorable`, `Tameable` extends `Animals`, `Breedable`, `Ageable`. None is
    `Vehicle`. So `VehicleEnterEvent` and `VehicleExitEvent` never fire for our wolf.
- **What `force=true` skips** (READ, the `iload_2` branches): `EntityType.canSerialize`, `canRide` (the rider's shift
  key and `boardingCooldown`) and `canAddPassenger` (an EMPTY passenger list). **So a forced mount accepts a second
  passenger**, and the 60-tick `boardingCooldown` set at a dismount does not stop a forced re-mount.
- **On success**, READ: a rider already on something is first `stopRiding()`; the pose goes to `STANDING`; the game
  event `ENTITY_MOUNT` is sent. `ServerPlayer.startRiding` then calls `positionRider` on the vehicle, teleports the
  client (rotation relative), sends the vehicle's active effects, and sends `ClientboundSetPassengersPacket`.
  `Mob.startRiding`'s unleash applies only to a MOB rider.
- **Our wolf as spawned is accepted** (INFERRED from the list above). Nothing on the path checks tame, owner, goals or
  persistence. `canSerialize` is the only persistence-shaped check, and force skips it.

### A3. Where the rider sits

- READ, `EntityTypes.<clinit>`, the `WOLF` entry: `sized(0.6f, 0.85f)`, `eyeHeight(0.68f)`,
  **`passengerAttachments(new Vec3(0.0, 0.81875, -0.0625))`**. The seat is 0.81875 above the wolf's feet and 0.0625
  behind its centre, rotated with the wolf.
- **Scale changes it.** READ: `LivingEntity.getPassengerRidingPosition` is `position()` plus
  `getPassengerAttachmentPoint(passenger, getDimensions(pose), …)`. `getDimensions(pose)` is
  `getDefaultDimensions(pose).scale(getScale())`, and `EntityDimensions.scale` scales the `attachments` with the box.
  So **a half-size summon seats its rider at half height** (0.409375 for a wolf at scale 0.5, as arithmetic on the READ
  figure).
- Where HIS feet end up relative to the seat (the player's own vehicle attachment) was not read: INFERRED to sit a
  little below the seat point.

## B. STEERING (THE FACT THAT DECIDES THE DESIGN)

### B1. What decides who controls a ridden mob's movement, and what it answers for a wolf with a player on it

**READ, server `LivingEntity.aiStep`, offsets 576-635.**

```
controller = getControllingPassenger()
if controller instanceof Player and isAlive():  travelRidden(player, input)
else if canSimulateMovement() and isEffectiveAi():  travel(input)   // the mob's own AI input
```

**READ, `Mob.getControllingPassenger`:** the FIRST passenger, but only when it is a `Mob`, that `Mob`
`canControlVehicle()` (true unless its type is in `#non_controlling_rider`, which holds `slime`, `magma_cube` and
`sulfur_cube`, READ), and the vehicle is not `NoAI`. Otherwise null. `Entity.getControllingPassenger` is null.
**`Wolf`, `TamableAnimal`, `Animal`, `AgeableMob` and `PathfinderMob` do not override it** (READ, member lists).
The animals a player steers (horses, pigs, striders) override it to return a player. The wolf inherits `Mob`'s.

**For our wolf with a player on it, the answer is null: nobody controls it.** What follows, each READ:

- **`travelRidden` never runs.** (On `LivingEntity` it is `getRiddenInput` (the identity), `tickRidden` (empty),
  `setSpeed(getRiddenSpeed)`, `travel`. Steerable animals override those three.)
- **The wolf keeps moving itself.** `canSimulateMovement()` reads `getMoveSimulationType()`, which is
  `AUTHORITATIVE_SIDE` for every entity but a player. On the server that is `isLocalInstanceAuthoritative()`, which is
  `!isClientAuthoritative()`, and with no controller that is **true**. `Mob.isEffectiveAi()` adds `!isNoAi()`. So
  `travel()` runs on the wolf's own input, set by its `MoveControl` from its navigation.
- **Our goal keeps running.** `Mob.updateControlFlags` switches the goal selector's MOVE, JUMP and LOOK flags OFF only
  when the controlling passenger is a `Mob`. A null controller leaves all three on, so `SummonGoal` (MOVE, LOOK) ticks
  as before.
- **The step stays the wolf's.** `LivingEntity.maxUpStep()` is `STEP_HEIGHT`, raised to at least 1.0 only when the
  controller is a `Player`. Here it stays 0.6 (B5). `getFlyingSpeed()` stays 0.02 for the same reason.
- **His client sends no vehicle movement.** READ, client `LocalPlayer.sendChanges`: `ServerboundMoveVehiclePacket` is
  sent only when the root vehicle `isLocalInstanceAuthoritative()` on the client, and for this wolf it is not (B4). So
  `handleMoveVehicle` never runs for him.

**In vanilla terms he is a passenger.** The wolf goes where its AI goes, and he goes with it. Making a wolf answer a
player as its controller means overriding `getControllingPassenger` / `getRiddenInput` / `tickRidden`, which only a
subclass of the NMS `Wolf` can do. **That is NMS, banned by `CLAUDE.md`; it is named here only to say it is the one
vanilla route, and it is closed.**

### B2. How his keys reach the server while he sits on a mob he cannot steer

- **The packet: `ServerboundPlayerInputPacket(Input)`**, READ. `Input` is a record of seven booleans: `forward`,
  `backward`, `left`, `right`, `jump`, `shift`, `sprint`. **No analog values: booleans only.** `sprint` is the sprint
  KEY.
- **How often: only when a key changes.** READ, client: `Minecraft.tick` calls `LocalPlayer.sendChanges` once per
  client tick. That sends the packet only when `input.keyPresses` differs from `lastSentInput`. **A held W is one
  packet at the press and one at the release.**
- **His look: every tick.** READ, the same method: while `isPassenger()`, the client sends
  `ServerboundMovePlayerPacket.Rot(yRot, xRot, onGround, horizontalCollision)` on EVERY client tick. That the server
  applies it to his yaw and pitch for a passenger is INFERRED (`handleMovePlayer` was not read).
- **The server, READ, `ServerGamePacketListenerImpl.handlePlayerInput`.** It first calls
  `PacketUtils.ensureRunningOnSameThread`, so everything below runs **on the server thread**. Then:
  1. if the new `Input` differs from `getLastClientInput()`: raise **`PlayerInputEvent(player, CraftInput)`**. READ in
     paper-api: it extends `PlayerEvent` and is **not cancellable**.
  2. if `shift` changed: raise **`PlayerToggleSneakEvent`** (cancellable). Unless it is cancelled, and once the client
     has loaded, call `setShiftKeyDown(shift)`.
  3. always: `setLastClientInput(input)`.
- **Any tick, by polling: `Player.getCurrentInput()`**, READ in `CraftPlayer`, which returns
  `new CraftInput(getHandle().getLastClientInput())`. `org.bukkit.Input` has `isForward`, `isBackward`, `isLeft`,
  `isRight`, `isJump`, `isSneak` and `isSprint`.
- **PacketEvents 2.14.0**, READ in `packetevents-api-2.14.0.jar`: `WrapperPlayClientPlayerInput`, with
  `is/setForward`, `is/setBackward`, `is/setLeft`, `is/setRight`, `is/setJump`, `is/setShift` and `is/setSprint`.
  `WrapperPlayClientSteerVehicle` and `WrapperPlayClientVehicleMove` also exist; that `SteerVehicle` serves older
  protocols is INFERRED from 26.3 sending `PlayerInput` instead. **A PacketEvents listener sees the same seven booleans
  on a Netty thread, where `CLAUDE.md` forbids reaching the wolf. The Paper event gives them on the main thread, so
  invariant 4 (prefer the API) settles that the packet is not needed.**

### B3. Every way our code could move the body from that input without NMS

Each figure below is READ unless marked. The movement primitives the API offers a mob (READ, paper-api `Mob`,
`LivingEntity`, `Entity`, `Pathfinder`):

- the pathfinder: `getPathfinder().moveTo(Location|Entity, speed)` and `stopPathfinding()`;
- velocity: `setVelocity(Vector)`;
- the jump: `setJumping(boolean)`. READ, `CraftLivingEntity.setJumping`: it sets the jumping flag and, on a `Mob`,
  calls `getJumpControl().jump()`;
- rotation: `setRotation(yaw, pitch)`, `setBodyYaw`, and `Mob.lookAt(…)`;
- gravity: `setGravity`;
- attributes: `getAttribute(...)` and modifiers;
- **getters only** for the mob's own input: `getForwardsMovement()`, `getSidewaysMovement()` and `isJumping()`.
  **There is NO API setter for a mob's forward or strafe impulse** (`zza` / `xxa`). That is NMS.

| route | how | gravity / collision / step-up / water / knockback | faces his look? | what his client sees |
|---|---|---|---|---|
| **(i) The pathfinder** | each run, `moveTo` a point a few blocks ahead in the direction his keys and yaw give | All vanilla, through navigation and `MoveControl` (B1). Step: 0.6, and the path's own jump for a one-block rise (INFERRED from navigation). Water: the wolf has no `FloatGoal` (every vanilla goal is removed), so INFERRED it does not swim up. Knockback: vanilla knockback on the wolf follows a damage event, and ours cancel every one of the wolf's (`onSummonDamaged`), so INFERRED none. | It turns toward its PATH, not his look (INFERRED: `MoveControl` turns the body to the move target). | The server's positions, interpolated (B4) |
| **(ii) Velocity** | each tick, `setVelocity` from his keys and yaw; `stopPathfinding()` so navigation does not compete | Gravity and collision: vanilla (`travel` runs on the delta). Friction: vanilla decays the delta every tick (INFERRED: `travel`'s friction), so it must be re-set every tick. Step: the 0.6 collision step only; a full block needs our `setJumping(true)` or a y term. Water: vanilla fluid travel (INFERRED). Knockback: none on the wolf (as in (i)). | Only if we turn it: `setRotation` / `setBodyYaw` each tick | Motion and position packets, interpolated (B4) |
| **(iii) A Goal of ours** | a ride goal (MOVE, LOOK, JUMP) that runs while he rides and does (i) or (ii) | as the route it wraps | as the route it wraps | as the route it wraps |
| **(iv) An attribute** | `MOVEMENT_SPEED` (what `MoveControl` reads, READ in `MobPouncer`'s account), `STEP_HEIGHT`, `JUMP_STRENGTH`, set or as a transient modifier | It tunes (i) and the jump; it is not a way to steer | n/a | n/a |

**About (iii).** A Goal is a container, not a primitive: it can only call (i) or (ii). It also runs **every other server
tick**. READ, `SummonGoal`'s javadoc: `PaperCustomGoal` does not override `requiresUpdateEveryTick`, and
`Mob.serverAiStep` skips such a goal on odd ticks. So it reads his keys at 10 Hz. An every-tick task on the wolf's own
entity scheduler (as `MobPouncer`'s pair loop is, its section `ONE LOOP PER PAIR, ON THE MOUNT'S SCHEDULER`) reads them
at 20 Hz.

**And (i) cannot express a strafe or a stop well.** A path is a list of block-centre nodes, and a target point with no
path is refused (INFERRED). Holding S means pathing to a point behind him.

### B4. Is the movement of a non-steerable ridden mob predicted by the client?

**READ, in the CLIENT jar: no. The client shows what the server sends.**

- The client's `Mob.getControllingPassenger` has the same Mob-only rule, so on the client the wolf has no controller.
- The client's `Entity.getMoveSimulationType()` is `AUTHORITATIVE_SIDE`, and `Entity.isLocalClientAuthoritative()` asks
  the controller, which is null. So the wolf is not local-authoritative on his client.
- The client's `LivingEntity.aiStep` therefore takes neither `travelRidden` nor `travel` for it. It only damps the
  delta (`×0.98` when `!canSimulateMovement()` and not interpolating) and follows the server's positions through its
  interpolation.
- His client sends no `ServerboundMoveVehiclePacket` for it (B1).

**UNVERIFIED: how it FEELS.** The delay from his key to the wolf moving is a round trip plus the client's interpolation
of a living entity's position. The interpolation step count was not read (`InterpolationHandler` and its creation for a
`LivingEntity`). Two things would verify it: reading those on the client jar, and **Ben riding it on the dev server,
which is the only thing that settles whether it feels acceptable.**

### B5. The wolf's ground speed, step height and jump, on 26.3

READ: `Wolf.createAttributes` = `Animal.createAnimalAttributes()` plus `MOVEMENT_SPEED 0.30000001192092896`,
`MAX_HEALTH 8.0` and `ATTACK_DAMAGE 4.0`. `STEP_HEIGHT` and `JUMP_STRENGTH` are added by
`LivingEntity.createLivingAttributes` with no value, so they take their defaults (READ, `Attributes.<clinit>`):

| attribute | wolf's base | default (min / max as read) | note |
|---|---|---|---|
| `movement_speed` | **0.3** (`0.30000001192092896`) | 0.7 | what `MoveControl` reads |
| `step_height` | **0.6** | 0.6 (max 10.0) | `maxUpStep()`; raised to ≥ 1.0 only for a PLAYER controller (B1) |
| `jump_strength` | **0.42** (`0.41999998688697815`) | 0.42 (max 32.0) | |

Our spawn (READ, `SummonService.spawn`, line 158 on) sets `ATTACK_DAMAGE` base 0 and leaves these three as vanilla's.
Its health is our customHP, not `MAX_HEALTH`.

## C. GETTING OFF

### C1. What Shift does while riding on 26.3

**Vanilla dismounts him by itself, on the server.** READ, in order:

1. Shift pressed: his client sends `ServerboundPlayerInputPacket` with `shift=true` (only on the change, B2).
2. `handlePlayerInput` raises **`PlayerToggleSneakEvent`, cancellable.** Not cancelled: `setShiftKeyDown(true)`.
3. On his next tick, `ServerPlayer.rideTick` calls `Player.rideTick`. That is server-only (an `isClientSide` guard,
   READ on both jars). There, `wantsToStopRiding()` is `isShiftKeyDown()`, and `stopRiding()` follows.
4. `LivingEntity.stopRiding(false)` → `Entity.removeVehicle(false)` → `wolf.removePassenger(him, false)`, which raises
   **`EntityDismountEvent(him, wolf, cancellable=true)`**. Cancelled: it returns false and `removeVehicle` restores the
   link, so he stays on. No `VehicleExitEvent` is raised (the wolf is not a `Vehicle`, A2). On success the rider's
   `boardingCooldown` is set to 60.
5. **Where he is placed:** `LivingEntity.dismountVehicle(wolf)` → `Animal.getDismountLocationForPassenger`, which
   tries the free spots beside the wolf (`DismountHelper.offsetsForDirection` of its motion direction, a valid floor,
   `canDismountTo`) and falls back to the default spot. Then `dismountTo`.
6. `Player.rideTick` then clears the shift key.

**So Ben's "Shift should dismount" is already true, and nothing of ours is needed.** Two events can stop it: the sneak
toggle and the dismount event.

### C2. What happens to a rider when the vehicle dies, is removed, or is teleported, and when he leaves

- **The wolf dies (customHP 0, or any death):** the dismount comes from removal, not death. READ:
  `LivingEntity.tickDeath` removes the body at `deathTime` 20 (`RemovalReason.KILLED`, cause `DEATH`). Then
  `Entity.setRemoved` makes every passenger `stopRiding()` (offsets 93-112; skipped only for `UNLOADED_TO_CHUNK`). Also
  `Entity.baseTick` makes a passenger whose vehicle `isRemoved()` stop riding. **He sits on the corpse for up to 20
  ticks.** Our `onSummonBodyDeath` (`RpgListeners` line 1437) → `SummonRemovals.discard` (line 46) does NOT shorten
  that: it removes the body only `if (body.isValid())` (line 50), and `CraftEntity.isValid` is `isAlive() && valid`
  (READ), false for a dead body. That a wolf's death is not itself a dismount is INFERRED (`die` was not read for
  one). `MobPouncer.stopped` (line 254) handled the same seat-on-a-corpse for the Skreel by removing the passenger itself
  (line 267).
- **The wolf is removed by us** (`REPLACE` on a recast, `QUIT`, `OWNER_DEATH`, `WORLD_CHANGE`, `CLEAR`, `STOP`,
  `BACKSTOP`, `VOID`, `KILLED`): `discard` calls `body.remove()`, so `setRemoved`'s passenger loop dismounts him through
  `stopRiding()`. That raises `EntityDismountEvent`, cancellable. **Where he lands:** READ,
  `LivingEntity.dismountVehicle`. With the vehicle removed it skips the vehicle's dismount spot and searches for a free
  position around his own (`Level.findFreePosition`), then `dismountTo`. **The cap removes nothing**: `SummonCap` refuses
  a cast before it is charged.
- **A recast from the wolf's back** spawns the new wolf at `owner.getLocation()` (`SummonService.spawn`, line 164). With
  him aboard, that is his seated position, about 0.82 above the ground, so INFERRED the new wolf is born in the air and
  falls. Then `REPLACE` discards the old one and he is dismounted as above.
- **`teleport_back` with him aboard:** `SummonGoal.tick` line 111 calls `body.teleport(owner.getLocation())` only when
  `SummonGuard.finish` (line 155) finds nothing held AND the wolf beyond `teleport_back` (48) of him. **With him aboard
  that distance is the seat offset, so it never fires.** If it did: READ, `CraftEntity.teleport0` on 26.3 has NO
  passenger refusal (it checks only `isAlive` and `valid`) and builds the transition with `POSITION_RIDER`.
  `Entity.teleportSameDimension` then teleports each passenger first with `transitionAsPassenger()`, and his
  `ServerPlayer.teleport` raises a **`PlayerTeleportEvent`** (READ). That he stays seated is INFERRED.
- **He changes world, or any plugin teleports him** (a Blink tome, a waypoint, a fight's entry): READ,
  `CraftPlayer.teleport0` refuses only when HE is a vehicle. Otherwise `Entity.teleport(TeleportTransition)` calls
  `stopRiding()` when the transition is not `asPassenger` (offsets 529-544). So **he is dismounted first, then
  teleported** (INFERRED that `ServerPlayer.teleport` keeps that path). Our `onSummonOwnerChangedWorld` (line 1429) then
  removes the wolf.
- **He dies:** `onSummonOwnerDeath` (line 1422) removes the wolf at `PlayerDeathEvent`, which dismounts him (INFERRED
  order: the event fires before his body is removed).
- **He quits:** READ, `PlayerList.remove`. **`PlayerQuitEvent` fires first** (offset 30), then `save` (172), then the
  ride check (176-221): a passenger whose root vehicle has exactly one player passenger is dismounted, and the vehicle
  and its passengers are removed `UNLOADED_WITH_PLAYER`. Our `onQuit` (`RpgListeners`, `SummonRemoval.QUIT` at line
  3077) removes the wolf INSIDE the quit event, so **he is dismounted before he is saved** and is saved with no vehicle
  (INFERRED from the order). The wolf is never saved anyway: `setPersistent(false)` makes `saveAsPassenger` refuse it
  (`SummonService` javadoc, D1(b), READ there).
- **Under water: he is NOT thrown off.** READ: `LivingEntity.baseTick` dismounts a passenger whose eye is in water only
  when `vehicle.dismountsUnderwater()`. That is `#minecraft:dismounts_underwater`, and the tag (READ, 26.3 data) is
  camel, chicken, donkey, happy_ghast, horse, llama, mule, pig, ravager, spider, strider, trader_llama and zombie_horse.
  **No wolf.** He can drown aboard.

## D. BEING HIT

### D1. Who takes what while riding

| what | on the WOLF | on HIM |
|---|---|---|
| a hit aimed at him | — | Vanilla targeting picks him as before; his damage goes through our player path, unchanged. A projectile aimed at him can strike the wolf's box first (INFERRED, geometry). |
| a hit aimed at the wolf | `onSummonDamaged` (LOWEST): a MOB's hit is priced and applied to customHP; VOID and KILL remove it; every other cause is cancelled (READ, `RpgListeners` line 1586) | — |
| **fall** | cancelled (not a MOB cause) | **He takes the wolf's fall.** READ: `Entity.causeFallDamage` calls `propagateFallToPassengers`, which calls each passenger's `causeFallDamage` with the vehicle's fall distance and source. `LivingEntity.causeFallDamage` calls that super at offset 67, BEFORE its own `hurtServer` at 99. So the wolf's cancelled fall does not stop his. His FALL goes through our player path. |
| **suffocation** | cancelled | **He can take it.** READ: `Entity.isInWall` exempts only `noPhysics`, not a passenger. The stack is about 0.82 (seat) + his eye height tall, so a gap the wolf fits through can put his eye in a block. Vanilla cause, our player path. |
| fire / lava | cancelled | vanilla, per his own box (INFERRED) |
| drowning | cancelled | possible: no underwater dismount (C2) |

### D2. In our code: can his casts hit his own wolf, and does its body stand in the way?

- **No hit lands on it.** READ: `MobHostility.refusedSummonCell(PLAYER, SUMMON)` refuses a summon cell that `harms`
  does not allow, and a player harming a summon is refused (the predicate `CombatSides.refused` delegates to).
- **Rays and projectiles pass through it.** READ, `SummonPassThroughTest` (Q3, the seat's call on feel, open for Ben).
  The Sic ray (`SummonService.direct`, line 124) filters out any body `refused(PLAYER, side)` would refuse, so it never
  picks his wolf.
- **A vanilla left-click can land on it.** READ, client `ProjectileUtil.getEntityHitResult`: an entity with the same
  root vehicle as him is kept only at distance 0 and only until any other entity is found. **Looking down at his wolf
  with nothing else in reach, he targets it.** What our melee path then does is INFERRED: refused by the same summon
  cell (the melee path was not re-read). The punch still raises `PlayerArmSwingEvent`, so a left-click trigger still
  fires (READ, `WeaponLeftClickListener`'s account of `handlePunch`).
- **A VANILLA arrow** (a vanilla bow's) against the shooter's own vehicle: **UNVERIFIED**. `Projectile.canHitEntity`
  was not read; reading it settles it.

## E. OUR SUMMON CODE, WHILE RIDDEN

### E1. What `SummonGoal` and `SummonGuard` decide on each run, and what fights a rider

`SummonGoal.tick` (`paper/.../summon/SummonGoal.java`, line 101) runs every other server tick, with MOVE and LOOK
(line 97). Those stay enabled while he rides (B1). READ, in order:

1. Owner absent or in another world: return (line 103).
2. `him` = his location, which **while riding is his seat on the wolf**; `at` = the wolf's.
3. `SummonGuard.decide`: a directed target, then a mob that damaged him, then one targeting him within 30. It drops a
   target dead, gone, or beyond `give_up_range` (72) **from him**. It teleports with nothing held beyond
   `teleport_back` (48) from him (`finish`, line 155).
4. With a target: `getPathfinder().moveTo(victim)` on every run (line 121), and OUR hit when within `REACH` 2.0 every
   `attack_cadence_ticks` (lines 122-125). **The wolf charges, carrying him, and fights.**
5. With none: `needsReturn` (beyond `guard_radius` 8 from him, line 130), else **`stopPathfinding()` on every run**
   (line 133).

**What fights a rider's control:**

- **The target pathing (4) overrides any steering** whenever a mob qualifies.
- **The idle `stopPathfinding()` (5) cancels any pathfinder-based steering** (B3 (i)) on every run.
- A velocity route (B3 (ii)) does not meet (5), since that stops only navigation. (4) still competes with it.

**What goes inert:** `guard_radius`, `teleport_back` and the return walk measure the wolf against HIM, and he is on it.
`give_up_range` measured from him now moves with the wolf. `trigger_radius` too: mobs targeting him within 30 of the
wolf's back are still acquired.

### E2. `SummonBackstop`: what it judges, and whether a ridden body would be "restored"

READ, `SummonBackstop.decide` (core, line 33) and `SummonService.judge` (line 239), every 20 ticks:

- REMOVE when the store does not own the body, or its owner is not online in its world;
- RESTRIP when any goal on it has a key outside our namespace (O3, counted by key);
- KEEP otherwise.

**Riding changes none of the three**: the store owns it, he is in its world, and no goal is added. **A ridden body is
KEEP, never restored.** A ride goal keyed outside our namespace would be stripped. That is not a finding, only the
existing rule applying (O3).

### E3. The Bone Whistle's two triggers from the wolf's back, today

- **right_click, "Call the Wolf"** (`type: summon`, 40 mana, `cooldown_ticks: 400`): `RIGHT_CLICK_AIR` / `_BLOCK` →
  `RpgListeners.onRightClick` (line 1727) → `WeaponFire` → `SummonService.cast`. Same weapon live means `REPLACE` is
  allowed: a new wolf is born at his seat (in the air), the old one is discarded, and **he is dismounted** (C2).
  - **If his crosshair rests on his own wolf:** the client sends the interact first (cancelled by `onSummonInteract`).
    Because the interact did not succeed and his main hand is not empty, it then sends a use (READ, client
    `startUseItem` offsets 254 → 376 → `useItem`). INFERRED: the server raises `RIGHT_CLICK_AIR` for that use and the
    cast happens anyway (`handleUseItem` not re-read).
- **left_click, "Sic"** (`type: direct_summon`, reach 32): `PlayerArmSwingEvent(HAND)` →
  `WeaponLeftClickListener.onArmSwing` (line 74) → `SummonService.direct` (line 119). The ray from his eye passes
  through his wolf, takes the first MOB, and orders his wolf at it. `SummonGoal` then paths the wolf, and him, to the
  mob and bites. It is charged only when a mob is picked.

### E4. What the Skreel's mount code already READ about passengers, by pointer

- `MobPouncer`'s class javadoc, section **`WHO STEERS, READ FROM THE PINNED SERVER JAR`**: `Mob#getControllingPassenger`,
  `canControlVehicle`, `getNavigation`, `getMoveControl`, `updateControlFlags`. They were read on 26.1.2. `reads-26.3.md`
  Appendix A rows A094 to A099 re-read them SAME on 26.3. **They describe a MOB rider steering through the MOUNT's
  navigation, the reverse of ours.** A player is not a `Mob`, so none of it gives him control (B1).
- The same javadoc, section **`THE RIDDEN SPEED`**: a transient `ADD_SCALAR` modifier on the mount's `MOVEMENT_SPEED`,
  never saved. It is the existing form for a ridden speed number.
- `MobPouncer.pair` (line 163) seats one mob on another with `addPassenger`. `MobPouncer.stopped` (line 254)
  dismounts a live rider from a dead mount at once (line 267), rather than leaving it seated on the corpse for 20 ticks
  (the inference the javadoc records).

## F. TESTING IT

### F1. Can a selftest stage a mount and feed rider input without a real client?

- **The mount: yes.** A selftest runs on Ben's own logged-in player. A driver can call `wolf.addPassenger(him)` and
  report the boolean (A2). No client input is involved.
- **The keys: only for a design that LISTENS.** A driver can raise a synthetic `PlayerInputEvent` (public constructor,
  READ), as drivers already raise `PlayerArmSwingEvent` and `InventoryClickEvent` (`SelfTestDrivers`). But that does
  NOT change `ServerPlayer.lastClientInput`, so **`Player.getCurrentInput()` keeps returning his real keys** (READ,
  `CraftPlayer.getCurrentInput`). **A design that caches input from the event can be driven. One that polls
  `getCurrentInput()` cannot, without NMS.**
- **Shift: yes, two ways.** `Player.setSneaking(true)` is `ServerPlayer.setShiftKeyDown(true)` (READ), and the next
  `rideTick` dismounts him (INFERRED from C1). Or raise `PlayerToggleSneakEvent` for a listener. His client overwrites
  the flag at his next key change.
- **Drivers it would need:** `mount` (addPassenger, the boolean), `input` (raise `PlayerInputEvent` with seven
  booleans), `sneak` (setSneaking), and a probe line per tick (his vehicle, the wolf's passengers, both positions, the
  wolf's yaw).
- **Only real hands can show what his client sees:** the camera, the smoothness, and whether the wolf turns with him.
  A selftest reading is of the server (`gate-rows.md`, `AN AUTO READING IS A READING OF THE SERVER, NEVER OF THE
  CLIENT`). The feel in B4 is Ben's to read.

## G. THE REWORK (THE AMENDMENT'S READS)

### G1. Size: the wolf's height, the scale that makes it 1.5 tall, and what a scale moves

- **READ:** the wolf is `sized(0.6f, 0.85f)`, `eyeHeight(0.68f)`, `passengerAttachments(Vec3(0.0, 0.81875, -0.0625))` (A3).
  `LivingEntity.getDimensions` multiplies all of it by `getScale()`.
- **EXECUTED** (`java`, JDK 26.0.1, 2026-12-08), with the float arithmetic the server uses:

  | scale | height | width | eye | seat (y of the attachment) |
  |---|---|---|---|---|
  | 1.5 / 0.85 = 1.7647058328542755 (as float 1.7647058) | 1.5 | 1.0588235 | 1.1999999 | 1.4448528550565243 |
  | 1.75 | 1.4875001 | 1.0500001 | | 1.4328125 |
  | 1.76 | 1.496 | 1.056 | | 1.4409999921917915 |
  | 1.8 | 1.53 | 1.08 | | 1.4737499609589577 |

  The "1.5 tall" is the hitbox. The model the client draws scales with it; whether it *looks* 1.5 tall is Ben's to see.
- **How ours applies it, READ:** `SummonService.spawn` (lines 196-199) sets `Attribute.SCALE`'s base value from the
  summon file's optional `scale:` (`SummonDefinition`, line 25's javadoc). The blaze and the golem already ship
  `scale: 0.5`, so the key is not a first use. The wolf's file has none today.
- **What a scale moves, READ in the server jar.** These read `getScale` / `Attributes.SCALE`:
  - in `LivingEntity`: `getDimensions` (so the hitbox, the eye and the seat), `getPassengerRidingPosition` and
    `onAttributeUpdated`;
  - nothing in `Mob`, `Entity` or `Wolf`.

  **Speed, step height, jump strength and gravity are separate attributes, and none of them reads the scale** (INFERRED
  from those four classes; other classes were not swept).
- **What the bigger hitbox moves, READ: THE PATHFINDER.** `NodeEvaluator.prepare` sizes a mob as
  `entityWidth = floor(bbWidth + 1)`, `entityHeight = floor(bbHeight + 1)` and `entityDepth = floor(bbWidth + 1)`.
  - Today's wolf is 1 × 1 × 1: `floor(1.6) = 1`, `floor(1.85) = 1`.
  - At 1.7647 it is 2 × 2 × 2: `floor(2.0588) = 2`, `floor(2.5) = 2`.
  - **So the autonomous wolf will no longer path through a one-wide gap, a door or a one-high opening.**
- **Our reach does not grow, READ:** `SummonGoal`'s hit is `REACH = 2.0` (line 60), measured feet to feet by
  `Location.distance` (line 122). That is not a hitbox reach, so a wider wolf reaches no further.
- **The seat moves up, and the rider with it.** The attachment is at y 1.4449. Add a player's 1.8 and the top of the
  pair is about 3.24 (INFERRED sum of READ figures). `isInWall` has no passenger exemption (D1), so **a ridden wolf
  under a two-high ceiling suffocates its rider** (INFERRED from D1's READ).

### G2. The bite: a sword's left-click in our code, and what a summon's arc hit could reuse

- **A sword's left-click is VANILLA'S, priced by us** (READ, `BasicMelee.isVanillaDriven`). A weapon whose payload
  deals the basic attack and whose cast is `type: melee` is "vanilla driven": `WeaponFire` returns early (around
  line 251), vanilla's crosshair attack picks the victim, and `RpgListeners.onPrePlayerAttack` with the damage rider
  lands our number (`WeaponFire.landVanillaMelee`). The sword's `reach: 3.0` and `arc_degrees: 120`
  (`iron_sword.yml`) are kept only as the discriminator. `BasicMelee`'s javadoc says so.
- **The sweep is vanilla's selection with our number, READ.** Vanilla's selection:
  - `Player.isSweepAttack` requires full charge, not a crit and not sprint-knockback, `onGround()`, horizontal speed
    under `getSpeed() × 2.5`, and a main-hand item in `ItemTags.SWORDS`.
  - `Player.doSweepAttack` takes every `LivingEntity` in the TARGET's bounding box inflated by `(1.0, 0.25, 1.0)`,
    not the target, not allied, not a marker armour stand, and within `distanceToSqr < 9.0` (3 blocks) of the PLAYER.
  - It raises `ENTITY_SWEEP_ATTACK` and knocks each one back 0.4.

  Our number: `RpgListeners.onPlayerSweepAttack` gives each swept mob `SweepShare.of(primary, sweep)`, so
  `sweep: 0.5` × what the primary took (`SweepShare`, core).
- **None of that can be the wolf's bite.** It is the PLAYER's attack, it needs a sword in his hand, and it needs him
  `onGround()`. A passenger standing on the ground is INFERRED false; `Entity.onGround` for a passenger was not read.
  **"The same properties as a sword's sweep" must therefore be built**, at the wolf's head and at the wolf's numbers.
- **What exists to build it from, READ:**
  - **Our melee cast** (`CastExecutor.meleeTarget`, around line 1614): the ONE nearest living thing within `reach`,
    inside `Aim.withinArc(arcDegrees)` (`Aim`, line 74: `cos(arc/2)`), past `MobHostility.harms(ENGINE_ATTACKER, …)`
    with a block-only line of sight.
    - It is one victim, not a sweep.
    - Its attacker side is `ENGINE_ATTACKER = PLAYER` (`MobHostility`, line 50), not SUMMON.
    - It aims from the CASTER's eye.
  - **The cone cast** (`ConeShell.reached`, core line 39): EVERY body inside a cone of full angle `arcDegrees`, between
    an inner and an outer distance, with line of sight. Its arc must be in (0, 180) (`CastSpec.Cone`). Its
    `frontPoints` (line 62) is the drawn front. **This is the shape of a sweep, and it is pure core.**
  - **The summon's hit** (`SummonGoal.tick`, lines 122-128):
    `applyDamageAs(SUMMON, summon.damage(), owner, NORMAL, APPLIES, summon.element(), HitAccrual.weapon())`, then
    `SummonTrace.hit`. This is ruling K's hit (a summon's hit is never the wielder's). A bite reuses it per victim.
- **What could NOT be reused, INFERRED from the above:**
  - the vanilla sweep's selection (the player's, needs a sword, needs ground);
  - `SweepShare` (a fraction of a primary; a bite that deals 23 to each has no primary);
  - the melee cast as written (one target, the player's side, the player's eye).
- **"23 in front of the wolf"**: it is 23 to each body inside, or 23 to the first and a sweep share to the rest.
  Unruled; Ben question 11.

### G3. A left-click from the saddle

- **READ:**
  - Every left-click raises `PlayerArmSwingEvent`. On 26.3, `ServerGamePacketListenerImpl.handlePunch` raises it, and
    `WeaponLeftClickListener` is our reader.
  - When his crosshair is on an entity in reach, `handleAttack` calls `ServerPlayer.attack`. That raises
    `PrePlayerAttackEntityEvent`, then the damage event.
- **On his OWN wolf**, the client's pick can return it only at distance 0 (D2), so in practice only when he looks
  straight down at it. Then:
  - `onPrePlayerAttack` records a swing against it (harmless; nothing reads a swing without a damage event);
  - `refusedForPlayer` cancels the damage event, because `harms(PLAYER, SUMMON)` is false (D2).
  - **No damage lands. The wolf does not take it as an attack on it:** its goals were all removed at spawn
    (`SummonService.spawn`, READ) and the cancelled event never reaches `hurtServer` (INFERRED).
- **On a mob in front of him**, it is HIS hit, with what is in his hand:
  - with the whistle, the swing is `Sic` (E3);
  - bare-handed, it is a fist. What our rider does with a weaponless player hit was not read: UNVERIFIED.
- **Fork for the seat (fork 12):** which of those a left-click from the saddle becomes, once it is a bite.

### G4. The leap: 6 to 8 blocks forward without NMS

**The constants, READ in the 26.3 server jar:**

- `LivingEntity.travelInAir`: horizontal × `blockFriction × 0.91f`. The block friction is 1.0 when not
  `onGround()`, else the block's (default `0.6f`, `BlockBehaviour$Properties`). Vertical: `(y − getEffectiveGravity())
  × 0.98f`, with both drag modifiers at their default 1.0 (`Attributes.AIR_DRAG_MODIFIER`, `FRICTION_MODIFIER`), so
  `computeModifiedFriction` returns its input.
- Gravity 0.08 (`Attributes.GRAVITY`). The wolf's own `jump_strength` is 0.41999998688697815 (B5).
- **The order matters, READ:** `travelInAir` reads `onGround()` at offset 6, BEFORE it moves at offset 45. So on the
  tick a velocity is set while the wolf still stands, that tick's horizontal multiplier is `0.6f × 0.91f`
  (= 0.546000063419342, executed), not 0.91.

**EXECUTED** (`Leap.java`, `Leap2.java`, JDK 26.0.1, 2026-12-08). Level ground; T is the tick on which it is back at
or below its start height while falling, `MobPounce.leap`'s rule:

| launch up (b/t) | T | apex (blocks) | HELD horizontal for 6 / 7 / 8 | UNHELD, airborne first tick, 6 / 7 / 8 | UNHELD, grounded first tick, 6 / 7 / 8 |
|---|---|---|---|---|---|
| 0.42 (vanilla jump) | 12 | 1.2522 | 0.5000 / 0.5833 / 0.6667 | 0.7970 / 0.9299 / 1.0627 | 1.2203 / 1.4237 / 1.6271 |
| 0.5 | 14 | 1.7088 | 0.4286 / 0.5000 / 0.5714 | 0.7367 / 0.8595 / 0.9823 | 1.1350 / 1.3242 / 1.5133 |
| 0.6 | 16 | 2.3676 | 0.3750 / 0.4375 / 0.5000 | 0.6933 / 0.8089 / 0.9244 | 1.0729 / 1.2517 / 1.4305 |
| 0.7 | 18 | 3.1243 | 0.3333 / 0.3889 / 0.4444 | 0.6611 / 0.7712 / 0.8814 | 1.0264 / 1.1974 / 1.3685 |
| 0.8 | 21 | 3.9708 | 0.2857 / 0.3333 / 0.3810 | 0.6264 / 0.7309 / 0.8353 | |

- **HELD** is the Skreel's route (`MobPounce.leap`, `MobPouncer` lines 355 and 410): the horizontal velocity is set
  again every tick of the flight. The distance is then exactly T × speed, and the friction order cannot move it.
- **UNHELD** is one `setVelocity` and nothing after. Its distance depends on whether the launch tick is grounded, which
  is a 1.5× difference (the two right-hand columns). That turns on where our task runs relative to the wolf's own
  tick: UNVERIFIED, and only a boot settles it.
- **The rider changes none of it** (INFERRED: no passenger term was read in `travelInAir`). A rider steering by
  velocity every tick (fork 1 (b)) is already a held loop.
- The 26.1.2 value `MobPounce.AIR_DRAG` cites is the same float on 26.3 (READ above).

**Landing, READ:**

- The wolf's own fall damage is cancelled by our `onSummonDamaged` (D1).
- The RIDER takes the propagated fall (`Entity.causeFallDamage` → `propagateFallToPassengers`, D1). It is priced
  `floor(fallDistance + 1.0E-6 − safe_fall_distance)` × the multiplier (`LivingEntity.calculateFallDamage` and
  `calculateFallPower`), with `safe_fall_distance` 3.0.
- Our `VanillaDamagePolicy.forCause` REROUTES `FALL` through our health.
- **On level ground every launch in the table up to 0.8 does 0 damage** (`floor(apex + 1e-6 − 3)`, executed: −2, −2,
  −1, 0, 0). A leap off a ledge adds the drop, and then he is hurt.
- Whether the propagated fall distance is the wolf's or his own was not read beyond D1's call: INFERRED the wolf's.
- **SUPERSEDED 2026-12-18 (Ben's bug: "fall damage is delt to the player not the summon").** While he rides a summon,
  his FALL is cancelled and the summon's own FALL is taken into its HP (`SummonWorldDamage.RIDDEN_FALL`,
  `RiddenFallPriceTest`). READ that day (javap, 26.3): `LivingEntity.causeFallDamage` passes its own distance, after its
  own impulse check, to `Entity.causeFallDamage`, so the propagated distance IS the vehicle's. The two bullets above,
  and D1's fall row, are kept as the record of the code before that change.

### G5. The jump field while riding

- **READ:** `jump` is one of `Input`'s seven booleans (B2). It reaches `PlayerInputEvent` and `getCurrentInput()` on a
  change.
- **Vanilla uses a rider's jump only for a `PlayerRideableJumping` vehicle** (`handlePlayerCommand`, offsets 240-300:
  `canJump` / `handleStartJump` / `handleStopJump`, the horse's charged jump).
- `Wolf` extends `TamableAnimal` and implements `NeutralMob` only (READ), so **vanilla does nothing with his Space on a
  wolf.** The field is ours to read.
- The press arrives as a change from false to true, once. A held Space sends nothing more (B2). **A leap on the press
  is natural; a leap on a hold is not.**

### G6. Keeping and showing 2 s and 3 s cooldowns

- **Keeping, READ:** `CooldownTracker` (core) is keyed by `(caster, abilityId)` with a tick supplier: `isReady`,
  `ticksRemaining`, `trigger(caster, id, ticks)`, `reset`, `clear(caster)`. It is thread-safe and cleared at quit.
  - 2 s and 3 s are 40 and 60 SERVER ticks (multiples of 4, so on the input grid).
  - It is keyed by the PLAYER. Keyed by the rider, his bite cooldown follows him off the wolf; keyed by the wolf's UUID,
    it would not. **Who owns the bite's cooldown is a fork (fork 14).**
- **Showing, READ: the hotbar sweep.** `QuiverSweep` uses `HumanEntity.setCooldown(Key, int)` on a `use_cooldown`
  GROUP, so it sweeps one item.
  - **But a cooldown BLOCKS use** (`QuiverSweep`'s javadoc: `ServerPlayerGameMode.useItem` returns PASS while on
    cooldown, before `ItemStack.use`).
  - The Bukkit `PlayerInteractEvent` still fires first.
  - A sweep on the WHISTLE would stop its right-click (the recast) using the item. A bare hand has no item to sweep.
  - **So the sweep can show one cooldown on one item, and the bite and leap are not items.**
- **Showing, READ: the action bar.** `ActionBarHolds` (core) lets a message HOLD the stats bar for n ticks, re-sent on
  each of the stats bar's beats; a newer hold replaces an older one. A cooldown readout would be one more holder.
  A per-beat countdown would replace the stats line while it runs. **That collides with the mount notice (G7) and
  with every other hold.**
- Nothing reads a cooldown onto the action bar today (searched `paper/src/main`, no hit for a cooldown bar; a false
  absence is possible, `verification.md`).

### G7. The dismount notice and the player's own sneak key

- **READ in the pinned Adventure (`adventure-api` 5.2.0, which paper-api 26.3 pins):** `Component.keybind(String)`
  and `KeybindComponent`.
- **READ in the 26.3 client:** `KeybindContents.getNestedComponent` resolves the name through
  `KeybindResolver.keyResolver` ON THE CLIENT, and `KeyMapping.createNameSupplier` is that resolver.
- The sneak binding's name is `key.sneak`. The client's `en_us.json` reads `"key.sneak": "Sneak"` and
  `"key.keyboard.left.shift": "Left Shift"` (READ, the client's lang file).
- **So `Component.keybind("key.sneak")` shows each player HIS OWN sneak key**: "Left Shift" for the default, whatever
  he rebound otherwise. It is INFERRED that the resolver returns the bound key's name; `createNameSupplier`'s lambda was
  not read through. That is what Ben's "or something similar" allows.
- **Where it goes:**
  - (a) an `ActionBarHolds` hold (the S1-c route, as the pickaxe message): visible for its n ticks, stats bar back
    after;
  - (b) a chat line: permanent in his scrollback, no collision;
  - (c) a title or subtitle: larger, no collision with the bar.

  Ben's "any time you mount" says WHEN, not WHERE. **Fork 15.**

### G8. Every place the Bone Whistle's element is read

- **The wolf's hits, READ.** `SummonService` (line 109) passes `weapon.element()` into `spawn`, and `SummonStore`
  keeps it (E1 ruling: "a summon's hit is in the WEAPON's element"; `SummonDefinition` has no element by design).
  `SummonGoal` (line 126) hits with `summon.element()`. **Changing `bone_whistle.yml`'s `element:` to `kinetic`
  re-elements every wolf bite, and changes nothing else in the summon code.**
- **What the element does on a hit, READ:**
  - `nature.yml` declares only `display_name` and `damage_symbol` (`<green>✿</green>`);
  - `kinetic.yml` declares `display_name` and an empty `damage_symbol`;
  - neither declares `applies_status`. **So no status accrual changes. What changes is the damage symbol and
    the element's name and colour wherever they are drawn.**
- **Enchant eligibility, READ.** Two enchants gate on element:
  - `mana_burn` (`element: fire`): not this.
  - `kinetic_tremors`: `element: kinetic`, `class: universal`, `requires: wielder_hit`.
    - `WeaponDefinition.hasWielderHit` is false when EVERY trigger is a `summon` or `direct_summon` cast. The whistle's
      two are exactly those, so **as it stands a kinetic whistle is barred, as the Mini Golem Seeds are** (ruling K).
    - **But if the bite or the leap is authored as a whistle trigger of any other cast type, `hasWielderHit` turns
      true and Kinetic Tremors becomes rollable on the whistle.** That is a consequence of the authoring shape, not of
      the element alone. **Fork 16.**
- **Tests that pin it, READ:** `UniqueSlotContentTest.theUniquePoolIsKineticTremorsOnEveryKineticWeaponAndEmptyElsewhere`.
  - It asserts `19` kinetic weapons and `barredKinetic == [mini_golem_seeds]`. A kinetic whistle makes those 20 and
    `[bone_whistle, mini_golem_seeds]`, or puts it in `tremorKinetic` (fork 16).
  - Its `MASTER_POOLS` row `bone_whistle=unbreaking` stands while it is barred.
  - **That test must change with the element: a test file, so not in this branch** (STOP rule).
- **Gates:** the selftest scenarios that `rpg give bone_whistle` (`GATE-armor-sets`, `-blast-fungus`,
  `-blaze-lantern`, `-blink-tome`, `-bone-club`, `-held-target`, `-mini-golem`) use it as a summoner, not for its
  element. Whether any row's prediction quotes `element=nature` from a `SummonTrace.hit` line was not swept. **The next
  branch greps `element=nature` across `docs/gates` before it changes the element.**

### G9. A leap to close distance, in the guard

- **READ:** `SummonGuard.decide(def, him, summonAt, directed, held, candidates, now)` (core, line 91) decides only WHO is
  held: directed first, then the tiers, then drops for dead, gone and range. It returns a `Decision` of held, change,
  from, dropped, clearDirected and teleport. **It decides no movement.**
- Movement is `SummonGoal.tick`'s (lines 118-133):
  - with a target, `moveTo(victim, SPEED 1.0)`, then a hit when `distance <= REACH 2.0` and
    `now − lastAttackTick >= def.attackCadenceTicks()`;
  - with none, return or stop.
- `attack_cadence_ticks` is 20 in the wolf's file (one bite a second). The goal runs every other tick (B3 (iii)), so the
  cadence is met on even ticks only (INFERRED from B3's READ).
- **Note, not a ruling:** Ben's bite cooldown is 2 s, and the autonomous cadence is 1 s today. Whether the wolf on its
  own bites on the 2 s or keeps 1 s is the open question the amendment names. Ben question 2 is now that question.
- **So the leap sits beside the hit, not in `decide`.** It is a new movement branch after `decide` returns a held
  target: "held, beyond some distance, ready, on the ground → leap".
- **What it needs to know:**
  - the distance to the held target (have it);
  - its own leap cooldown (a per-wolf readiness, as `lastAttackTick` is);
  - `onGround` (Bukkit, have it);
  - a clear landing (line of sight, which `MobPounce` does not test either);
  - that no one is riding it (fork 4).
- **The pure part belongs in core as a rule like `MobPounce.inBand`, with a unit test.** The flight itself needs a
  20 Hz held loop (G4), which the 10 Hz goal cannot give. `MobPouncer`'s entity-scheduler pair loop is the shape
  already in the tree.

## THE FORKS

Nothing below is ruled. Each lean is CC's, for the seat to overrule.

### FOR THE SEAT (mechanism)

1. **HOW THE WOLF IS MOVED (the decider).** Vanilla gives him no control (B1), so the movement is ours.
   - (a) The pathfinder toward a point ahead (B3 (i)). Cost: block-node granularity, no clean strafe or stop, a path
     can be refused. Gain: step-up and jumping come free.
   - (b) Velocity every tick from his keys and yaw, `stopPathfinding()`, and `setJumping` for jump and step (B3 (ii)).
     Cost: we own speed, friction-feel, a full-block step and turning (`setRotation`). Gain: immediate, exact, any
     direction.
   - (c) (b) for the ground plane, with the pathfinder's jump. Untested complexity.
   - Excluded: an NMS controlling passenger (banned).
   - **Lean: (b).** It is the only route that can express "full control" (Ben's 2): a strafe, a stop, a reverse.
2. **WHERE THE LOOP RUNS.**
   - (a) Inside `SummonGoal` / a ride Goal: every other tick, 10 Hz.
   - (b) An every-tick task on the wolf's entity scheduler (`RepeatingTask` + `EntityTaskTarget`, as `MobPouncer`'s pair
     loop), started at mount and ended at dismount or removal.
   - **Lean: (b).** 20 Hz, Folia-shaped, and it dies with the body. The rider and his vehicle are always in one region
     (INFERRED), so his input is readable from the wolf's thread.
3. **WHAT READS HIS KEYS.**
   - (a) Cache an immutable snapshot from `PlayerInputEvent`, one per rider, cleared at dismount and quit.
   - (b) Poll `Player.getCurrentInput()` each tick.
   - (c) PacketEvents: a Netty thread, and the API already expresses it, so invariant 4 refuses it.
   - **Lean: (a).** (b) is simpler but cannot be driven by a selftest (F1). (a) costs one map and its clears.
4. **WHAT THE GOAL DOES WHILE HE RIDES.**
   - (a) It yields entirely: no target, no path, no `stopPathfinding()`.
   - (b) It still bites what is in reach but never paths.
   - (c) Unchanged: it would fight his control (E1).
   - **Lean: (a) for movement.** Whether it bites is Ben's (question 2 below). The cleanest form is a ride state in the
     store that the goal reads first.
5. **THE MOUNT.**
   - Who may mount: the owner only, or anyone.
   - Which event: the `HAND` event only (two events arrive per click, A1). Keep cancelling both, and mount from ours.
   - "Bare hand": the main hand empty, or both hands empty.
   - **Lean:** owner only, `HAND` event, main hand empty, both events cancelled as today. Mounting resets no attack charge
     (A1).
6. **THE DISMOUNT.**
   - Vanilla does Shift (C1), so build nothing for it.
   - Open: whether we dismount at the wolf's DEATH ourselves, as `MobPouncer.stopped` does, rather than leave him on the
     corpse for 20 ticks (C2).
   - Open: where a rider lands when the wolf is removed (a free spot near him, READ).
   - **Lean:** dismount at death ourselves.
7. **A RECAST FROM THE BACK** births the new wolf at his seat height and dismounts him (C2, E3).
   - Option: spawn it at the ground under him.
   - Option: refuse the recast while he rides (Ben's question 6).
   - **Lean:** ask Ben; if he keeps the recast, spawn at the ground.
8. **THE NUMBERS ARE CONTENT.**
   - A ridden speed, a jump strength and any ride flags go in `bone_whistle_wolf.yml`, never in Java (invariant 2).
   - The ridden speed should use the existing transient-modifier form (`MobPouncer`, `THE RIDDEN SPEED`).
   - Whether a summon is rideable at all is a per-summon key, since only the wolf starts (Ben's 4).
9. **THE TIER.** FULL, by reasons 1 (`paper/**/summon/**`, `RpgListeners.java`) and 5 (the first use of a mechanism).
   It will also be the first selftest to stage a mount on Ben, and whether the SAFETY rows apply depends on fork 10.
10. **FALL, SUFFOCATION AND WATER WITH HIM ABOARD** (D1, C2).
    - Leave all vanilla, or cancel the propagated fall for a summon's rider.
    - Dismount underwater ourselves, or not.
    - These shape how he feels, so they are also Ben's (questions 7 and 8).
    - **Lean:** keep vanilla until Ben answers.

*Forks 11 to 19 are the amendment's (G).*

11. **THE SIZE (G1).**
    - Options: `scale: 1.7647` (1.5 tall, executed), or a round `1.75` (1.4875) or `1.76` (1.496).
    - Either way the pathfinder sizes it 2 × 2 × 2, and it loses one-wide gaps, doors and one-high openings.
    - The seat goes to y 1.44, and a ridden pair needs about 3.24 of headroom, or he suffocates.
    - **Lean:** the figure that gives 1.5. Put the pathing cost to Ben (question 10) before it ships, not after.
12. **WHAT A LEFT-CLICK FROM THE SADDLE BECOMES (G3).**
    - (a) Every `PlayerArmSwingEvent` while he rides his wolf is the bite, and his own attack
      (`PrePlayerAttackEntityEvent`) is cancelled while he rides. One click is then one bite, never also a fist or
      a `Sic`.
    - (b) A bite only bare-handed, and the held item's left-click otherwise.
    - (c) A bite only with the whistle held.
    - **Lean: (a).** One meaning per click. Ben question 15 confirms it.
13. **THE BITE'S SHAPE (G2).**
    - (a) A cone at the WOLF's head and facing: `ConeShell.reached`, then the SUMMON hit per body (ruling K's hit).
    - (b) The nearest body takes 23, and the rest take a `SweepShare` of it.
    - The numbers (reach, arc, 23) go in the summon file. A sword's are `reach: 3.0`, `arc_degrees: 120` and
      `sweep: 0.5`, and vanilla's own sweep reaches 3 blocks around the player with a box 1 wide around the target
      (READ, G2). They are the natural placeholders for "about the same".
    - It needs a visual (Ben's 4). `frontPoints` already draws a cone's front.
    - **Lean: (a).** Whether each body takes 23 is Ben question 11.
14. **THE COOLDOWNS (G6).**
    - Who owns them: `CooldownTracker` keyed by the RIDER, or by the WOLF's body. Keyed by the wolf, the autonomous
      leap and the ridden leap share one clock.
    - The display: the hotbar sweep is out, because a cooldown blocks the whistle's use and a bare hand has nothing to
      sweep. The options are an action-bar hold (it collides with fork 15 and every other hold), a sound on a refused
      press, or nothing.
    - **Lean:** key by the wolf, with ids authored in the summon file. The display is Ben's (question 13).
15. **THE MOUNT NOTICE (G7).**
    - Use `Component.keybind("key.sneak")`, so each player sees his own key.
    - Where: an `ActionBarHolds` hold, a chat line, or a title.
    - **Lean:** a hold of about 60 ticks, the pickaxe message's route. Ben question 14 decides.
16. **WHERE THE BITE AND THE LEAP ARE AUTHORED (G8).**
    - (a) In the SUMMON's file, so the whistle keeps only its `summon` and `direct_summon` triggers, `hasWielderHit`
      stays false, and Kinetic Tremors stays barred (ruling K holds as it stands).
    - (b) As whistle triggers. Then `hasWielderHit` turns true, and Kinetic Tremors becomes rollable on a whistle
      whose hits are still its summon's, which contradicts ruling K's reason.
    - **Lean: (a).** It also keeps the 500th-summon shape: the moves belong to the body.
17. **THE LEAP'S MECHANISM (G4).**
    - (a) HELD, as the Skreel: horizontal velocity re-set every tick of a flight of T ticks. The distance is exact and
      independent of friction order.
    - (b) One `setVelocity`. Its distance varies 1.5× with whether the launch tick is grounded, which is UNVERIFIED
      without a boot.
    - The launch up is a content number. The table in G4 gives the horizontal speed for 6, 7 and 8 blocks at each
      launch. Every launch up to 0.8 hurts no rider on level ground.
    - Open: does he steer in the air, or is the line fixed at the launch?
    - **Lean: (a)**, with the line fixed at the launch (`MobPounce.leap`'s rule), and the numbers placeholders for Ben
      to feel.
18. **THE AUTONOMOUS LEAP (G9).**
    - It is a new branch in `SummonGoal` after `decide` returns a held target. Its pure rule goes in core, with a unit
      test first.
    - Its flight runs in a 20 Hz entity-scheduler loop (the `MobPouncer` shape).
    - It needs a band (how far before it leaps), the 3 s readiness, `onGround`, and "not ridden".
    - It shares a cooldown with the ridden leap or not (fork 14).
    - **Lean:** as stated, with the band in YAML (Ben question 16).
19. **THE SPLIT.**
    - Health, damage, scale and element are content, plus the `UniqueSlotContentTest` edit the element forces (G8).
      They could ship first as a LIGHT PR, if fork 11's pathing cost is accepted.
    - The ride, bite, leap and notice are FULL (fork 9).
    - **Lean:** split them, with the content PR first, so the rework's numbers are on Ben's server while the ride is
      designed.

### FOR BEN (what a player sees or feels)

1. When you ride your wolf, should it go the way you are LOOKING (W goes where you face), or should A and D TURN it like
   steering?
2. When nobody is riding it, how often should the wolf bite on its own: once a second as now, or every 2 seconds like
   your bite? And while you ride it, should it ever bite by itself, or only when you click?
3. How fast should the wolf run with you on it: the same as you walking, as fast as sprinting, faster?
4. Space now leaps. While you ride, should the wolf still be able to hop up a single block, or is the leap its only jump?
5. Should only you be able to ride your wolf, or anyone?
6. If you use the whistle's right-click while riding, should it call a fresh wolf (and drop you off), or do nothing
   until you get off?
7. If your wolf runs off a ledge with you on it, should you take fall damage?
8. If your wolf goes into deep water, should it throw you off, or should you stay on (and be able to drown)?
9. Should "bare hand" mean only your main hand is empty, or both hands?
10. At 1.5 blocks tall, the wolf will no longer fit through doors or one-block gaps when it follows you on its own, and
    riding it under a low ceiling can push your head into the blocks. Is that all right, or should it be a little
    smaller?
11. When your bite catches several mobs, should each take the full 23, or the first one 23 and the others less, the way
    a sword's sweep deals half?
12. Does the pounce itself hurt what the wolf lands on, or is it only movement?
13. How should you see that the bite (2 s) and the leap (3 s) are ready again: a timer above your hotbar, a sound, or
    nothing (the wolf simply will not bite or leap until it is ready)?
14. Where should "Press Left Shift to dismount" appear: above your hotbar for a few seconds, in chat, or large in the
    middle of the screen? (It will show your own key if you changed it from Shift.)
15. While you ride, should left-click always be the bite, whatever you hold, or only with an empty hand?
16. On its own, how far from a mob should the wolf be before it leaps at it?

## H. THE BUILD'S READS, BEFORE THE RIDE (2026-12-08, appended by the build brief's PR 4)

Appended, never edited above. The brief's five reads, a. to e., f. (his keys and the dismount event) and g. (the click's event, the scaled eye, Shift's dismount), each taken before R1 to R17 were coded, each marked READ (from a
pinned jar or our code, with the method named), INFERRED (reasoned from READ facts), or UNVERIFIED. Jars: the server is
`run/versions/26.3/paper-26.3.jar` (Mojang-mapped), the API `paper-api-26.3.build.273-stable.jar`, the client
`.minecraft/versions/26.3/26.3.jar`; `javap -c -p` from openjdk 26.0.1.

### H.a. Is a passenger's yaw applied every tick? READ: yes, while his packets arrive.

- READ, client, `net.minecraft.client.Minecraft.tick()`: calls `LocalPlayer.sendChanges()` on each client tick while the
  player is not removed.
- READ, client, `LocalPlayer.sendChanges()`: `if (isPassenger())` it sends `ServerboundMovePlayerPacket.Rot(getYRot(),
  getXRot(), onGround, horizontalCollision)` UNCONDITIONALLY (no change test, unlike `sendPosition()`, which sends a
  `Rot` only when the rotation moved), then a `ServerboundMoveVehiclePacket` only when the root vehicle
  `isLocalInstanceAuthoritative()`; otherwise it calls `sendPosition()`.
- READ, server, `ServerGamePacketListenerImpl.handleMovePlayer` passes every move packet that is not awaiting a teleport
  to `handlePlayerPositionChange`, whose FIRST branch is `if (player.isPassenger())`: `absSnapTo(player.getX(),
  getY(), getZ(), wrapDegrees(packet yaw), wrapDegrees(packet pitch))`, `ServerChunkCache.move(player)`, done. His
  position is kept; his yaw and pitch are the packet's.
- So R7's "each tick it turns the wolf to his yaw" reads a yaw that is at most one client tick old. **Agrees with R6 to
  R8: no STOP.**

### H.b. Does a mob moved only by its delta step up? Does a STEP_HEIGHT modifier reach maxUpStep? READ: yes and yes.

- READ, `LivingEntity.maxUpStep()`: `(float) getAttributeValue(Attributes.STEP_HEIGHT)`, raised to at least 1.0 only
  when `getControllingPassenger()` is a player. READ, `Entity.maxUpStep()`: 0 (a non-living entity never steps).
- READ, `Mob.getControllingPassenger()`: the first passenger only when the mob is not `isNoAi()`, that passenger is a
  `Mob`, and it `canControlVehicle()`; else null. **A player on the wolf is never its controller**, so its
  `maxUpStep` is its own STEP_HEIGHT attribute: a transient modifier on STEP_HEIGHT (R8) is what reaches it. (INFERRED
  from the above: without one, the ridden wolf steps 0.6, the attribute's default for a wolf, UNVERIFIED as a number.)
- READ, `Entity.collide(Vec3)` (Moonrise's `CollisionUtil`): after the plain collision, it tries a step when the body
  `onGround()` OR came down this move (`movement.y != collided.y && movement.y < 0`), AND it was blocked on x or z,
  AND `maxUpStep() > 0`. Nothing in it asks for a controller or an AI: **a delta written by `setVelocity` steps up
  exactly as a pathed move does.** Agrees with R8.

### H.c. Which calls turn a mob's body and head with a passenger aboard; does a control turn it back? READ.

- READ, API `Entity.setRotation(float, float)` -> `CraftEntity.setRotation` -> `Entity.forceSetRotation(yaw, false,
  pitch, false)`: `setYRot`, `setYHeadRot`, `setXRot`, `setOldRot`. NOT `yBodyRot`. Neither `LivingEntity` nor `Mob`
  overrides it. Nothing reads the passenger.
- READ, `BodyRotationControl.clientTick()`: while the mob `isMoving()`, `yBodyRot = getYRot()`; standing still, the body
  follows the head only after it has been stable a while.
- READ, `LookControl.tick()` (from `Mob.serverAiStep`): with no look target (`lookAtCooldown <= 0`) it turns
  `yHeadRot` toward `yBodyRot` by at most 10 degrees a tick, then clamps the head to the body.
- So: R7's every-tick `setRotation(his yaw, 0)` sets the yaw and the head each tick; while the wolf is moving the body
  takes the yaw the same tick; standing still, the look control pulls the head back by at most 10 degrees a tick until
  our next turn. INFERRED: a visual lag only, and only at rest. **Agrees with R7.** The yield (R4) leaves our goal's
  LOOK type unused; no vanilla goal exists to look elsewhere (`removeAllGoals`, the reads account section E).

### H.d. What `setVelocity` does each tick on a mob carrying a player. READ.

- READ, `CraftEntity.setVelocity(Vector)`: argument checks, then `entity.setDeltaMovement(Vec3)` and `syncVelocity =
  true`. It reads no passenger and no vehicle: on a mob carrying a player it is the same call as on any mob.
- INFERRED from H.b: the wolf is not client-authoritative (no controller), so the server moves it by that delta in its
  own `travel`, and its friction applies after the move; a delta re-written every tick is the distance moved that tick.
  UNVERIFIED in game: the gate's RW3 reads it.

### H.e. What a whistle left-click on a mob inside vanilla reach does today. READ, our code.

- READ, `WeaponLeftClickListener`'s own READ (26.3, `handlePunch`): the punch raises `PlayerArmSwingEvent(HAND)`, and
  `onArmSwing` fires the held weapon's `left_click`: the whistle's Sic (`direct_summon`, its ray and its order).
- READ, `RpgListeners.onPrePlayerAttack`: the attack packet records the swing for a mob victim, whatever is held.
- READ, `RpgListeners.onPlayerMeleeAttack`: the vanilla hit is set to `TOKEN_DAMAGE` (the flash and its i-frames) and
  floored so it cannot kill, then `WeaponFire.landVanillaMelee` lands nothing, because the whistle has no
  `vanillaMeleeTrigger` (ruling K: both its triggers are casts).
- So in the saddle, R10's bite replaces the Sic; the clicked mob, if within vanilla reach, ALSO takes today's token
  (a flash, no damage). INFERRED: the token sets vanilla i-frames, which our custom-HP hit does not read. **Not against
  R10, which governs the left-click path; recorded for the seat, not changed.**

**No read contradicts R6 to R8. Nothing here was coded against.**

### H.f. Where his keys come from (R5). READ.

- READ, `ServerGamePacketListenerImpl.handlePlayerInput`: `ensureRunningOnSameThread` (his own thread), then a
  `PlayerInputEvent(player, new CraftInput(packet input))` ONLY when the packet's input differs from
  `getLastClientInput()`. API `org.bukkit.Input`: forward, backward, left, right, jump, sneak, sprint. So R5's listener
  sees every CHANGE, on his thread, never a repeat; the seed at mount (`Player.getCurrentInput()`) covers keys already
  held when he got on.
- READ, `Entity.removePassenger(Entity, boolean)`: raises `VehicleExitEvent` (for a vehicle) and then
  `EntityDismountEvent(passenger, vehicle, cancellable)`; a cancelled dismount returns false. So every removal of a
  passenger, vanilla Shift or our eject, passes R11's one listener, which never cancels.

### H.g. Three more the code stands on: the click's event, the scaled eye, Shift's dismount. READ.

- READ, `ServerGamePacketListenerImpl.handleInteract`: for an entity in reach it raises ONE
  `PlayerInteractAtEntityEvent(player, entity, location, hand)` per packet (it extends `PlayerInteractEntityEvent` and
  shares its handler list), and returns before `interactOn` when it is cancelled. So `onSummonInteract` runs once per
  click per hand. UNVERIFIED: whether the 26.3 client sends a second, off-hand packet after a main-hand one that the
  server refused; if it does, R2 writes a `result=refused:hand` line for it (the hand check comes first).
- READ, `LivingEntity.tick` -> `refreshDirtyAttributes` -> `onAttributeUpdated(SCALE)` -> `refreshDimensions`, which
  sets `eyeHeight` from `getDimensions(pose)`. So after the body's first tick, `Entity.getEyeHeight()` is the scaled
  eye. INFERRED from the name: `getDimensions` applies the scale. A body is ridden only after a click, never on its first
  tick: R10's bite aims from `body.getEyeHeight()`.
- READ, `Player.rideTick`: server side, `if (wantsToStopRiding() && isPassenger()) { stopRiding(); if
  (!isPassenger()) setShiftKeyDown(false); }`; `Player.wantsToStopRiding()` is `isShiftKeyDown()`. And
  `handlePlayerInput` raises `PlayerToggleSneakEvent` and then `setShiftKeyDown(input.shift())` BEFORE it stores the
  input. So at Shift's `EntityDismountEvent` he is still sneaking: R11 reads `isSneaking()` for `reason=sneak`, and
  `Player.setSneaking(true)` (PR 5's driver) takes the same path on his next tick.
- INFERRED, UNVERIFIED: a quit fires `PlayerQuitEvent` before vanilla handles his vehicle, so our quit removal ejects
  him first (`reason=quit`). Not read; the gate reads no quit row.

## I. THE FAILED LEAP AND THE DELAY (2026-12-08, appended by the seat's brief on the boot of `50fa5119`)

Appended, never edited above. Each fact is marked READ (a pinned jar or our code, with the method named), INFERRED
(reasoned from READ facts) or UNVERIFIED. Jars: the server `run/versions/26.3/paper-26.3.jar` (Mojang-mapped), the API
`paper-api-26.3.build.273-stable.jar`, PacketEvents `packetevents-api-2.14.0.jar`, the client
`.minecraft/versions/26.3/26.3.jar`; `javap -c -p` from openjdk 26.0.1. That Ben's client is 26.3 is UNVERIFIED. The log
is `run/logs/latest.log` of the boot of `50fa5119` (first line `[12:53:10]`). **No NMS route is proposed: every one is
closed.**

### I.0. One server tick, in order. READ.

- READ, `MinecraftServer` run loop: `currentTick` (static) is incremented by 1, then `processPacketsAndTick(boolean)`.
  READ, `CraftServer.getCurrentTick()` returns `MinecraftServer.currentTick`: so every line we log inside tick T, and
  every packet handled in the wait after it, carries T.
- READ, `processPacketsAndTick`: `runAllTasksAtTickStart()` first, which drains queued packets
  (`PacketProcessor.executeSinglePacket()` in a loop), then `tickServer` -> `tickChildren`.
- READ, `tickChildren`, in this order: `CraftScheduler.mainThreadHeartbeat()`, `FoliaGlobalRegionScheduler.tick()`,
  then **`EntityScheduler.executeTick()` for every entity scheduler**, then each `ServerLevel.tick`, then
  `tickConnection()`, then `PlayerList.tick()`.
- READ, `ServerLevel.tick`: `ServerChunkCache.tick(…)`, whose `ChunkMap.tick()` is `newTrackerTick()` (the entity
  tracker, which sends what moved), **before** `EntityTickList.forEach` (every entity's own tick and move).
- READ, `MinecraftServer.pollTask()`: `packetProcessor.executeSinglePacket() | pollTaskInternal()`. It runs in
  `waitUntilNextTick()` (`managedBlock`). **So a packet is handled either in the wait between ticks, as it arrives, or
  in the next tick's start drain. Never inside the entity schedulers or the world's tick.**
- READ, `PacketUtils.ensureRunningOnSameThread` -> `PacketProcessor.scheduleIfPossible`: the Netty thread only queues
  the packet. `handlePlayerInput` and its `PlayerInputEvent` run on the server thread (the account's B2, H.f).

### I1. Why RW4's leap read `landed` on its launch tick, and RW2's did not. READ, except where marked.

- READ, `EntityScheduler.schedule`: a task is due at `tickCount + max(1, delay)`. READ, `EntityScheduler.executeTick`:
  `tickCount += 1`, then it runs the tasks due at the new count. **So a delay-1 task runs at that entity's NEXT
  `executeTick`, whatever the server tick.** Our `PaperScheduler.onEntityLater` is `entity.getScheduler().runDelayed(…,
  max(1, delay))`, and `RepeatingTask.start` arms the first run through it, never inline (READ, our code).
- READ, `SummonLeaps.launch`: it sets the launch velocity, then starts the flight's `RepeatingTask` with period 1 on the
  wolf's `EntityTaskTarget`. Its first run is n = 1, and `SummonLeap.end(1, ticks, body.isOnGround())` returns LANDED
  whenever the body is on the ground.
- **THE FAILURE, READ from the order above.** The flight's first run is the wolf's next `executeTick`. If no
  `ServerLevel.tick` falls between the launch and that run, the wolf has not moved: it is still on the ground, and the
  flight ends LANDED with `travelled=0.000`. A launch from the saddle comes from `PlayerInputEvent`, which is handled in
  the start drain or in the wait (I.0). Both are before the next `executeTick` pass, and no world tick lies between them.
  **So every ridden leap ends on its first run, before it has moved.**
- **RW7, under his own hands, as the log reads:** 10 ridden launches; 6 ended on the launch tick (`3180`, `4051`,
  `4286`, `4429`, `4837`, `5043`) and 4 on the next (`3100`→`3101`, `3249`→`3250`, `3973`→`3974`, `4366`→`4367`). INFERRED: the same-tick
  ones were drained at the tick's start, and the next-tick ones were handled in the wait after a tick. Either way no
  world tick came between the launch and the end.
- **RW4, driven:** `ride_input` is a synthetic `PlayerInputEvent` (READ, `SelfTestRide`), fired from the selftest's step,
  which runs on HIS entity scheduler (READ, `SelfTestRun.advance` is scheduled `onEntity(player, …)`). Launch and end
  both read tick `2152`. INFERRED: his scheduler ran before the wolf's in that tick's pass, so the wolf's `executeTick`
  came next, before any world tick. INFERRED, and consistent with the probe: the ride loop, on the wolf's scheduler and
  armed earlier, ran before the flight's first run and wrote nothing (in flight). The world tick then moved the wolf one
  tick at the launch speed, 0.5, so the probe read `body_at=107.000` from `106.50`.
- **RW2, on its own:** the launch comes from `SummonGoal.tick` (READ, `leapAt`), a Paper `Goal`. INFERRED from the
  account's B3 (a goal runs in `Mob.serverAiStep`): the goal runs inside the wolf's own entity tick, within
  `ServerLevel.tick` at 1778, and the wolf moves by the launch velocity in that same tick (INFERRED: the AI step precedes
  the move in `aiStep`, not re-read). The flight's first run is the next tick's `executeTick`, after a move. So the wolf
  is airborne at n = 1, and the flight ran its 14 ticks: launch `1778`, `leap-end … reason=landed tick=1792`.
- **The cause is when the launch happens, not where its code lives.** The driven path and the real path fail for the
  same reason: a launch between the wolf's last move and its next `executeTick`.

### I2. The delay, link by link, for a key press of a rider on a mob he does not control

- **a. The packet to `PlayerInputEvent`.** READ (B2): his client sends `ServerboundPlayerInputPacket` in
  `LocalPlayer.sendChanges`, once per client tick, and only when a key changed. READ (I.0): the server's Netty thread
  queues it, and the server thread handles it in the wait between ticks, as it arrives, or in the next tick's start
  drain. `PlayerInputEvent` is raised there, on the server thread (READ, `handlePlayerInput`).
- **b. The event to our velocity write.** READ, `SummonRides.input`: the event only stores his keys
  (`ctx.summons().input`). The write is the ride loop (`SummonRides.loop`, a period-1 `RepeatingTask` on the wolf's
  scheduler), which runs in the next `executeTick` pass. READ (I.0): that pass is **before** `ServerLevel.tick`, so the
  wolf moves by the new velocity in the same tick's entity tick. Drained at tick T's start: written and moved in T.
  Handled in the wait after T: written and moved in T + 1. **No server tick is skipped.**
- **c. The server to his client.** READ, `ChunkMap.addEntity`: a tracked entity's `UpdateInterval` is
  `periodic(EntityType.updateInterval())`, and its `trackDelta` is `EntityType.trackDeltas()`. READ, `EntityTypes`: the
  WOLF builder sets no `updateInterval`, and READ, `EntityType$Builder.<init>`: the default is **3**, with `trackDeltas`
  true. READ, `ServerEntity.sendChanges`: position, rotation and motion are sent only when `forceStateResync`,
  `needsSync`, `UpdateInterval.test(tickCount)` (READ, `UpdateInterval$2.test`: `tickCount % 3 == 0`), or dirty entity
  data. Then `createMovePacket` sends a relative `ClientboundMoveEntityPacket` (`Pos`/`PosRot`/`Rot`) or a
  `ClientboundEntityPositionSyncPacket` (how it chooses was not read), when the position moved more than a threshold or
  `tickCount % 60 == 0`. Separately, **every tick**, if
  `Entity.syncVelocity`: a `ClientboundSetEntityMotionPacket` to the tracking players and the entity itself.
  READ, `CraftEntity.setVelocity`: `setDeltaMovement`, then `syncVelocity = true` (and H.d). **So our every-tick
  `setVelocity` sends a motion packet every tick, and the wolf's POSITION goes out every 3rd tick.** The tracker runs
  before entities move (I.0), so a move in tick T is first seen by the tracker at T + 1, and sent at T + 1 to T + 3.
  **A player passenger changes none of this** (READ, `sendChanges`: its only rider tests are the entity's own
  `isPassenger()`, for HIS entity, and the passenger list, which sends `ClientboundSetPassengersPacket` when it changes).
- **d. His client.** READ, client, `ClientPacketListener.handleSetEntityMotion` -> `Entity.lerpMotion` ->
  `setDeltaMovement` only. READ (B4): his client does not simulate the wolf's movement, so **the motion packet does not
  move the wolf on his screen; only position packets do.** READ, client, `LivingEntity.createInterpolationHandler` ->
  `SteppedInterpolationHandler.create` -> `AbstractInterpolationHandler(entity, entity.getType().updateInterval())`:
  **a wolf's position is eased over 3 client ticks**, one step a tick (`doInterpolate` -> `setPos`). READ, client,
  `Entity.rideTick` -> `vehicle.positionRider(this)`: he is placed on the wolf's eased position each tick. READ, client,
  `Camera.alignWithEntity`: the camera is at `Mth.lerp(partial, xo, x)` of HIM, plus his eye height. **So his camera
  rides the eased position.** His view's rotation is his own and local, so **turning is immediate; only travel lags.**
- **The budget, in ticks (1 tick = 50 ms). Network time each way is excluded (UNVERIFIED; the dev server is local).**

| link | best | worst | marker |
|---|---|---|---|
| key -> packet (his client's next tick) | 0 | 1 | READ (B2) |
| a. packet -> `PlayerInputEvent` | 0 | 1 | READ (I.0) |
| b. event -> velocity written and the wolf moved | 0 | 1 | READ (I.0, `SummonRides`) |
| c. the move -> its position packet sent | 1 | 3 | READ (`sendChanges`, interval 3) |
| d1. the packet -> handled by his client | 0 | 1 | INFERRED (its `PacketProcessor` drain was not read) |
| d2. first eased step on his screen | 1 | 1 | READ (`SteppedInterpolationHandler`) |
| d3. the eased position reaches the sent one | +2 | +2 | READ (3 steps) |
| **first visible motion** | **2** | **8** | the sum of the bounds above, not a measurement |
| **the full position** | **4** | **10** | the same |

  **The largest term is the wolf's own `updateInterval` of 3, paid twice:** up to 3 ticks waiting for a send, then 3
  steps of easing. Both come from the same `EntityType.updateInterval()` (READ, server and client).

### I3. The levers, each READ, none built

- **(L1) Write the velocity in the input handler itself.** Saves **0 ticks**: the ride loop already writes before the
  world tick that moves the wolf (I.0, I2 b), so both reach the same move. It risks a second writer of the wolf's
  velocity besides the ride loop. Tier: FULL, reason 1 (`paper/**/summon/**`). **Not worth building.**
- **(L2) A per-entity send interval.** READ, paper-api 26.3: `Entity`, `LivingEntity`, `Mob` and `Player` offer no
  update-interval, tracking-interval or interpolation setter (`getTrackedBy`, `isTrackedBy`, `getTrackedPlayers` only).
  The only route is NMS: **closed.**
- **(L3) A forced position send each tick through the API: `teleport` the wolf to its own position.** READ, paper-api:
  `teleport(Location, TeleportFlag…)` with `TeleportFlag.EntityState.RETAIN_PASSENGERS` exists. UNVERIFIED: that a
  teleport sets `needsSync` or `forceStateResync` (and so forces a send at the next tracker run), and what it does to
  his seat and to the client's easing. It would save up to 2 ticks of link c. It risks dismount or seat jitter and a
  teleport event every tick. Tier: FULL, reason 1 (`paper/**/summon/**`), and reason 5 (no shipped code teleports a ridden
  mob every tick).
- **(L4) A position packet of ours, to the players tracking the wolf.** READ, PacketEvents 2.14.0:
  `WrapperPlayServerEntityPositionSync`, `WrapperPlayServerEntityTeleport`, `WrapperPlayServerEntityRelativeMove`,
  `WrapperPlayServerEntityRelativeMoveAndRotation` and `WrapperPlayServerEntityVelocity` exist. It would save up to 2
  ticks of link c. His client still eases each update over 3 steps (READ, d), so d is not shortened. Risks: READ, client,
  `handleEntityPositionSync` re-bases the entity's `VecDeltaCodec` (`setBase`) and `handleMoveEntity` decodes the
  server's relative moves against that base. INFERRED: our absolute packets and the server's relative ones disagree
  about the base, and the wolf jitters. It is also a hand-written packet that breaks on protocol changes (invariant 4).
  Tier: FULL, reason 1 (`paper/**/packet/**` or `summon/**`) and reason 5 (the first entity-position packet we send).
  It adds no listener, so not reason 3.
- **(L5) Not a lever, a design fork: a body his client predicts.** READ (B1, B4): a wolf is never his controller, so
  his client never simulates it; INFERRED from the same reads, a body that IS player-controlled (`Mob.getControllingPassenger`
  answering the player) is local-authoritative, and would remove links a to d entirely. For a wolf it is NMS: **closed.** Another
  entity type would change what Ben sees.

### I4. His stand at 104.418. From the log

The order, for RW1 (RW2 is the same, step for step). Only the `RIDEPROBE` lines carry a tick:

1. `CMD /tp @s ~ ~ ~ -90 0`: `Teleported BaronVonYeetus to 104.500000, 201.000000, -3.500000`; wait 1.
2. `DRIVE use …`: `MOBSEED 508f45dc-… wolf … at=104.50 201.00 -3.50 stand_d=0.00`; `SUMMON spawn … at=104.50 201.00
   -3.50`. **The wolf is born on his feet.** Wait 2.
3. `DRIVE return 104.50 201.00 -3.50`: `Teleported … to 104.500000, …`; wait 2.
4. `CMD /execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`: `Teleported … to 104.500000, …`; wait 2.
5. `CMD /tp @e[type=minecraft:wolf,…] ~2 ~ ~0 -90 0`: `Teleported BaronVonYeetus's Wolf to 106.500000, …`; wait 5.
6. `RIDEPROBE … him=104.418 201.000 -3.500 body_at=106.500 … tick=1584` (RW2: the same `him=104.418`, `tick=1771`).

- READ from the log: he stood at 104.500 after the step-4 teleport and read 104.418 five ticks after step 5, with no
  teleport of him between. The wolf (scale 1.6, READ in `SUMMONPROBE scale=1.600`) shared his feet from step 2 to step 5.
- **INFERRED, not READ:** the overlapping wolf pushed him west (entity push), and his client carried the push after the
  wolf left. The same 0.082 in both rows fits a deterministic push. No line records a push, and his position is his
  client's.
- Consequence, READ: b1 was summoned `~9` from his 104.418, at 113.418 (`MOBSEED … at=113.42`), so the leap's distance was
  6.918 and its travel 5.418 (the gate's ruling 3).

### I5. The forks, for the seat. Nothing ruled

**The failed leap (ruling 4):**

- **(F1) End LANDED only after the body has left the ground once.** `SummonLeap.end` takes an "airborne seen" flag that
  the flight sets on its first run off the ground. It is pure core, unit-testable, and independent of when the launch
  happens. It needs a cap for a leap that never leaves the ground (a wall in front): the existing TIME end covers it.
- **(F2) The saddle's jump only marks the press, and the ride loop launches it** from inside the wolf's own
  `executeTick`, so the flight's first run is a tick later, after a move. That is the goal's timing. It moves the launch
  up to one tick later than the press.
- **(F3) Skip the end check on a run where the body has not moved since the launch.** It works, but it reads position
  equality, which is weaker than F1.
- **CC's lean: F1.** It makes the rule true whatever thread or pass launches, and RW4R can bind it with a unit test plus
  the boot.

**The delay (Ben's words):**

- **(D1) Build nothing for latency; ask Ben again on the fixed leap** (ruling 6), with I2's budget in mind. Turning is
  already immediate; travel lags 2 to 8 ticks before it shows.
- **(D2) L4, our position packets each tick:** up to 2 ticks saved, a jitter risk, a hand-written packet.
- **(D3) L3, a teleport in place each tick:** up to 2 ticks saved if UNVERIFIED parts hold; its seat risk must be read
  on a boot first.
- **(D4) A body his client predicts (L5):** the only fork that removes the round trip, and it changes the creature. Ben's
  call, not the seat's.
- **CC's lean: D1 first.** L1 saves nothing, and L3 and L4 save at most 2 of the 8 worst-case ticks while adding risk.
  Ben has not yet said what his "other changes" are. If they move the design, D4 may come up with them.

## J. THE FIX ROUND'S READS (2026-12-08, appended by the seat's brief "RIDEABLE WOLF, THE FIX ROUND", PR `ride/j-saddle-click`)

Appended, never edited above. Each fact is marked READ (a pinned jar or our code, with the method named), INFERRED or
UNVERIFIED. The server jar is `run/versions/26.3/paper-26.3.jar` (Mojang-mapped, SHA-256 `8f7a7e5bcf7c0554866b8786aa91255355f4e2f51c7b37dfb04c28a4b6488de8`), the API
`paper-api-26.3.build.273-stable.jar`; `javap -c -p` from openjdk 26.0.1. Offsets are bytecode offsets in the named method.

### J1. S4: the Bukkit interact event is raised before the item-cooldown check. READ on 26.3: SAME as `QuiverSweep` records for 26.1.2

**MARKER: S4 READ SAME, 2026-12-08.**

- READ, `ServerGamePacketListenerImpl.handleUseItem`: `CraftEventFactory.callPlayerInteractEvent` at offset **259** (the
  air form) and at **392** (the block form, when the clip hit a block out of reach), then `ServerPlayerGameMode.useItem` at
  **519**. The method reads no cooldown: a case-blind grep for `cooldown` over its 257 disassembled lines counts **0**
  (control: the same grep over the whole class counts 1, a `getCooldowns` in `wasBlockPlacementAttempt`).
- READ, `ServerPlayerGameMode.useItem`: `getCooldowns().isOnCooldown(stack)` at **15 to 19**, returning `PASS` at 25,
  before `ItemStack.use` at 52. So the sweep blocks vanilla's use, after our event. (26.1.2's offsets, in `QuiverSweep`:
  the event at 252, `useItem` at 512, `isOnCooldown` at 22. The order is the same.)
- READ, beyond the brief, the BLOCK path, `ServerPlayerGameMode.useItemOn` (a right click on a block in reach):
  `isOnCooldown` at **84 to 88** comes BEFORE the event, but its answer is only stored (local 9) and passed INTO
  `callPlayerInteractEvent` at **120** as its second boolean; nothing returns on it. READ,
  `CraftEventFactory.callPlayerInteractEvent(Player, Action, BlockPos, Direction, ItemStack, boolean, boolean, InteractionHand, Vec3)`:
  that boolean only sets `setUseItemInHand(DENY)` (203 to 213), and `callEvent` at 223 is unconditional. So a block
  click under the sweep still raises the event, with `useItemInHand` DENY.
- READ, our code: `RpgListeners.onRightClick` is `@EventHandler` without `ignoreCancelled`, and reads neither
  `useItemInHand()` nor `isCancelled()` before `WeaponFire.attempt`; outside `selftest/`, paper's main sources call no
  `getCooldown(`, `hasCooldown(` or `isOnCooldown(`. **So "Call the Wolf" casts under the sweep on both paths.** Held by
  `BiteSweepWiringTest.theCastPathReadsNoItemCooldown_soTheSweepCannotBlockCallTheWolf`, which goes red if either changes.

### J2. P1's premise: what his own attack with the Bone Whistle does today. READ, and it does not hold. STOP for the seat

**MARKER: P1 STOPPED, 2026-12-08. P1 is NOT coded in this PR.** The brief: "A READ that contradicts a rule here: STOP
before coding that rule, and report. Do not rule it yourself."

- READ, `WeaponItems.mint`: a weapon with no `vanillaMeleeTrigger` gets the melee suppressor,
  `ATTACK_DAMAGE` `ADD_NUMBER` `VANILLA_MELEE_SUPPRESSION` (−1.0) on `MAINHAND`. A player's base is 1.0
  (`VANILLA_BASE_ATTACK_DAMAGE`), so **his attack damage with the whistle in hand is 0**. The whistle has no vanilla melee
  trigger: both of its triggers are casts (ruling K).
- READ, `net.minecraft.world.entity.player.Player.attack(Entity)`:
  - **14 to 42**: `PrePlayerAttackEntityEvent`; cancelled, it returns (474).
  - **60 to 67**: local 4 is `getAttributeValue(ATTACK_DAMAGE)`. **96 to 111**: local 9 is the charge times
    (`getEnchantedDamage` − local 4), the VANILLA enchantments' bonus.
  - **124**: `onAttack`, which raises `PlayerAttackEntityCooldownResetEvent`.
  - **149 to 160**: `if (local4 > 0 || local9 > 0)`, else straight to **470** (`postPiercingAttack`) and return.
  - So at 0, and with no vanilla enchantment: no `hurtOrSimulate` (349), no knockback (365 to 388), no
    `attackVisualEffects` (418), no sweep (404). **Nothing lands on the victim: no token, no flash, no knockback, no
    i-frames.**
- READ, `RpgListeners.onPlayerMeleeAttack`: the token (`TOKEN_DAMAGE`) is set on an `EntityDamageByEntityEvent`, which the
  path above never raises. The reads account's H.e inferred a token on the clicked mob; at attack damage 0 it does not
  happen.
- READ, the logs of earlier boots (`run/logs/*.log.gz`), `GATE-summoner` SM3D and SM3DR, the whistle held:
  `DRIVE attack Player#attack target=… zombie d=2.000 charge=1.000 attack_damage=0.000`, then
  `DRIVE attack NO_DAMAGE_EVENT attack_damage=0.000: Player.attack raises no damage event with no attack damage; hold a melee weapon`.
- What his attack does today with the whistle: our `onPrePlayerAttack` stashes a swing (`meleeHits.record`); vanilla's
  `onAttack` raises the attack-strength reset event. INFERRED: a token would land only if something raised his vanilla
  `ATTACK_DAMAGE` above 0 (a Strength effect, or a vanilla enchantment on the item). Whether any of our content can do
  that was not read.
- **What it means for the brief, for the seat to rule:**
  - P1's cancel would change no visible hit on the victim for the shipped whistle.
  - RW4R's CONTROL ("the same attack after he is off leaves it") would read the same as the test. A row built that way
    measures its fixture.
  - Ben's 1 ("the Bone Whistle acts as a sword, what ever target the player hits with it where the attack originates")
    is then not READ to be his own attack. One fact, from the log of `50fa5119`'s RW7, no inference drawn: his first
    saddle bite read `SUMMON bite … ridden=true yaw=-65.98 hits=0`; the row read 33 `SUMMON bite` lines, 9 of them
    `ridden=false`, and 5 `SUMMON hit` lines, every one on the Knell (the gate's READINGS, RW7, as quoted there).

## K. THE BITE JUDGED ON THE LEVEL (2026-12-08, appended by the seat's "AMENDMENT 2 TO THE FIX-ROUND BRIEF", PR `ride/k-bite-level`)

Appended, never edited above. Each fact is marked READ (a pinned jar or our content, with the method named), EXECUTED
(a test or jshell, named) or INFERRED. The server jar is `run/versions/26.3/paper-26.3.jar` (Mojang-mapped, SHA-256
`8f7a7e5bcf7c0554866b8786aa91255355f4e2f51c7b37dfb04c28a4b6488de8`, the same bytes J names; its manifest reads
`Implementation-Version: 26.3-273-f9a9898`, `Build-Number: 273`, matching `pom.xml`'s `paper.version`
`26.3.build.273-stable`); `javap -c -p` from openjdk 26.0.1.

### K1. The Knell's eye height. READ, then EXECUTED

**MARKER: KNELL EYE READ 3.359999895095825, 2026-12-08.**

- READ, our content, `content/mobs/knell.yml`: `base_entity: wither_skeleton`, `scale: 1.6`.
- READ, `net.minecraft.world.entity.EntityTypes.<clinit>`, offsets **6949 to 7003** (the WITHER_SKELETON entry):
  `Builder.of(..., MONSTER)`, `fireImmune`, `immuneTo(WITHER_SKELETON_IMMUNE_TO)`, `sized(0.7f, 2.4f)` (6972 to 6977),
  `eyeHeight(2.1f)` (6980 to 6983), `ridingOffset(-0.875f)`, `clientTrackingRange(8)`, `notInPeaceful`.
- READ, `net.minecraft.world.entity.monster.skeleton.WitherSkeleton` (`javap -p`): it declares no `getDimensions`,
  `getDefaultDimensions` or eye-height method, so the type's dimensions stand.
- READ, `LivingEntity.getDimensions(Pose)`, offsets **13 to 22**: `getDefaultDimensions(pose).scale(getScale())`.
  `EntityDimensions.scale(float, float)`, offsets **19 to 39**: a new `EntityDimensions` of `width x w`, `height x h`,
  `eyeHeight x h`, in FLOAT. So the scale attribute scales the eye height.
- EXECUTED, jshell (openjdk 26.0.1): `2.1f * 1.6f` is `3.36` as a float and **3.359999895095825** widened to a double.
  `SummonBiteTest.KNELL_EYE` is that expression, and `w3_theKnellsEyeIsTheFloatTheServerHolds` asserts the double.
- INFERRED, not read: that `Entity.getEyeHeight()` (Bukkit) returns this float widened. The snapshot's `eyeHeight` comes
  from it (`BukkitCombatant`). The figures below do not depend on the last digits.

### K2. The executed figures of W3 (`SummonBiteTest`, the SHIPPED bite: reach 3.0, arc 120, vertical 1.0)

The wolf's feet at the origin, its scaled eye 1.088 (0.68 x 1.6, `GateRideableWolfNumbersTest` asserts `1.088` on the
shipped wolf), facing +x (yaw -90). Every body is a MOB-side body of the Knell's eye height. That the shipped file carries
exactly this bite is asserted by `SummonLoaderBiteTest.theShippedWolfLoadsExactlyThisTestsBite`.

| figure | read | test |
|---|---|---|
| level 1.0, 1.5 and 2.5, at 0, 45, 59, -45, -59 degrees | bitten, all 15 | `w1a_theArcIsOnTheLevel_59DegreesInAnd61Out_atEveryDistance` |
| the same three distances at 61 and -61 | not, all 6 | the same |
| feet on its feet; 5e-7 behind | bitten (no direction) | the same |
| 2e-6 behind (control) | not | the same |
| level 3.0 straight ahead | bitten (inclusive) | `w1b_theReachIsFeetToFeetOnTheLevel_3InAnd3Point01Out` |
| level 3.01 | not | the same |
| level 2.9, its feet 2.0 up | bitten (the rise uses no reach) | the same |
| feet 1.0 above the wolf's top (y 2.088) | bitten | `w1c_theHeightBand_oneBlockAboveItsTopAndOneBelowItsFeet` |
| feet 1.01 above its top | not | the same |
| its top 1.0 below the wolf's feet | bitten | the same |
| its top 1.01 below | not | the same |
| level 1.0 raised 2.0, and level 1.5 on the ground | the 1.0 first (the 3D order is the reverse: 4.387 against 2.722 from the eye, EXECUTED in jshell) | `w1_nearestFirstByLevelDistance` |

**THE DEFECT ON RECORD, 2026-12-08.** A Knell-height body at level 1.2, straight ahead: the WITHDRAWN rule
(`ConeShell.reached` from the wolf's eye, the shipped reach 3.0 and arc 120, inner bound `NEGATIVE_INFINITY`) answers
**not reached**, and W1 bites it. Asserted by `w3_theDefectOnRecord_theWithdrawnConeMissesAKnellAtLevel1Point2_W1BitesIt`.
EXECUTED, jshell, the why: the rise from the wolf's eye to its sight point is **2.271999895095825**; the angle above the
level facing is **62.1583728375403** degrees against the 60 either side; the 3D distance is **2.5694325294343576**, inside
the reach. So the arc alone refused it.

### K3. The mutations (each on a pristine copy of `SummonBite.java`, restored by `cp` and compared byte-identical by `cmp`)

| deleted | red, by name (`./mvnw -pl core test`, 3296 run) |
|---|---|
| a, the arc line | `w1a_theArcIsOnTheLevel_59DegreesInAnd61Out_atEveryDistance`, `behind_beyondTheReach_andOutsideTheArc_areNotBitten` |
| b, the reach line | `w1b_theReachIsFeetToFeetOnTheLevel_3InAnd3Point01Out`, `behind_beyondTheReach_andOutsideTheArc_areNotBitten` |
| c, the height line | `w1c_theHeightBand_oneBlockAboveItsTopAndOneBelowItsFeet` |
| c's above-half alone | the same, by its message `feet 1.01 above its top: NOT` |
| c's below-half alone | the same, by its message `top 1.01 below its feet: NOT` |
| the level sort | `w1_nearestFirstByLevelDistance`, `everyMobInsideTheConeIsBitten_nearestFirst` |

And on `SummonLoader.java`, W2: `vertical` dropped from the required numbers reds
`SummonLoaderBiteTest.w2_theBlockWithoutVerticalIsRefused_andANegativeOne` (its missing-key refusal).
