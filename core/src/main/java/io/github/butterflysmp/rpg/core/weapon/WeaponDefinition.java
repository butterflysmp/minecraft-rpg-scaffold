package io.github.butterflysmp.rpg.core.weapon;

import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.BasicMelee;
import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.combat.SweepShare;

import java.util.List;
import java.util.Optional;

/**
 * One weapon, fully described. Constructed from YAML by the content loader in the
 * paper module -- core never reads files.
 *
 * A weapon is a container of triggers. element and rarity are inert reserved data
 * in Phase 1: element flavors a kit and gates use in Phase 3, rarity parameterizes
 * a loot roll in Phase 4. Here they only color the item name. element is mandatory
 * and never null -- an unflavored weapon is KINETIC, not absent.
 *
 * material is the item the weapon is carried in ("iron_sword", "bow", ...), an opaque
 * presentation string core never interprets -- paper resolves it to a Bukkit Material,
 * exactly as it resolves the MiniMessage displayName. The bow needs a non-sword item, so
 * this became a field; every sword-shaped weapon leaves it at the DEFAULT_MATERIAL.
 */
public record WeaponDefinition(
        String id,
        String displayName,
        String element,
        Rarity rarity,
        WeaponClass weaponClass,
        String material,
        double attackDamage,
        double attackSpeed,
        double sweep,
        int quiverSize,
        int reloadTicks,
        List<TriggerBinding> triggers,
        List<String> flavor,
        Optional<String> craftResult,
        boolean unscored,
        String ammo,
        double critChance,
        double soulHarvesting,
        Optional<RangerSpec> ranger,
        // S11 (the seat's brief, 2026-12-06): a DEV weapon, authored dev_item: true. Never listed in the Catalogue
        // (CatalogueListing.isDevItem), as a dev accessory is not. It declares no recipe; that is its content's business.
        boolean devItem,
        // THE BLAST FUNGUS ITEM PIECE (2026-12-20; Ben: "I also have a texture for it so it doesn't look odd"): the pack
        // model a weapon that is NOT a Ranger weapon wears, authored model:, minted as rpg:weapon/<model>
        // (paper's WeaponModel). Empty wears its material's own look. A Ranger weapon names its model in its RangerSpec.
        Optional<String> model,
        // THE SUMMONER LORE PIECE (2026-12-21; Ben: "Also get the Ridable ability names"): a summoner weapon's riding
        // abilities' NAMES and DESCRIPTIONS, authored riding: in its file, in RideAbility's order. Empty on every other
        // weapon. Their numbers are never here: they are the summon's (SummonLoreLines).
        List<RidingBlock> riding,
        // AND THE SUMMON ITS CAST NAMES, RESOLVED AT LOAD (WeaponLoader's resolving form; summons load first), so the
        // tooltip's stat lines are worked out from the summon's own file (SummonLoreLines). Empty on a weapon that casts
        // none, and on a weapon loaded by a form that does not resolve summons (tests only).
        Optional<io.github.butterflysmp.rpg.core.summon.SummonDefinition> summon
) implements GearDefinition {

    /** The shape before {@code riding} and {@code summon} (2026-12-21): every caller written before them. */
    public WeaponDefinition(String id, String displayName, String element, Rarity rarity,
                            WeaponClass weaponClass, String material, double attackDamage,
                            double attackSpeed, double sweep, int quiverSize, int reloadTicks,
                            List<TriggerBinding> triggers, List<String> flavor,
                            Optional<String> craftResult, boolean unscored, String ammo, double critChance,
                            double soulHarvesting, Optional<RangerSpec> ranger, boolean devItem,
                            Optional<String> model) {
        this(id, displayName, element, rarity, weaponClass, material, attackDamage, attackSpeed, sweep, quiverSize,
                reloadTicks, triggers, flavor, craftResult, unscored, ammo, critChance, soulHarvesting, ranger, devItem,
                model, List.of(), Optional.empty());
    }

    /** This weapon with the summon its cast names resolved (WeaponLoader, at load). */
    public WeaponDefinition withSummon(io.github.butterflysmp.rpg.core.summon.SummonDefinition resolved) {
        return new WeaponDefinition(id, displayName, element, rarity, weaponClass, material, attackDamage, attackSpeed,
                sweep, quiverSize, reloadTicks, triggers, flavor, craftResult, unscored, ammo, critChance, soulHarvesting,
                ranger, devItem, model, riding, Optional.of(resolved));
    }

    /** The id of the summon this weapon's first summon cast names, or empty for a weapon that casts none. */
    public Optional<String> summonId() {
        for (TriggerBinding binding : triggers) {
            if (binding.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Summon s) {
                return Optional.of(s.summonId());
            }
        }
        return Optional.empty();
    }

    /** The pattern a {@link #model} must match: a file name in the pack, lower case, digits and underscores. */
    public static final java.util.regex.Pattern MODEL_NAME = java.util.regex.Pattern.compile("[a-z0-9_]+");

    /** The shape before {@code model} (2026-12-20): every caller written before it, which wears its material's look. */
    public WeaponDefinition(String id, String displayName, String element, Rarity rarity,
                            WeaponClass weaponClass, String material, double attackDamage,
                            double attackSpeed, double sweep, int quiverSize, int reloadTicks,
                            List<TriggerBinding> triggers, List<String> flavor,
                            Optional<String> craftResult, boolean unscored, String ammo, double critChance,
                            double soulHarvesting, Optional<RangerSpec> ranger, boolean devItem) {
        this(id, displayName, element, rarity, weaponClass, material, attackDamage, attackSpeed, sweep, quiverSize,
                reloadTicks, triggers, flavor, craftResult, unscored, ammo, critChance, soulHarvesting, ranger, devItem,
                Optional.empty());
    }

    /** The shape before {@code dev_item} (S11, 2026-12-06): every caller written before it, which mints no dev weapon. */
    public WeaponDefinition(String id, String displayName, String element, Rarity rarity,
                            WeaponClass weaponClass, String material, double attackDamage,
                            double attackSpeed, double sweep, int quiverSize, int reloadTicks,
                            List<TriggerBinding> triggers, List<String> flavor,
                            Optional<String> craftResult, boolean unscored, String ammo, double critChance,
                            double soulHarvesting, Optional<RangerSpec> ranger) {
        this(id, displayName, element, rarity, weaponClass, material, attackDamage, attackSpeed, sweep, quiverSize,
                reloadTicks, triggers, flavor, craftResult, unscored, ammo, critChance, soulHarvesting, ranger, false);
    }
    /** The item a weapon renders as when its content does not say otherwise: a sword. */
    public static final String DEFAULT_MATERIAL = "iron_sword";

    /**
     * A weapon with no magazine, which is every weapon shipped before the quiver existed.
     *
     * <p>Named rather than written as a bare 0 because it appears in every convenience constructor,
     * where a literal would read as a capacity someone chose. The same 0-is-absent convention
     * {@code attack_damage}, {@code attack_speed} and {@code sweep} already use on this record.
     */
    public static final int NO_QUIVER = 0;

    /**
     * The item a reload takes from the inventory when the content names none: a plain arrow.
     *
     * <p>THE AMMUNITION IS PER WEAPON (the seat's ruling 1, 2026-11-22, the Breacher's brief). One key, {@code ammo:},
     * naming a vanilla item; absent, this default, so every weapon file shipped before the key existed reloads exactly
     * as it did. A token, like {@link #material}: core never resolves it, paper does ({@code QuiverAmmo.ammoOf}).
     */
    public static final String DEFAULT_AMMO = "arrow";

    /** The trigger a vanilla-driven bow or crossbow binds its hit to (see {@link #validateShot}). No input names it. */
    public static final String SHOT_TRIGGER = "shot";

    /**
     * THE JUMP ATTACK (the seat's JA1, 2026-12-08; BEN: "Melee weapon abilities are cast like a Vanilla minecraft crit.
     * With a jump attack slamming down."). No press names it: it is chosen by the melee rider, in place of the left
     * click's payload, on a hit vanilla judged critical ({@code JumpAttack.decide}). It is therefore NEVER the weapon's
     * vanilla melee trigger ({@link #vanillaMeleeTrigger()} skips it), though its payload has the same shape.
     */
    public static final String JUMP_ATTACK = "jump_attack";

    /**
     * THE HELD-SHIFT POUNCE (the Skreel Spear, the seat's brief K2, 2026-12-18; BEN: "Hold shift to charge up a jump attack
     * similar to the Skreels attack"). No click names it: a held Shift with the weapon in the main hand charges it, and the
     * release at full charge launches it ({@code PounceCharges}). Its cast is always a {@code type: pounce}
     * ({@link #validateSneakCharge}).
     */
    public static final String SNEAK_CHARGE = "sneak_charge";

    /**
     * A weapon that grants no crit chance while held: every weapon but the Broken Bottle (K2, the seat's brief of
     * 2026-11-25). The same 0-is-absent convention {@code sweep} and {@code quiver_size} use on this record.
     */
    public static final double NO_CRIT = 0.0;

    /**
     * A weapon that grants no soul harvesting while held: every weapon but the Soul Knife (the seat's S3 and S7,
     * 2026-11-28). The same 0-is-absent convention {@code crit_chance} uses.
     */
    public static final double NO_SOUL_HARVESTING = 0.0;

    public WeaponDefinition {
        // 2026-12-21 (the Summoner lore piece): none is "none", never null.
        riding = riding == null ? List.of() : List.copyOf(riding);
        summon = summon == null ? Optional.empty() : summon;
        if (id == null || id.isBlank()) throw new IllegalArgumentException("weapon id required");
        if (element == null || element.isBlank()) throw new IllegalArgumentException("weapon element required (use kinetic, never absent)");
        if (rarity == null) throw new IllegalArgumentException("weapon rarity required");
        // A required mechanical axis -- future class-typed modifiers key on it, so a silent default
        // would misapply them. The loader rejects a missing/bad class, so this never fires in
        // production; it guards the convenience constructors and any future direct caller.
        if (weaponClass == null) throw new IllegalArgumentException("weapon '" + id + "' class required (melee, ranger, mage)");
        if (material == null || material.isBlank()) throw new IllegalArgumentException("weapon material required");
        // Attack damage is a stat the basic melee hit reads (via WeaponDamage). 0 is legal -- a
        // ranged/costed weapon (bow, staff) has no melee and declares none; negative is a content bug.
        if (attackDamage < 0) throw new IllegalArgumentException("weapon '" + id + "' attack_damage must be >= 0, got: " + attackDamage);
        // Attack speed is the weapon's cadence in ATTACKS PER SECOND, driving vanilla's
        // attack-strength period directly (1.6 is every vanilla sword). 0 is legal and means "not
        // declared" -- a ranged or costed weapon has no melee cadence to state; negative is a bug.
        if (attackSpeed < 0) throw new IllegalArgumentException("weapon '" + id + "' attack_speed must be >= 0, got: " + attackSpeed);
        if (triggers == null || triggers.isEmpty()) {
            throw new IllegalArgumentException("weapon '" + id + "' has no triggers");
        }
        // But a weapon whose basic hit VANILLA delivers must declare one, because the failure is
        // otherwise silent and was measured on the 2026-08-28 boot: no authored speed means no
        // reconciled modifier, which leaves the player's base 4.0 -- a 5-tick charge period inside
        // a 10-tick i-frame window, where every allowed swing is already fully charged and
        // AttackCharge is dead code. Gated on the SAME condition WeaponItems.mint uses to decide a
        // weapon is vanilla-driven, so the item's attributes and this validation cannot disagree --
        // and so the convenience constructors below (attack damage 0.0) never trip it.
        if (attackDamage > 0 && attackSpeed <= 0 && hasVanillaMeleeTrigger(triggers)) {
            throw new IllegalArgumentException("weapon '" + id
                    + "' has a vanilla-driven melee trigger, so attack_speed must be > 0, got: " + attackSpeed);
        }
        // The SWEEP fraction: what a bystander caught by vanilla's sweeping swing takes, as a share
        // of the number the primary target took. Absent (0) means this weapon does not sweep, which
        // is how a non-blade simply has none. (Since 2026-12-14 a declared sweep must also be on a material vanilla
        // sweeps with: SweepShare.VANILLA_SWEEPERS, read from the server's swords tag, below.)
        // Negative is a content bug.
        if (sweep < 0) throw new IllegalArgumentException("weapon '" + id + "' sweep must be >= 0, got: " + sweep);
        // A declared sweep with nothing to sweep FROM can never fire, so it is named rather than
        // silently ignored -- the same standing as the attack_speed guard above, and for the same
        // reason: a silent no-op on an authored mechanical axis is the failure this project keeps
        // writing guards against. Asks the SAME predicate mint, meleeCadence and that guard ask, so
        // a weapon cannot validate as sweeping here and then find no trigger to sweep from there.
        if (SweepShare.sweeps(sweep) && !hasVanillaMeleeTrigger(triggers)) {
            throw new IllegalArgumentException("weapon '" + id
                    + "' declares sweep but has no vanilla-driven melee trigger, so it can never sweep");
        }
        // A4 (the seat's brief of 2026-12-14): a declared sweep on a material vanilla never sweeps with is the same silent
        // no-op, by the material rather than the trigger (SP6: a spear's `sweep:` loaded and never fired). READ, 26.3:
        // vanilla sweeps only with #minecraft:swords (SweepShare.VANILLA_SWEEPERS says where).
        if (SweepShare.sweeps(sweep) && !SweepShare.vanillaSweepsWith(material)) {
            throw new IllegalArgumentException("weapon '" + id + "' declares sweep but vanilla cannot sweep with '"
                    + material + "' (only a sword sweeps), so it can never sweep");
        }
        // THE QUIVER. quiver_size 0 means this weapon has no magazine, which is how every weapon
        // shipped before the quiver existed simply has none -- there is no opt-in flag and no
        // exclusion list. Negative is a content bug.
        if (quiverSize < 0) throw new IllegalArgumentException("weapon '" + id + "' quiver_size must be >= 0, got: " + quiverSize);
        if (reloadTicks < 0) throw new IllegalArgumentException("weapon '" + id + "' reload_ticks must be >= 0, got: " + reloadTicks);
        // Q2 (the seat, 2026-12-07): A BOW'S ROUNDS ARE THE PLAYER'S QUIVER (RoundStore). Read here, before validateRanger, so
        // a bow's own refusals name the bow's own reason (B1 and B6 of 2026-12-23: it has no reload at all).
        boolean bow = ranger != null && ranger.isPresent() && ranger.get().type() == RangerType.BOW;
        // A reload with nothing to reload can never fire, and a quiver with no reload empties once
        // and is inert forever. Both are silent no-ops on an authored mechanical axis, which is the
        // failure the attack_speed and sweep guards above exist for -- so they are named here on
        // exactly that precedent rather than left to be discovered in play.
        // A BOW IS LEFT TO validateRanger, AND NOTHING ELSE IS: it refuses a bow's quiver_size and its reload_ticks, each in a
        // bow's own words (2026-12-23), so neither of these two may answer first.
        if (reloadTicks > 0 && quiverSize == 0 && !bow) {
            throw new IllegalArgumentException("weapon '" + id
                    + "' declares reload_ticks but no quiver_size, so it can never reload");
        }
        if (quiverSize > 0 && reloadTicks <= 0 && !bow) {
            throw new IllegalArgumentException("weapon '" + id
                    + "' declares quiver_size but no reload_ticks, so its magazine could never be refilled");
        }
        // THE INPUT COLLISION. A quiver weapon spends left-click on its reload, so a left_click
        // trigger on the same weapon would have two owners for one press and whichever ran first
        // would win silently. hunters_bow.yml (deleted 2026-11) reserves left-click for "a future melee/special"; a
        // quiver weapon is the case that spends it, and that has to be a refusal rather than a race.
        if (quiverSize > 0 && bindsInput(triggers, "left_click")) {
            throw new IllegalArgumentException("weapon '" + id
                    + "' declares a quiver, which binds left_click to the reload, so it may not also"
                    + " declare a left_click trigger");
        }
        // A BOW STILL MAY NOT BIND left_click. Until 2026-12-23 its left-click reloaded the player's quiver, the collision
        // above; now Ben's own words are the reason: "Left-click does nothing on a bow."
        if (bow && bindsInput(triggers, "left_click")) {
            throw new IllegalArgumentException("weapon '" + id
                    + "' is a bow, and a left-click does nothing on a bow, so it may not declare a"
                    + " left_click trigger");
        }
        // P-2 (PLAN-summoner 11, R4; ruled 2026-11-25). A left click that ORDERS a summon is not a hit, and the
        // swing deals no damage of its own (D5). The minted item's attack is what keeps vanilla's attack from
        // firing at all (READ, javap, Player.attack: it hurts only if the attack value is above zero), so a
        // weapon that directs on left click AND authors an attack_damage is the one combination that would hit
        // as well as order. Refused here, which is why the melee path's stand-down was removed.
        if (attackDamage > 0 && leftClickDirectsSummon(triggers)) {
            throw new IllegalArgumentException("weapon '" + id + "' binds left_click to a direct_summon, which"
                    + " orders a summon and deals no hit of its own, so it may not also declare attack_damage");
        }
        validateShot(id, material, triggers);
        // A TIMED WINDOW IS THE ABILITY STONE'S (the Solar Divergence brief, W1, 2026-12-15): only the stone opens one, and
        // the engine's arm for it throws. A weapon trigger casting one is refused by name.
        for (TriggerBinding binding : triggers) {
            if (binding.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Window) {
                throw new IllegalArgumentException("weapon '" + id + "' binds a 'type: window' cast to '" + binding.input()
                        + "'; a window is opened only by the Ability Stone");
            }
            // A DECOY likewise (update 7's Levitate, O1): only the stone hands one to the decoy service.
            if (binding.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Decoy) {
                throw new IllegalArgumentException("weapon '" + id + "' binds a 'type: decoy' cast to '" + binding.input()
                        + "'; a decoy is cast only by the Ability Stone");
            }
        }
        // THE AMMUNITION: absent (null) is the arrow, as every shipped file had it. Normalised like a material token
        // (lower case, "minecraft:" dropped). An item to load with and NOTHING to load it into is the reload_ticks
        // refusal above in another key: an authored mechanical value that could never act, so it is named.
        String ammoToken = CraftResultToken.token(ammo);
        if (ammoToken != null && ammoToken.isEmpty()) {
            throw new IllegalArgumentException("weapon '" + id + "' declares a blank ammo; name an item or remove the key");
        }
        // (Not a bow: a bow loads the player's quiver, so its non-arrow ammo is refused by name in validateRanger.)
        if (ammoToken != null && quiverSize == 0 && !bow && !ammoToken.equals(DEFAULT_AMMO)) {
            throw new IllegalArgumentException("weapon '" + id + "' declares ammo '" + ammoToken
                    + "' but no quiver_size, so nothing ever loads it");
        }
        ammo = ammoToken == null ? DEFAULT_AMMO : ammoToken;
        // K2: the held weapon's FLAT crit chance, a probability like an accessory's crit_chance (keen_charm.yml: 0.05).
        // 0 is absent. Outside [0, 1] is a content bug, refused by name: no roll can mean a chance above 1, and a
        // negative one would subtract from every other source of the stat. Written as !(in range) so NaN is refused too.
        if (!(critChance >= 0.0 && critChance <= 1.0)) {
            throw new IllegalArgumentException("weapon '" + id + "' crit_chance must be in [0, 1], got: " + critChance);
        }
        // S3/S7 (2026-11-28): the held weapon's soul harvesting, a whole number of souls per credited kill (BEN: "The Soul
        // Knife has +1 Soul Harvesting (Every kill grants 1 soul)"). 0 is absent. Negative, fractional or non-finite is a
        // content bug, refused by name: a fraction would print on the tooltip and grant floor() of it.
        if (!(soulHarvesting >= 0.0) || soulHarvesting != Math.rint(soulHarvesting) || Double.isInfinite(soulHarvesting)) {
            throw new IllegalArgumentException("weapon '" + id + "' soul_harvesting must be a whole number at or above 0, got: "
                    + soulHarvesting);
        }
        // ST5 (the seat, 2026-12-08; BEN: "This bar is Melee exclusive. Instead of costing mana, Melee weapon abilities take
        // strength"): a trigger that SPENDS STRENGTH is accepted only on a class: melee weapon, refused by name elsewhere.
        // Every other carrier of a cost (an ability, an aspect, an enchant's granted ability) is refused at its parse
        // (AbilitySchema.parseCost), so a weapon trigger is the only door, and this is its lock.
        if (weaponClass != WeaponClass.MELEE) {
            for (TriggerBinding binding : triggers) {
                // A null cost is read as no cost: the loader never produces one (AbilitySchema answers FREE), but the
                // suite builds triggers with null, and this check must not be the first thing to dereference it.
                ResourceCost cost = binding.ability().cost();
                if (cost != null && ResourceCost.STRENGTH.equals(cost.resourceId())) {
                    throw new IllegalArgumentException("weapon '" + id + "' trigger '" + binding.input()
                            + "' costs strength, which only a class: melee weapon may spend; its class is "
                            + weaponClass.name().toLowerCase(java.util.Locale.ROOT));
                }
            }
        }
        validateJumpAttack(id, weaponClass, triggers);
        validateSneakCharge(id, weaponClass, triggers);
        ranger =ranger == null ? Optional.empty() : ranger;
        validateRanger(id, weaponClass, material, attackDamage, quiverSize, reloadTicks, ammo, triggers, ranger);
        model = model == null ? Optional.empty() : model;
        validateModel(id, model, ranger);
        triggers = List.copyOf(triggers);
        // Optional authored prose for the tooltip -- absent is empty, never null.
        flavor = flavor == null ? List.of() : List.copyOf(flavor);
        craftResult = CraftResultToken.normalise(craftResult, "weapon", id);
    }

    /**
     * The shape WITHOUT a {@link RangerSpec} (the Ranger rework, 2026-12-05): every caller written before a Ranger weapon
     * declared its type. The loader is the one caller that passes one.
     */
    public WeaponDefinition(String id, String displayName, String element, Rarity rarity,
                            WeaponClass weaponClass, String material, double attackDamage,
                            double attackSpeed, double sweep, int quiverSize, int reloadTicks,
                            List<TriggerBinding> triggers, List<String> flavor,
                            Optional<String> craftResult, boolean unscored, String ammo, double critChance,
                            double soulHarvesting) {
        this(id, displayName, element, rarity, weaponClass, material, attackDamage, attackSpeed,
                sweep, quiverSize, reloadTicks, triggers, flavor, craftResult, unscored, ammo, critChance,
                soulHarvesting, Optional.empty());
    }

    /**
     * THE MODEL A WEAPON THAT IS NOT A RANGER WEAPON NAMES (2026-12-20, the Blast Fungus item piece). Refused: a blank
     * one; one that is not a pack file name ({@link #MODEL_NAME}); and one on a Ranger weapon, whose model is its
     * {@link RangerSpec}'s (a slingshot's only, B3). That the pack holds the named model is a test
     * ({@code WeaponModelsPackTest}), not a load rule, as it is for the slingshot's: the pack is the jar's, fixed at build.
     */
    private static void validateModel(String id, Optional<String> model, Optional<RangerSpec> ranger) {
        if (model.isEmpty()) return;
        String name = model.get();
        if (name.isBlank()) {
            throw new IllegalArgumentException("weapon '" + id + "' has a blank model; leave model: out to wear its material's look");
        }
        if (!MODEL_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("weapon '" + id + "' model '" + name
                    + "' is not a pack file name (lower case letters, digits and underscores)");
        }
        if (ranger.isPresent()) {
            throw new IllegalArgumentException("weapon '" + id + "' is a Ranger weapon; its model: is its ranger spec's");
        }
    }

    /**
     * T1 OF THE RANGER REWORK (the seat, 2026-12-05): each type's forbidden shapes, refused by name. Runs only when a type
     * is declared; a Ranger weapon with NONE is refused by {@code WeaponLoader} (see {@link RangerSpec} for why there).
     *
     * <ul>
     *   <li>a type on a weapon whose class is not {@code ranger};</li>
     *   <li>a material other than the type's own ({@code bow}, {@code crossbow});</li>
     *   <li>a bow with no store, or a bow declaring an exception (both exceptions are the crossbow standard's);</li>
     *   <li>{@code soul_fed} on a weapon with a store, or on one whose {@code right_click} costs no souls;</li>
     *   <li>{@code other_ammo} on a weapon whose ammunition is the arrow;</li>
     *   <li>an ammunition other than the arrow WITHOUT {@code other_ammo} declared.</li>
     * </ul>
     *
     * <p>The bow's draw and the crossbow's store and fire interval are refused where the content that meets them lands
     * (PRs D and F of the stack), so every shipped file loads at every commit.
     *
     * @param ammo the NORMALISED ammunition token (the compact constructor's {@code ammo}, after its default)
     */
    private static void validateRanger(String id, WeaponClass weaponClass, String material, double attackDamage,
                                       int quiverSize, int reloadTicks, String ammo, List<TriggerBinding> triggers,
                                       Optional<RangerSpec> ranger) {
        if (ranger.isEmpty()) return;
        RangerSpec spec = ranger.get();
        String type = spec.type().name().toLowerCase(java.util.Locale.ROOT);
        if (weaponClass != WeaponClass.RANGER) {
            throw new IllegalArgumentException("weapon '" + id + "' declares ranger_type " + type
                    + " but its class is " + weaponClass.name().toLowerCase(java.util.Locale.ROOT) + ", not ranger");
        }
        if (spec.type().material() != null && !spec.type().material().equals(CraftResultToken.token(material))) {
            throw new IllegalArgumentException("weapon '" + id + "' is a " + type + " and must be carried in material '"
                    + spec.type().material() + "', got '" + material + "'");
        }
        if (spec.type() == RangerType.BOW) {
            if (spec.exception().isPresent()) {
                throw new IllegalArgumentException("weapon '" + id + "' is a bow and declares ranger_exception "
                        + spec.exception().get().token() + "; the exceptions are the crossbow standard's only");
            }
            // Q2 (the seat, 2026-12-07; Ben: "unlink the Quiver from Bows and link it to the player"). Until then this
            // refused a bow WITHOUT a quiver_size ("every bow carries a quiver"); the quiver is now the player's.
            if (quiverSize > NO_QUIVER) {
                throw new IllegalArgumentException("weapon '" + id + "' is a bow and declares quiver_size; a bow's"
                        + " arrows are the player's quiver, not the weapon's");
            }
            // B6 (u8/e-bow-refill; Ben, 2026-12-23: "Bows no longer reload."). Until then this refused a bow WITHOUT one. The
            // loader refuses the KEY, a 0 included, naming the file; this holds the same rule for a definition built in code.
            if (reloadTicks > 0) {
                throw new IllegalArgumentException("weapon '" + id + "' is a bow and declares reload_ticks; a bow has no"
                        + " reload, the player's quiver refills itself");
            }
            // T4 (2026-12-05): the draw and its length come together. A draw with no length could not be priced; a length
            // with no draw is a number nothing reads.
            boolean draws = bindsInput(triggers, DRAW_TRIGGER);
            // T1, landed with PR D once all four bows meet it (2026-12-05): a bow fires on its DRAW, through the bow
            // engine, and has no right_click of its own (a right_click cancels vanilla's use, so the bow would never draw).
            if (!draws) {
                throw new IllegalArgumentException("weapon '" + id + "' is a bow and binds no '" + DRAW_TRIGGER
                        + "' trigger; a bow fires on its draw");
            }
            if (bindsInput(triggers, "right_click")) {
                throw new IllegalArgumentException("weapon '" + id + "' is a bow and binds a right_click trigger; a bow's"
                        + " right-click is its draw");
            }
            // (A "draw_ticks with no draw" refusal stood here in PR C; the refusal above makes it unreachable, since only a
            // bow may author draw_ticks (RangerSpec), so it was removed with PR D.)
            if (spec.drawTicks() <= 0) {
                throw new IllegalArgumentException("weapon '" + id + "' binds the '" + DRAW_TRIGGER + "' trigger but"
                        + " declares no draw_ticks, so its release could not be priced");
            }
        }
        if (spec.type() == RangerType.SLINGSHOT) {
            // S1 (the seat's brief, 2026-12-06). A slingshot winds up on a held right-click and fires on the release,
            // through the bow's release entry (the 'draw' trigger); its ammunition is picked from his inventory per
            // shot, so it has no store (and so no reload: the generic rule above refuses reload_ticks with no store).
            String material0 = CraftResultToken.token(material);
            if (RangerType.BOW.material().equals(material0) || RangerType.CROSSBOW.material().equals(material0)) {
                throw new IllegalArgumentException("weapon '" + id + "' is a slingshot and may not be carried in '"
                        + material0 + "'; vanilla's own use of a bow or a crossbow would fight its wind-up");
            }
            if (spec.exception().isPresent()) {
                throw new IllegalArgumentException("weapon '" + id + "' is a slingshot and declares ranger_exception "
                        + spec.exception().get().token() + "; the exceptions are the crossbow standard's only");
            }
            if (quiverSize > NO_QUIVER) {
                throw new IllegalArgumentException("weapon '" + id + "' is a slingshot and declares quiver_size; a"
                        + " slingshot has no store, its ammunition is picked from his inventory at each shot");
            }
            if (!bindsInput(triggers, DRAW_TRIGGER)) {
                throw new IllegalArgumentException("weapon '" + id + "' is a slingshot and binds no '" + DRAW_TRIGGER
                        + "' trigger; a slingshot fires on its release");
            }
            if (bindsInput(triggers, "right_click")) {
                throw new IllegalArgumentException("weapon '" + id + "' is a slingshot and binds a right_click trigger;"
                        + " a slingshot's right-click is its wind-up");
            }
            if (bindsInput(triggers, "left_click")) {
                throw new IllegalArgumentException("weapon '" + id + "' is a slingshot and binds a left_click trigger;"
                        + " a slingshot has no left-click");
            }
            if (attackDamage <= 0) {
                throw new IllegalArgumentException("weapon '" + id + "' is a slingshot and declares no attack_damage;"
                        + " its shot's amount is this base plus the ammunition's damage");
            }
        }
        if (spec.type() == RangerType.CROSSBOW) {
            // T1 AND T7, landed with PR F once all six crossbows meet it (2026-12-05): one right-click, one shot, then the
            // fire interval; and a store, unless the weapon declares that it is soul-fed.
            Optional<TriggerBinding> shot = triggers.stream().filter(t -> t.input().equals("right_click")).findFirst();
            if (shot.isEmpty()) {
                throw new IllegalArgumentException("weapon '" + id + "' is a crossbow and binds no right_click; a"
                        + " crossbow fires one shot per right-click");
            }
            if (shot.get().ability().cooldownTicks() <= 0) {
                throw new IllegalArgumentException("weapon '" + id + "' is a crossbow and its right_click declares no"
                        + " cooldown_ticks; a crossbow's shot has a fire interval");
            }
            if (quiverSize <= NO_QUIVER && !spec.declares(RangerException.SOUL_FED)) {
                throw new IllegalArgumentException("weapon '" + id + "' is a crossbow with no quiver_size and does not"
                        + " declare ranger_exception soul_fed; a crossbow carries a magazine");
            }
        }
        if (spec.declares(RangerException.SOUL_FED)) {
            if (quiverSize > NO_QUIVER) {
                throw new IllegalArgumentException("weapon '" + id + "' declares ranger_exception soul_fed and a"
                        + " quiver_size; a soul-fed weapon has no store");
            }
            boolean costsSouls = triggers.stream().anyMatch(t -> t.input().equals("right_click")
                    && t.ability().cost() != null && "souls".equals(t.ability().cost().resourceId()));
            if (!costsSouls) {
                throw new IllegalArgumentException("weapon '" + id + "' declares ranger_exception soul_fed but its"
                        + " right_click costs no souls");
            }
        }
        boolean otherAmmo = !DEFAULT_AMMO.equals(ammo);
        if (spec.declares(RangerException.OTHER_AMMO) && !otherAmmo) {
            throw new IllegalArgumentException("weapon '" + id + "' declares ranger_exception other_ammo but its ammo is"
                    + " the arrow");
        }
        if (otherAmmo && !spec.declares(RangerException.OTHER_AMMO)) {
            throw new IllegalArgumentException("weapon '" + id + "' reloads from '" + ammo + "', not the arrow, and"
                    + " does not declare ranger_exception other_ammo");
        }
    }

    /**
     * T2: what this weapon's store is called wherever a player reads it. "Quiver" on a bow, "Magazine" on a crossbow;
     * "Quiver" on a weapon that declares no type, which is the word every store wore before the rework.
     */
    public String storeName() {
        return ranger.map(r -> r.type().storeName()).orElse(RangerType.BOW.storeName());
    }

    /** N3: this weapon's type, BOW when it declares none ({@link #storeName()}'s rule). */
    public RangerType storeType() {
        return ranger.map(RangerSpec::type).orElse(RangerType.BOW);
    }

    /** The bow engine's trigger: a release of the bow's own draw. No click names it (T4, 2026-12-05). */
    public static final String DRAW_TRIGGER = "draw";

    /** The bow engine's N: ticks to full force. 0 on anything that is not a drawn bow. */
    public int drawTicks() {
        return ranger.map(RangerSpec::drawTicks).orElse(0);
    }

    /** S1: the slingshot's wind-up, the hold below which its release fires nothing. 0 on anything else. */
    public int windTicks() {
        return ranger.map(RangerSpec::windTicks).orElse(0);
    }

    /** Does this bow fire the Dragon's Plume's 1/3/5 past full draw (the seat's F5: only the Plume does)? */
    public boolean chargeFan() {
        return ranger.map(RangerSpec::chargeFan).orElse(false);
    }

    /**
     * The shape WITHOUT {@code soul_harvesting} (S3, 2026-11-28): every caller written before a weapon could grant soul
     * harvesting, which grants none. The loader is the one caller that passes one.
     */
    public WeaponDefinition(String id, String displayName, String element, Rarity rarity,
                            WeaponClass weaponClass, String material, double attackDamage,
                            double attackSpeed, double sweep, int quiverSize, int reloadTicks,
                            List<TriggerBinding> triggers, List<String> flavor,
                            Optional<String> craftResult, boolean unscored, String ammo, double critChance) {
        this(id, displayName, element, rarity, weaponClass, material, attackDamage, attackSpeed,
                sweep, quiverSize, reloadTicks, triggers, flavor, craftResult, unscored, ammo, critChance,
                NO_SOUL_HARVESTING);
    }

    /**
     * The shape WITHOUT {@code crit_chance} (K2, 2026-11-25): every caller written before a weapon could grant crit
     * chance, which grants none. The loader is the one caller that passes one.
     */
    public WeaponDefinition(String id, String displayName, String element, Rarity rarity,
                            WeaponClass weaponClass, String material, double attackDamage,
                            double attackSpeed, double sweep, int quiverSize, int reloadTicks,
                            List<TriggerBinding> triggers, List<String> flavor,
                            Optional<String> craftResult, boolean unscored, String ammo) {
        this(id, displayName, element, rarity, weaponClass, material, attackDamage, attackSpeed,
                sweep, quiverSize, reloadTicks, triggers, flavor, craftResult, unscored, ammo, NO_CRIT);
    }

    /**
     * The canonical shape WITHOUT the {@code ammo} key (2026-11-22): every caller written before per-weapon ammunition,
     * which reloads from arrows exactly as it did. The loader is the one caller that passes an ammo.
     */
    public WeaponDefinition(String id, String displayName, String element, Rarity rarity,
                            WeaponClass weaponClass, String material, double attackDamage,
                            double attackSpeed, double sweep, int quiverSize, int reloadTicks,
                            List<TriggerBinding> triggers, List<String> flavor,
                            Optional<String> craftResult, boolean unscored) {
        this(id, displayName, element, rarity, weaponClass, material, attackDamage, attackSpeed,
                sweep, quiverSize, reloadTicks, triggers, flavor, craftResult, unscored, null);
    }

    /**
     * Every shape above, without a craft-result claim. Most gear does not make one, and this keeps
     * the ten-argument canonical constructor from reaching every existing caller and test.
     */
    public WeaponDefinition(String id, String displayName, String element, Rarity rarity,
                            WeaponClass weaponClass, String material, double attackDamage,
                            double attackSpeed, double sweep, List<TriggerBinding> triggers,
                            List<String> flavor) {
        this(id, displayName, element, rarity, weaponClass, material, attackDamage, attackSpeed,
                sweep, NO_QUIVER, 0, triggers, flavor, Optional.empty(), false, DEFAULT_AMMO);
    }

    /**
     * Every shape above WITH a quiver, and without a craft-result claim.
     *
     * <p>A separate overload rather than widening the one above, for the reason that one exists:
     * the canonical constructor already takes fourteen arguments and most weapons carry no magazine
     * at all. A caller that wants a quiver says so by choosing this constructor, which reads better
     * at the call site than two more zeroes on every weapon that has none.
     */
    public WeaponDefinition(String id, String displayName, String element, Rarity rarity,
                            WeaponClass weaponClass, String material, double attackDamage,
                            double attackSpeed, double sweep, int quiverSize, int reloadTicks,
                            List<TriggerBinding> triggers, List<String> flavor) {
        this(id, displayName, element, rarity, weaponClass, material, attackDamage, attackSpeed,
                sweep, quiverSize, reloadTicks, triggers, flavor, Optional.empty(), false, DEFAULT_AMMO);
    }

    /** A sword-shaped MELEE weapon with no declared attack damage: the shape older tests use. */
    public WeaponDefinition(String id, String displayName, String element, Rarity rarity,
                            List<TriggerBinding> triggers) {
        this(id, displayName, element, rarity, WeaponClass.MELEE, DEFAULT_MATERIAL, 0.0, 0.0, SweepShare.NONE, triggers, List.of());
    }

    /** A MELEE weapon with an explicit material but no declared attack damage (kept for existing callers). */
    public WeaponDefinition(String id, String displayName, String element, Rarity rarity,
                            String material, List<TriggerBinding> triggers) {
        this(id, displayName, element, rarity, WeaponClass.MELEE, material, 0.0, 0.0, SweepShare.NONE, triggers, List.of());
    }

    /**
     * The cadence this weapon should actually pace a wielder's swings at, or 0.0 if it has no melee
     * hit for vanilla to deliver.
     *
     * <p>{@link #attackSpeed()} is what content DECLARED; this is what it MEANS. The two differ for
     * a weapon that authors a speed but carries no vanilla-driven melee trigger, where the declared
     * number governs nothing and must not reach the wielder's attribute -- writing it would pace a
     * staff or a bow as though it were a sword.
     *
     * <p>0.0 is the ABSENT signal the attribute override reads as "write no modifier", never a
     * speed to write. Gating here rather than at the paper call site is what makes the rule
     * testable: the resolution around it needs a live Player and can only be boot-witnessed.
     */
    public double meleeCadence() {
        return vanillaMeleeTrigger().isPresent() ? attackSpeed : 0.0;
    }

    /**
     * Does this trigger list contain a hit vanilla's crosshair attack delivers?
     *
     * Static, and taking the list rather than reading the field, because the compact constructor
     * needs it before the record's components are assigned -- {@link #vanillaMeleeTrigger()} cannot
     * be called from there. Both go through {@link BasicMelee#isVanillaDriven}, so they answer the
     * same question.
     */
    /**
     * JA1 (the seat, 2026-12-08): a {@code jump_attack} trigger is accepted only on a {@code class: melee} weapon whose
     * {@code left_click} is the vanilla-driven melee hit, and only as a vanilla-driven hit itself (a melee cast with a
     * weapon_damage payload: it REPLACES that hit's payload, JA3, so it must be landable the same way). Its cost is
     * Strength, or free (CC'S CALL: BEN, "Instead of costing mana, Melee weapon abilities take strength"). A cost of
     * {@code all} never reaches here: AbilityDefinition refuses it on every cast but consumed_burst. Each refused by name.
     */
    private static void validateJumpAttack(String id, WeaponClass weaponClass, List<TriggerBinding> triggers) {
        Optional<TriggerBinding> jump = triggers.stream().filter(t -> t.input().equals(JUMP_ATTACK)).findFirst();
        if (jump.isEmpty()) return;
        String at = "weapon '" + id + "' declares a '" + JUMP_ATTACK + "' trigger";
        if (weaponClass != WeaponClass.MELEE) {
            throw new IllegalArgumentException(at + ", which only a class: melee weapon may; its class is "
                    + weaponClass.name().toLowerCase(java.util.Locale.ROOT));
        }
        boolean leftIsMelee = triggers.stream().anyMatch(t -> t.input().equals("left_click")
                && BasicMelee.isVanillaDriven(t.ability()));
        if (!leftIsMelee) {
            throw new IllegalArgumentException(at + " but its left_click is not a melee hit (a melee cast with a"
                    + " weapon_damage payload), so there is no hit for it to replace");
        }
        if (!BasicMelee.isVanillaDriven(jump.get().ability())) {
            throw new IllegalArgumentException(at + " that is not a melee hit itself; it must be a melee cast with a"
                    + " weapon_damage payload");
        }
        ResourceCost cost = jump.get().ability().cost();
        if (cost != null && !cost.equals(ResourceCost.FREE)
                && !ResourceCost.STRENGTH.equals(cost.resourceId())) {
            throw new IllegalArgumentException(at + " that costs " + cost.resourceId()
                    + "; a jump attack costs an amount of strength, or nothing");
        }
    }

    /**
     * K2 (the seat's brief, 2026-12-18): a {@code type: pounce} cast is accepted ONLY under the {@link #SNEAK_CHARGE}
     * trigger, and that trigger only with a pounce cast, only on a {@code class: melee} weapon, and costing Strength or
     * nothing (as {@link #validateJumpAttack}: a melee ability takes Strength). Each refused by name.
     */
    private static void validateSneakCharge(String id, WeaponClass weaponClass, List<TriggerBinding> triggers) {
        for (TriggerBinding binding : triggers) {
            boolean pounce = binding.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Pounce;
            boolean named = binding.input().equals(SNEAK_CHARGE);
            if (pounce && !named) {
                throw new IllegalArgumentException("weapon '" + id + "' binds a 'type: pounce' cast to '" + binding.input()
                        + "'; it belongs only under the '" + SNEAK_CHARGE + "' trigger");
            }
            if (named && !pounce) {
                throw new IllegalArgumentException("weapon '" + id + "' declares a '" + SNEAK_CHARGE
                        + "' trigger whose cast is not type pounce; a held Shift launches only a pounce");
            }
            if (!named) continue;
            if (weaponClass != WeaponClass.MELEE) {
                throw new IllegalArgumentException("weapon '" + id + "' declares a '" + SNEAK_CHARGE + "' trigger, which"
                        + " only a class: melee weapon may; its class is " + weaponClass.name().toLowerCase(java.util.Locale.ROOT));
            }
            ResourceCost cost = binding.ability().cost();
            if (cost != null && !cost.equals(ResourceCost.FREE) && !ResourceCost.STRENGTH.equals(cost.resourceId())) {
                throw new IllegalArgumentException("weapon '" + id + "' declares a '" + SNEAK_CHARGE + "' trigger that costs "
                        + cost.resourceId() + "; a melee pounce costs an amount of strength, or nothing");
            }
        }
    }

    private static boolean hasVanillaMeleeTrigger(List<TriggerBinding> triggers) {
        for (TriggerBinding binding : triggers) {
            if (!binding.input().equals(JUMP_ATTACK) && BasicMelee.isVanillaDriven(binding.ability())) return true;
        }
        return false;
    }

    /**
     * Does this trigger list bind {@code input}?
     *
     * Static and list-taking for {@link #hasVanillaMeleeTrigger}'s reason: the compact constructor
     * needs it before the components are assigned, so {@link #trigger(String)} cannot be called.
     */
    /**
     * THE {@code shot} TRIGGER (2026-11-22, the seat's Part 2): the hit of a weapon vanilla draws or loads and shoots. No
     * input names it, so nothing of ours ever casts it; its on_hit lands where vanilla's arrow lands. Every shape that
     * would bind it to nothing, or let it fight vanilla's own use of the item, is refused by name:
     * <ul>
     *   <li>a {@code type: vanilla} cast anywhere but under {@code shot} (an input would cast a shot that never comes);</li>
     *   <li>{@code shot} with any other cast (its hit would never land: no arrow of ours carries it);</li>
     *   <li>{@code shot} on a material vanilla does not shoot ({@code bow}, {@code crossbow});</li>
     *   <li>{@code shot} beside {@code right_click} (our right-click cancels vanilla's use, so the bow would never draw)
     *       or beside {@code draw} (PlumeDraw would take the draw over).</li>
     * </ul>
     */
    private static void validateShot(String id, String material, List<TriggerBinding> triggers) {
        boolean shot = false;
        for (TriggerBinding binding : triggers) {
            boolean vanilla = binding.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Vanilla;
            boolean named = binding.input().equals(SHOT_TRIGGER);
            if (vanilla && !named) {
                throw new IllegalArgumentException("weapon '" + id + "' binds a 'type: vanilla' cast to '"
                        + binding.input() + "'; it belongs only under the '" + SHOT_TRIGGER + "' trigger");
            }
            if (named && !vanilla) {
                throw new IllegalArgumentException("weapon '" + id + "' declares a '" + SHOT_TRIGGER
                        + "' trigger whose cast is not cast type vanilla, so its hit could never land");
            }
            shot |= named;
        }
        if (!shot) return;
        String token = CraftResultToken.token(material);
        if (!"bow".equals(token) && !"crossbow".equals(token)) {
            throw new IllegalArgumentException("weapon '" + id + "' declares a '" + SHOT_TRIGGER
                    + "' trigger on material '" + material + "'; only a bow or crossbow is shot by vanilla");
        }
        for (String forbidden : List.of("right_click", "draw")) {
            if (bindsInput(triggers, forbidden)) {
                throw new IllegalArgumentException("weapon '" + id + "' declares a '" + SHOT_TRIGGER
                        + "' trigger beside a '" + forbidden + "' trigger, which would take vanilla's own draw away");
            }
        }
    }

    /** The {@code shot} trigger's ability, when this weapon is one vanilla draws or loads and shoots. */
    public Optional<AbilityDefinition> vanillaShotTrigger() {
        return trigger(SHOT_TRIGGER).map(TriggerBinding::ability);
    }

    /** P-2: is this weapon's left_click a {@code direct_summon}? */
    private static boolean leftClickDirectsSummon(List<TriggerBinding> triggers) {
        for (TriggerBinding binding : triggers) {
            if (binding.input().equals("left_click")
                    && binding.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.DirectSummon) {
                return true;
            }
        }
        return false;
    }

    private static boolean bindsInput(List<TriggerBinding> triggers, String input) {
        for (TriggerBinding binding : triggers) {
            if (binding.input().equals(input)) return true;
        }
        return false;
    }

    /**
     * Does this weapon carry a magazine that empties and must be reloaded?
     *
     * <p>The one question every quiver call site asks, so the 0-is-absent convention is read in
     * exactly one place rather than re-expressed as {@code quiverSize() > 0} at each of them. Same
     * job {@code SweepShare.sweeps} does for the sweep fraction, and for the same reason: a
     * convention spelled out at N sites is a convention that will be spelled differently at one.
     */
    public boolean hasQuiver() {
        // Q1 (2026-12-07): HAS ROUNDS ON ITS OWN ITEM, asked of RoundStore. Before the player's quiver this read
        // quiverSize > NO_QUIVER, which is the same answer: a bow, the one weapon RoundStore sends elsewhere, may no
        // longer declare a size. The NAME is the old one (every caller's), and the javadoc above is its old reason.
        return roundStore().onItem();
    }

    /**
     * WHERE THIS WEAPON'S ROUNDS LIVE (the seat's Q1, 2026-12-07): asked of {@link RoundStore#decide}, the one place it is
     * decided, from this weapon's declared type and authored size.
     */
    public RoundStore roundStore() {
        return RoundStore.decide(ranger.map(RangerSpec::type).orElse(null), quiverSize);
    }

    /**
     * RULING K (the seat's addendum 1 to the Mini Golem Seeds brief, 2026-12-01; Ben: <i>"That's fine for now"</i>): does
     * the WIELDER land a hit that counts as an enchant hit? Yes unless EVERY trigger is a summon or an order to one (a
     * {@code summon} or {@code direct_summon} cast): then its hits are its summon's, which never count (B4). Read off the
     * content, so the next summoner weapon needs no edit. The QUANTITY {@code kinetic_tremors} requires.
     */
    public boolean hasWielderHit() {
        return triggers.stream().map(t -> t.ability().cast()).anyMatch(c ->
                !(c instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Summon)
                        && !(c instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.DirectSummon));
    }

    /**
     * MARK'S QUANTITY (the seat's M5, 2026-12-21): does this weapon CAST a summon AND ORDER it, a {@code summon} cast on
     * one trigger and a {@code direct_summon} on one? The order is Mark's mark, so without one there is nothing to mark.
     * Read off the content, so the next summoner weapon needs no edit. {@code EnchantRoll.Requires.DIRECT_SUMMON} reads it.
     */
    public boolean hasDirectedSummon() {
        boolean casts = triggers.stream().anyMatch(t ->
                t.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Summon);
        boolean orders = triggers.stream().anyMatch(t ->
                t.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.DirectSummon);
        return casts && orders;
    }

    /**
     * DOES IT USE ROUNDS AT ALL: a magazine on the item, or the player's quiver (a bow)? A shot spends one, so a shot may be
     * refused for want of one. The QUANTITY {@code requires: reload} means, and so the weapons deft_hands may roll on (the
     * seat's ruling H, 2026-11-22): on a magazine it shortens the reload, on a bow it speeds the refill. Asked of
     * {@link #roundStore()}, never re-derived.
     *
     * <p>Until 2026-12-23 this was {@code hasReload}, when a bow reloaded too and the two questions had one answer.
     */
    public boolean usesRounds() {
        return roundStore().usesStore();
    }

    /**
     * DOES A LEFT-CLICK RELOAD IT: a magazine on the item, and nothing else. Never a bow (Ben, 2026-12-23: "Bows no longer
     * reload. Left-click does nothing on a bow."), whose question is {@link #usesRounds()}. A presence question, not the
     * duration: the duration is read only where {@code QuiversSignatureTest} lists.
     */
    public boolean hasReload() {
        return roundStore().onItem();
    }

    /** The binding fired by this input, if the weapon has one. */
    public Optional<TriggerBinding> trigger(String input) {
        for (TriggerBinding binding : triggers) {
            if (binding.input().equals(input)) return Optional.of(binding);
        }
        return Optional.empty();
    }

    /**
     * The trigger a VANILLA crosshair attack now delivers, if this weapon has one.
     *
     * <p>One resolution shared by everything that needs to ask: {@code WeaponItems.mint} (which
     * attributes to pin), and the melee rider (which payload to land). Both go through
     * {@link BasicMelee#isVanillaDriven}, so a weapon cannot be minted as a vanilla-driven melee
     * weapon and then fail to resolve one at hit time, or the reverse.
     *
     * <p>FIRST-WINS across the trigger list rather than keyed on {@code "left_click"}: the input a
     * melee basic is bound to is content's business, and {@code hunters_bow} (deleted 2026-11) already proves a basic
     * attack need not live on the obvious input. No shipped weapon declares two.
     */
    public Optional<AbilityDefinition> vanillaMeleeTrigger() {
        for (TriggerBinding binding : triggers) {
            if (!binding.input().equals(JUMP_ATTACK) && BasicMelee.isVanillaDriven(binding.ability())) return Optional.of(binding.ability());
        }
        return Optional.empty();
    }

    /** U5: a weapon's element is required, so it always has one. */
    @Override
    public Optional<String> gearElement() {
        return Optional.of(element);
    }
}
