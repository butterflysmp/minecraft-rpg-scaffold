package io.github.butterflysmp.rpg.core.summon;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * D6, THE CAST AND THE CAP, as a pure decision (the seat's 3a, 2026-11-24). Ben: "each summon weapon can only summon one";
 * a recast replaces it fresh at full cost ("Correct"); at the cap, "Cast refused".
 *
 * <p>SINCE SUMMON COPIES (2026-12-20) a summon is kept per ITEM, and {@link #decide(String, String, List, OptionalInt)}
 * is the rule; the paragraph below is the by-weapon-id form it keeps. Counted BY WEAPON ID, whichever item of that weapon he holds. A cast is REFUSED when his summons from his OTHER
 * weapons, plus this one, would exceed {@code max_summons}, or when the stat has no reading (his profile is loading).
 * Otherwise it REPLACES this weapon's living summon, or makes a NEW one. A refusal costs no mana and starts no cooldown
 * ({@link Verdict#charges}); the caller sends its one notice.
 */
public final class SummonCap {

    private SummonCap() {}

    /** What a summon cast does. */
    public enum Verdict {
        NEW, REPLACE, REFUSED_FULL, REFUSED_UNKNOWN;

        /** Does the cast spend its mana and start its cooldown? Only an allowed one. */
        public boolean charges() {
            return this == NEW || this == REPLACE;
        }
    }

    /**
     * One live summon of his, as the cap reads it (summon copies, 2026-12-20): its weapon id (the KIND, or a set key),
     * the id of the item that cast it ({@code ""} for none: a set's summon), and its body. A {@code record} is a small
     * class whose fields are fixed at construction and whose accessors are generated.
     */
    public record Live(String weaponId, String itemId, UUID body) { }

    /** What a cast does, and the body it replaces (present exactly when the verdict is REPLACE). */
    public record Decision(Verdict verdict, Optional<UUID> replaces) {

        static Decision of(Verdict v) {
            return new Decision(v, Optional.empty());
        }

        static Decision replace(UUID body) {
            return new Decision(Verdict.REPLACE, Optional.of(body));
        }
    }

    /**
     * SUMMON COPIES (Ben, 2026-12-20: <i>"I want players to be able to use duplicates of summons if they have multiple
     * weapons for it"</i>; <i>"Yes, it uses a slot"</i>). Each copy of a summon weapon is its own summon, and every
     * live summon that is not a set's counts toward {@code max_summons}, other copies of this weapon included. In order:
     * <ol>
     *   <li>the max is unknown: REFUSED_UNKNOWN;</li>
     *   <li>this item's own summon lives: REPLACE it, unless he holds more than his max (a max lowered below what lives:
     *       REFUSED_FULL, as before this change);</li>
     *   <li>fewer live than his max: NEW;</li>
     *   <li>full, and a summon of the SAME weapon id lives: REPLACE the OLDEST of them (Ben's option: "At a limit of 1,
     *       the second whistle replaces the first whistle's wolf, as it does today"), again never above his max;</li>
     *   <li>otherwise REFUSED_FULL.</li>
     * </ol>
     * A set's summon ({@link SetSummon#isSetKey}) is never counted and never replaced.
     *
     * @param weaponId   the summon weapon being cast
     * @param itemId     the casting item's id; {@code ""} when it was never stamped (it owns no summon)
     * @param live       his live summons, OLDEST FIRST ({@code SummonStore.live})
     * @param maxSummons his effective max_summons ({@code ProfileService.maxSummons}); empty when unknown
     */
    public static Decision decide(String weaponId, String itemId, List<Live> live, OptionalInt maxSummons) {
        if (maxSummons.isEmpty()) return Decision.of(Verdict.REFUSED_UNKNOWN);
        int max = maxSummons.getAsInt();
        int count = 0;
        Live own = null;
        Live oldestSame = null;
        for (Live l : live) {
            // THE VOIDREN SET'S V4 (2026-12-19; SEAT PLACEHOLDER, OPEN FOR BEN): a body an armour set keeps uses no slot.
            if (SetSummon.isSetKey(l.weaponId())) continue;
            count++;
            if (!l.weaponId().equals(weaponId)) continue;
            if (!itemId.isEmpty() && l.itemId().equals(itemId)) own = l;
            else if (oldestSame == null) oldestSame = l;
        }
        if (own != null) return count <= max ? Decision.replace(own.body()) : Decision.of(Verdict.REFUSED_FULL);
        if (count + 1 <= max) return Decision.of(Verdict.NEW);
        if (oldestSame != null && count <= max) return Decision.replace(oldestSame.body());
        return Decision.of(Verdict.REFUSED_FULL);
    }

    /** The id {@link #decide(String, Set, OptionalInt)} gives the one copy of the weapon being cast. */
    private static final String ONE_COPY = "one-copy";

    /**
     * THE BY-WEAPON-ID FORM, as it read before summon copies (D6, 2026-11-24): every weapon held as ONE copy, the cast
     * by that copy. The same rule as {@link #decide(String, String, List, OptionalInt)}, so it answers exactly as before:
     * REPLACE when this weapon's summon lives and his others plus one fit, NEW when his others plus one fit, else
     * REFUSED_FULL. Kept for the gates' arithmetic tests, which read it with weapon ids.
     *
     * @param weaponId    the summon weapon being cast
     * @param liveWeapons the weapon ids whose summon (his) is alive now, this one included if it lives
     * @param maxSummons  his effective max_summons ({@code ProfileService.maxSummons}); empty when unknown
     */
    public static Verdict decide(String weaponId, Set<String> liveWeapons, OptionalInt maxSummons) {
        List<Live> live = new ArrayList<>();
        long n = 0;
        for (String w : new TreeSet<>(liveWeapons)) {
            live.add(new Live(w, w.equals(weaponId) ? ONE_COPY : "", new UUID(0, ++n)));
        }
        return decide(weaponId, ONE_COPY, live, maxSummons).verdict();
    }
}
