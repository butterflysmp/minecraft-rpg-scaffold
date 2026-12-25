package io.github.butterflysmp.rpg.core.enchant;

/**
 * WHICH code-owned mechanism an enchant binds to. A fixed, closed axis, so an enum -- exactly like
 * {@code WeaponClass} and {@code Rarity}, and the opposite of the open, logic-free element string.
 *
 * <p>This is the typed schema decision Pass 1 deferred to this pass. Its javadoc, and
 * {@code unbreaking.yml}'s comment block, both said the same thing: content NAMES an effect and
 * bounds it, it never DEFINES one. That rule is unchanged. What this enum adds is the ability for
 * content to name a SECOND mechanism, where before there was only one and the binding could be a
 * bare id ({@link Unbreaking#ID}).
 *
 * <p><b>Why the damage enchants' numbers are data while Unbreaking's curve is Java.</b> The question
 * is not "numbers versus code", it is how many enchants share one mechanism. Unbreaking is one
 * enchant with one curve, so the curve is the mechanism and lives in {@link Unbreaking}. Sharpness,
 * Power and Attunement are THREE enchants sharing ONE mechanism ({@link DamageEnchants}), differing
 * only in a class gate and three percentages. A Java class each would be three copies of the same
 * arithmetic, and adding the fourth would be a recompile -- exactly what invariant 2 forbids. So
 * {@code DAMAGE} names the mechanism and content supplies its parameters, the same way
 * {@code max_level} was already a parameter rather than a mechanism.
 *
 * <p>Adding a constant here means adding a mechanism, which is why they live in the same package:
 * one place to look for what an enchant can DO.
 */
public enum EnchantEffect {

    /** A chance to skip a use's durability cost. The mechanism is {@link Unbreaking}. */
    DURABILITY,

    /**
     * A multiplier on the damage of the weapon it sits on, gated on that weapon's class. The
     * mechanism is {@link DamageEnchants}.
     */
    DAMAGE,

    /**
     * FLAT POINTS ADDED TO THE BASE ATTACK DAMAGE of the weapons the enchant names (Heavy Shots, the seat's B6,
     * 2026-12-12), inside the gear score. Content token {@code base_damage} (SEAT PLACEHOLDER 2026-12-12). The mechanism
     * is {@link BaseDamageEnchants}. A SECOND mechanism beside {@link #DAMAGE}, by this enum's own rule: that one
     * multiplies the scored base; this one adds to the authored figure before anything multiplies it.
     */
    BASE_DAMAGE,

    /**
     * PIERCES: how many MORE bodies a bolt from the weapons the enchant names may strike after its first (Piercing, the
     * seat's P1 and P2, 2026-12-12). Content token {@code pierce} (CC'S CALL, 2026-12-12). A whole count per level, read
     * off the held weapon at the shot ({@code CombatWorld.piercesOf}) and summed as {@link #BASE_DAMAGE}'s points are, by
     * {@link BaseDamageEnchants#bonus}'s rule: only for a weapon the enchant names. The flight is {@code ProjectileFlight}.
     */
    PIERCE,

    /**
     * LUNGE (the seat's N1 and N2, 2026-12-14): the weapons the enchant names CARRY VANILLA'S OWN {@code minecraft:lunge}
     * at the enchant's active level ({@link CarriedVanillaLunge}), so a jab lunges as vanilla's does. Content token
     * {@code lunge}. No curve: the level carried IS the level. Weapon-slot only; it must name its weapons.
     */
    LUNGE,

    /**
     * SILK TOUCH (the seat's brief of 2026-12-17, R2 and R6): the tools the enchant names CARRY VANILLA'S OWN
     * {@code minecraft:silk_touch} at the level its {@code value_by_level} authors for the active level
     * ({@link CarriedVanillaToolEnchants}). Content token {@code silk_touch}. First column of tools only; it must name them.
     */
    SILK_TOUCH,

    /** FORTUNE: as {@link #SILK_TOUCH}, carrying {@code minecraft:fortune}. Content token {@code fortune}. */
    FORTUNE,

    /**
     * EFFICIENCY: carries {@code minecraft:efficiency} at the authored level, on ANY tool (a normal-column enchant, class
     * tool). Content token {@code efficiency}.
     */
    EFFICIENCY,

    /**
     * SMELTING TOUCH (the seat's brief of 2026-12-21; Ben: "blocks mined come out in their smelted form"): a pickaxe it
     * names, with it ACTIVE, swaps each drop of a {@code mineable/pickaxe} block for its furnace smelting result
     * ({@link SmeltingTouch}). Ours alone: no vanilla enchantment is carried. Content token {@code smelting_touch}. Unique
     * column of the tools it names; it must name them. No curve: one level.
     */
    SMELTING_TOUCH,

    /**
     * A bonus ADDED to the block fraction of the shield it sits on. The mechanism is
     * {@link Bulwark}, and it is read off the blocking stack in the mob-&gt;player rider, so
     * {@code EnchantDefinition} refuses one that is not {@code class: shield}.
     *
     * <p>A SECOND mechanism rather than a parameter on {@link #DAMAGE}, by this enum's own rule:
     * the question is how many enchants share one mechanism, and these two share none of their
     * arithmetic. Damage multiplies an amount; this composes a fraction and clamps it. What they
     * DO share is the shape of their content -- a {@code value_by_level} curve -- and that is why
     * a second block enchant will be a yml file rather than a recompile.
     */
    BLOCK_DR,

