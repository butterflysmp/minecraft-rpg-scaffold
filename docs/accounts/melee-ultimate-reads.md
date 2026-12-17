# THE FIRST MELEE ULTIMATE: THE READS (2026-12-15)

**Status:** written 2026-12-15 on `melee/d-ultimate-reads`, from the seat's read brief of the same day ("THE FIRST REAL
MELEE ULTIMATE"). Reads only: nothing here is built, and nothing was read on a running server. Each entry is marked
**READ** (the jar or file and the method or section named), **EXECUTED** (a scratch program, figures pasted from its
output), **INFERRED**, or **UNVERIFIED** (with the one observation, on the boot named, that would settle it).

**The instruments.**

- **Server:** `javap -c -p` (`C:\Users\Neb91\.jdks\openjdk-26.0.1\bin\javap.exe`) on the classes of
  `run/versions/26.3/paper-26.3.jar`. Its manifest reads `Implementation-Version: 26.3-273-f9a9898`, `Build-Number: 273`,
  the build `pom.xml` pins (`paper.version 26.3.build.273-stable`). Offsets are bytecode offsets in the method named.
- **API:** `javap` on `paper-api-26.3.build.273-stable.jar`, from the local Maven repository.
- **CLIENT:** where a line says CLIENT, Ben's `.minecraft/versions/26.3/26.3.jar`, read-only.
- **EXECUTED:** `LaunchSim`, `FloatSim` and `OrderSim`, scratch Java run with JDK 26.0.1, never committed.
  - The constants are the READ ones below.
  - **The control:** `LaunchSim` gives vanilla's jump strength `0.41999998688697815` an apex of **1.2522**, the figure
    `rideable-summons-reads.md` G4 executed independently.
- **Our code:** cited by class and section, never by line.

**Where the brief's paths live.** The brief names `content/abilities/...`, `content/builds/...`, `content/world_damage.yml`
and `content/fights/dragon.yml`. In the repo they are under `paper/src/main/resources/content/`.

**The design read against.** S1 to S6 of the brief, unchanged. Where a read disagrees with one, it says so under
**AGAINST THE DESIGN** and goes on.

---

## THE SHORT ANSWERS

| Q | the answer | how sure | the pick |
|---|---|---|---|
| Q1 | Two server signals: `PlayerInputEvent` (his keys, on a change) and Paper's `PlayerJumpEvent` (a guess from movement, raised before the server repeats the jump). Vanilla's hop is decided on his client. The server cannot cancel it without pulling him back, but it can REPLACE it: a transient `JUMP_STRENGTH` modifier makes his own jump the launch. | READ, both jars | Make his own jump the launch: the `JUMP_STRENGTH` attribute route. A launch counts only when `PlayerJumpEvent` fires while his input holds jump. |
| Q2 | **1.1848 blocks a tick** up reaches 8.0 blocks, on tick 14. The flight kick allows 80 ticks of rising or slow falling; this uses about 14 + 7. "Moved too quickly" needs about 10 blocks in one packet. Ben's host needs no setting changed. | EXECUTED from READ constants; the client's own height is UNVERIFIED | 1.1848 as jump strength, a seat placeholder pending a boot read |
| Q3 | Five ways. A transient `GRAVITY` modifier, with `AIR_DRAG_MODIFIER` for steering, is the clean one: no icon, nothing saved. Slow falling resets the fall distance each tick, and that breaks our fall-damage mark. Levitation cannot go down: its amplifier is clamped to 0..255. | READ + EXECUTED | GRAVITY (+ AIR_DRAG) modifier |
| Q4 | Every FALL event is rerouted through our health unless a `SafeLandings` mark cancels it. The mark already covers Sunder's leap and slam. It clears early if the fall distance returns to 0 mid-air. | READ | One mark, armed at the launch and re-armed with the crash's hook |
| Q5 | Every stone input meets in `StoneCaster.cast`. `RecastTracker` is a per-player timed window; Sunder's `LandingHook` is a two-stage ability. Nothing shows a window on the action bar today. | READ | A per-player window that `StoneCaster` asks first, before the recast tracker |
| Q6 | `AbilitySchema.parseCost` refuses Strength on every ability (ST5): only a melee weapon's trigger may cost it. The refusal line already names the resource. Only a melee weapon's swing, or a spend, restamps; an ability's hit never does. | READ | Widen ST5 for abilities offered only by melee pools; restamp at each burst |
| Q7 | Every damage to a player meets in `BukkitCombatant.applyNow`. `SoulBond.classify` already sorts its source into MOB / OTHER_PLAYER / SUMMON / WORLD_OR_SELF / VOID. The Storm is WORLD_OR_SELF only because its dealer is the victim himself. A player's melee hit on a player is not ours at all (PvP deferred). | READ + EXECUTED | In `applyNow`, after the sides guard and before Soul Bond's redirect, cut a MOB or OTHER_PLAYER hit. The Storm is excluded by a declared origin, not by coincidence. |
| Q8 | Solar Flare's shot gives everything but the report of where it burst. The point is known inside `CastExecutor.burstAt`: the mob's feet, the block face the trace met, or the end of range. | READ | A burst hook out of `burstAt` |
| Q9 | Four ways to carry him. A velocity set every tick toward the point, with Sunder's landing mark, crashes at his live feet wherever he comes down: a wall stops him at its foot. A teleport passes through walls. | READ + INFERRED | Held velocity + the landing mark |
| Q10 | Death, quit and a server stop leave nothing behind on the attribute route: transient modifiers are never saved. A teleport, a world change, riding and gliding each need a rule. Nothing about the window needs saving. Quitting already clears every cooldown. | READ + INFERRED | End the float and crash on every exit; whether the window survives a teleport is OPEN FOR THE SEAT |
| Q11 | Most of S1 to S6 is pure and executes in core. Only Ben's own Space proves the client's launch. The self-test has no jump driver; `RIDE_INPUT` raises the input event, which is not the client's jump. | READ | Unit tests for the clock, the takeover, the reduction, the physics and the burst; a gate for the rest |
| Q12 | Six PRs and a gate, five of them FULL | — | below |

*2026-12-17, on Q10's "Quitting already clears every cooldown": true until update 3's PR "Ability cooldowns survive a relog"; since it, a quit keeps his live cooldowns (`CooldownTracker.onQuit`). A server restart still clears them.*

---

## Q1. THE JUMP KEY

### What the server can see

**(a) `PlayerInputEvent`. READ.**

- CLIENT `LocalPlayer.sendChanges`, offsets 11 to 57: it sends `ServerboundPlayerInputPacket(input.keyPresses)` whenever
  the keys differ from `lastSentInput`. **The send is not gated on riding**; only the rotation packet below it, at 60,
  is.
- The input packet goes **before** that tick's position packet (`sendPosition` at offset 133). So on the tick he jumps,
  the server reads his jump key before the move it causes.
- The server side is `rideable-summons-reads.md` B2 and H.f: `handlePlayerInput` raises `PlayerInputEvent` on his own
  thread, only on a change. `Player.getCurrentInput()` polls the last one.
