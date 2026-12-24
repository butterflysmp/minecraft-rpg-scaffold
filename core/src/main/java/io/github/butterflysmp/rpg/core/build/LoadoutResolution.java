package io.github.butterflysmp.rpg.core.build;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Which abilities a player of a cell actually casts: their SAVED loadout, or the pool's default when they
 * have none (PLAN-build-system.md section 2.1 and 3.2).
 *
 * <p>Pure, and it takes the saved slots as three nullable ids rather than a storage type, because core
 * depends on nothing ({@code CellLoadout} lives in storage, which depends on core).
 *
 * <h2>The two rules</h2>
 *
 * <ol>
 *   <li><b>No saved loadout for this cell: the pool's default</b>, whole. This is the slice-1 behaviour,
 *       kept for a player who never chose.</li>
 *   <li><b>A saved loadout: each slot is its saved id IF THE POOL STILL OFFERS IT IN THAT ROLE</b> -- an
 *       Ultimate from {@code ultimates}, an Active from {@code actives} -- and EMPTY otherwise. An id the
 *       content removed, or moved from Active to Ultimate, therefore reads as an empty slot rather than
 *       casting something the pool no longer offers there. It does NOT fall back to the default slot by
 *       slot: a player who saved a build gets THEIR build, with a visible hole, never a silent mix of
 *       theirs and the default.</li>
 * </ol>
 */
public final class LoadoutResolution {

    private LoadoutResolution() {}

    /**
     * @param saved empty when the player saved nothing for this cell; otherwise the saved ids, any of them
     *              null for an empty slot
     */
    public static Equipped resolve(PoolDefinition pool, Optional<Saved> saved) {
        if (saved.isEmpty()) {
            Loadout d = pool.defaultLoadout();
            return new Equipped(d.ultimate(), d.active1(), d.active2(), true);
        }
        Saved s = saved.get();
        String ultimate = offers(pool.ultimates(), s.ultimate());
        String active1 = offers(pool.actives(), s.active1());
        String active2 = offers(pool.actives(), s.active2());
        if (active1 != null && active1.equals(active2)) active2 = null;   // one ability, one Active slot
        return new Equipped(ultimate, active1, active2, false);
    }

    /** A saved slot whose id the pool no longer offers in that role: it reads EMPTY, and is logged once. */
    public record Unoffered(LoadoutSlot slot, String id) {}

    /**
     * THE SAVED IDS {@link #resolve} READ AS EMPTY because the pool no longer offers them in their role (an id the content
     * removed, or moved), in slot order: what the "logged once" of PLAN-build-system.md's storage rule names. A slot SAVED
     * empty is not here (it was chosen empty). Empty when nothing was saved. (The seat's A3, 2026-11-27: Smolder replaced
     * {@code ultimate_placeholder_mage}, so a Fire Mage who saved a build names an id no pool offers.)
     */
    public static List<Unoffered> unoffered(PoolDefinition pool, Optional<Saved> saved) {
        if (saved.isEmpty()) return List.of();
        Saved s = saved.get();
        List<Unoffered> out = new ArrayList<>();
        if (s.ultimate() != null && offers(pool.ultimates(), s.ultimate()) == null) {
            out.add(new Unoffered(LoadoutSlot.ULTIMATE, s.ultimate()));
        }
        if (s.active1() != null && offers(pool.actives(), s.active1()) == null) {
            out.add(new Unoffered(LoadoutSlot.ACTIVE_1, s.active1()));
        }
        if (s.active2() != null && offers(pool.actives(), s.active2()) == null) {
            out.add(new Unoffered(LoadoutSlot.ACTIVE_2, s.active2()));
        }
        return Collections.unmodifiableList(out);
    }

    /**
     * The id if the pool offers it in this role, else null. NULL-SAFE ON PURPOSE: the pool's lists are
     * {@code List.copyOf} copies, whose {@code contains(null)} THROWS rather than answering false -- found
     * by {@code LoadoutResolutionTest.savedEmptySlotsStayEmpty}, the first run of which crashed on exactly
     * the empty slot a saved loadout is allowed to have.
     */
    private static String offers(java.util.List<String> offered, String id) {
        return id != null && offered.contains(id) ? id : null;
    }

    /** The saved ids for one cell, any of them null. */
    /**
     * The four fragment slots as equipped (slice 4): a saved id the pool still offers, once each (ruling 11
     * -- a hand-edited duplicate keeps its first slot); anything else reads EMPTY, never a default. Nothing
     * saved is four empties: a pool's default loadout carries no fragments. Always four entries, nulls for
     * empty, in slot order.
     */
    public static List<String> fragments(PoolDefinition pool, List<String> saved) {
        return slots(pool.fragments(), saved, FragmentSlots.COUNT);
    }

    /**
     * The two aspect slots as equipped (slice 5): the fragment rule exactly -- a saved id the pool still
     * offers, once each (the same aspect twice is refused), anything else EMPTY; nothing saved is two empties.
     * Whether an equipped aspect is ACTIVE (its target equipped) is {@code AspectApplication.activeFor}'s
     * question, not this one: an inactive aspect stays slotted.
     */
    public static List<String> aspects(PoolDefinition pool, List<String> saved) {
        return slots(pool.aspects(), saved, AspectSlots.COUNT);
    }

    /** The shared rule for fixed slots of pool-listed ids: offered ids, once each, in slot order; nulls for empty. */
    private static List<String> slots(List<String> offered, List<String> saved, int count) {
        List<String> equipped = new ArrayList<>(Collections.nCopies(count, (String) null));
        if (saved == null) return Collections.unmodifiableList(equipped);
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int slot = 0; slot < count && slot < saved.size(); slot++) {
            String id = offers(offered, saved.get(slot));
            if (id != null && seen.add(id)) equipped.set(slot, id);
        }
        return Collections.unmodifiableList(equipped);
    }

    public record Saved(String ultimate, String active1, String active2) {}

    /**
     * What is equipped: any slot may be empty (null).
     *
     * @param fromDefault true when this is the pool's default because nothing was saved
     */
    public record Equipped(String ultimate, String active1, String active2, boolean fromDefault) {

        public Optional<String> idFor(LoadoutSlot slot) {
            return Optional.ofNullable(switch (slot) {
                case ACTIVE_1 -> active1;
                case ACTIVE_2 -> active2;
                case ULTIMATE -> ultimate;
            });
        }

        /**
         * The slot an id is equipped in (T4, 2026-11-28: {@code /rpg cast} names a cooldown's kind by it), the Ultimate
         * asked first; empty when it is equipped nowhere. A pool's Ultimates and Actives are separate lists, so an id
         * is in at most one role.
         */
        public Optional<LoadoutSlot> slotOf(String id) {
            if (id == null) return Optional.empty();
            for (LoadoutSlot slot : new LoadoutSlot[] {LoadoutSlot.ULTIMATE, LoadoutSlot.ACTIVE_1, LoadoutSlot.ACTIVE_2}) {
                if (id.equals(idFor(slot).orElse(null))) return Optional.of(slot);
            }
            return Optional.empty();
        }

        /** Every equipped id, empties skipped: the castable set for the stone and a /rpg cast without the dev node. */
        public List<String> ids() {
            List<String> ids = new ArrayList<>();
            for (String id : new String[] {ultimate, active1, active2}) if (id != null) ids.add(id);
            return Collections.unmodifiableList(ids);
        }
    }
}