    /**
     * A fraction of an incoming blow sent back at whoever threw it. The mechanism is {@link Thorns},
     * composed with the block in {@code core/combat/ShieldExchange}. Like {@link #BLOCK_DR} it is read
     * off the blocking stack, so {@code EnchantDefinition} refuses one that is not
     * {@code class: shield}.
     *
     * <p>A THIRD mechanism rather than a flavour of {@link #BLOCK_DR}, on the same rule: they share no
     * arithmetic at all. Block composes a fraction and clamps it; this multiplies a blow and hands the
     * product to a SECOND combatant. What they share is the shape of their content -- a
     * {@code value_by_level} curve -- which is what lets both be tuned without a recompile.
     *
     * <p><b>The no-negative rule on its curve matters more here than anywhere else.</b> A negative
     * reflect goes straight through {@code applyDamage} to {@code stats.damage} and HEALS the
     * attacking mob. {@code EnchantDefinition}'s shared {@code requireCurve} covers it by
     * construction, which is precisely what that lift was for.
     */
    REFLECT,

    /**
     * Flat armor POINTS added to the Defense of the piece it sits on. The mechanism is
     * {@link Protection}.
     *
     * <p><b>THE FIRST EFFECT WHOSE CURVE IS NOT A PERCENT</b>, which is why
     * {@code value_by_level} is called that rather than {@code percent_by_level}. Defense is a
     * SUMMAND in points -- {@code HealthState.defense} records that points add correctly across four
     * slots where damage-reduction fractions do not -- so this adds and never divides.
     *
     * <p>A third mechanism rather than a parameter on {@link #BLOCK_DR}, by this enum's own rule:
     * they share the shape of their content and none of their arithmetic. Bulwark composes a
     * fraction through {@code Shield.clamp}; this one sums integers that the {@code Defense} curve
     * converts exactly once, later, at the point of use.
     */
    DEFENSE,

    /**
     * Flat points added to the MAX HEALTH of whoever wears the piece it sits on. The mechanism is
     * {@link Growth}.
     *
     * <p>Distinct from {@link #DEFENSE} for the same reason DEFENSE is distinct from BLOCK_DR: the
     * two share a curve shape and no arithmetic at all. This one does not feed mitigation -- it
     * feeds {@code HealthState.max}, the only reconciled stat that can TAKE health away, since
     * lowering max clamps current down while raising it only grants headroom.
     */
    MAX_HEALTH(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_HEALTH),

    /**
     * Flat points added to the MAX MANA of whoever wears the piece it sits on. The mechanism is
     * {@link ManaBank}.
     *
     * <p>Distinct from {@link #MAX_HEALTH} for the reason this enum keeps applying: they share a
     * curve shape and none of their arithmetic or their destination. Max health is a {@code Stat} on
     * {@code HealthState} with a current beside it; max mana is a ceiling over a pool that stores a
     * SPENT AMOUNT and a tick, and regenerates lazily on read.
     *
     * <p>That difference is why this one needed a slice rather than wiring. Growth rode machinery
     * that already existed; this effect's first version had to build the per-player ceiling,
     * {@code ResourcePool.MaxResolver}, and the max-change transition that goes with it.
     *
     * <p><b>A WEARER STAT ({@link #wearerStat()}), the first effect that was (the seat's E2, 2026-11-30; {@link #MANA_REGEN}
     * the second, M6):</b> an
     * accessory may declare a max-mana enchant, and it reaches the stat through the accessory contribution path's own
     * {@link io.github.butterflysmp.rpg.core.accessory.AccessoryStat#MAX_MANA}, the target ManaBank's armor scan already
     * merges into.
     */
    MAX_MANA(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MAX_MANA),

    /**
     * Mana per FIVE SECONDS added to the mana REGENERATION of whoever wears the piece it sits on: Mana Battery (Ben,
     * 2026-11-27: "1/2/3 per 5 seconds", then "B", the sheet's own unit). The mechanism is
     * {@link io.github.butterflysmp.rpg.core.combat.ManaRegen} ({@code boosts}, {@code contribution}), which already
     * existed: like {@link #QUIVER_SIZE}, an existing mechanism gaining its first enchant.
     *
     * <p><b>THE UNIT IS THE EFFECT'S (the seat's C3):</b> every enchant with this effect is authored per five seconds, and
     * {@code ManaRegen.perSecondFromPerFiveSeconds} is the one conversion to the per-second stat. The golden set's and the
     * accessories' mana regen stay per second and never pass through it.
     *
     * <p>Read off the WORN pieces exactly as {@link #MAX_MANA} is, summed per piece, and it enters the mana-regen stat
     * beside the golden set's bonus and the accessories' through ONE reconcile ({@code ManaTransition}), so a rate
     * change pins the pool and never re-prices ticks already elapsed. Distinct from {@link #MAX_MANA} for this enum's
     * standing reason: the same content shape, a different destination (the slope, not the ceiling).
     *
     * <p><b>A WEARER STAT ({@link #wearerStat()}) since the seat's M6, 2026-11-30</b> (Mana Battery joins the Mana
     * Necklace): it reaches {@link io.github.butterflysmp.rpg.core.accessory.AccessoryStat#MANA_REGEN}, which is per
     * SECOND, through the ONE conversion armor's scan uses ({@code ManaRegen.perSecondFromPerFiveSeconds}), applied in the
     * one function armor and the accessory share ({@code WearerStatEnchants.contribution} in paper).
     */
    MANA_REGEN(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.MANA_REGEN),