- **It fires on the press, wherever he is:** on the ground, in the air, in water, on a ladder, mounted, gliding.
- **It does not fire on a held key's repeat.** A held Space sends nothing more.
- **It says nothing about the ground.** We would ask `isOnGround()` ourselves.

**(b) Paper's `PlayerJumpEvent`. READ, `ServerGamePacketListenerImpl.handlePlayerPositionChange`, offsets 946 to 1120.**

- **The condition:** `dy` (this packet's y minus `lastGoodY`) is above 0 (946 to 958), the server's own `onGround()`
  is true (964), and the packet's `onGround` (local 9) is false (970).
- When it holds, Paper builds `PlayerJumpEvent(player, from, to)` (1048).
- **Not cancelled:** it calls `ServerPlayer.jumpFromGround()` (1075), the server's repeat of the jump the client
  already made.
- **Cancelled:** `internalTeleport` to `from` (1081 to 1117). That pulls him back: a rubber-band, not a refused jump.
- **It is a guess from movement, not a key.** By its condition it also fires for anything that lifts him off the ground
  in one packet. INFERRED from the condition, not observed:
  - an upward knockback while he stands;
  - our own `setVelocity` from the ground;
  - a slime-block bounce;
  - walking up a ladder from its foot.
- It does not fire:
  - in deep water: no ground;
  - where a ceiling leaves no room to rise (`dy` 0);
  - while he rides. READ: the passenger branch (offset 37, `isPassenger`) snaps him to his own position (72) and jumps
    to the method's end (98, `goto 2399`), so the event is never reached.
- No code of ours listens to it today: `git grep PlayerJumpEvent` over main Java finds nothing. The control,
  `PlayerInputEvent`, hits 3 files.

**(c) Polling `getCurrentInput()` every tick.** The same data as (a), at 20 Hz. `ImplosionDrags` and `DashAim` use it.

**(d) PacketEvents' `WrapperPlayClientPlayerInput`.** The same seven booleans, on a Netty thread, where `CLAUDE.md`
forbids acting. It adds nothing (invariant 4).

### Vanilla's own small jump: added to, suppressed, or replaced

**The jump is his client's. READ, both jars, `LivingEntity.aiStep`, offsets 291 to 494:**

- With `jumping` set, on the ground (or in shallow fluid) and `noJumpDelay` 0, it raises `EntityJumpEvent` (431) and
  calls `jumpFromGround` (449).
- In fluid it calls `jumpInLiquid` instead (469, 479).

**READ, `jumpFromGround`, offsets 0 to 134 (both jars):**

- The jump power is `getJumpPower()`. If it is at or below `1.0E-5f` (offsets 5 to 10), nothing happens.
- Otherwise `vy = max(power, vy)` (56 to 74). Sprinting adds a forward `0.2` (77 to 131).

**READ, `getJumpPower(float)` (server, and CLIENT offsets 1 to 16):**
`JUMP_STRENGTH × factor × blockJumpFactor + jumpBoostPower`.

**READ, `Attributes.<clinit>`:** `jump_strength` is `RangedAttribute(0.41999998688697815, 0.0, 32.0)` and
`setSyncable(true)`, so his client reads the server's value. `Attribute.JUMP_STRENGTH` and
`AttributeInstance.addTransientModifier` are in the pinned API.

So there are three ways:

| way | what he sees | what it costs |
|---|---|---|
| **ADD**: leave vanilla's hop, add a `setVelocity` on the press | a small hop, then one round-trip later the launch | the launch lags his press by his ping, and the vanilla hop is visible |
| **SUPPRESS + ADD**: a transient `JUMP_STRENGTH` modifier to 0 for the window, and our `setVelocity(0, v, 0)` on the press from (a) | no hop; the launch one round-trip after the press, straight up whatever his momentum | a velocity packet per launch; we check the ground, water and riding ourselves |
| **REPLACE** (the pick): a transient `JUMP_STRENGTH` modifier so his jump power is the launch speed | his own jump IS the launch, with no delay and no server packet: the client predicts it | vanilla's rules come with it (below) |

**What the REPLACE way inherits from vanilla, READ above:**

- **On the ground only.** That is S4's "only once he has landed", for free.
- **In shallow water or lava,** standing on the floor, it launches. In deep water it swims (`jumpInLiquid`).
- **A ceiling stops it short.** That is S6, for free.
- **A sprint-jump adds 0.2 forward** (`jumpFromGround` 77 to 131). The launch is then not quite straight up:
  **AGAINST THE DESIGN**, S4 says "straight up".
- **A Jump Boost potion adds `0.1 × (level + 1)`,** and a honey block halves it.
- **A held Space re-jumps on landing.** He re-launches as he lands, with no fresh press.
- **Mounted, he does not jump;** his Space goes to his vehicle. The Bone Whistle wolf's leap is on Space
  (`SummonRides`), so **(a)'s route would collide with it there, and this route does not**.

**How the server knows a launch happened, on the REPLACE way:**

- `PlayerJumpEvent` fires on the move that left the ground.
- `getCurrentInput().isJump()` is true on that tick, because the input packet came first (READ above).
- **CC's pick: a launch is that event while his input holds jump.** Neither alone is enough: the event alone counts a
  knockback; the input alone counts a press in the air.

**UNVERIFIED:** that `PlayerJumpEvent` fires on the REPLACE launch's first packet. The condition says it must. To settle
it: one `LAUNCH` line from the listener on the first boot of PR 4, below, after Ben presses Space.

---

## Q2. THE LAUNCH: 8 BLOCKS, EXECUTED

**The constants, READ (`LivingEntity.travelInAir`, server jar):**

- gravity `0.08` (`Attributes.GRAVITY`'s default);
- vertical drag `0.98f` (offset 225);
- each tick moves by the speed it starts with, then applies `(vy − gravity) × 0.98f` (offsets 122 to 128).
- `jumpFromGround` sets the speed on the same tick the travel moves by it.

**EXECUTED (`LaunchSim`):**

| launch speed (blocks a tick) | apex (blocks) | tick of the apex |
|---|---|---|
| 0.41999998688697815 (vanilla, the control) | 1.2522 | — |
| 1.0 | 5.9197 | 12 |
| 1.1 | 7.0154 | 13 |
| 1.15 | 7.5928 | 13 |
| **1.1847649295148215** (bisected) | **8.0000** | **14** |
| 1.2 | 8.1877 | 14 |
| 1.25 | 8.8036 | 14 |
| 1.3 | 9.4335 | 15 |

**The rise, tick by tick, at 1.1848:** `dy` 1.1848, 1.0827, 0.9826, 0.8846, 0.7885, 0.6943, 0.6020, 0.5116, 0.4229,
0.3361, 0.2510, 0.1675, 0.0858, 0.0057; the apex is 8.0000 on tick 14.

That is about 0.7 s of rise. The speed is inside `JUMP_STRENGTH`'s range (0 to 32).

### What his client does with it (CLIENT, READ)

The REPLACE way runs his client's own `jumpFromGround`, so the client predicts the whole rise and the server follows
his packets. A server `setVelocity` (the other ways) arrives as `ClientboundSetEntityMotionPacket`, which on 26.3 encodes
by `LpVec3`. READ: its range constants are `±1.7179869183E10`; there is no 3.9 clamp. `CraftEntity.setVelocity` always
applies the velocity, and records an "excessive velocity" warning only above 4 on an axis (`isUnsafeVelocity`). So a
1.18 launch passes untouched.

### The server's movement checks, READ, `ServerGamePacketListenerImpl`

**"moved too quickly":** `handlePlayerPositionChange` offsets 731 to 909.

- The move's squared length (against the first-good and last-good positions, minus 1) minus the server's known velocity
  squared (`getDeltaMovement().lengthSqr()`, offset 183) is compared with
  `max(100 (300 if gliding), (moved-too-quickly-multiplier × packets × walkingSpeed × 10)²)`.
- Only above that is he teleported back, with the log line `{} moved too quickly!`.
- The floor 100 is about 10 blocks in one packet. Our launch is 1.18 a packet.
- **The setting:** `spigot.yml` `settings.moved-too-quickly-multiplier`, default `10.0` (READ, `SpigotConfig`). It can
  only raise the threshold above the fixed floor. **Ben's host need not touch it.** `run/spigot.yml` reads 10.0.

**"moved wrongly":** offsets 1308 to 1429.

- The client's position against where the server's own collision put him is compared with
  `moved-wrongly-threshold` (default `0.0625`, READ). This is skipped for creative, spectator and
  `isInPostImpulseGraceTime()`.
- In open air the two agree. INFERRED: it bites only where a block differs between them.

**"Flying is not enabled": `tickPlayer` offsets 104 to 191, the counter set at 2014 to 2100.**

- `clientIsFloating` is set for a packet with `dy ≥ −0.03125` when all of these hold:
  - not on the ground;
  - not a spectator;
  - the server's `allow-flight` is false;
  - he has no `mayfly`;
  - no levitation;
  - not gliding;
  - not a riptide spin;
  - no blocks around him.
- Each tick it holds, `aboveGroundTickCount` rises. Above `getMaximumFlyingTicks` he is kicked with
  `PlayerKickEvent.Cause.FLYING_PLAYER`.
- **The limit, READ (offsets 0 to 37):** `ceil(80 × max(0.08 / gravity, 1))`. That is **80 ticks** at normal gravity,
  and more if his gravity is lowered.

**The count, EXECUTED:**

- the rise counts its 14 ticks;
- the float (Q3) adds about 7 more at a gravity of 0.005, and 4 under slow falling;
- the fall after it stops the count within a tick or two.

**About 21 to 25 counted ticks of the 80, so no kick, and Ben's host can keep `allow-flight=false`** (`run/server.properties`
reads false). A hover at `dy` 0 for the whole 30 ticks would count about 44, still inside 80.

**UNVERIFIED, two observations:**

- The apex on his client: a `PROBE_SELF` at tick 14 after a launch reads `y` about 8.0 above the take-off.
- No `moved too quickly`, `moved wrongly` or flying kick appears in `latest.log` over ten launches.

Both on the first boot of PR 4.

---

## Q3. THE FLOAT: 30 TICKS OF SLOW DRIFT HE CAN STEER A LITTLE

**READ, the levers:**

- `LivingEntity.getEffectiveGravity` (0 to 49): with slow falling and `vy ≤ 0`, gravity is `min(g, 0.01)`.
- `aiStep` (552 to 573): slow falling OR levitation calls `resetFallDistance()` every tick.
- `travelInAir` (57 to 98): levitation sets `vy += (0.05 × (amplifier + 1) − vy) × 0.2`.
- `MobEffectInstance.<init>` (offset 31): the amplifier is `Mth.clamp(amplifier, 0, 255)`.
- `computeModifiedFriction(f, m) = clamp(1 − (1 − f) × m, 0, 1)` (offsets 0 to 12): `AIR_DRAG_MODIFIER` m reshapes both
  the 0.91 horizontal and the 0.98 vertical drag (`travelInAir` 187 to 233).
- `Player.getFlyingSpeed`: air input `0.02`, `0.025999999` while sprinting. A constant: `MOVEMENT_SPEED` does not reach
  it.
- `GRAVITY` is `RangedAttribute(0.08, −1, 1)`, syncable. `AIR_DRAG_MODIFIER` is in the API.

**EXECUTED (`LaunchSim`, `FloatSim`):** 30 ticks from rest at the apex.

| way | dropped in the 30 ticks | speed at the end (b/t) | ticks the flight kick counts | reach holding W, walk / sprint |
|---|---|---|---|---|
| vanilla fall, for comparison | 28.5149 | −1.7817 | 1 | 4.5524 / 5.9182 |
| slow falling | 3.5644 | −0.2227 | 4 | 4.5524 / 5.9182 |
| GRAVITY 0.01 | 3.5644 | −0.2227 | 4 | 4.5524 / 5.9182 |
| GRAVITY 0.005 | 1.7822 | −0.1114 | 7 | 4.5524 / 5.9182 |
| GRAVITY 0.0025 | 0.8911 | −0.0557 | 15 | 4.5524 / 5.9182 |
| GRAVITY 0.005, AIR_DRAG ×2 | 1.4816 | −0.0847 | — | 2.8285 / 3.6770 |
| GRAVITY 0.005, AIR_DRAG ×3 | 1.2484 | −0.0661 | — | 2.0220 / 2.6286 |
| GRAVITY 0.005, AIR_DRAG ×5 | 0.9191 | −0.0431 | — | 1.2790 / 1.6627 |

The m = 1 rows of the two programs agree.

**The ways, each with what it costs:**

1. **A transient `GRAVITY` modifier, with `AIR_DRAG_MODIFIER` for how far he steers.** (CC's pick.)
   - **What he sees:** nothing marks it; no icon, no particle, no sound. Others see him sink.
   - **Steering:** vanilla's own air control, which `AIR_DRAG_MODIFIER` scales down.
   - **How it ends:** exactly on time, by removing the modifiers on his own thread on tick 30. His client follows on the
     next attribute sync: INFERRED one tick.
   - **What is left behind:**
     - a logout or a server crash leaves nothing: READ, `AttributeInstance.pack` writes only `permanentModifiers`;
     - a death leaves nothing: READ, `ServerPlayer.restoreFrom` offset 49 calls `AttributeMap.assignBaseValues`.
       INFERRED from the name that it copies base values only; its lambda was not read.
   - **The flight kick** scales its own limit up as gravity drops (Q2).
2. **The slow-falling effect,** with its icon and particles hideable (`PotionEffect(type, ticks, amp, ambient,
   particles, icon)`).
   - **What he sees:** an icon unless hidden; swirls that others see unless hidden.
   - **The drop** is fixed at 3.56 in 30 ticks; its rate cannot be tuned.
   - **How it ends:** by its own duration.
   - **What is left behind:** INFERRED from vanilla's player data, the effect is saved. A crash mid-float leaves at most
     30 ticks of it on the next login.
   - **The break:** `resetFallDistance` every tick breaks Q4's mark. See Q4.
3. **A velocity set every tick** (`MobPouncer`'s held route, which `rideable-summons-reads.md` G4 measured on a mob).
   - **What he sees:** the descent is the server's, a packet a tick.
   - **The cost:** his client predicts gravity between packets, so it jitters with his ping. INFERRED: a player is
     client-authoritative, as SG3A read. His steering must be re-added from `getCurrentInput()`.
   - **What is left behind:** nothing.
4. **Flight** (`setAllowFlight` + `setFlying`).
   - **Rejected.** He would steer up and down with Space and Shift, and the client's flying physics replace the drift.
   - INFERRED from vanilla's saved abilities: `mayfly` is saved, so a crash mid-float leaves him able to fly.
5. **Levitation.**
   - **Cannot drift down.** The amplifier is clamped to 0..255 (READ), so the target speed `0.05 × (amp + 1)` is never
     below `+0.05`: it only rises.

**AGAINST THE DESIGN, a reading of "a little":** vanilla's own air control already reaches about 4.6 blocks in 1.5 s.
"A little" may mean less, which only `AIR_DRAG_MODIFIER` can give without a held loop. Ben's.

---

## Q4. NO FALL DAMAGE FROM THE LAUNCH, THE FLOAT AND THE CRASH, AND FROM NOTHING ELSE

**How a fall reaches him today. READ, `RpgListeners.onEnvironmentalDamage`:**

1. A vanilla `FALL` event first asks `SafeLandings.consumeFall`. If he carries a mark, the event is **cancelled**: no
   flash, no sound (ruling 31).
2. Otherwise `VanillaDamagePolicy.forCause(FALL)` is `REROUTE`. The amount is priced by `RerouteDamagePrice` and dealt
   through `applyDamage` with himself as the dealer.
3. Vanilla's own price is `floor(fallDistance + 1.0E-6 − safe_fall_distance) × multiplier` (`rideable-summons-reads.md`
   G4). EXECUTED: an 8-block fall prices **5**, a 6-block fall **3**, a 4.5-block fall **1**.

**What already exempts one. READ:**

- **`SafeLandings` / core's `SafeLanding`:** one mark per entity, stepped each tick, immune until it clears. It carries
  an optional `LandingHook`, which Sunder's slam uses: `landed` at the live feet, `ended` otherwise.
- **It is armed by:**
  - `BukkitCombatant.armSafeLanding` (a dash with `safe_landing`);
  - `armLanding(hook)` (Sunder);
  - `applyPull` (an Implosion lift);
  - `MobBlaster` (a lifted victim).
- **It is forgotten on death and quit.**
- **`BlinkTomes` and `FightFixtures`** reset `setFallDistance(0)` instead.

**What the mark does over this ability's path. READ, `SafeLanding.step`:**

- **ARMED to AIRBORNE** on the first tick off the ground.
- **TAKE_OFF_TICKS 4:** a mark still grounded after 4 ticks clears. A ceiling that stops the launch at once is a launch
  that never left.
- **BACKSTOP_TICKS 200** (10 s). The longest path here is about 14 rise + 30 float + a fall + a crash; well inside, but
  a crash armed late in a long fall is bounded by it.
- **THE FINDING: it CLEARS when a fall that had started goes back to 0 mid-air** ("absorbed": water, a ladder, a
  cobweb).
  - Slow falling resets the fall distance every tick (Q3 READ).
  - So if the float were slow falling, the first tick of it after any fall had begun would clear the mark. He would
    then take the rest of the fall: from about 8 − 3.56 = 4.44 blocks that prices **1** before our reroute.
  - **The GRAVITY way never resets the fall distance,** so the mark holds to the landing.
- **One landing each:** the mark is spent at the first ground contact. "And from nothing else" holds: a later jump off a
  cliff in the window is his own fall.

**CC's pick:**

- arm a bare mark at the launch (Q1's detection, on his own thread);
- when he fires, re-arm it with the crash's `LandingHook`. A re-arm over a bare mark supersedes it cleanly
  (`SafeLandings.arm`).

**UNVERIFIED:** no `HURT` line, and the `FALL` event cancelled, on landing from a launch with no fireball and from a
crash. On the first boot of PR 4 and of PR 5.

---

## Q5. THE STONE'S TAKEOVER

**Where the inputs are routed today. READ:**

| input | the event, in `RpgListeners` | into |
|---|---|---|
| right-click in air or on a block | `PlayerInteractEvent`: the stone's arm cancels it; sneaking on a hijacked block opens its menu instead | `StoneCaster.onInput(RIGHT)` |
| right-click on an entity | `onNexusGiveToEntity` | `onInput(RIGHT, mainHand)` |
| left-click | `onStoneSwing` (`PlayerArmSwingEvent`, HAND) | `StoneCaster.onSwing`, decided one tick later (`SwingGuard`) |
| Q, the ultimate | `onNexusDrop` (`PlayerDropItemEvent`), the drop cancelled | `onInput(DROP)` |

`StoneInput.slotFor` maps LEFT to Active 1, RIGHT to Active 2 and DROP to Ultimate. **All three meet in
`StoneCaster.cast`.** That method:

1. resolves the loadout;
2. feeds `RecastTracker` (which may cast a follow-up);
3. calls `AbilityService.cast`, which checks the cooldown, spends the cost and starts the cooldown.

**Where a live window would sit:** at the top of `StoneCaster.cast`, before the recast tracker, as a per-player state
asked first. S3 holds there:

- LEFT does nothing;
- DROP does nothing: the ultimate is on its cooldown anyway, and today that shows its cooldown line;
- RIGHT goes to the window, which fires only under S5.

**Before the recast tracker, because a recast follow-up is "another ability of the stone".** The swing's one-tick delay
already decides inside `onSwing`'s deferred task, so a window opened in between is seen.

**What already keeps a timed or multi-stage state for an ability. READ:**

- **`RecastTracker`:** one per player, in memory, cleared on quit and death (`StoneCaster.forget` and `onDeath`). It
  holds an open window with a cast tick. The shape to copy.
- **Sunder:** a cast now and a slam on landing, through `LandingHook` (`CastExecutor.slam`).
- **Solar Flare's `salvo`:** shots booked inside a pulse run (`CastExecutor.bookOnCaster`). That run is ended by his
  death, quit, a world change, the stop, the self-test's clear and the pad's clean (`solar_flare.yml`). The precedent
  for "an attack already begun finishes, and every exit ends it".

**What the stone and the action bar show meanwhile. READ:**

- The stone shows no cooldown on the hotbar: no `setCooldown` outside `QuiverSweep` and the self-test.
- The action bar has one door, `ActionBarNotices`, whose hold replaces the stats line while it lasts. A window
  countdown would be one more hold, re-sent each beat.
- **Nothing shows a window today.** Ben's call what it says.

---

## Q6. STRENGTH AS AN ABILITY'S COST

**READ, `AbilitySchema`:**

- `parseCost` is used by `AbilityLoader`, `AspectLoader` (`replace_cost`) and `EnchantLoader`. It **refuses
  `resource: strength` by name** ("is accepted only on a class: melee weapon's trigger"; ST5, Ben: "This bar is Melee
  exclusive").
- `parseWeaponCost` allows it, and `WeaponDefinition` refuses it on a weapon that is not `class: melee`.
- **So today an ultimate cannot cost Strength:** its file would be refused at load.

**What must change:** ST5's rule for abilities. A Strength cost would be accepted on an ability **only if every pool that
offers it is `class: melee`**. That is a cross-check after pools load (`PoolLoader`), since `parseCost` cannot see the
pool. Nothing in core changes: `AbilityService.cast` spends any resource id through `ResourcePool.tryConsume`, and
`CastResult.InsufficientResource` carries the id.

**What its refusal shows. READ, `StoneNotice.notEnoughMana`:** it already names the resource:
`<name> -- needs 70 strength, you have 40`. A seat placeholder wording, OPEN FOR BEN since U3.

**What "attacked" means to the regen pause. READ, `StrengthStamps` and `ResourcePool`:**

- Strength waits `STRENGTH_IDLE_TICKS` 100 from his last write before refilling (`RpgPlugin`).
- A write is either:
  - a **restamp**: `StrengthStamps.onSwing`, a main-hand swing while he holds a `class: melee` weapon, hit or miss;
    the spear's charge reaches the same call;
  - a **spend**: `tryConsume` writes the tick.
- `git grep restamp(` over main Java finds one caller, `StrengthStamps.onSwing`.
- **An ability's hit never stamps.** A stone right-click is not a melee weapon's swing either.

**So S6 ("these hits count as attacks") is a new stamp site:** a restamp at each fireball burst and each crash
detonation. The cast's own 70 spend restarts the wait at the cast.

---

## Q7. THE REDUCTION

### Every path by which a player takes damage, and where it meets

**READ: every one below ends in `BukkitCombatant.applyNow`**, the one method that calls `CombatantStats.damage` for an
entity. The exceptions are the dev command `/rpg damage`, which calls the store directly, and the down player's
cancel.

`applyNow`'s order:

1. the sides guard (`CombatSides`);
2. the shot, the one-hit shield and the Mage's gate, which only act on mobs;
3. **Soul Bond's redirect** (`takenByBond`);
4. a bonded summon's own cut;
5. the store: `CombatantStats.damage`, which applies **Defense** (`amount × 100 / (100 + defense)`, linear);
6. accrual.

`SoulBond.classify` already sorts a hit by these facts: the void tick; the source is the victim himself or absent;
otherwise the attacker's side. "Class" below is that sort.

| path | how it reaches `applyNow` | dealer | class | S2 says |
|---|---|---|---|---|
| a mob's melee, the dragon's bite and wing included | `onMobMeleeAttack`, through `ShieldExchange` | the mob | MOB | cut |
| a mob's vanilla arrow or trident | `onEnvironmentalDamage`, `PROJECTILE` REROUTE | its shooter | MOB | cut |
| our mobs' shot, beam, blast and pounce | `MobShooter`, `MobBeamer`, `MobBlaster`, `MobPouncer` | the mob | MOB | cut |
| a creeper's blast, a warden's boom | `ENTITY_EXPLOSION` / `SONIC_BOOM` REROUTE | the causing mob | MOB | cut (see OPEN FOR BEN) |
| a witch's potion, a mob's poison | `MAGIC` / `POISON` REROUTE | the causing mob | MOB | cut |
| the dragon's perched breath | `onFightDragonBreath`, `applyDamageIf` | the dragon | MOB | cut |
| a Scorch or Wither tick a mob's hit left | `EntityScorchSink`, Defense bypassed | the applier | MOB | **unruled** (OPEN FOR BEN) |
| another player's vanilla arrow | `PROJECTILE` REROUTE | the shooter | OTHER_PLAYER | cut |
| another player's ability | `EffectApplier` | the caster | OTHER_PLAYER | cut, **if any shipped ability can strike a player**: UNVERIFIED |
| **another player's melee** | **none of ours.** `ENTITY_ATTACK` is `PASS`; `onMobMeleeAttack` takes only non-player damagers; `onPlayerMeleeAttack` returns for a player victim ("PvP is a deferred rules decision") | — | — | **unreachable by S2** (AGAINST THE DESIGN) |
| vanilla armour Thorns on the one he struck | `THORNS` REROUTE | its wearer | MOB / OTHER_PLAYER | cut |
| **the Storm** (the dragon fight's strike) | `BukkitFightPort.damage`, `applyDamageIf`, Defense applied | **himself** | WORLD_OR_SELF | not cut, as Ben ruled |
| the void (Ben's 10%) | `onPlayerVoidTick`, `applyVoidTick` | himself | VOID | not cut |
| fall, lava, fire, fire tick, drowning, suffocation, contact, freeze, natural lightning, world border, starvation, cramming, falling block, flying into a wall | `onEnvironmentalDamage` REROUTE, no causing entity | himself | WORLD_OR_SELF | not cut |
| a summon's hit on a player | refused by the sides table before anything | — | — | — |
| a down player in the fight | cancelled at LOWEST (`onDownPlayerDamaged`) | — | — | — |

**The finding about the Storm:** it falls in WORLD_OR_SELF **only because `BukkitFightPort.damage` names the victim as
its own dealer**. Nothing declares it environmental. A later change that blames the strike on the fight, or on the Mage,
would silently put it under the cut.

### Where one rule would sit

**CC's pick:** in `applyNow`, right after the sides guard and **before** Soul Bond's redirect:

- if he carries a live named reduction (the window's), and the hit's class is MOB or OTHER_PLAYER, the amount is
  multiplied by `1 − 0.80`;
- the rule is pure, in core, a twin of `SoulBond.classify`;
- the state is per player, in memory, cleared on quit and death, as `RecastTracker`'s is.

**For the Storm, either:**

- **(a)** the fight port passes a declared origin that the rule reads; or
- **(b)** a test pins the strike's class at WORLD_OR_SELF.

CC's pick is **(a)**: the exclusion is Ben's ruling, and should not rest on a dealer id.

**"A named thing an ability declares":**

- a loader key on the ability (a reduction while its window is open), which every Melee ultimate names;
- never a case on this ability's id.

The key's name is the seat's.

### Its order against Defense, shields and Soul Bond, with one worked number each

**EXECUTED (`OrderSim`).** The formulas are READ: `Shield.applyBlock = d × (1 − dr)`;
`Thorns.reflected = pre × pct / 100`, taken on the pre-mitigation hit; `Defense.applyDefense`; `SoulBond.reduced`. The
inputs are `shield.yml`'s `block_dr 0.35`, and Thorns and Soul Bond at level 3 (30). **The hit of 100 and the defense of
50 are illustrations, not content.** Soul Bond is applied once, and the wolf's own defense is taken as 0.

| order | he takes | Thorns reflects | the wolf takes, if he rides his bonded wolf |
|---|---|---|---|
| no window | 43.3333 | 30.0000 | — |
| **1. in `applyNow`, after the shield, before the store (the pick)** | **8.6667** | **30.0000** | — |
| 2. in each listener, before `ShieldExchange.of` | 8.6667 | 6.0000 | — |
| 3. after Defense | 8.6667 | — | — |
| the cut AFTER Soul Bond's redirect | 0 | — | 45.5000 |
| **the cut BEFORE Soul Bond's redirect (the pick)** | 0 | — | **9.1000** |

**What the numbers show:**

- **What he takes is the same in every order.** The shield, Defense and Soul Bond's cut are all multiplications.
- **The order decides two other things:**
  - **The Thorns reflect:** order 1 leaves it at 30, a reflect of the hit as thrown. Order 2 shrinks it to 6.
  - **What a redirected hit costs his wolf:** 45.5 or 9.1.

CC picks order 1, and before the redirect: the cut is on the hit aimed at him. Both are the seat's to rule.

---

## Q8. THE FIREBALL

**What Solar Flare's shot gives. READ, `solar_flare.yml` and `CastExecutor.fireBursting` / `burstAt`:**

- **The flight:** straight (`gravity 0.0`), `speed 2.0` a tick, `max_lifetime_ticks 16`: 32 blocks in 0.8 s. Each step
  is one trace of its 2-block segment (`ProjectileFlight.step`, `PaperCombatWorld.castRay`), so it cannot pass through
  a thin wall or a body.
- **What stops it:** the first live body or solid block. Fluids and passable blocks do not; the caster never; a summon
  never. Every other living body does, a passive animal or another player included (`solar_flare.yml`).
- **The look:** a `fire_charge` body at scale 2.5, its trail and its sounds, all seat placeholders.
- **The burst** (`burst:` with `travel_ticks 0`): one pulse front on the burst's own tick.
  - READ, `ringPass` and `PaperCombatWorld.combatantsNear`: the candidates are the bodies in a box of half-extent r
    about the point (`getNearbyEntities(r, r, r)`), kept if their horizontal distance is within r.
  - **So "within 5 blocks" is a cylinder of radius 5, reaching 5 blocks up and down.**
  - It strikes hostile mobs only: the sides table, `PvpPath.PULSE`.
  - `FIRE` damage, which applies Scorch by the element (its cap is half the hit).

**What "lands" means. READ, `fireBursting`'s `Impact`:**

| how it stops | the burst's point, `burstAt`'s `origin` | `cause` |
|---|---|---|
| a body | the body's own position, its feet | `mob` |
| a block | the point the trace met the block, on its face | `block` |
| the end of its range in open air | the end of the last step | `range` |

**How the crash learns the point:** today it cannot. `burstAt` traces a `PulseLine.burst` line and runs the ring, and
reports to nothing else. **A burst hook out of `burstAt`** (the point and the cause, on the burst's tick), carried by the
cast like Sunder's `LandingHook`, is the smallest change.

**The fireball's range is a SEAT PLACEHOLDER** until Ben gives one (S6). Solar Flare's 32 is the only shipped figure.

**AGAINST THE DESIGN, a body that is not hostile:** a passive animal or another player stops the shot and bursts there,
yet the burst cannot hurt them. Solar Flare ships that way; this ability would inherit it.

---

## Q9. THE CRASH

**Every way to carry him fast to a point:**

| way | a wall between | a point inside or on a block | over the void | very far | how arrival is known | what bounds it |
|---|---|---|---|---|---|---|
| **(a) a velocity toward the point, set every tick** (`MobPouncer`'s held route; the pick) | he stops against it, falls, and crashes at its foot. Sunder's slam already does this (SU4, Ben: "slams where ever you land"). | a face point: he stops at the face and comes down. The burst is at his live feet, never inside a block. | he arrives in mid-air and falls; nothing exempts the void | bounded by the fireball's range | within one step of the point, or on the ground, or no progress for N ticks; then the landing mark's `landed` | `distance / speed` plus a margin, and `SafeLanding`'s 200-tick backstop |
| (b) one teleport | passes through it | must search for a safe spot, or puts him in the block | lands him over the void | instant | at once | — |
| (c) small teleports every tick | passes through | as (b) | as (b) | — | each needs his acknowledgement, and his movement is ignored until then (`strength-reads.md` T1, READ) | jittery |
| (d) a mount we move | dismount and Bone Whistle rules collide (`K1`, no knock-off) | — | — | — | — | heavy |

**The speed:**

- The flight checks of Q2 allow any speed under about 10 blocks a packet.
- Solar Flare's shot flies at 2.0 a tick. The crash's speed is a **seat placeholder**.
- **INFERRED:** he is client-authoritative, so each tick's velocity arrives a ping late, and his client's own gravity
  bends the path slightly between packets. A boot shows how much.

**The crash's own fall damage** is the Q4 mark, re-armed with the crash's hook. Its `landed` is the arrival: the 260
bursts at his live feet, wherever that is.

**UNVERIFIED:** how far a ping-late held velocity overshoots or droops on Ben's client. The observation: the
`landed` point against the burst point, on ten crashes, on the first boot of PR 5.

---

## Q10. THE EDGES

**Who keeps what:**

- The window, the attack count and the reduction would be per player, in memory, like `RecastTracker`.
- The float is two transient modifiers.
- The landing is a `SafeLandings` mark.
- **Nothing needs saving.** A logout ends the window. Quitting already clears every cooldown (`cooldowns.clear` in the
  quit handler, READ). **A relog resets the 6-minute cooldown, as it resets every ultimate's today.** Recorded, not
  new.
  *2026-12-17: true until update 3's PR "Ability cooldowns survive a relog"; since it, a relog keeps every cooldown, this one included (a server restart still clears them).*

| edge | what the window, the float and the crash should do | left behind if we did nothing |
|---|---|---|
| death | all end; the mark is forgotten (already done on death) | the window would outlive him: a respawned player with a live 80% cut and a takeover. The modifiers do not carry over (INFERRED, Q3). |
| logout | all end | the window in memory for a gone player; the modifiers are not saved (READ) |
| a server stop or crash | nothing to do | nothing: the transient modifiers are never saved (READ). Slow falling would be (Q3 way 2). |
| a teleport, or a change of world | the float and the crash end: the crash's point is in the old world. Whether the window and its cut go on is OPEN FOR THE SEAT. | a held velocity steering him toward a point in another world |
| entering the dragon fight's arena | an entry is a teleport into the fight's world (`FightReturn`). The same rule as a teleport. | as above |
| riding anything | REPLACE: his Space goes to the vehicle, so no launch. A fireball from a launch already begun is unaffected. | (a)'s input route would launch from the saddle and fire the Bone Whistle wolf's leap on the same press |
| gliding | the launch needs the ground; the held velocity fights the elytra | the GRAVITY modifier would change his glide while it lasts |
| water and lava | REPLACE launches from the floor of shallow water or lava, swims in deep (Q1) | the float in water is the water's drag; falling into water ends the landing mark (its absorbed arm) |
| spectator | nothing applies: no ground, no damage | — |

---

## Q11. THE TEST

**What a unit test can EXECUTE.** In core, pure, as the repo's rule asks: the `core/` test before the `paper/` wiring.

- **S1, the window's clock:** opens on the cast's tick and ends 200 ticks later; three attacks; the third crash's
  arrival ends it early; an attack begun before the end finishes (S6); a launch needs a landing between.
- **S3, the takeover:** a decision table, input × window state → swallowed, fireball, or ordinary cast, beside
  `StoneInput`.
- **S2, the reduction's rule:** each `SoulBond.Source` → cut or not, the Storm's declared origin included. And the
  order: the worked rows above, as figures, executed.
- **S4, the physics:** the launch speed for an 8-block apex, computed from the READ constants, with vanilla's 1.2522 as
  the control. Then the float's drop and reach for the shipped gravity and drag.
- **Q4's mark:** a `SafeLanding` fed the GRAVITY float's tick sequence stays immune to the landing. Fed a reset fall
  distance mid-air (slow falling), it clears: the finding, held as a test.
- **S5, the bursts:** 200 within 5 and 260 within 8 through `FakeWorld`, as Solar Flare's content tests do.
- **Q6, the cost:** the loader accepts Strength on an ability offered only by melee pools, and refuses it elsewhere by
  name. A paper content test.

**What only a gate can read:**

- the launch's height on his client;
- the float's look and steering;
- no kick and no movement warning;
- no fall damage on a real landing;
- the crash against a wall and over open air;
- the cut on the live paths (a zombie's hit with and without the window);
- the Storm uncut in the arena;
- what Ben sees and feels.

**The self-test's driver for the jump key. READ, `Scenario` and `SelfTestDrivers`:**

- **There is no jump verb.**
- `RIDE_INPUT "<f> <b> <l> <r> <jump>"` raises a synthetic `PlayerInputEvent` into every listener. It never moves his
  client.
- `PROBE_SELF`, `PROBE_MOTION` and `PROBE_ATTRIBUTE` read his ground, fall and position, his motion, and an attribute.
  `CMD` runs `/tp`, which is how the Strength gate lifts him.

**What testing each launch way would take:**

- **On the SUPPRESS + ADD way,** `RIDE_INPUT` with jump drives the whole server path, and the launch's velocity moves
  his real client.
- **On the REPLACE way (the pick),** the launch is his client's own jump, and no server call presses his Space:
  - A new `JUMP` verb could raise a synthetic `PlayerJumpEvent` with his input marked as jumping. It must also give the
    rise by `setVelocity`, which **is not the client's jump**: a KIND risk, in `verification.md`'s sense, for any row
    that claims to test the launch itself.
  - So the launch's own rows are Ben's Space. A driven `JUMP` may test only what follows the detection: the mark, the
    float, the fireball and the crash.

---

## Q12. THE BUILD, PROPOSED

Each tier by `gate-tiers.md` list 1, judged on each PR's own files.

| # | branch, proposed | what | Tier, and the reason |
|---|---|---|---|
| 1 | `melee/e-reduction` | The named reduction: core's pure rule, a twin of `SoulBond.classify`; its per-player state; the line in `applyNow`; the fight port's declared origin; the ability's loader key. Usable by every Melee ultimate. | **FULL (1, 5):** `core/**/combat/**`, `paper/**/adapter/**`, `paper/**/fight/**`; a loader key no content uses |
| 2 | `melee/f-strength-cost` | ST5 widened: Strength accepted on an ability offered only by `class: melee` pools, checked after pools load. | **LIGHT**: `paper/**/content/**` only, no new mechanism; the spend is core's unchanged `tryConsume`. The seat may raise it. |
| 3 | `melee/g-window` | The window: its clock and attack count in core; `StoneCaster`'s takeover before the recast tracker; the cast type that opens it; its ends on death and quit. | **FULL (1, 5):** `core/**/ability/**` (a cast type); `RpgListeners.java` (the death and quit clears); a cast type no content uses |
| 4 | `melee/h-launch-float` | The REPLACE launch (a transient `JUMP_STRENGTH` modifier), the detection (`PlayerJumpEvent` with jump held), the float (GRAVITY and AIR_DRAG modifiers for 30 ticks), the bare landing mark. | **FULL (1, 5):** `RpgListeners.java`, `paper/**/adapter/**` (`SafeLandings`); the first attribute modifier our code puts on a player for an ability |
| 5 | `melee/i-fireball-crash` | `burstAt`'s burst hook; the fireball under S5; the held-velocity crash; the re-armed mark with the crash's `LandingHook`; the 200 and 260 bursts; the Strength restamp at each. | **FULL (1, 5):** `core/**/ability/**`, `paper/**/adapter/**`; a hook and a carry no content uses |
| 6 | `melee/j-solar-divergence` | The content: the ability file under Ben's name, Solar Divergence; `melee_fire.yml`'s ultimate and default; `ultimate_placeholder_melee` retired as Solar Flare retired the Ranger's. No `description:` unless Ben gives the words. A `docs/PLAYTEST.md` line. | **FULL (5):** the first content to use the window, the launch and the crash. It could fold into PR 5. |
| — | `gate/solar-divergence` | The stack's gate, with rows only for its FULL PRs (`gate-tiers.md` section 3) | — |

**The order:**

1. **PR 1 first:** it stands alone, and every later Melee ultimate needs it.
2. **Then PR 2.**
3. **Then PRs 3 to 6,** each on the one below.

**Wounding Ben:** a row of the gate that lets a mob hit Ben under the window deals him damage, so SAFETY (`gate-rows.md`)
applies to those rows. That is reason 6 for the PRs whose rows do it.

---

## AGAINST THE DESIGN (recorded; nothing redesigned)

- **S2, "a player's hit":** a player's melee on another player is not handled by our damage system at all (Q7). The cut
  can reach a player's arrow, and a player's ability if one can strike a player, but not his sword until PvP is ruled.
- **S2, "the Storm":** excluded today only by its dealer being the victim himself (Q7). A declared origin is owed.
- **S4, "straight up":** on the REPLACE way a sprint-jump adds vanilla's forward 0.2, and a Jump Boost potion raises
  the launch. The SUPPRESS + ADD way is exactly straight up, at the cost of the launch arriving a ping late.
- **S4, "only once he has landed":** on the REPLACE way a held Space re-launches the moment he lands.
- **S4, "steer a little":** vanilla's own air control reaches about 4.6 blocks in the float. "A little" needs
  `AIR_DRAG_MODIFIER` (Q3).
- **S5, the fireball:** a passive animal or a player in its path stops it, and its burst cannot hurt them (Q8).
- **S1, the cost:** an ability cannot cost Strength today (ST5, Q6).
- **The ultimate's cooldown** resets on a relog, as every ultimate's does today (Q10).
  *2026-12-17: true until update 3's PR "Ability cooldowns survive a relog"; since it, the cooldown survives a relog (a server restart still clears it).*

---

## OPEN FOR BEN

1. During the 1.5-second float, how far should he sink: about 1 block, about 2 blocks, or about 3.5 blocks (the
   slow-falling potion's feel)?
2. During the float, how far should he be able to steer: as far as a normal jump lets him (about 4.5 blocks), about 2
   blocks, or about 1 block?
3. If he holds Space as he lands, should he launch again at once, or only when he presses Space again?
4. If he is sprinting when he jumps, should the launch still go straight up, or carry him a little forward as a
   sprint-jump does?
5. How far can the fireball fly before it bursts on its own?
6. If the fireball flies its full distance without hitting anything, where should he crash: to the point in the air
   where it burst, then fall, or straight down to the ground below that point?
7. Should the fireball and the crash hurt other players, or only hostile mobs, as Solar Flare and Smolder do?
8. Should the fireball's and the crash's fire damage set mobs burning (Scorch), as every fire hit does today?
9. During the 10 seconds, should the action bar show the time left and the attacks left?
10. If a mob has set him burning (Scorch) or withering before or during the 10 seconds, should the 80% cut apply to
    those burn ticks too?
11. Is a creeper's explosion a mob's hit (cut by 80%), or environmental damage (not cut)?
12. A player's sword hit on another player is not handled by our damage system yet, so the 80% cannot reach it until PvP
    is decided: is that fine for now?
13. If he is riding something (a horse, his wolf) when the 10 seconds start, should Space still launch him?
14. What should the build menu say about Solar Divergence? (The two description lines are yours to write.)

## OPEN FOR THE SEAT

1. **The launch's way (Q1):** REPLACE (a transient `JUMP_STRENGTH` modifier; no delay; vanilla's sprint, Jump Boost and
   held-Space rules come with it) or SUPPRESS + ADD (`JUMP_STRENGTH` 0 plus a velocity; exactly straight up; a ping
   late; testable by `RIDE_INPUT`). And the detection: `PlayerJumpEvent` while his input holds jump.
2. **The float's way (Q3):** GRAVITY with AIR_DRAG transient modifiers. And the Q4 finding: slow falling would clear
   the landing mark mid-air, so it is refused for that reason, whatever Ben picks for the feel.
3. **The reduction's seat (Q7):** in `applyNow`, after the sides guard. Before or after Soul Bond's redirect (9.1 or
   45.5 to the wolf in the worked row). Order 1 against the shield (the Thorns reflect stays at the thrown hit). The
   Storm excluded by a declared origin from the fight port, or by a test pinning its current class.
4. **The loader key's name and shape** for "a reduction while this ability's window is open", which every Melee
   ultimate will declare.
5. **ST5's widening (Q6):** Strength on an ability offered only by `class: melee` pools, checked after pools load.
6. **An attack that overruns the 10 seconds (S6):** does the 80% cut last until its crash lands, or end at 10 seconds?
7. **One attack per launch:** is a right-click refused while a fireball is in flight or a crash is under way? Otherwise
   a second click in the same jump would spend a second attack.
8. **A teleport, a world change, and entering the dragon fight's arena** during the window: the float and the crash
   end; does the window, and its cut, go on?
9. **The crash (Q9):** a held velocity at what speed (a placeholder); its arrival rule; its time bound. And whether the
   crash stops when the point is in mid-air (with Ben's answer to his question 6).
10. **The Strength stamp (S6):** a restamp at each fireball burst and each crash detonation, a new stamp site. Does a
    launch with no fireball stamp?
11. **A weapon's jump attack:** after a launch, a falling melee hit is vanilla's critical "jump attack", which costs
    Strength (`strength-reads.md` JA2). Is that interplay intended in the window?
12. **The recast follow-ups:** confirm they are blocked in the window as "another ability of the stone" (Q5).
13. **The self-test (Q11):** on the REPLACE way, a `JUMP` verb whose driven rise is not the client's jump may test only
    what follows the detection. The launch's own rows are Ben's Space.
14. **`ultimate_placeholder_melee`:** retired by PR 6, as Solar Flare retired the Ranger's placeholder?

## UNVERIFIED, AND THE ONE OBSERVATION THAT SETTLES EACH

| what | the observation | on which boot |
|---|---|---|
| `PlayerJumpEvent` fires on the REPLACE launch's first packet (Q1) | a `LAUNCH` line from the listener on Ben's first Space | the first boot of PR 4 |
| the apex on his client is about 8.0 blocks (Q2) | `PROBE_SELF` 14 ticks after a launch: `y` about take-off + 8.0 | the first boot of PR 4 |
| no movement warning and no flying kick (Q2) | no `moved too quickly`, `moved wrongly` or `FLYING_PLAYER` line in `latest.log` over ten launches | the first boot of PR 4 |
| no fall damage from the launch or the crash (Q4) | the `FALL` event cancelled and no `HURT` line on landing | the first boots of PR 4 and PR 5 |
| the transient modifiers do not survive a death (Q3, Q10) | `PROBE_ATTRIBUTE gravity` and `jump_strength` after a death mid-float read 0.08 and 0.42 | the first boot of PR 4 |
| any shipped ability can strike a player (Q7) | a read of the PvP targeting over shipped content, or a two-player row | PR 1, by reading before building |
| the crash's ping-late droop (Q9) | the `landed` point against the burst point, over ten crashes | the first boot of PR 5 |

---

## APPENDED 2026-12-15, ON `melee/e-ultimate-groundwork` (the groundwork brief's A9): CAN A SHIPPED ABILITY STRIKE A PLAYER TODAY?

**Appended only. Nothing above is changed.** This closes the UNVERIFIED row "any shipped ability can strike a player
(Q7)", by reading before building, as the row asked. The reduction is built the same way whatever the answer.

**READ: yes.** Another player's hit sorts `OTHER_PLAYER` and the reduction cuts it, so the answer matters to the cut.

- **The rule.** `MobHostility.harms`, in the PLAYER → PLAYER cell, refuses an ALLIED victim on every path: the same
  player, or the same party. For a victim who is not allied it returns `path.landsOnAPlayer()`. Every ability selection
  asks it with `ENGINE_ATTACKER = PLAYER`.
- **The paths.** The `PvpPath` table has `landsToday` **true** for `SWING`, `RAY`, `PROJECTILE`, `CONE`, `BURST`, `AREA`,
  `IMPLOSION` and `STATUS_TICK`, and **false** for the rest: `DASH_LINE`, `TRAVEL_END_BURST`, `SHOCKWAVE`, `CRYSTAL_SHOT`,
  `IGNITE_SPLASH`, `HOMING_PICK`, `FUSED_BURST`, `PULSE`, `CONSUMED_BURST`, `DEVOUR` and `ARMOR_STRIKE`.
- **The shipped abilities on a landing path.** Each cast type was read from its file, and its asking site from the code:
  - `solar_lance`, `cast: ray`: `CastExecutor` asks `PvpPath.RAY` of the body the ray ends on. It is offered by
    `mage_fire` and all seven `ranger_*` cells.
  - `solar_flare`, `cast: projectile`: `ProjectileFlight` asks `PvpPath.PROJECTILE` of the first body. It is offered by
    `ranger_fire`.
  - Every `cast: melee` ability (`active_placeholder_melee`, `placeholder_active_a_*`, `void_slash`): `CastExecutor` asks
    `PvpPath.SWING` of each candidate. `void_slash` is in no pool; a weapon fires it (`lapis_staff.yml`).
- **So, to the brief's question:** a player who is not in his party, casting Solar Lance or Solar Flare at him, hits him
  through `EffectApplier`, and the hit reaches `applyNow` credited to that caster. While a reduction is live, it sorts
  `OTHER_PLAYER` and is cut.
- **What this is not.** Not booted, and no two-player row was run. It is the table, the cast types and the asking sites,
  read at `01d37468`. The two-player observation is still the one that would settle it in play.
- **Unchanged by this PR.** A player's sword on another player is still not ours (Q7's AGAINST THE DESIGN row), so the
  cut cannot reach it until PvP is decided.
