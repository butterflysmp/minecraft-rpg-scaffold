package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.CastSpec;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * THE HELD-SHIFT CHARGE (the Skreel Spear, the seat's brief K2, 2026-12-18). BEN: <i>"Hold shift to charge up a jump attack
 * similar to the Skreels attack."</i> Every decision is here; the Paper side is the {@link Port} (his footing, the cues, the
 * notice, the launch) and the tick that calls {@link #tick} once a tick on his own thread while it returns true.
 *
 * <p><b>ONE HOLD PER PLAYER</b>, in this instance's map (never a static: {@code CLAUDE.md} invariant 3), cleared by its
 * release, by any {@link Reason} it is cancelled for, and by {@link #clear} at his quit, death, world change and the
 * plugin's disable.
 *
 * <ol>
 *   <li><b>{@link #press}</b>: Shift down with a {@code sneak_charge} weapon in the main hand. If his {@link Footing} has a
 *       blocker (riding, flying, gliding, swimming, off the ground, downed, by a downed ally he may revive, ...) nothing is
 *       held and nothing is said. If the trigger is on cooldown or he lacks its Strength ({@link Refusal}), a REFUSED hold
 *       is kept: no cue, nothing spent, and the notice only if he holds it to {@code charge_ticks}. Otherwise the charge
 *       begins: the start cue and the first charge cue.</li>
 *   <li><b>{@link #tick}</b>: a blocker, or the weapon leaving his hand, cancels silently. At {@code charge_ticks} a
 *       refused hold shows the notice and ends; a charge asks the refusal again (it shows the notice and ends if one
 *       arose) and is FULL, with the full cue. Held past full, it stays full; there is no more power.</li>
 *   <li><b>{@link #release}</b>: Shift up. A full charge whose footing has no blocker now (K5: asked again here, every
 *       blocker but NOT_SNEAKING) LAUNCHES ({@link Port#launch}, which spends the cost and starts the
 *       cooldown, both here at the launch and never at the press); anything short of full ends with no cost, no cooldown
 *       and no message.</li>
 * </ol>
 *
 * <p><b>THREADING.</b> Every entry is on his own thread (the sneak event, his entity task, his quit, death and world
 * events); the map is concurrent only because different players live on different regions under Folia.
 */
public final class PounceCharges {

    /** Why a hold ended without a launch. */
    public enum Reason {
        NOT_HELD, RIDING, FLYING, GLIDING, SWIMMING, DOWNED, REVIVE_REACH, NOT_ON_GROUND, NOT_SNEAKING, EARLY_RELEASE,
        REFUSED, REPLACED, QUIT, DEATH, WORLD_CHANGE, DISABLE;

        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What would refuse the launch now: nothing, the trigger's cooldown, or his Strength. Asked, never spent. */
    public enum Refusal { NONE, COOLDOWN, STRENGTH }

    /** The cues the Paper side presents at his feet. */
    public enum Cue { START, CHARGE, FULL }

    /**
     * HIS FOOTING, read on his thread each time it is asked. {@code holdsWeapon}: the main hand holds the weapon the hold
     * began with. {@code reviveReach}: he stands within a dragon fight's revive radius of a downed ally he may revive.
     */
    public record Footing(boolean holdsWeapon, boolean riding, boolean flying, boolean gliding, boolean swimming,
                          boolean downed, boolean reviveReach, boolean onGround, boolean sneaking) {

        /** The first thing that forbids a charge, in this order, or empty. */
        public Optional<Reason> blocker() {
            if (!holdsWeapon) return Optional.of(Reason.NOT_HELD);
            if (riding) return Optional.of(Reason.RIDING);
            if (flying) return Optional.of(Reason.FLYING);
            if (gliding) return Optional.of(Reason.GLIDING);
            if (swimming) return Optional.of(Reason.SWIMMING);
            if (downed) return Optional.of(Reason.DOWNED);
            if (reviveReach) return Optional.of(Reason.REVIVE_REACH);
            if (!onGround) return Optional.of(Reason.NOT_ON_GROUND);
            if (!sneaking) return Optional.of(Reason.NOT_SNEAKING);
            return Optional.empty();
        }
    }

    /** Him and the world, as the Paper side reaches them; every call on his own thread. */
    public interface Port {
        Footing footing(UUID who, String weaponId);

        /** What would refuse the trigger now. Spends nothing and starts nothing. */
        Refusal refusal(UUID who, TriggerBinding trigger);

        void cue(UUID who, Cue cue, CastSpec.Pounce spec);

        /** The EXISTING notice for {@code why} (never {@link Refusal#NONE}), through the one action-bar door. */
        void refused(UUID who, TriggerBinding trigger, Refusal why);

        /**
         * Spend the cost, start the cooldown and launch him, now. False if a gate refused it there (the Port has shown
         * that refusal's notice).
         */
        boolean launch(UUID who, String weaponId, TriggerBinding trigger);

        String name(UUID who);
    }

    /** One hold. {@code refused} is the refusal it began under ({@link Refusal#NONE} for a real charge). */
    public record Hold(long id, String weaponId, TriggerBinding trigger, CastSpec.Pounce spec, int held, boolean full,
                       Refusal refused) {
        Hold next(int h, boolean f) {
            return new Hold(id, weaponId, trigger, spec, h, f, refused);
        }
    }

    private final Port port;
    private final Consumer<String> trace;
    private final Map<UUID, Hold> holds = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    public PounceCharges(Port port, Consumer<String> trace) {
        this.port = port;
        this.trace = trace;
    }

    /**
     * Shift went down with {@code weaponId} in his main hand, whose {@code sneak_charge} trigger is {@code trigger}. Returns
     * the hold's id when one is kept (the caller ticks it), or -1 when nothing is held.
     */
    public long press(UUID who, String weaponId, TriggerBinding trigger) {
        if (!(trigger.ability().cast() instanceof CastSpec.Pounce spec)) return -1;
        Hold old = holds.remove(who);
        if (old != null) cancelled(who, old, Reason.REPLACED);
        // At the press the server has not yet set him sneaking (the toggle event comes before the change), so the last
        // blocker, NOT_SNEAKING, is not asked here; it is from the first tick on.
        Optional<Reason> blocker = port.footing(who, weaponId).blocker();
        if (blocker.isPresent() && blocker.get() != Reason.NOT_SNEAKING) return -1;
        Refusal refusal = port.refusal(who, trigger);
        Hold hold = new Hold(ids.incrementAndGet(), weaponId, trigger, spec, 0, false, refusal);
        holds.put(who, hold);
        trace.accept("POUNCE start player=" + port.name(who) + " weapon=" + weaponId + " charge_ticks=" + spec.chargeTicks()
                + " refused=" + refusal.name().toLowerCase(Locale.ROOT));
        if (refusal == Refusal.NONE) {
            port.cue(who, Cue.START, spec);
            if (spec.chargeVisual() != null) port.cue(who, Cue.CHARGE, spec);
        }
        return hold.id();
    }

    /** One tick of hold {@code id}. Returns whether the caller should tick it again. */
    public boolean tick(UUID who, long id) {
        Hold h = holds.get(who);
        if (h == null || h.id() != id) return false;
        Optional<Reason> blocker = port.footing(who, h.weaponId()).blocker();
        if (blocker.isPresent()) {
            holds.remove(who, h);
            cancelled(who, h, blocker.get());
            return false;
        }
        int held = h.held() + 1;
        if (h.full()) {
            holds.replace(who, h, h.next(held, true));
            return true;
        }
        if (held < h.spec().chargeTicks()) {
            holds.replace(who, h, h.next(held, false));
            if (h.refused() == Refusal.NONE && h.spec().chargeVisual() != null && held % h.spec().chargeEveryTicks() == 0) {
                port.cue(who, Cue.CHARGE, h.spec());
            }
            return true;
        }
        // held == charge_ticks: a refused hold says why now, and only now; a charge asks again and is full.
        Refusal now = port.refusal(who, h.trigger());
        if (h.refused() != Refusal.NONE || now != Refusal.NONE) {
            holds.remove(who, h);
            Refusal why = now != Refusal.NONE ? now : h.refused();
            trace.accept("POUNCE refused player=" + port.name(who) + " reason=" + why.name().toLowerCase(Locale.ROOT)
                    + " held=" + held);
            if (now != Refusal.NONE) port.refused(who, h.trigger(), now);
            return false;
        }
        holds.replace(who, h, h.next(held, true));
        trace.accept("POUNCE full player=" + port.name(who) + " held=" + held);
        port.cue(who, Cue.FULL, h.spec());
        return true;
    }

    /** Shift came up. A full charge launches; anything else ends silently. */
    public void release(UUID who) {
        Hold h = holds.remove(who);
        if (h == null) return;
        if (!h.full()) {
            cancelled(who, h, h.refused() == Refusal.NONE ? Reason.EARLY_RELEASE : Reason.REFUSED);
            return;
        }
        // K5 (the seat's amendment 1, 2026-12-18): THE RELEASE ASKS THE FOOTING AGAIN, as a tick does. A slot change, a
        // mount, water, a DOWN or an ally going down in reach can land in the same server tick as the Shift release, after
        // the last tick asked; launching then would spend the cost with no spear in hand. Every blocker but NOT_SNEAKING
        // (Shift has just come up) cancels silently, with its own reason: nothing spent, no cooldown.
        Optional<Reason> blocker = port.footing(who, h.weaponId()).blocker().filter(r -> r != Reason.NOT_SNEAKING);
        if (blocker.isPresent()) {
            cancelled(who, h, blocker.get());
            return;
        }
        boolean launched = port.launch(who, h.weaponId(), h.trigger());
        if (!launched) trace.accept("POUNCE refused player=" + port.name(who) + " reason=at_launch held=" + h.held());
    }

    /** His quit, death or world change: any hold ends, silently. */
    public void clear(UUID who, Reason why) {
        Hold h = holds.remove(who);
        if (h != null) cancelled(who, h, why);
    }

    /** The plugin's disable: every hold ends. */
    public void clearAll(Reason why) {
        for (UUID who : java.util.List.copyOf(holds.keySet())) clear(who, why);
    }

    /** His hold, for tests and traces. */
    public Optional<Hold> hold(UUID who) {
        return Optional.ofNullable(holds.get(who));
    }

    private void cancelled(UUID who, Hold h, Reason why) {
        trace.accept("POUNCE cancel player=" + port.name(who) + " reason=" + why.token() + " held=" + h.held());
    }
}