    /**
     * Health per FIVE SECONDS added to the health REGENERATION of whoever wears the piece it sits on: Recovery (Ben,
     * 2026-11-28: "The same as mana battery but for health regen"). {@link #MANA_REGEN} line for line, for the other
     * regeneration stat. The mechanism is {@link io.github.butterflysmp.rpg.core.combat.HealthRegen} ({@code boosts},
     * {@code contribution}, {@code perSecondFromPerFiveSeconds}), which already existed.
     *
     * <p><b>THE UNIT IS THE EFFECT'S:</b> every enchant with this effect is authored per five seconds, and
     * {@code HealthRegen.perSecondFromPerFiveSeconds} is the one conversion to the per-second stat, the leather set's own.
     *
     * <p>Read off the WORN pieces as {@link #MANA_REGEN} is, summed per piece, and it enters the health-regen stat beside
     * the leather set's bonus, the accessories', the fragments' and the level's through ONE reconcile
     * ({@code reconcileHealthRegenModifiers}). Health regen is EAGER (paid every second by {@code HealthRegenSystem}), so a
     * rate change re-prices nothing already paid. Saturation multiplies the WHOLE rate, this bonus included
     * ({@code HealthRegen.healAmount}), exactly as it multiplies the leather set's.
     */
    HEALTH_REGEN(io.github.butterflysmp.rpg.core.accessory.AccessoryStat.HEALTH_REGEN),

    /**
     * A PERCENT taken off the weapon and active cooldowns of whoever wears the piece it sits on: Chronos (Ben, 2026-11-28:
     * "Decreases weapon and ability cooldowns by 10/20/30% (This does not include ultimate abilities)"; "Chronos will be
     * Chestplate only"). The mechanism is {@link io.github.butterflysmp.rpg.core.combat.CooldownReduction}, new for it:
     * the stat ({@code HealthState}'s cooldown reduction) is read once, when a cooldown is started, by the one seam.
     *
     * <p>Read off the WORN CHESTPLATE by the armor scan ({@code ChronosModifierItems}), a broken one nothing, a carried one
     * never. Distinct from every stat above on this enum's standing rule: the content shape is shared, the destination
     * (every cooldown start) is not.
     */
    COOLDOWN_REDUCTION,

    /**
     * Flat points of MAX SOULS for whoever wears the piece it sits on: Soul Bank (the seat's S6, 2026-11-28; Ben: build it
     * now, the old game's armor enchant, +10 / 20 / 30, a normal slot like Mana Bank). {@link #MAX_MANA}'s shape for the
     * second resource: read off the WORN pieces ({@code SoulBankModifierItems}), summed per piece, a broken piece nothing,
     * a carried one never, the gear score nowhere. It enters the max-souls stat beside the Undead element's base through
     * ONE reconcile, and a fall below his current souls lowers them once ({@code SoulsTransition}).
     */
    MAX_SOULS,

    /**
     * Whole arrows added to the MAGAZINE of the ranged weapon it sits on. The mechanism is
     * {@link io.github.butterflysmp.rpg.core.combat.QuiverSize}.
     *
     * <p><b>THE FIRST EFFECT WHOSE MECHANISM WAS ALREADY IN THE TREE.</b> Every constant above named
     * a class written for it; this one names {@code QuiverSize}, which has shipped since the A2
     * quiver slice with {@code boosts}, {@code contribution}, {@code arrows} and {@code resolve}
     * already written and tested. Nothing in {@code core} was added for this effect -- only the name
     * that binds content to it. That is this enum's own rule arriving from the other direction:
     * <i>adding a constant means adding a mechanism</i> held while there was one mechanism per
     * enchant, and here an existing mechanism gained its first enchant.
     *
     * <p><b>FLAT ARROWS, NOT A PERCENTAGE, AND THE NUMBER IS WHY.</b> One arrow is 11% at a 9-round
     * magazine and 12.5% at the Boltor's 8, so any percentage tier below that floors to nothing and
     * the tooltip would advertise a buff the player does not receive. {@code QuiverSize}'s class
     * javadoc is the account; {@code expanded_quiver.yml} carries the pointer where the question
     * gets asked.
     *
     * <p><b>Distinct from {@link #MAX_HEALTH} and {@link #DEFENSE} on this enum's standing rule:</b>
     * they share the shape of their content -- a flat {@code value_by_level} in points -- and none
     * of their arithmetic or their destination. Those two sum into a stat read at the moment of use;
     * this one resolves a CAPACITY that a count is then clamped against. <b>Since the seat's E1/E2 (2026-12-07) it is
     * read off the worn LEGGINGS and sizes the PLAYER's quiver</b> ({@code PlayerQuiver.capacity}); until then it was read
     * off the MAIN HAND and sized the held weapon's magazine, which reads no player quiver stat since
     * ({@code QuiverSize.magazine}).
     *
     * <p><b>Its direction is POSITIVE</b> -- more arrows is better -- so its gate is
     * {@code QuiverSize.boosts}, which is {@code > NONE}. {@code ReloadTime} in the same family is
     * inverted and gates on {@code != NONE}; see that class, and do not unify them.
     */
    QUIVER_SIZE,

