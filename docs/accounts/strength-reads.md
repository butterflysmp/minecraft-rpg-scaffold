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
