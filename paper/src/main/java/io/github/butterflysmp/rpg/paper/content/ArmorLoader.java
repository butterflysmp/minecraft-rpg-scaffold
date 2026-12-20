package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorRegistry;
import io.github.butterflysmp.rpg.core.weapon.ArmorSetBonus;
import io.github.butterflysmp.rpg.core.weapon.ArmorSlot;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Turns YAML into {@link ArmorDefinition}. The only class that knows the armor schema.
 *
 * <h2>ONE FILE, FOUR DEFINITIONS -- the one place armor diverges from every other loader</h2>
 *
 * Every other content type is one file, one id, id taken from the filename. Armor is authored one
 * file per MATERIAL TIER, each expanding to the four slot pieces. That is deliberate: rarity and
 * flavour are genuinely per-tier properties, and twenty-four files repeating them four times each
 * would put the same fact in four places and invite three of them to drift.
 *
 * <p><b>Ids come from each piece's {@code material} token, not from the filename</b> --
 * {@code diamond_helmet}, {@code golden_chestplate}, {@code leather_boots}. The filename names the
 * tier and is not an id at all. The material token is already unique across the roster, is already
 * the name a player would guess at {@code /rpg give}, and derives correctly for the tiers whose
 * display names are irregular (leather's pieces are Cap, Tunic and Pants, so a name-derived id
 * would produce {@code leather_cap} for an item whose material is {@code leather_helmet}).
 *
 * <p>Fails soft, and LOUDLY about the size of the failure: a malformed tier file is logged, NAMED,
 * and skipped -- and the warning says it took FOUR pieces with it, because one bad file silently
 * costing a quarter of the roster is exactly the kind of loss that reads as "armor is a bit thin"
 * rather than as a defect. The refusals live in {@link ArmorDefinition}'s constructor, so the schema
 * knows how to READ a file and the model knows what is legal.
 *
 * <p><b>CORRECTED 2026-11-25 (A1): the {@code defense} value this reads IS the piece's Defense</b>, through
 * {@code ArmorDefenseSource} in the scan. It said "DISPLAY-ONLY" until then, when the stat read vanilla and
 * {@code ArmorConsistency} checked the two agreed; that check is now coverage (A2).
 */
public final class ArmorLoader {

    /** The four slot keys a tier file's {@code pieces:} map must be keyed by. */
    static final String PIECES = "pieces";

    private final Logger log;
    /**
     * V2 (the Voidren set, 2026-12-19): does this id name a loaded summon? And a loaded element? A {@code type: summon} set
     * bonus naming one that is not is REFUSED here, at load, so the whole tier is skipped by name at enable, never silently
     * at the first equip. READ (RpgPlugin.onEnable): the summons and the elements load BEFORE the armour, and content loads
     * once, at enable. The plugin passes both registries; the one-argument form accepts every id (the tests' fixtures).
     */
    private final java.util.function.Predicate<String> isLoadedSummon;
    private final java.util.function.Predicate<String> isLoadedElement;

    public ArmorLoader(Logger log) {
        this(log, id -> true, id -> true);
    }

    public ArmorLoader(Logger log, java.util.function.Predicate<String> isLoadedSummon,
                       java.util.function.Predicate<String> isLoadedElement) {
        this(log, isLoadedSummon, isLoadedElement, YamlConfiguration::loadConfiguration);
    }

    /**
     * How one file is read. Production always reads with {@code YamlConfiguration.loadConfiguration}; this
     * package-private form exists so a test can hand in a reader that THROWS (the seat's amendment 1, 2026-12-19,
     * ArmorStandaloneLoaderTest), which is the only way the "could not be loaded" arm below is ever exercised.
     */
    ArmorLoader(Logger log, java.util.function.Predicate<String> isLoadedSummon,
                java.util.function.Predicate<String> isLoadedElement,
                java.util.function.Function<File, YamlConfiguration> reader) {
        this.log = log;
        this.isLoadedSummon = isLoadedSummon;
        this.isLoadedElement = isLoadedElement;
        this.reader = reader;
    }

    private final java.util.function.Function<File, YamlConfiguration> reader;

    public ArmorRegistry loadAll(File armorDir) {
        ArmorRegistry registry = new ArmorRegistry();
        File[] files = armorDir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null) return registry;