    /**
     * Shortens the HELD weapon's reload by a PERCENT of its authored {@code reload_ticks}: Deft Hands
     * (PLAN-deft-hands.md; Ben, 2026-11-06: reload TIME x0.9 / 0.8 / 0.7). Content token {@code reload_time}.
     *
     * <p>ON A BOW it cuts nothing, since a bow has no reload (Ben, 2026-12-23: "Deft Hands on a bow: +1/2/3 arrows a
     * second."): the enchant's {@code bow_refill_by_level} speeds the player's quiver instead ({@code QuiverRefill}).
     *
     * <p><b>A PERCENT, NOT FLAT TICKS, and the arithmetic half passes where Expanded Quiver's did not:</b> the
     * authored reloads that reach it are 60, 40 and 34, and the smallest tier cut is 4 ticks, never zero. It is
     * converted to whole ticks ONCE, against the authored value, by {@code ReloadTime.percentCut}, and then joins
     * the same flat {@code reloadTimeBonus} stat the dev instrument feeds.
     *
     * <p><b>Its contribution is NEGATIVE</b>, so its gate is {@code ReloadTime.declares} ({@code != NONE}). The
     * {@code > NONE} of {@link #QUIVER_SIZE}'s {@code QuiverSize.boosts} would declare nothing, silently.
     */
    RELOAD_TIME,

    /**
     * Enlarges the HELD CROSSBOW's magazine by a PERCENT of its authored {@code quiver_size}: Extended Mag (the seat's M1,
     * 2026-12-07; Ben: crossbow-only, "25/50/75%"). Content token {@code magazine_size} (SEAT PLACEHOLDER 2026-12-07).
     *
     * <p><b>NAME THE QUANTITY:</b> a crossbow's magazine, authored 2, 5, 5, 8 and 12 across the shipped crossbows; its
     * smallest tier grants a round on every one of them ({@code QuiverSizeMagazineTest}: 2 -> 3, 5 -> 6). Read off the
     * crossbow's OWN item at every write of its magazine and resolved by {@code QuiverSize.magazine}, never through a
     * player stat: the player's quiver stats size HIS quiver, which only a bow draws from.
     */
    MAGAZINE_SIZE,

    /**
     * A BEHAVIOUR, not a stat (the seat's B1, 2026-11-23): {@link EnchantBehaviour.Shockwave}, its parameters declared in
     * the file's {@code shockwave:} block, the per-level ones as lists. No {@code value_by_level}: the block owns its
     * numbers. Executed by {@code BehaviourHits} on a primary hit by the weapon carrying it.
     */
    SHOCKWAVE,

    /**
     * A BEHAVIOUR (B1): {@link EnchantBehaviour.Airburst}, its parameters in the file's {@code airburst:} block. It acts on
     * the FLIGHT of the weapon's projectile ({@code CastExecutor.launchToSplit}), never on a hit. No
     * {@code value_by_level}.
     */
    AIRBURST,

    /**
     * A BEHAVIOUR (B1): {@link EnchantBehaviour.Shatter}, the file's {@code shatter:} block (Shatter Caps, 2026-11-24).
     * It acts on the PRESS of its weapon's spread projectile ({@code CastExecutor.launchStone}), never on a hit. No
     * {@code value_by_level}.
     */
    SHATTER,

    /**
     * A BEHAVIOUR (B1): {@link EnchantBehaviour.ClusterBombs}, the file's {@code cluster_bombs:} block (Cluster Bombs,
     * F9, 2026-11-26). It acts on the PRESS of its weapon's fused projectile ({@code CastExecutor.launchCluster}), never on
     * a hit; its blasts are hits. No {@code value_by_level}.
     */
    CLUSTER_BOMBS,

    /**
     * A BEHAVIOUR (B1): {@link EnchantBehaviour.FocusedBeam}, the file's {@code focused_beam:} block (Focused Beam,
     * 2026-11-24). It acts on its weapon's VOLLEY at the first shot ({@code CastExecutor.focusedBeam}), never on a hit; its
     * one ray is a hit. No {@code value_by_level}.
     */
    FOCUSED_BEAM,

    /**
     * A BEHAVIOUR (B1): {@link EnchantBehaviour.GrantTrigger}, the file's {@code grant_trigger:} block: a trigger the
     * weapon gains while the enchant is active, its ability in the existing ability grammar. No {@code value_by_level}.
     */
    GRANT_TRIGGER,

    /**
     * A BEHAVIOUR (B1): {@link EnchantBehaviour.CastTune}, the file's {@code cast_tune:} block (the seat's G4, 2026-11-24):
     * a number of the weapon's OWN right click moved per level ({@code CastTunes}, at the commit and each volley shot),
     * never a hit. No {@code value_by_level} at the top level: the block owns its numbers.
     */
    CAST_TUNE,

    /**
     * A BEHAVIOUR (B1): {@link EnchantBehaviour.HitChain}, the file's {@code hit_chain:} block (Wildfire, 2026-11-24): the
     * weapon's own consecutive hits on one mob deal more, to a cap ({@code BehaviourHits.chainFactor}, asked by the damage
     * arms). No {@code value_by_level} at the top level.
     */
    HIT_CHAIN,

    /**
     * A BEHAVIOUR (B1): {@link EnchantBehaviour.ScorchBoost}, the file's {@code scorch_boost:} block (Mana Burn, 2026-11-24): a hit
     * by the weapon carrying it stamps the scorch it applies, whose tick and Ignite are multiplied (F1, F2). No
     * {@code value_by_level} at the top level.
     */
    SCORCH_BOOST,

