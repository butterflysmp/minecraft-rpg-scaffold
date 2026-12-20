package io.github.butterflysmp.rpg.core.enchant;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The wire form of an {@link EnchantState}: one versioned string, for one PDC key.
 *
 * <pre>
 *   state := "v1" { ";" slot }
 *   slot  := [ cand { "," cand } ] ":" activeIndex
 *   cand  := enchantId "=" level
 * </pre>
 *
 * Worked: {@code empty()} is {@code "v1"}; a real item is
 * {@code "v1;unbreaking=3,sharpness=1:0;unbreaking=2:-1"}; a slot that offers nothing is
 * {@code "v1;:-1"}.
 *
 * <p><b>This is the repo's first string codec</b>, and the departure from the house convention (one
 * typed PDC key per scalar, assembled in paper) is deliberate. The arity here is genuinely variable
 * -- slots times candidates, and BOTH counts are decisions the roster pass has not made -- so a
 * per-scalar scheme means either a fixed grid of keys written whether used or not, or a key count
 * that changes with the data. Neither can be versioned atomically, and versioning is the whole
 * point: this string outlives the build that wrote it.
 *
 * <p>Three departures from the old repo's {@code EnchantData}, each buying something:
 * <ol>
 *   <li>the level rides the CANDIDATE ({@code id=level}), not the choice. That difference IS the
 *       richer model -- the old form could only remember one level per slot, which is what made a
 *       swap forget the other candidate's progress;</li>
 *   <li>the active choice is an INDEX, not a repeated id, so it cannot name something the candidate
 *       list does not offer;</li>
 *   <li>{@code slotCount} is dropped. The old parser needed it to pad; this one trusts the
 *       segments, so there is no second source of truth to disagree with the first.</li>
 * </ol>
 *
 * <p><b>{@link #decode} is TOTAL: no input, however malformed or adversarial, throws.</b> It
 * repairs, clamps and drops so it can only ever hand {@link EnchantState}'s constructors legal
 * input. That matters because this string arrives off an item that may have been written by a
 * different build, and an exception here would surface as a failed tooltip render or a failed join,
 * not as a diagnosable error. Every repair fails toward "less enchanted", never toward more.
 *
 * <p><b>It caps how many candidates a slot holds, since 2026-12-19</b> (Ben's "Bottom one, no refund"): a slot with more
 * than {@code EnchantRoll.MAX_CANDIDATES} reads as its first that many ({@link CandidateCap}). Until then the candidate
 * count was uncapped here and only {@code EnchantMenuLayout.overflow} bounded it. The slot COUNT is still uncapped.
 *
 * <p>Note what decode does NOT do: resolve ids. It has no idea which enchants exist. An id the
 * registry no longer knows survives decoding and is dealt with by the two readers, each of which
 * has a reason to prefer showing it to hiding it.
 */
public final class EnchantCodec {

    private EnchantCodec() {}

    /**
     * The grammar's version tag. An unrecognised one decodes to empty rather than being guessed at,
     * which is only safe because {@code WeaponItems.carryEnchants} moves the RAW string across a
     * re-mint without ever decoding it -- so a v2 blob read by a v1 build renders as unenchanted
     * and is handed back intact, rather than being silently rewritten into v1 and losing whatever
     * v2 added. (2026-12-19: the carry now rewrites a string of THIS version whose candidate cap changes it, by
     * {@link #recapped}; a string of any other version still moves raw.)
     */
    static final String VERSION = "v1";

    // The four delimiters. EnchantCandidate refuses an id containing any of them, which is what
    // makes encode injective.
    //
    // They are split with Pattern.quote because String.split takes a REGEX, not a literal. ';' and
    // ',' happen to be regex-safe, so today this is belt and braces -- but a delimiter changed to a
    // metacharacter ('|' being the obvious one, and alternation of two empty branches splits
    // between every character) would silently stop parsing every blob already on every item, while
    // encode carried on writing them. Quoting means the grammar is whatever these constants say,
    // not whatever the regex engine reads them as.
    private static final char SLOT = ';';
    private static final char CANDIDATE = ',';
    private static final char LEVEL = '=';
    private static final char ACTIVE = ':';

    /** The exact grammar above. Pinned by a literal-form test, not merely by a round trip. */
    public static String encode(EnchantState state) {
        StringBuilder out = new StringBuilder(VERSION);
        for (EnchantSlot slot : state.slots()) {
            out.append(SLOT);
            List<EnchantCandidate> candidates = slot.candidates();
            for (int i = 0; i < candidates.size(); i++) {
                if (i > 0) out.append(CANDIDATE);
                out.append(candidates.get(i).enchantId()).append(LEVEL).append(candidates.get(i).level());
            }
            out.append(ACTIVE).append(slot.activeIndex());
        }
        return out.toString();
    }

    /**
     * Parse a blob. Never throws; never returns null.
     *
     * A malformed SLOT degrades to an empty slot and the other slots survive, rather than the whole
     * state being discarded -- one corrupt segment must not cost a player the unlocks in the slots
     * either side of it.
     */
    public static EnchantState decode(String raw) {
        // THE CAP JOINS THE NORMALISATION (Ben, 2026-12-19: "Bottom one, no refund"). A slot holding more candidates
        // than EnchantRoll.MAX_CANDIDATES reads as its first MAX_CANDIDATES, with nothing active if the active one was
        // cut (CandidateCap). So no reader -- the table, effective(), lore, damage -- ever meets a fourth candidate,
        // whether or not the item has been re-minted since. Toward "less enchanted", like every other repair here.
        return CandidateCap.capped(decodeUncapped(raw), EnchantRoll.MAX_CANDIDATES);
    }

    /** {@link #decode} without the candidate cap: what the string literally holds, repaired but not cut. */
    private static EnchantState decodeUncapped(String raw) {
        if (raw == null || raw.isBlank()) return EnchantState.empty();

        String[] parts = raw.split(Pattern.quote(String.valueOf(SLOT)), -1);
        if (!VERSION.equals(parts[0])) return EnchantState.empty();

        List<EnchantSlot> slots = new ArrayList<>(parts.length - 1);
        for (int i = 1; i < parts.length; i++) slots.add(decodeSlot(parts[i]));
        return new EnchantState(slots);
    }

    /**
     * THE STRING A RE-MINT SHOULD CARRY IN PLACE OF {@code raw}, or empty to carry {@code raw} itself, byte for byte
     * (2026-12-19, the seat's mechanism for Ben's "Bottom one, no refund").
     *
     * <p>Present ONLY for a string of THIS grammar's version whose candidate cap changes what it decodes to: then the
     * capped state's encoding, so the dropped candidate is really gone from the item and does not come back if a later
     * build raises the cap. Empty for null, for a string of any other version (a future grammar this build cannot read
     * must still arrive intact, which is {@code GearItems.carryEnchants}' stated property), and for a string the cap does
     * not change.
     *
     * <p><b>AND EMPTY FOR A STRING THAT IS NOT ALREADY CANONICAL (2026-12-19, #606's first-pass review)</b>: rewritten
     * only when {@code encode(decodeUncapped(raw))} equals {@code raw} exactly, so the string written back differs from
     * the stored one by the dropped candidates ALONE. A string that is over the cap AND odd in another way (a level above
     * the maximum, an unreadable level, a candidate with no {@code =}, a duplicate or blank id, a slot with no {@code :},
     * a bad active index, a {@code +3}) moves raw, as every string did before this stack. Its other repairs, and the cap
     * itself, are still made at every read; none of them is written back here.
     */
    public static java.util.Optional<String> recapped(String raw) {
        if (raw == null || raw.isBlank()) return java.util.Optional.empty();
        String version = raw.split(Pattern.quote(String.valueOf(SLOT)), -1)[0];
        if (!VERSION.equals(version)) return java.util.Optional.empty();
        EnchantState whole = decodeUncapped(raw);
        // CANONICAL ONLY: a string decode would repair in any other way than the cap moves raw.
        if (!encode(whole).equals(raw)) return java.util.Optional.empty();
        EnchantState capped = CandidateCap.capped(whole, EnchantRoll.MAX_CANDIDATES);
        if (capped.equals(whole)) return java.util.Optional.empty();
        return java.util.Optional.of(encode(capped));
    }

    /**
     * IS {@code raw} A STRING OF THIS GRAMMAR'S VERSION (2026-12-20, the conversion ladder): true for a {@code v1} string,
     * false for null, blank, or any other version. A conversion rewrites only a string this build reads; one of another
     * version is carried raw, as {@link #recapped} carries it.
     */
    public static boolean readable(String raw) {
        if (raw == null || raw.isBlank()) return false;
        return VERSION.equals(raw.split(Pattern.quote(String.valueOf(SLOT)), -1)[0]);
    }

    private static EnchantSlot decodeSlot(String raw) {
        int split = raw.indexOf(ACTIVE);
        // No active-index separator at all: not a slot this grammar can read. An empty slot loses
        // nothing that was legible, and keeps the slot's POSITION so the ones after it stay put.
        if (split < 0) return EnchantSlot.empty();

        List<EnchantCandidate> candidates = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        String candidatePart = raw.substring(0, split);
        if (!candidatePart.isEmpty()) {
            for (String token : candidatePart.split(Pattern.quote(String.valueOf(CANDIDATE)), -1)) {
                EnchantCandidate candidate = decodeCandidate(token);
                // EnchantSlot forbids a duplicate id, so the codec REPAIRS one rather than handing
                // it over and turning a corrupt blob into a thrown exception. First wins.
                if (candidate != null && seen.add(candidate.enchantId())) candidates.add(candidate);
            }
        }

        int active = parseOr(raw.substring(split + 1), EnchantSlot.NONE);
        // Fail to "nothing active", never to a lie: an index past the list, or one pointing at a
        // candidate this build reads as locked, must not become an active enchant.
        if (active < 0 || active >= candidates.size() || candidates.get(active).isLocked()) {
            active = EnchantSlot.NONE;
        }
        return new EnchantSlot(candidates, active);
    }

    private static EnchantCandidate decodeCandidate(String token) {
        int split = token.indexOf(LEVEL);
        String id = split < 0 ? token : token.substring(0, split);
        if (id.isBlank()) return null;
        // Cannot happen given what we split on, and checked anyway: EnchantCandidate THROWS on a
        // delimiter, and decode's totality is a promise that outranks this branch being dead.
        for (int i = 0; i < id.length(); i++) {
            if (EnchantCandidate.DELIMITERS.indexOf(id.charAt(i)) >= 0) return null;
        }

        // A missing or unreadable level is LOCKED, not level 1: an unparseable blob must never
        // grant an unlock the player did not earn.
        int level = split < 0 ? 0 : parseOr(token.substring(split + 1), 0);
        // Clamped rather than rejected -- this is the "a later build wrote level 5" case, and
        // dropping the candidate would lose the id as well as the excess.
        level = Math.min(Math.max(level, 0), EnchantState.MAX_LEVEL);
        return new EnchantCandidate(id, level);
    }

    /** {@code Integer.parseInt} that answers rather than throwing. Also catches an overflowing value. */
    private static int parseOr(String raw, int fallback) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