        Arrays.sort(files); // deterministic load order across filesystems
        int skippedFiles = 0;
        int skippedPieces = 0;
        for (File f : files) {
            // 0 means "not read": the file's load itself threw, so what it defines is not known.
            int defines = 0;
            try {
                // THE LOAD IS INSIDE THE GUARD (the seat's amendment 1, 2026-12-19): a file whose read throws costs
                // that file, never the whole armour load at enable. It sat here until #618 moved it out to count the
                // pieces; the count is now taken after the read, inside the same try.
                YamlConfiguration yaml = reader.apply(f);
                // A STANDALONE file (piece:) defines one piece; a tier file (pieces:) four. Decided before parsing, so
                // the warning names what THIS file cost.
                defines = yaml.contains(PIECE) ? 1 : ArmorSlot.values().length;
                List<ArmorDefinition> parsed = yaml.contains(PIECE) ? List.of(parseStandalone(tierOf(f), yaml))
                        : parseTier(tierOf(f), yaml);
                for (ArmorDefinition piece : parsed) {
                    registry.register(piece);
                }
            } catch (RuntimeException ex) {
                skippedFiles++;
                // An unread file is COUNTED as a tier's four in the tally, as the base did (CC's call): the tally
                // names a loss, and four is the most one file can cost. Its own warning says the count is not known.
                skippedPieces += defines == 0 ? ArmorSlot.values().length : defines;
                // Naming the piece count is the point of this message. "Skipping malformed armor
                // 'diamond.yml'" understates the loss by a factor of four, and a roster that is
                // four pieces short does not look broken from in-game -- it looks like a tier
                // nobody has authored yet.
                String cost = defines == 0
                        ? " -- this file could not be read, so the pieces it defines are not known; ALL of them are now missing."
                        : defines == 1 ? " -- this file defines 1 piece, and it is now missing."
                        : " -- this file defines " + defines + " pieces, and ALL of them are now missing.";
                log.warning("Skipping malformed armor tier '" + f.getName() + "': " + ex.getMessage() + cost);
            }
        }
        if (skippedFiles > 0) {
            log.warning(skippedFiles + " armor tier file(s) were skipped, costing " + skippedPieces
                    + " pieces. The server is still running, but those pieces cannot be minted.");
        }
        return registry;
    }

    /** The tier name is the filename: diamond.yml -> diamond. Used in messages, never as an id. */
    private static String tierOf(File f) {
        String name = f.getName();
        return name.substring(0, name.length() - ".yml".length());
    }

    /**
     * One tier file to its four pieces.
     *
     * <p>Throws on the FIRST bad piece rather than skipping it, so a tier is all-or-nothing. A
     * partially-loaded tier -- three slots present, one silently absent -- is the worst of the
     * available outcomes: a player finds three quarters of a set and no log line explains the gap.
     * Whole-file refusal makes the loss loud and the message actionable.
     */
    private List<ArmorDefinition> parseTier(String tier, ConfigurationSection s) {
        Rarity rarity = rarity(s.getString("rarity", "common"), tier);

        // A scalar where a list belongs is silently ignored by getStringList, which is how a
        // one-line flavor: disappears with no explanation. Warn, exactly as the other loaders do.
        if (s.isString("flavor")) {
            log.warning("Armor tier '" + tier + "' has a scalar 'flavor:'; it must be a YAML list "
                    + "(one '- ' item per line). Ignoring it.");
        }
        List<String> flavor = s.getStringList("flavor");

        // B1 (2026-11-25): THE SET is the four pieces of this file, and set_bonus: its typed list. Refused whole, like
        // any other bad key, so a typo'd type never loads as a set that silently grants nothing.
        List<ArmorSetBonus> setBonus = setBonus(tier, s, isLoadedSummon, isLoadedElement);

        ConfigurationSection pieces = s.getConfigurationSection(PIECES);
        if (pieces == null) {
            throw new IllegalArgumentException("armor tier '" + tier + "' has no '" + PIECES
                    + ":' section; it must name all " + ArmorSlot.values().length + " slots");
        }

        // Walked over the SLOT AXIS rather than over the file's own keys, deliberately. Iterating
        // the YAML would silently accept a file that defines three slots, and would accept a typo'd
        // key ('foot:') as a fourth piece nobody asked for. Walking the enum means a missing slot is
        // a named refusal and an unknown key is simply never read.
        List<ArmorDefinition> parsed = new java.util.ArrayList<>();
        for (ArmorSlot slot : ArmorSlot.values()) {
            String key = slot.name().toLowerCase(java.util.Locale.ROOT);
            ConfigurationSection piece = pieces.getConfigurationSection(key);
            if (piece == null) {
                throw new IllegalArgumentException("armor tier '" + tier + "' is missing its '"
                        + key + "' piece");
            }
            parsed.add(parsePiece(tier, slot, piece, rarity, flavor, setBonus, Optional.of(tier)));
        }
        // "A set with fewer than four pieces" (B1) cannot load: the slot walk above refuses the tier at the first
        // missing slot, so every set that reaches the registry has exactly one piece per slot.
        return parsed;
    }

    /** The key of a STANDALONE file's one piece (the elytra, 2026-12-19), beside a tier file's {@link #PIECES}. */
    static final String PIECE = "piece";

    /** The key, inside a standalone {@link #PIECE}, naming the one slot it is worn in. */
    static final String SLOT = "slot";

    /**
     * A STANDALONE FILE: ONE PIECE THAT BELONGS TO NO SET (the elytra, Ben, 2026-12-19: "the elytra to become one of our
     * items"). Beside the four-piece tier, not instead of it: a file holding {@code piece:} is this form, and every other
     * file is still a tier, refused whole without all four slots.
     *
     * <pre>
     *   rarity: rare          # top level, as in a tier file; so is flavor:
     *   piece:
     *     slot: chest         # head, chest, legs or feet: REQUIRED
     *     material: elytra    # and every key a tier's piece takes (id, display_name, defense, craft_result, ...)
     * </pre>
     *
     * <p>Refused WHOLE, each naming the file and the key: {@code piece:} beside {@code pieces:} (which form is it?), a
     * {@code set_bonus:} (a piece of no set has no set to give a bonus), a {@code piece:} that is not a section, and a
     * {@code slot:} that is missing or not one of the four. The piece's {@code set} is EMPTY, so {@code ArmorSetDecision}
     * skips it and it never counts toward, or completes, any set.
     */
    private ArmorDefinition parseStandalone(String file, ConfigurationSection s) {
        if (s.contains(PIECES)) {
            throw new IllegalArgumentException("armor file '" + file + "' has both '" + PIECE + ":' and '" + PIECES
                    + ":'; a standalone piece is one '" + PIECE + ":' and a tier is four '" + PIECES + ":'");
        }
        if (s.contains(SET_BONUS)) {
            throw new IllegalArgumentException("armor file '" + file + "' is a standalone '" + PIECE + ":' with a '"
                    + SET_BONUS + ":'; a piece of no set has no set bonus");
        }
        ConfigurationSection piece = s.getConfigurationSection(PIECE);
        if (piece == null) {
            throw new IllegalArgumentException("armor file '" + file + "' has a '" + PIECE
                    + ":' that is not a section of keys");
        }
        String slotToken = piece.getString(SLOT);
        if (slotToken == null || slotToken.isBlank()) {
            throw new IllegalArgumentException("armor file '" + file + "' piece has no '" + SLOT + ":'; it must be one of "
                    + slotTokens());
        }
        ArmorSlot slot = null;
        for (ArmorSlot candidate : ArmorSlot.values()) {
            if (candidate.name().equalsIgnoreCase(slotToken.trim())) slot = candidate;
        }
        if (slot == null) {
            throw new IllegalArgumentException("armor file '" + file + "' piece has unknown '" + SLOT + ": " + slotToken
                    + "'; it must be one of " + slotTokens());
        }
        Rarity rarity = rarity(s.getString("rarity", "common"), file);
        if (s.isString("flavor")) {
            log.warning("Armor file '" + file + "' has a scalar 'flavor:'; it must be a YAML list "
                    + "(one '- ' item per line). Ignoring it.");
        }
        return parsePiece(file, slot, piece, rarity, s.getStringList("flavor"), List.of(), Optional.empty());
    }

    /** {@code [head, chest, legs, feet]}, for a refusal. */
    private static List<String> slotTokens() {
        return Arrays.stream(ArmorSlot.values()).map(x -> x.name().toLowerCase(java.util.Locale.ROOT)).toList();
    }

    /** The elytra's three keys on a piece (2026-12-19): each absent is the value every piece before it had. */
    static final String UNSCORED = "unscored";
    static final String WEAR = "wear";
    static final String FOOTER_NOUN = "footer_noun";

    /** The key of a tier's set bonus list. */
    static final String SET_BONUS = "set_bonus";

    /**
     * B1: {@code set_bonus:} as a list of {@code {type: <token>, value: <number>}}. Absent is no bonus. Refused: a
     * non-list, an entry that is not a map, an unknown type, a missing or non-numeric value; and (by
     * {@link ArmorSetBonus}) a non-finite or zero value.
     */
    static List<ArmorSetBonus> setBonus(String tier, ConfigurationSection s,
                                        java.util.function.Predicate<String> isLoadedSummon,
                                        java.util.function.Predicate<String> isLoadedElement) {
        if (!s.contains(SET_BONUS)) return List.of();
        if (!s.isList(SET_BONUS)) {
            throw new IllegalArgumentException("armor tier '" + tier + "' has a '" + SET_BONUS
                    + ":' that is not a list; write one '- type: ..., value: ...' entry per bonus");
        }
        List<ArmorSetBonus> bonuses = new java.util.ArrayList<>();
        for (Object entry : s.getList(SET_BONUS)) {
            if (!(entry instanceof java.util.Map<?, ?> map)) {
                throw new IllegalArgumentException("armor tier '" + tier + "' has a set_bonus entry that is not"
                        + " 'type: ..., value: ...': " + entry);
            }
            Object typeToken = map.get("type");
            ArmorSetBonus.Type type = ArmorSetBonus.Type.fromToken(typeToken == null ? null : typeToken.toString());
            if (type == null) {
                throw new IllegalArgumentException("armor tier '" + tier + "' has a set_bonus of unknown type '"
                        + typeToken + "'; expected one of " + java.util.Arrays.stream(ArmorSetBonus.Type.values())
                        .map(ArmorSetBonus.Type::token).toList());
            }
            if (type == ArmorSetBonus.Type.STRIKE) {
                int pieces = pieces(tier, type, map.get(PIECES_NEEDED));
                try {
                    bonuses.add(ArmorSetBonus.strike(strike(tier, map), pieces));
                } catch (IllegalArgumentException ex) {
                    throw new IllegalArgumentException("armor tier '" + tier + "': " + ex.getMessage());
                }
                continue;
            }
            if (type == ArmorSetBonus.Type.SUMMON) {
                int pieces = pieces(tier, type, map.get(PIECES_NEEDED));
                try {
                    bonuses.add(ArmorSetBonus.summon(summon(tier, map, isLoadedSummon, isLoadedElement), pieces));
                } catch (IllegalArgumentException ex) {
                    throw new IllegalArgumentException("armor tier '" + tier + "': " + ex.getMessage());
                }
                continue;
            }
            if (!(map.get("value") instanceof Number value)) {
                throw new IllegalArgumentException("armor tier '" + tier + "' has a set_bonus " + type.token()
                        + " whose value is missing or not a number: " + map.get("value"));
            }
            int pieces = pieces(tier, type, map.get(PIECES_NEEDED));
            try {
                bonuses.add(new ArmorSetBonus(type, value.doubleValue(), pieces));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("armor tier '" + tier + "': " + ex.getMessage());
            }
        }
        return bonuses;
    }

    /** A2: the key of the count a set_bonus entry needs. */
    static final String PIECES_NEEDED = "pieces";

    /**
     * A2 (the seat, 2026-12-03): {@code pieces:} on one set_bonus entry. Absent is {@link ArmorSetBonus#FULL_SET}, so every
     * file written before it reads as before. Refused by name: a non-number, or a number that is not whole (YAML's
     * {@code 2.5} would otherwise be cut to 2). The range, 1 to 4, is {@link ArmorSetBonus}'s.
     */
    static int pieces(String tier, ArmorSetBonus.Type type, Object raw) {
        if (raw == null) return ArmorSetBonus.FULL_SET;
        if (!(raw instanceof Number n) || n.doubleValue() != Math.rint(n.doubleValue())) {
            throw new IllegalArgumentException("armor tier '" + tier + "' has a set_bonus " + type.token()
                    + " whose pieces is not a whole number: " + raw);
        }
        return n.intValue();
    }

    /**
     * A3 (the seat, 2026-12-03): one {@code type: strike} entry's terms. Every key is REQUIRED, none defaulted: a missing
     * number would be a strike the file never asked for. Whole numbers where the engine counts (ticks, targets), refused
     * by name otherwise; the ranges are {@code ArmorStrike}'s. No {@code value:} (its damage is {@code damage:}).
     */
    static io.github.butterflysmp.rpg.core.weapon.ArmorStrike strike(String tier, java.util.Map<?, ?> m) {
        return new io.github.butterflysmp.rpg.core.weapon.ArmorStrike(
                number(tier, m, "radius"), number(tier, m, "damage"), whole(tier, m, "cooldown_ticks"),
                text(tier, m, "element"), whole(tier, m, "max_targets"), number(tier, m, "jump_range"),
                whole(tier, m, "hit_memory_ticks"), text(tier, m, "bolt_visual"), text(tier, m, "sound_visual"));
    }

    /**
     * V2 (the Voidren set, 2026-12-19): one {@code type: summon} entry's terms. Every key REQUIRED, none defaulted:
     * {@code summon} (a loaded summon's id), {@code element} (a loaded element), {@code description} (the tooltip's line)
     * and {@code can_be_hurt} (a YAML boolean, so whoever authors a second summon-keeping set must decide it). No
     * {@code value:} (a summon entry's value is {@link ArmorSetBonus#SUMMON_VALUE}). Each refusal names its key.
     */
    static io.github.butterflysmp.rpg.core.weapon.ArmorSummon summon(String tier, java.util.Map<?, ?> m,
                                                                     java.util.function.Predicate<String> isLoadedSummon,
                                                                     java.util.function.Predicate<String> isLoadedElement) {
        String summon = summonText(tier, m, "summon");
        if (!isLoadedSummon.test(summon)) {
            throw new IllegalArgumentException("armor tier '" + tier + "' has a summon set bonus naming summon '" + summon
                    + "', which no file in content/summons defines");
        }
        String element = summonText(tier, m, "element");
        if (!isLoadedElement.test(element)) {
            throw new IllegalArgumentException("armor tier '" + tier + "' has a summon set bonus naming element '" + element
                    + "', which no file in content/elements defines");
        }
        String description = summonText(tier, m, "description");
        if (!(m.get(CAN_BE_HURT) instanceof Boolean canBeHurt)) {
            throw new IllegalArgumentException("armor tier '" + tier + "' has a summon set bonus whose " + CAN_BE_HURT
                    + " is missing or not true/false: " + m.get(CAN_BE_HURT));
        }
        return new io.github.butterflysmp.rpg.core.weapon.ArmorSummon(summon, element, description, canBeHurt);
    }

    /** V5: the key that says whether a set's kept summon can be hurt. */
    static final String CAN_BE_HURT = "can_be_hurt";

    private static String summonText(String tier, java.util.Map<?, ?> m, String key) {
        Object v = m.get(key);
        if (!(v instanceof String s) || s.isBlank()) {
            throw new IllegalArgumentException("armor tier '" + tier + "' has a summon set bonus whose " + key
                    + " is missing or blank: " + v);
        }
        return s.trim();
    }

    private static double number(String tier, java.util.Map<?, ?> m, String key) {
        if (!(m.get(key) instanceof Number n)) {
            throw new IllegalArgumentException("armor tier '" + tier + "' has a strike whose " + key
                    + " is missing or not a number: " + m.get(key));
        }
        return n.doubleValue();
    }

    private static int whole(String tier, java.util.Map<?, ?> m, String key) {
        double v = number(tier, m, key);
        if (v != Math.rint(v) || Math.abs(v) > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("armor tier '" + tier + "' has a strike whose " + key
                    + " is not a whole number: " + m.get(key));
        }
        return (int) v;
    }

    private static String text(String tier, java.util.Map<?, ?> m, String key) {
        Object v = m.get(key);
        if (!(v instanceof String s) || s.isBlank()) {
            throw new IllegalArgumentException("armor tier '" + tier + "' has a strike whose " + key
                    + " is missing or blank: " + v);
        }
        return s.trim();
    }

    /** A per-piece id, for a tier whose pieces share a material with another tier's (the seat's A1, 2026-12-03). */
    static final String PIECE_ID = "id";

    private ArmorDefinition parsePiece(String tier, ArmorSlot slot, ConfigurationSection s,
                                       Rarity rarity, List<String> flavor, List<ArmorSetBonus> setBonus,
                                       Optional<String> set) {
        // The material is REQUIRED and has no default, unlike every other loader's material key.
        // It cannot have one: it is also the id, so a default would give two tiers the same id and
        // the second would be refused by the registry as a duplicate -- a confusing way to report a
        // missing key.
        String material = s.getString("material");
        if (material == null || material.isBlank()) {
            throw new IllegalArgumentException("armor tier '" + tier + "' piece '"
                    + slot.name().toLowerCase(java.util.Locale.ROOT)
                    + "' has no 'material:'; it is also the piece's id, so it cannot be defaulted");
        }

        String displayName = s.getString("display_name", material);

        // Defaults to 0, the way the weapon loader's attack_damage and the shield loader's block_dr
        // do: an absent stat is a stat of zero and the tooltip says so, rather than the loader
        // inventing a number the file never asked for. (Until 2026-11-25 ArmorConsistency then reported the
        // mismatch against vanilla; under A1 the authored number IS the Defense, so a missing key is a piece
        // worth 0, and the tooltip's "Defense: 0" is the only signal.)
        // 2026-12-19 (the elytra, E9: "A piece with 0 Defense shows no Defense line"): THAT SIGNAL IS GONE. A missing key now
        // reads in game as a piece with no Defense line, like the elytra's authored 0. What still catches it for shipped
        // content is ArmorLoaderTest.everyShippedPieceAuthorsBensDefense, which pins every shipped piece's number.
        double defense = s.getDouble("defense", 0.0);

        // THE CLAIM IS READ FROM THIS SLOT'S SECTION, never from the tier file's top level.
        //
        // One tier file yields FOUR definitions, so a file-level key would have all four claiming
        // the same item -- the index would see a four-way contest, drop the result, and ALL ARMOR
        // WOULD SILENTLY STOP MINTING. Worse, the boot warning would name four armor definitions
        // sharing a craft_result, which reads as a content authoring error and sends whoever
        // investigates into the yml rather than into this method.
        //
        // `s` is the slot's own section, the same one `material` above came from.
        Optional<String> craftResult = Optional.ofNullable(s.getString("craft_result"));

        // THE ID IS THE MATERIAL UNLESS THE PIECE NAMES ONE (A1, 2026-12-03, the Wither Rot set). A second set on the same
        // items (Wither Rot on netherite) cannot take the material as its id: the registry refuses a duplicate, so the
        // whole tier would be skipped. It names its own, and the material's tier keeps the material as its id, which is
        // what lets an UNTAGGED item resolve by its material to that tier and never to the second (ArmorDefenseSource's
        // A3 lookup; ArmorCoverage reports a material no piece holds as its id). Blank is refused, not defaulted.
        String id = material;
        if (s.contains(PIECE_ID)) {
            id = s.getString(PIECE_ID);
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("armor tier '" + tier + "' piece '"
                        + slot.name().toLowerCase(java.util.Locale.ROOT) + "' has a blank 'id:'");
            }
        }

        // THE ELYTRA'S THREE KEYS (2026-12-19), read on any piece, each absent as every piece before it:
        //   unscored: true      carries no gear score and takes no seat (BEN: "Enchants only")       default false
        //   wear: glide         worn by the normal game's gliding, never by a hit (BEN: "Gliding only")  default hit
        //   footer_noun: "..."  the footer's kind word, in place of the slot's noun                   default the slot's
        // A non-boolean unscored and an unknown wear are refused by name, never read as the default.
        if (s.contains(UNSCORED) && !s.isBoolean(UNSCORED)) {
            throw new IllegalArgumentException("armor tier '" + tier + "' piece '"
                    + slot.name().toLowerCase(java.util.Locale.ROOT) + "' has an '" + UNSCORED
                    + ":' that is not true/false: " + s.get(UNSCORED));
        }
        boolean unscored = s.getBoolean(UNSCORED, false);
        ArmorDefinition.Wear wear = ArmorDefinition.Wear.HIT;
        if (s.contains(WEAR)) {
            wear = ArmorDefinition.Wear.fromToken(s.getString(WEAR));
            if (wear == null) {
                throw new IllegalArgumentException("armor tier '" + tier + "' piece '"
                        + slot.name().toLowerCase(java.util.Locale.ROOT) + "' has unknown '" + WEAR + ": "
                        + s.get(WEAR) + "'; it must be hit or glide");
            }
        }
        Optional<String> footerNoun = Optional.ofNullable(s.getString(FOOTER_NOUN));

        return new ArmorDefinition(id, displayName, rarity, material, slot, defense, flavor,
                craftResult, set, setBonus, unscored, wear, footerNoun);
    }

    /** Unknown rarity throws, which the caller turns into a named, skipped file. */
    private static Rarity rarity(String name, String tier) {
        Rarity rarity = Rarity.fromName(name);
        if (rarity == null) {
            throw new IllegalArgumentException("armor tier '" + tier + "' has unknown rarity '"
                    + name + "'");
        }
        return rarity;
    }
}