    /**
     * A BEHAVIOUR (B1): {@link EnchantBehaviour.DrummingBeat}, the file's {@code drumming_beat:} block (the Bone Club's,
     * 2026-11-26): consecutive fully charged melee hits add crit chance to the next, at the roll ({@link DrumBeats}). No
     * {@code value_by_level} at the top level.
     */
    DRUMMING_BEAT,

    /**
     * A BEHAVIOUR (B1): {@link EnchantBehaviour.VoidPull}, the file's {@code void_pull:} block (Voidpiercer, the Whisper of
     * the Void's; the seat's brief R1, 2026-12-18): the reach and the every-Nth of the pull the weapon's arrows carry, per
     * level ({@link VoidPulls#inForce}, asked on the shot's frame). No {@code value_by_level} at the top level.
     */
    VOID_PULL,

    /**
     * A BEHAVIOUR (B1): {@link EnchantBehaviour.Fragmentation}, the file's {@code fragmentation:} block (Fragmentation, the
     * Crystal Shard Staff's; the seat's brief of 2026-12-21, update 7). Ben: "Crystals split on impact hitting all targets
     * in a 3 block radius dealing 4/8/12 damage". It acts at the IMPACT of its weapon's own projectile on a mob
     * ({@code CastExecutor.launchOne}, {@code core.ability.effect.CrystalSplit}): every OTHER mob near the point of impact
     * takes the level's damage as SECONDARY damage. No {@code value_by_level}: the block owns its numbers.
     */
    FRAGMENTATION,

    /**
     * Percent points of CRIT CHANCE while the weapon carrying it is in the MAIN HAND (K9, Sharpened Glass, 2026-11-25).
     * The mechanism is {@link CritChanceEnchant}. A stat, like {@link #MAX_MANA}: a {@code value_by_level}, no behaviour
     * block. Read off the main hand, like {@link #DAMAGE}, and every fighting class's hits roll crit, so the gate is
     * MAIN_HAND_ONLY. Its source is its own key, so it ADDS to the held weapon's own crit chance (K2).
     */
    CRIT_CHANCE,

    /**
     * ONE OF US (the seat's G1 and G2, 2026-11-30; Ben: "Piglins wont attack you unless provoked ... level 3 Gain Fire
     * Resistance when near Piglins" with his amendment "Swap the Fire Resistance with the Piglin brutes"). The first
     * ACCESSORY BEHAVIOUR ({@link #accessoryBehaviour()}): it runs while its accessory is worn and its enchant active, by
     * level, and it has no curve and no stat. The rules per level are {@code core.accessory.OneOfUs}; the mechanism is
     * paper's ({@code OneOfUsGuard}: a refused target START through the one TargetGuard, and the vanilla Fire Resistance
     * effect). Accessory-only: its enchant file is {@code class: accessory}, which no roll pool ever offers
     * ({@code EnchantRoll.normalPoolFor} returns nothing for an accessory, ruling A4).
     */
    ONE_OF_US(null, true),

    /**
     * RADIANT PULSE (the seat's T1 and T2, 2026-12-01; Ben: "Heals 10/20/30 HP to each ally in an 8 Block Radius every
     * 12s"): the Healing Tome's first column, an ACCESSORY BEHAVIOUR as {@link #ONE_OF_US} is. Its value_by_level is the
     * heal; its file's {@code radiant_pulse:} block declares the radius, the interval and the look
     * ({@link EnchantBehaviour.RadiantPulse}). The decision is {@code core.accessory.RadiantPulse}; the clock is paper's
     * {@code TomePulses}. Modified by {@link #PULSAR}, {@link #OVERFLOW} and {@link #REFUND}.
     */
    RADIANT_PULSE(null, true),

    /** PULSAR (T2; Ben: "Decreases the cooldown of Radiant Pulse by 1s/2s/3s"): ticks off its INTERVAL. Nothing alone. */
    PULSAR(RADIANT_PULSE, io.github.butterflysmp.rpg.core.accessory.RadiantPulse.Term.INTERVAL),

    /** OVERFLOW (T2; Ben: "Increases Healing Output by 5/10/15 HP"): HP added to every heal of it. Nothing alone. */
    OVERFLOW(RADIANT_PULSE, io.github.butterflysmp.rpg.core.accessory.RadiantPulse.Term.ALLY_HEAL),

    /** REFUND (T2; Ben: "Self Heals for an extra 5/10/15 every pulse"): HP added to the wearer's heal only. Nothing alone. */
    REFUND(RADIANT_PULSE, io.github.butterflysmp.rpg.core.accessory.RadiantPulse.Term.SELF_HEAL),

    /**
     * BLINK (the seat's B1, 2026-12-01; Ben: "Levels 2 and 3 add one extra charge to it for a total of 3"): the Blink Tome's
     * first column, an ACCESSORY BEHAVIOUR as {@link #RADIANT_PULSE} is. Its value_by_level is the number of CHARGES; its
     * file's {@code blink:} block declares the trigger radius, the range, the clear radius, the invisibility, the recharge
     * and the look ({@link EnchantBehaviour.Blink}). The decisions are {@code core.accessory.Blinks} and
     * {@code BlinkCharges}; the clock is paper's {@code BlinkTomes}. Modified by {@link #MIRAGE} and {@link #BLINK_RANGE}.
     */
    BLINK(null, true),

    /** MIRAGE (B1; Ben: "Increases invisibility time by 2s/4s/6s"): ticks added to Blink's INVISIBILITY. Nothing alone. */
    MIRAGE(BLINK, io.github.butterflysmp.rpg.core.accessory.Blinks.Term.INVISIBILITY),

    /**
     * DISPLACEMENT, id {@code blink_range} (B1 and its amendment; Ben: "Increases the range of Blink by 4/8/12 blocks", "Use
     * Displacement instead"): blocks added to Blink's RANGE. Nothing alone.
     */
    BLINK_RANGE(BLINK, io.github.butterflysmp.rpg.core.accessory.Blinks.Term.RANGE),

    /**
     * EMPOWER (the seat's brief of 2026-12-08, E1; Ben: <i>"Empower - the summon variant of Sharpness"</i>): a PERCENT on
     * the DAMAGE of the summon the weapon it sits on casts. Content token {@code summon_damage}. The mechanism is
     * {@link io.github.butterflysmp.rpg.core.summon.SummonEnchants#damage}, read ONCE at the cast and fixed on the summon.
     *
     * <p><b>A NEW MECHANISM AND NOT {@link #DAMAGE}, by this enum's own rule (E1's READ, 2026-12-08):</b> {@code DAMAGE}
     * multiplies the WIELDER's own hit, read off the main hand at each hit through {@code GearClass.of}, and its gate
     * refuses {@code class: summoner} by name ({@code EnchantDefinition}'s MAIN_HAND_ONLY). A summoner weapon lands no hit
     * of its own (ruling K), so on it {@code DAMAGE} would multiply nothing. This one shares the curve's shape and the
     * multiplier ({@code DamageEnchants.multiplier}) and none of the destination: a summon's stored damage, at its cast.
     */
    SUMMON_DAMAGE,

    /**
     * THICK SKIN (E1's sibling, T1; Ben: <i>"Thick Skin - Increases Summon HP by 20/40/60%"</i>): a PERCENT on the MAX
     * HEALTH of the summon the weapon it sits on casts, which is born full. Content token {@code summon_health}. The
     * mechanism is {@link io.github.butterflysmp.rpg.core.summon.SummonEnchants#health}, read once at the cast.
     * Distinct from {@link #MAX_HEALTH}, which is points on the WEARER read off worn armour.
     */
    SUMMON_HEALTH,

    /**
     * SOUL BOND (the seat's brief of 2026-12-08, S1 to S8; Ben: <i>"While riding your summon, your health pools are merged.
     * Damage your summon takes is reduced by 10/20/30%."</i>, and his answer B: the wolf takes your hits). A PERCENT off
     * every hit that reaches the health of the summon the weapon it sits on casts, ridden or not (S3); and, while he sits
     * on that summon, the hits that would drain HIS health are taken by it instead (S4). Content token {@code soul_bond}.
     * The rules are {@link io.github.butterflysmp.rpg.core.summon.SoulBond}; the seam is the Paper handle's one
     * {@code applyNow}. Read once at the cast, as Empower is.
     */
    SOUL_BOND,

    /**
     * SOUL SIPHON (the seat's brief of 2026-12-20; Ben: "Add Soul Siphon enchant from the old repo to Undead weapons
     * specifically"): on a counted kill, a chance for EXTRA WHOLE SOULS. Content token {@code soul_siphon}. Its
     * {@code value_by_level} is the extra souls; its file's {@code soul_siphon:} block carries the chance
     * ({@link EnchantBehaviour.SoulSiphon}), the way Radiant Pulse's block carries its radius beside its heal. The rule is
     * {@code core.souls.SoulSiphon}, read off the MAIN HAND in the same pass as soul harvesting.
     */
    SOUL_SIPHON,

    /**
     * LOOTING (the seat's brief of 2026-12-20; Ben: "Add Looting Enchant into the Common enchant pool for weapons", "Each
     * level should equal a Vanilla level"). Content token {@code looting}. CARRIED as vanilla's own
     * {@code minecraft:looting} on the weapon at the vanilla level its {@code value_by_level} writes for the active level
     * ({@link CarriedVanillaLooting}), so vanilla's loot tables do the arithmetic at the death. Nothing of ours reads it.
     */
    LOOTING,

    /**
     * MENDING (the seat's brief of 2026-12-20, update 6; Ben: "Add Mending into the pool of common enchants for tools",
     * "Three levels, 2/3/4 durability per xp point picked up"). Content token {@code mending}. Its {@code value_by_level} is
     * the durability restored per XP point PICKED UP while the item is held (main hand, then off hand) or worn (the elytra).
     * The rule is {@link Mending}; the seam is the orb pickup's {@code PlayerExpChangeEvent}. Universal, gated by
     * {@code requires: durability}, as Unbreaking is.
     */
    MENDING,

    /**
     * MARK (the seat's brief of 2026-12-21, M1 to M7; Ben: <i>"Mark - Summons deal +10/20/30% damage to targets marked (with
     * the left click ability)"</i>). Content token {@code summon_mark}. A PERCENT on a hit of the summon the weapon it sits
     * on casts, when the victim is the mob that summon is ORDERED at as the hit lands. Read once at the cast, as Empower is;
     * the rule is {@link io.github.butterflysmp.rpg.core.summon.SummonEnchants#marked}. Gated {@code requires:
     * direct_summon} ({@link EnchantRoll.Requires#DIRECT_SUMMON}): a weapon that cannot order its summon has no mark.
     */
    SUMMON_MARK,

    /**
     * ARCANE BATTERY (the seat's brief of 2026-12-21, A1 to A6; Ben: <i>"Arcane Battery - Mana you gain while at max mana
     * heals your summons for 2/4/6 HP/Mana"</i>). Content token {@code summon_battery}. HP per mana at score 100, scaled by
     * the score the summon was cast at; read once at the cast. The mana is what the owner's pool threw away at its ceiling
     * ({@code ResourcePool.discardedSince}); the rule is {@link io.github.butterflysmp.rpg.core.summon.SummonEnchants#battery}.
     */
    SUMMON_BATTERY,

    /**
     * MANA SIPHON (the seat's brief of 2026-12-22; Ben: <i>"New Common Mage Weapon enchant - Mana Siphon kills have a 20%
     * chance to grant 1/3/5 mana"</i>). Content token {@code mana_siphon}. Its {@code value_by_level} is the whole mana a
     * paying kill grants; its file's {@code mana_siphon:} block carries the chance ({@link EnchantBehaviour.ManaSiphon}), as
     * Soul Siphon's does. The rule is {@link io.github.butterflysmp.rpg.core.combat.ManaSiphon}, read off the MAIN HAND at
     * the kill, on the kill {@code SoulKillRule} counts.
     */
    MANA_SIPHON,

    /**
     * HAZE (the seat's brief of 2026-12-23; Ben: <i>"Haze - Kills grant 2/3/4s of invisiblity. (Attacking while invisibile
     * removes the invisibility. Damage while invisibilty is increased by 30%)"</i>). Content token {@code haze}. Its
     * {@code value_by_level} is the ticks of invisibility a counted kill grants; its file's {@code haze:} block carries the
     * bonus of the firing that breaks it ({@link EnchantBehaviour.Haze}). The rules are
     * {@link io.github.butterflysmp.rpg.core.combat.Hazes}, read off the MAIN HAND at the kill and at the firing.
     */
    HAZE,

    /**
     * FIREBALL (the seat's brief of 2026-12-22, W1 to W11; Ben: <i>"The left click while riding Fireball attack becomes this
     * enchant: Fireball - Fire a large fireball dealing 40/60/80 damage"</i>, <i>"This enchant is the guarenteed one"</i>).
     * Content token {@code summon_fireball}. The RIDDEN FIREBALL's damage at score 100, read once at the cast
     * ({@link io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast#fireball}); a cast without it throws no
     * fireball ({@link io.github.butterflysmp.rpg.core.summon.SummonFireball#click}). Weapon-specific: the loader refuses it
     * on a weapon whose summon's ride authors no {@code fireball:}.
     */
    SUMMON_FIREBALL,

    /**
     * BLAZE TRAIN (the seat's brief of 2026-12-22, X1 to X13; Ben: <i>"Blaze Train - Left Click while riding to Charge up a
     * dash for 2s and dash the direction you're looking very fast dealing 25/40/55 damage to anything the blaze touches 16s
     * cooldown"</i>). Content token {@code summon_train}. The damage of each touch at score 100, read once at the cast
     * ({@link io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast#train}); the sequence is
     * {@link io.github.butterflysmp.rpg.core.summon.SummonTrain}. Weapon-specific: the loader refuses it on a weapon whose
     * summon's ride authors no {@code train:}.
     */
    SUMMON_TRAIN,

    /**
     * SWARM (u7/bf-swarm, the seat's brief of 2026-12-22, S1; Ben: <i>"It's guaranteed unique enchantment is Swarm - Adds
     * 6/12/18 seconds to the bee hive"</i>). Content token {@code summon_swarm}. SECONDS added to the hive's life, read once
     * at the cast ({@link io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast#swarm}, {@link
     * io.github.butterflysmp.rpg.core.summon.SummonHive#lifeTicks}). Weapon-specific: the loader refuses it on a weapon
     * whose summon is no hive.
     */
    SUMMON_SWARM,

    /**
     * TERRITORIAL (u7/bg-territorial, the seat's brief of 2026-12-22, T1; Ben: <i>"When the hive is destroyed, release a
     * swarm of 4/5/6 bees"</i>, and <i>"Whenever the hive ends"</i>). Content token {@code summon_territorial}. BEES
     * released at the hive when it times out or is destroyed, read once at the cast ({@link
     * io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast#territorial}, {@link
     * io.github.butterflysmp.rpg.core.summon.SummonHive#releases}). Weapon-specific: the loader refuses it on a weapon
     * whose summon is no hive that makes bees.
     */
    SUMMON_TERRITORIAL;

    /**
     * WHICH EFFECTS MAY SIT ON AN ACCESSORY: the seat's E2, 2026-11-30, a declared property of the EFFECT, never a list
     * of enchant ids. Non-null only for an effect that is a plain STAT of the WEARER which the accessory contribution path
     * already carries, IN THE SAME UNIT, through an identity seam. READ, per effect (2026-11-30, at 8733fec2):
     * <ul>
     *   <li>{@code MAX_MANA}: QUALIFIES. Flat points; {@code AccessoryStat.MAX_MANA} is points; {@code ManaBank.contribution}
     *       is the identity. The one that declares it.</li>
     *   <li>{@code MAX_HEALTH}: DECLARED since the seat's G3 (2026-11-30, Growth on the Clump of Gold (2026-12-12: now the Piglin Belt, id still clump_of_gold)): points;
     *       {@code Growth.contribution} the identity; Growth's armor scan now calls the one shared function.</li>
     *   <li>{@code MANA_REGEN}: DECLARED since the seat's M6 (2026-11-30). A DIFFERENT UNIT (the enchant is authored per
     *       five seconds, the accessory stat per second, the seat's C3), so it is carried through the one existing
     *       conversion, {@code ManaRegen.perSecondFromPerFiveSeconds}, inside the one shared function.</li>
     *   <li>{@code HEALTH_REGEN}: DECLARED since the seat's G3 (Recovery on the Clump): the same different unit, through
     *       {@code HealthRegen.perSecondFromPerFiveSeconds}, inside the one shared function.</li>
     *   <li>{@code CRIT_CHANCE}: read off the MAIN HAND only (MAIN_HAND_ONLY), in percent points where the accessory stat is
     *       a fraction: not a stat of the wearer.</li>
     *   <li>{@code DEFENSE}: composed INTO the piece's own Defense ({@code GearScore.armorDefense} since 2026-12-20; it was {@code Protection.effectiveDefense}), not a wearer sum.</li>
     *   <li>{@code MAX_SOULS}: the accessory loader refuses that stat (the seat's U2). {@code COOLDOWN_REDUCTION},
     *       {@code DURABILITY}, {@code DAMAGE}, {@code BLOCK_DR}, {@code REFLECT}, {@code QUIVER_SIZE},
     *       {@code RELOAD_TIME}: no accessory stat. Every behaviour: not a stat.</li>
     * </ul>
     * An enchant whose effect returns null here is refused on an accessory by name ({@code AccessoryLoader}).
     */
    private final io.github.butterflysmp.rpg.core.accessory.AccessoryStat wearerStat;

    /**
     * G1 (the seat, 2026-11-30): true for an effect that is an ACCESSORY BEHAVIOUR, something that runs while its
     * accessory is worn and its enchant is active, by level ({@link #ONE_OF_US}; since 2026-12-01 {@link #RADIANT_PULSE} and its three modifiers). A declared property of the EFFECT,
     * beside {@link #wearerStat}, never a list of ids. Such an effect is accessory-only: its enchant must be
     * {@code class: accessory} ({@code EnchantDefinition}'s ACCESSORY_ONLY gate), which no roll pool offers.
     */
    private final boolean accessoryBehaviour;

    EnchantEffect() {
        this(null, false);
    }

    EnchantEffect(io.github.butterflysmp.rpg.core.accessory.AccessoryStat wearerStat) {
        this(wearerStat, false);
    }

    EnchantEffect(io.github.butterflysmp.rpg.core.accessory.AccessoryStat wearerStat, boolean accessoryBehaviour) {
        this.wearerStat = wearerStat;
        this.accessoryBehaviour = accessoryBehaviour;
        this.modifies = null;
        this.modifierTerm = null;
    }

    /**
     * A MODIFIER of an accessory behaviour (the seat's T2, 2026-12-01): it does nothing by itself, is accessory-only like
     * the behaviour it modifies, and moves ONE term of it. An accessory that declares it without declaring
     * {@code modifies} is refused by name ({@code AccessoryLoader}).
     */
    EnchantEffect(EnchantEffect modifies, io.github.butterflysmp.rpg.core.accessory.ModifierTerm term) {
        this.wearerStat = null;
        this.accessoryBehaviour = true;
        this.modifies = modifies;
        this.modifierTerm = term;
    }

    /** T2: the behaviour this effect modifies, a declared property of the effect; null for every effect but a modifier. */
    private final EnchantEffect modifies;

    /** T2: the term of {@link #modifies} this effect moves; null exactly when {@link #modifies} is. */
    private final io.github.butterflysmp.rpg.core.accessory.ModifierTerm modifierTerm;

    /** T2: which behaviour this effect modifies, or null when it modifies none. */
    public EnchantEffect modifies() {
        return modifies;
    }

    /** T2: which term of {@link #modifies()} it moves, or null. */
    public io.github.butterflysmp.rpg.core.accessory.ModifierTerm modifierTerm() {
        return modifierTerm;
    }

    /** G1: may this effect sit on an accessory as a BEHAVIOUR (and only there)? */
    public boolean accessoryBehaviour() {
        return accessoryBehaviour;
    }

    /** E2 and G1 together: may an enchant with this effect be declared by an accessory at all? */
    public boolean onAccessory() {
        return wearerStat != null || accessoryBehaviour;
    }

    /** The accessory stat this effect reaches when it sits on a WORN accessory, or null when it may not sit on one (E2). */
    public io.github.butterflysmp.rpg.core.accessory.AccessoryStat wearerStat() {
        return wearerStat;
    }

    /**
     * Case-insensitive lookup for the content loader. Returns null on a miss so the CALLER decides
     * what a bad name means -- the enchant loader throws, turning a bad (or absent) effect into a
     * named, skipped file, exactly as the weapon loader does for a bad class or rarity.
     */
    public static EnchantEffect fromName(String name) {
        if (name == null) return null;
        for (EnchantEffect e : values()) {
            if (e.name().equalsIgnoreCase(name)) return e;
        }
        return null;
    }
}