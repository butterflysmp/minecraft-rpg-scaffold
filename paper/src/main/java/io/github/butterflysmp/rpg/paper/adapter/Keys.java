package io.github.butterflysmp.rpg.paper.adapter;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/**
 * Central home for every NamespacedKey. Never construct them inline.
 *
 * Instance-based rather than static: NamespacedKey(String, String) is
 * deprecated, and the supported constructor needs the owning Plugin, which a
 * static initialiser cannot reach. Build one of these once in RpgPlugin and
 * pass it down. The namespace it produces is the plugin name, lowercased.
 */
public final class Keys {

    public final NamespacedKey weaponId;

    /**
     * A minted shield's id (a STRING), the gear mirror of {@link #weaponId}. An item is one of our
     * shields IFF it carries this; a plain vanilla shield does not, and is left entirely alone --
     * it blocks vanilla's way, wears vanilla's way, and gets no custom mitigation.
     *
     * A SEPARATE key rather than a reused {@code weaponId}, so the two never collide on one item
     * and so {@code /rpg give}, the enchant dispatch and the durability suppressor can each ask
     * "which of the two is this" and get an unambiguous answer.
     */
    public final NamespacedKey shieldId;

    /**
     * A minted armor piece's id (a STRING), the third gear tag beside {@link #weaponId} and
     * {@link #shieldId}. An item is one of our armor pieces IFF it carries this.
     *
     * <p>Unlike the other two, this tag governs DISPLAY AND IDENTITY ONLY. A plain vanilla diamond
     * chestplate already contributes its full Defense -- {@code DefenseModifierItems} sources the
     * stat from the material's own vanilla armor points and never looks for a tag. So an untagged
     * piece is not "left alone" the way an untagged shield is; it works completely, and this key
     * adds rarity, lore and an enchant container on top rather than switching mitigation on.
     */
    public final NamespacedKey armorId;

    /**
     * A minted tool's id (a STRING), the fourth gear tag beside {@link #weaponId},
     * {@link #shieldId} and {@link #armorId}. An item is one of our tools IFF it carries this.
     *
     * <p>Like {@link #armorId}, this governs DISPLAY AND IDENTITY ONLY, and more completely so: an
     * untagged vanilla pickaxe mines exactly as a minted one does, because {@code ToolItems.mint}
     * pins no attributes. (Since 2026-12-17 {@code ToolItems} hides vanilla's attribute block on every render,
     * {@code HIDE_ATTRIBUTES}; that hides the lines only, and the modifiers still apply.) This key adds
     * rarity, a footer noun, flavour and an enchant container on top of an item that already worked.
     *
     * <p>A FOURTH key rather than a merged {@code gear_id} plus a kind byte, for the reason
     * {@code GearItems} states: one key would let a single item answer to two registries during any
     * future migration, and the boot-time collision warning is what currently keeps ids unique
     * across the four.
     */
    public final NamespacedKey toolId;

    /**
     * The id of an ACCESSORY this item was minted from -- the fifth gear kind, its own key for the
     * reason {@link #toolId} gives.
     *
     * <p><b>It holds the id and NOTHING ELSE.</b> An accessory's stats are read from its definition
     * by the accessory scanner, never from the item: the all-slot scanners read their keys off any
     * equipped stack, main hand included, so a stat key on an accessory would grant it while merely
     * HELD. {@code AccessoryItemsWritesOnlyItsIdTest} holds that line.
     *
     * <p>The name contains no {@code quiver} (ruling A2): the Ranger accessory is called "Quiver" to
     * a player, and no internal identifier may collide with the magazine's {@code quiver_*} keys.
     */
    public final NamespacedKey accessoryId;

    /**
     * A KEY ITEM's id (the seat's Eye brief, E1, 2026-12-21): a STRING, the content file's id ({@code eye_of_enderman}),
     * on every key item we mint. Its own key, never a gear id key: a key item is not gear, so no gear scanner, roll,
     * score or re-mint reads it. It holds the id and nothing else.
     */
    public final NamespacedKey keyItemId;

    /**
     * An item's gear score (an INTEGER): its power rating, {@code 100..500}, rolled once at
     * acquisition and carried forever after. Per ITEM, like {@link #enchantData} -- the score is on
     * the gear, not on whoever holds it.
     *
     * <p><b>ABSENCE IS NOT A DEFECT, AND THAT IS THE WHOLE REASON THIS SLICE NEEDS NO MIGRATION.</b>
     * {@code GearScore.ABSENT} is 100, which is exactly the baseline -- so an item minted before this
     * key existed <b>deals precisely the damage it dealt yesterday</b> and simply sits at the bottom
     * of the ladder. Compare {@link #quiverLoaded}, where absence IS a defect because an unstamped
     * magazine and an empty one must never resolve alike: there the default would hide a failed mint,
     * here the default is the right answer. Same call, same reasoning, as {@code lifetimeXp}.
     *
     * <p><b>Only WEAPONS, ARMOUR AND SHIELDS ever carry it. A TOOL MUST NOT.</b> Ben's ruling, and
     * the reason is specific: a pickaxe carrying a score could become one of the two hands feeding a
     * player's average and raise the level of every drop they take without contributing anything to a
     * fight. The refusal is {@code GearScore.carriesScore}, in core, where a unit test reddens it --
     * it composes that KIND-level rule with a per-definition {@code unscored} declaration; the
     * stamp sites ask it before writing, and {@code GearScoreItems.candidateScore} reads only the
     * three scoreable tags so an unstamped tool cannot be read as a baseline item either.
     *
     * <p>Carried across a re-mint by {@code GearItems.carryInstanceData}. <b>Losing it would be a
     * relog-to-downgrade</b> -- every scored item in the game silently reverting to 100 on the
     * player's next login, with nothing red and no error anywhere -- which is the same hazard
     * {@link #quiverLoaded} names as relog-to-refill and {@link #enchantData} as relog-to-unlock.
     * A re-mint happens on every join.
     */
    public final NamespacedKey gearScore;

    /** Identity of the attack-damage modifier that cancels a weapon's vanilla melee. */
    public final NamespacedKey meleeSuppressor;


    /** Identity of Soaked's movement-speed modifier, so it can be removed by key on expiry. */
    public final NamespacedKey soaked;

    /** Identity of Rooted's movement-speed=0 modifier, the immobilize's AI-drive kill. */
    public final NamespacedKey rooted;

    /** Identity of Freeze's movement-speed=0 modifier -- distinct from rooted so both coexist. */
    public final NamespacedKey freeze;

    /** Marks the health_boost_TEMP dev item and stores its +max-HP amount (a DOUBLE) in the item's PDC. */
    public final NamespacedKey healthBoost;

    /** Marks the attack_speed_boost_TEMP dev item and stores its attack-speed bonus (a DOUBLE) in the PDC. */
    public final NamespacedKey attackSpeedBoost;

    /** Marks the crit_chance_boost_TEMP dev item and stores its +crit-chance amount (a DOUBLE) in the PDC. */
    public final NamespacedKey critChanceBoost;

    /** Marks the crit_damage_boost_TEMP dev item and stores its +crit-bonus amount (a DOUBLE) in the PDC. */
    public final NamespacedKey critDamageBoost;

    /** Marks the health_regen_boost_TEMP dev item and stores its +HP-per-second bonus (a DOUBLE) in the PDC. */
    public final NamespacedKey healthRegenBoost;

    /** Marks the mana_regen_boost_TEMP dev item and stores its +mana-per-second bonus (a DOUBLE) in the PDC. */
    public final NamespacedKey manaRegenBoost;

    /**
     * Marks the quiver_size_boost dev instrument and stores its +arrows bonus (a DOUBLE) in the PDC.
     *
     * <p><b>NO {@code _temp} SUFFIX, and that is a decision rather than an omission.</b> Every
     * fixture above it is scaffolding that a real enchant retires. A2 ships no quiver enchant, so
     * after this slice this item is THE ONLY THING THAT CAN MOVE QUIVER SIZE -- deleting it removes
     * the ability to re-gate the stat at all. Owning it is more honest than adding a third entry to
     * a removal debt nobody discharges. Same call, same reasoning, as {@code quiver_stone} (deleted 2026-11) in A1.
     *
     * <p>A DOUBLE, matching every other boost key, even though the stat means whole arrows:
     * {@code Stat} sums doubles, and {@code QuiverSize.arrows} owns the single conversion back.
     */
    public final NamespacedKey quiverSizeBoost;

    /**
     * Marks the reload_time_boost dev instrument and stores its tick bonus (a DOUBLE) in the PDC.
     *
     * <p>PERMANENT, like {@link #quiverSizeBoost} and for the same reason: A2 ships no quiver
     * enchant, so after this slice this is the only thing that can move reload time.
     *
     * <p><b>A SEPARATE KEY FROM {@link #quiverSizeBoost}, AND THE PAIR IS WHAT THE SLICE PAID FOR.</b>
     * One item carrying both bonuses has no staging in which one stat moves and the other does not,
     * so no gate row could make the negative observation. Two keys, two command arms and two scanners
     * is the price of being able to watch one stat hold still.
     *
     * <p><b>The value may be NEGATIVE</b>, unlike every other boost key here: positive ticks mean a
     * SLOWER reload, so reload-speed gear carries a reduction. {@code ReloadTime.declares} gates on
     * {@code != NONE} rather than {@code > NONE} for exactly that reason.
     */
    public final NamespacedKey reloadTimeBoost;

    /**
     * Marks the class_damage_boost_TEMP dev item and stores its bonus (a DOUBLE) in the item's PDC.
     * Paired with {@link #classDamageBoostClass} -- this is the first fixture needing TWO values,
     * because a class-typed grant is meaningless without the class it grants to. An item carrying
     * one and not the other is treated as not ours.
     */
    public final NamespacedKey classDamageBoost;

    /** The {@code WeaponClass} name (a STRING) a class_damage_boost_TEMP boosts. See above. */
    public final NamespacedKey classDamageBoostClass;

    /**
     * A spawned entity's custom-mob id (a STRING), the mob mirror of {@link #weaponId}. An entity
     * carrying this IS one of ours and seeds its stats from content; an entity without it is vanilla
     * and is left entirely alone. Keyed per-ENTITY, never per-type: the Knell is a wither skeleton,
     * and ordinary wither skeletons must stay ordinary.
     */
    public final NamespacedKey mobId;

    /**
     * A HOSTILE mob's gear score (an INTEGER), stored once at its first seed and read back at every
     * later one, so it survives chunk unloads, restarts and portals and is never re-rolled (M5).
     *
     * <p><b>Not {@link #gearScore}</b>, which is the ITEM stamp. They are different quantities with
     * different sources; sharing the key would make a grep for one find both. Also written onto a
     * converted mob by the transform handler, so a zombie villager keeps its zombie's score.
     */
    public final NamespacedKey mobGearScore;

    /**
     * A STAGED custom mob's stage (an INTEGER, 1 to the mob's stage count), the Phage's today
     * (PLAN-dragon-mobs.md step R1). Written once, in the spawn's pre-spawn consumer, beside {@link #mobId}, so it
     * is on the entity before the add event seeds its health. It is PDC, so it survives a chunk unload and a
     * restart. Nothing changes it in R1: no growth, no split.
     */
    public final NamespacedKey mobStage;

    /**
     * Set (a BYTE) on a staged mob the moment it SPLITS on death (PLAN-dragon-mobs.md step R2), before any child is
     * spawned. It is the once-only guard: the death event can be delivered twice for one mob (a cancelled death
     * revives it), and a mob carrying this never splits again.
     */
    public final NamespacedKey mobSplit;

    /**
     * Set (a BYTE) on a DEAD creature the moment its death is COUNTED toward growth (the plan's step R4), before any
     * stage changes. The once-only guard for growth: the death event can be delivered twice, and a death already
     * counted grows nothing. Written on the dying creature, vanilla ones included (an Enderman).
     */
    public final NamespacedKey mobGrowthFed;

    /**
     * The Knell's beam ROOT (dragon-mobs step R5): a MOVEMENT_SPEED x0 modifier for the telegraph only, added with
     * addTransientModifier so it is never saved onto the mob (a chunk unload mid-telegraph cannot freeze a Knell).
     */
    public final NamespacedKey beamRoot;

    /**
     * THE PHALANX'S SHOT (dragon-mobs step R7a): a BYTE on the shot's carrier and on the display riding it. The
     * one test of "is this a shot": a carrier is never seeded, never a nameplate, and any damage destroys it; an
     * entity carrying it that no live shot owns is an orphan and is removed where it appears (MobShooter).
     */
    public final NamespacedKey mobShot;

    /**
     * LAPIS CRYSTAL'S ORB (D2, 2026-11-23): a BYTE on an orb's body. A body carrying it that no live orb owns
     * ({@code Orbs.ownsMarker}) is an orphan and is removed where it appears, as a Phalanx's shot is.
     */
    public final NamespacedKey orb;

    /**
     * INFERNO'S RING (I7, 2026-12-22): a BYTE on a ring body. A body carrying it that no live ring owns
     * ({@code OrbitRuns.ownsBody}) is an orphan and is removed where it appears, as an orb's body is.
     */
    public final NamespacedKey orbitBody;

    /**
     * A FUSED CHUNK'S BODY (the seat's F2, 2026-11-26, the Blast Fungus): a BYTE. A body carrying it that no live chunk
     * owns ({@code FusedChunks.ownsMarker}) is an orphan, swept where it appears ({@code FusedRemovals}).
     */
    public final NamespacedKey fused;

    /**
     * F21 (the seat's queue, item 4, 2026-11-19): THE SERVER TICK THE PHALANX'S BLINK COOLDOWN ENDS, a LONG on the live
     * mob, written when a blink lands. A Phalanx loaded again resumes what is left of it ({@code MobShooter}).
     */
    public final NamespacedKey blinkReadyAt;

    /**
     * THE PHALANX'S ONE-HIT SHIELD IS UP (dragon-mobs step R7b): a BYTE on the live mob, set at its spawn when its file
     * authors a shield, removed when the shield absorbs. In the PDC, so it survives a chunk unload and a restart.
     */
    public final NamespacedKey mobShield;

    /** A STATIONARY MOB (the dragon fight's step F6, {@code stationary: true}): a BYTE set at its spawn; it targets nothing. */
    public final NamespacedKey mobStationary;

    /**
     * AN IMMOVABLE MOB (amendment 1 to R1, 2026-12-18, {@code immovable: true}): a BYTE set at its spawn; a player's pull
     * never moves it. Read only through {@code CombatSides.immovable}.
     */
    public final NamespacedKey mobImmovable;

    /** THE FIGHT'S OWN CRYSTAL (step F7): a BYTE on each crystal the fixture lights; only these are made unbreakable. */
    public final NamespacedKey fightCrystal;

    /** THE FIGHT'S MAGE (step F6): a BYTE on the Mage the fixture spawns, so its death is told from any other. */
    public final NamespacedKey fightMage;

    /**
     * THE FIGHT'S WAVE BODIES (F10 part 3). {@code fightBody}: a STRING, the owning fight's id, on every body a fight's
     * waves spawn or adopt, its mounts included, so its death, its drops and its split are told from any other mob's.
     * {@code fightWaveToken}: a LONG, the director's token, on a TOKENED body only (never a mount), so a Phage's split
     * child can be adopted from its parent after the parent's death has been forgotten. Neither is saved: every body
     * carrying them is not persistent.
     */
    public final NamespacedKey fightBody;
    public final NamespacedKey fightWaveToken;

    /**
     * THE SKREEL PAIR (dragon-mobs step R8). {@code mountRider}: a STRING on the MOUNT, its rider's uuid, written when
     * the pair is made and removed when it breaks; in the PDC, so a pair that unloads and loads again finds itself.
     * {@code mountWidowed}: a BYTE on a mount whose pair broke (its rider died or was separated): it keeps its ridden
     * speed and never pairs again. {@code mountRidden} and {@code pounceRoot} key two TRANSIENT movement-speed
     * modifiers on the mount (the ridden 1.3x, and the wind-up's x0), never saved onto the mob.
     */
    public final NamespacedKey mountRider;
    public final NamespacedKey mountWidowed;
    public final NamespacedKey mountRidden;
    public final NamespacedKey pounceRoot;

    /**
     * THE RIDE'S STEP (the seat's R8, 2026-12-08): keys the TRANSIENT {@code STEP_HEIGHT} modifier on a summon body while
     * its owner rides it (the ridden-speed form above: added at the mount, removed at the dismount, never saved).
     */
    public final NamespacedKey rideStep;

    /**
     * THE WINDOW'S LAUNCH AND FLOAT (Solar Divergence part 2, PR 2, L2 and L4, 2026-12-15): key the TRANSIENT modifiers a
     * window puts on him. {@code ultimateLaunch} on {@code JUMP_STRENGTH} for as long as the window is open; the two float
     * keys on {@code GRAVITY} and {@code AIR_DRAG_MODIFIER} for as long as he floats. Never saved; swept at join (L7).
     */
    public final NamespacedKey ultimateLaunch;
    public final NamespacedKey ultimateFloatGravity;
    public final NamespacedKey ultimateFloatDrag;

    /**
     * THE DECOY'S SPEED (update 7's Levitate, O4): keys the TRANSIENT MOVEMENT_SPEED modifier a running decoy puts on him
     * (never saved), taken off at every end. CORRECTED 2026-12-22 (AMENDMENT 1's A7): nothing sweeps it at join; none is
     * needed, because a transient modifier is never written to his saved data, and a quit ends the decoy first.
     */
    public final NamespacedKey decoySpeed;

    /** Reserved opt-out: a mob carrying this (BYTE) PDC gets no health nameplate. For future NPCs/cosmetics. */
    public final NamespacedKey nameplateOptOut;

    /**
     * THE SUMMON TAG (the Summoner slice, 2b): a body carrying it (STRING, its owner's UUID) is on the SUMMON side's
     * ({@code CombatSides}). Declared in 2b; NOTHING sets it on a live entity before PR 3, and then only after the
     * summon store owns the body (D7).
     */
    public final NamespacedKey summonOwner;

    /**
     * THE SUMMON WEAPON'S OWN ID (summon copies, Ben 2026-12-20: "Yes, stamp a hidden ID"): STRING, a random UUID, in a
     * summon weapon ITEM's container. Stamped by {@code SummonItemIds.stamp} the first time that item's summon cast is
     * allowed and is about to spawn (never at mint, at join, or on a refused cast), so two copies of one weapon each keep
     * their own summon. Nothing a player sees reads it. Carried across a re-mint by {@code GearItems.carryInstanceData}.
     */
    public final NamespacedKey summonItem;

    /**
     * THE WAYPOINT MARKER'S TAG (the seat's W5, 2026-12-03): a display carrying it (LONG, its waypoint's id) is a pylon's
     * or the Rift's marker. Set only by {@code WaypointMarkers}, on non-persistent displays; any found at enable is an
     * orphan and is removed.
     */
    public final NamespacedKey waypointMarker;

    /**
     * An item's whole custom-enchant state (a STRING): every slot, every candidate, every unlocked
     * level and every active choice, in one versioned blob. Grammar lives in {@code EnchantCodec}.
     * Per ITEM, never per player -- the enchant is on the weapon, not on whoever holds it.
     *
     * <p>Paired with {@link #enchantRolled}, and note this pair is deliberately NOT the
     * {@link #classDamageBoost} discipline. Those two keys are two halves of ONE value, so an item
     * carrying one and not the other is treated as not ours. These two are INDEPENDENT FACTS: state
     * without the flag is an item enchanted by hand before any roll existed, and the flag without
     * state is a roll that came up empty. Both are legal, and rejecting either would silently
     * discard a player's unlocks -- the exact loss this key exists to prevent.
     */
    public final NamespacedKey enchantData;

    /**
     * Set (BYTE 1) once an item's enchant slots have been ROLLED, even when the roll produced
     * nothing -- so an item can never re-roll on re-insertion and a bad roll cannot be laundered.
     *
     * <p>LOAD-BEARING since the rolls pass: {@code EnchantRollItems.rollOnAcquire} reads it to
     * refuse a second roll, and {@code /rpg enchant} still writes it. The forecast held -- it was
     * already carried across a re-mint, so the roll needed no change to the carry at all.
     *
     * <p>Which is what the whole invariant now rests on: {@code carryEnchants} moves this and
     * {@link #enchantData} as RAW BYTES on every re-mint, so a rolled item stays rolled through a
     * refresh, a rejoin and every enchant-table click, and a player never loses an unlock they paid
     * for.
     */
    public final NamespacedKey enchantRolled;

    /**
     * THE CONVERSION STEP an item's enchants are at (an INTEGER; ABSENT MEANS 0), the seat's mechanism ruling of
     * 2026-12-20 for update 6: {@code core/enchant/EnchantConversion}'s ladder. Stamped with
     * {@code EnchantConversion.CURRENT_STEP} when an item is rolled ({@code EnchantRollItems.rollOnAcquire}) and when it is
     * converted ({@code EnchantConversionItems}); carried by every re-mint beside {@link #enchantRolled}
     * ({@code GearItems.carryEnchants}). It is what makes a conversion, and its XP refund, happen exactly once. A mint
     * never writes it: a re-mint calls mint, so a stamp there would mark every old item converted without converting it.
     */
    public final NamespacedKey enchantStep;

    /**
     * How many rounds a quiver weapon currently holds (an INTEGER). Per ITEM, and the first PDC value
     * in this repository that CHANGES IN PLAY -- every other per-item key here is written once at
     * acquisition and then only carried.
     *
     * <p><b>ABSENCE IS NOT A NEUTRAL VALUE, and that is why this key is read the way it is.</b> An
     * unstamped quiver and an empty one must never resolve alike: a default of 0 would make a
     * forgotten stamp indistinguishable from a spent magazine, which is a weapon that silently never
     * fires. So {@code WeaponItems.mint} stamps this FULL, explicitly, and a weapon whose definition
     * declares a quiver but whose item carries no count is a DEFECT that warns -- never a zero that
     * is accepted.
     *
     * <p>The argument is not new here. {@code volley_stone.yml} (deleted 2026-11) solved the same problem for
     * {@code attack_damage: 0}, authored rather than omitted: <i>"the absence would resolve to
     * exactly the value the omission meant -- which is the trap: it works, it is invisible, and it
     * hides a decision."</i>
     *
     * <p>Carried across a re-mint by {@code GearItems.carryInstanceData} alongside wear and the
     * enchant blob. Losing it would be a relog-to-refill exploit, exactly as losing
     * {@link #enchantData} would be a relog-to-unlock one -- and a re-mint happens on every join.
     */
    public final NamespacedKey quiverLoaded;

    /**
     * The capacity this item was last PACKED at (an INTEGER), stamped beside the count.
     *
     * <p><b>The stamp is what ENFORCES, not merely what renders.</b> Once capacity is a stat, the
     * tooltip and the refusal logic must read the same number or the tooltip lies by a new
     * mechanism -- {@code ResourceCost} records the shape: <i>"two literals cannot drift apart if
     * there is only one."</i> So this key is read by the verdict AND by the lore line, and the
     * wielder's live stat is read <b>only at a write</b>.
     *
     * <p><b>ABSENCE HERE IS NOT A DEFECT, unlike {@link #quiverLoaded}.</b> A count has no item-free
     * meaning, so its absence means a mint path failed. A capacity has one -- the weapon's own. A
     * definitions-only renderer, a recipe-browser icon, and an item minted before this key existed
     * all resolve to the authored value through {@code QuiverState.capacityOf}, which is the single
     * place that ordering lives.
     */
    public final NamespacedKey quiverCapacity;

    /**
     * The two ticks bounding a reload in progress: when it STARTED and when it COMPLETES (both LONG).
     * Absent together when no reload is running.
     *
     * <p><b>On the item rather than on the player, which is what makes the reload leak-proof.</b>
     * There is no expiry event to miss -- the player can swap the weapon away, drop it, die or log
     * out, and the state is simply read again from whatever item is in hand. The alternative, a
     * scheduled task or a per-player timer, has to catch every departure path, and
     * {@code ModifierReconciler}'s javadoc already records why that shape loses: <i>"a single missed
     * event LEAKS."</i> It also settles two-weapons-in-one-inventory for free, since cooldowns are
     * keyed per PLAYER per {@code weaponId/input} and could not tell two quivers apart.
     *
     * <p><b>BOTH halves are stored, and the START is not redundant.</b> It is the bound on the
     * restart guard: {@code Bukkit.getCurrentTick()} resets on server restart, and a deadline written
     * against the old counter would otherwise never arrive. The guard asks {@code now < startedAt},
     * because <b>a guard's bound must be a quantity that cannot legitimately change between the stamp
     * and the read</b> -- and the reload DURATION, the obvious bound, is precisely what slice A2 makes
     * movable by gear. See {@code core.weapon.Quiver.reloadComplete}, where that is measured.
     *
     * <p>These two ARE the {@link #classDamageBoost} discipline rather than the {@link #enchantData}
     * one: they are two halves of one value, written and cleared together, and an item carrying one
     * without the other is malformed rather than meaningfully half-reloaded.
     */
    public final NamespacedKey quiverReloadStartedAt;

    /** The completion half of the pair documented on {@link #quiverReloadStartedAt}. */
    public final NamespacedKey quiverReloadCompletesAt;

    /**
     * How many rounds the RUNNING reload will deliver when it matures (an INTEGER). Written with the
     * two stamps above, removed with them, and meaningless without them.
     *
     * <h2>A VALUE THAT WAS DERIVABLE BECAME STORAGE, AND THE RULE IS WORTH THE KEY</h2>
     *
     * <p>Before Slice E a matured reload refilled to CAPACITY, which is derivable from the weapon and
     * the wielder's gear -- so nothing needed storing. Rulings 3 and 5 together broke that: <b>the
     * amount is decided at the START, from an inventory read at the start, and the refill happens at
     * MATURITY, when the inventory has moved on.</b>
     *
     * <p><b>A VALUE THAT WAS DERIVABLE BECOMES STORAGE THE MOMENT ITS INPUTS CAN CHANGE BETWEEN THE
     * DECISION AND THE USE.</b> "Refill to capacity" needed no memory because capacity cannot move
     * mid-reload. An arrow count can -- the player spends them, drops them, or dies.
     *
     * <p>The two rejected alternatives, both of which look simpler and are wrong:
     *
     * <ul>
     *   <li><b>Re-read the inventory at maturity.</b> Refills by an amount the player never paid for,
     *       and contradicts ruling 3 -- the arrows were already taken.
     *   <li><b>Re-derive from capacity.</b> Silently restores the all-or-nothing reload that ruling 5
     *       refused, and does it invisibly: the tooltip would be right and the mechanic wrong.
     * </ul>
     *
     * <p>(Since 2026-12-23 no reload takes arrows and the count stamped is always the whole gap: Ben, "Crossbows do not need
     * arrows in the inventory." The key stays, and is still what finishes a reload: an item stamped before that day may carry
     * a partial count. The paragraphs above are the record of why it exists.)
     *
     * <p><b>ABSENCE IS NOT A DEFECT HERE</b>, unlike {@link #quiverLoaded}: an item with no running
     * reload carries no pending count, which is the normal resting state. It is read only on the
     * maturity path, where the two stamps have already established that a reload was running.
     */
    public final NamespacedKey quiverReloadPending;
    /** On a PROJECTILE: a quiver round was spent for this shot, so its arrow is never picked up (2026-11-22, ruling B). */
    public final NamespacedKey quiverPaidShot;
    /** On a PROJECTILE: the ShotStamp of a vanilla-driven Bow or Crossbow shot, carried to its hit (2026-11-22, ruling 10). */
    public final NamespacedKey vanillaShot;

    /**
     * The armor-bar override: an entity-side {@code armor} modifier that cancels worn armor's
     * native contribution and refills the bar from damage reduction instead. A modifier IDENTITY,
     * like {@link #meleeSuppressor} and unlike the PDC keys around it -- and the first such key that
     * is recomputed on a loop rather than minted once onto an item.
     */
    public final NamespacedKey armorBarOverride;

    /**
     * Identity of the attack-SPEED modifier reconciled onto a PLAYER from their held weapon's
     * authored cadence and their attack-speed stat. Replaces the mint-time pin this key sat beside:
     * a weapon's speed is no longer fixed at mint, because a boost has to be able to move it.
     */
    public final NamespacedKey attackSpeedOverride;

    /**
     * Marks an Item entity as one of OUR markers -- a thrown ember, a projectile's rendered body --
     * rather than a real drop a player owns. A BYTE tag; only its presence is read.
     *
     * <p>It exists because a marker is a REAL item stack that nobody paid for, and the three things
     * that collect items have to be told so separately. Two are entity flags; the third is a hopper,
     * which consults no flag at all and has to be refused at the event. This key is how that
     * listener tells a marker from a genuine drop, so it cancels the one and never the other.
     *
     * <p>On the ENTITY, not on the ItemStack: the stack inside a marker is a plain vanilla flint or
     * blaze powder and must stay that way, or a hopper that did collect one would deposit a tagged
     * item into the economy.
     */
    public final NamespacedKey markerEntity;

    /**
     * Marks the Nexus star -- the hub item every player carries in a locked hotbar slot. A BYTE;
     * only its PRESENCE is ever read, never its value.
     *
     * <p><b>NOT keyed by Material, and that is load-bearing rather than stylistic.</b>
     * {@code HealthModifierItems.mint} already mints a {@code NETHER_STAR} for the
     * health_boost_TEMP dev fixture, and the two coexist on the bench until the dev items are
     * deleted -- which is parked behind the owed 4-tick grid readings, so this is not a
     * short-lived overlap. A Material test would lock the DEV star into the hotbar and leave a
     * re-minted Nexus star droppable: wrong in both directions at once. The precedent is that
     * very file, which keys off {@code healthBoost} rather than off the material it mints on.
     *
     * <p><b>ABSENCE IS NOT A DEFECT</b>, unlike {@code quiverLoaded}. An untagged nether star is
     * somebody's nether star -- a beacon ingredient a player mined for -- and must be left
     * entirely alone. Absence here means "not ours", never "ours but unstamped".
     *
     * <p>On the ITEM, not on the player: the lock is a property of the star, so a star that ends
     * up somewhere it should not be is still recognisable there. That is what lets the join-time
     * convergence in {@code NexusSlots} find a stray one and put it back, rather than minting a
     * second and leaving the player holding two.
     */
    public final NamespacedKey nexus;

    /**
     * Marks an item as THE Ability Stone (PLAN-build-system.md section 2.5), exactly as {@link #nexus}
     * marks the star: the key is the identity, NEVER the material. The stone is an {@code ECHO_SHARD}, the
     * same material as three accessories (the Ward, Keen and Mending Charms; "universal accessories" until the
     * Artifact rename of 2026-12-20) and the dev weapon {@code volley_stone} (deleted 2026-11), so a
     * material test would make a Ward Charm cast (section 2.5.2).
     *
     * <p>Named for the ITEM's system, not {@code ability_*}: the deleted {@code ability_stone} weapon and the
     * dead {@code ability_id} key this slice removed would both have invited the collision the plan forbids.
     */
    public final NamespacedKey buildStone;

    /**
     * P3 (the seat, 2026-11-30): on a piglin or brute whose ANGRY_AT an ABILITY HIT wrote through the API (which writes no
     * expiry), the attacking player's UUID. Saved with the mob, so a mob saved angry by an autosave and loaded after a
     * crash, with no clear pending, is cleared on load ({@code AbilityAnger}). Removed whenever that anger is cleared.
     */
    public final NamespacedKey angerMark;

    /**
     * MARKS A MENU ICON, and means nothing else (the seat's amendment 1 to the icon-tooltip brief, 2026-12-11, its K1).
     * Every stack {@code MenuIcons} builds carries it, so the ammo tooltip's PLAIN rule ({@code AmmoTooltipRewrite}: no key
     * in our namespace) skips it, and a red dye fragment icon no longer shows "+100% Power" and "Can Dye Sheep" (Ben,
     * 2026-12-11). <b>It is never read back to grant, accept, mint, price or move anything, and it is never saved</b>: an
     * icon lives in a menu with every click on it cancelled.
     */
    public final NamespacedKey menuIcon;

    /** {@link #menuIcon}'s name: a constant so a test can name the key without a plugin to build it on. */
    public static final String MENU_ICON = "menu_icon";

    /**
     * KEPT, and only for {@link #quiverReloadGroup} and {@link #summonBiteGroup}. Every other key in this class is a
     * fixed name settled at construction; those two are parameterised by a weapon id, which is CONTENT and
     * therefore unbounded, so it cannot be a field and has to be able to build a key on demand.
     */
    private final Plugin plugin;

    public Keys(Plugin plugin) {
        this.plugin = plugin;
        this.markerEntity = new NamespacedKey(plugin, "marker_entity");
        this.weaponId = new NamespacedKey(plugin, "weapon_id");
        this.shieldId = new NamespacedKey(plugin, "shield_id");
        this.armorId = new NamespacedKey(plugin, "armor_id");
        this.toolId = new NamespacedKey(plugin, "tool_id");
        this.accessoryId = new NamespacedKey(plugin, "accessory_id");
        this.keyItemId = new NamespacedKey(plugin, "key_item_id");
        this.gearScore = new NamespacedKey(plugin, "gear_score");
        this.meleeSuppressor = new NamespacedKey(plugin, "vanilla_melee_suppressor");
        this.soaked = new NamespacedKey(plugin, "soaked_slow");
        this.rooted = new NamespacedKey(plugin, "rooted_immobilize");
        this.freeze = new NamespacedKey(plugin, "freeze_immobilize");
        this.healthBoost = new NamespacedKey(plugin, "health_boost_temp");
        this.attackSpeedBoost = new NamespacedKey(plugin, "attack_speed_boost_temp");
        this.critChanceBoost = new NamespacedKey(plugin, "crit_chance_boost_temp");
        this.critDamageBoost = new NamespacedKey(plugin, "crit_damage_boost_temp");
        this.healthRegenBoost = new NamespacedKey(plugin, "health_regen_boost_temp");
        this.manaRegenBoost = new NamespacedKey(plugin, "mana_regen_boost_temp");
        this.quiverSizeBoost = new NamespacedKey(plugin, "quiver_size_boost");
        this.reloadTimeBoost = new NamespacedKey(plugin, "reload_time_boost");
        this.classDamageBoost = new NamespacedKey(plugin, "class_damage_boost_temp");
        this.classDamageBoostClass = new NamespacedKey(plugin, "class_damage_boost_temp_class");
        this.mobId = new NamespacedKey(plugin, "mob_id");
        this.mobGearScore = new NamespacedKey(plugin, "mob_gear_score");
        this.mobStage = new NamespacedKey(plugin, "mob_stage");
        this.mobSplit = new NamespacedKey(plugin, "mob_split");
        this.mobGrowthFed = new NamespacedKey(plugin, "mob_growth_fed");
        this.beamRoot = new NamespacedKey(plugin, "beam_root");
        this.mobShot = new NamespacedKey(plugin, "mob_shot");
        this.orb = new NamespacedKey(plugin, "orb");
        this.orbitBody = new NamespacedKey(plugin, "orbit_body");
        this.fused = new NamespacedKey(plugin, "fused_chunk");
        this.blinkReadyAt = new NamespacedKey(plugin, "blink_ready_at");
        this.mobShield = new NamespacedKey(plugin, "mob_shield");
        this.mobStationary = new NamespacedKey(plugin, "mob_stationary");
        this.mobImmovable = new NamespacedKey(plugin, "mob_immovable");
        this.fightCrystal = new NamespacedKey(plugin, "fight_crystal");
        this.fightMage = new NamespacedKey(plugin, "fight_mage");
        this.fightBody = new NamespacedKey(plugin, "fight_body");
        this.fightWaveToken = new NamespacedKey(plugin, "fight_wave_token");
        this.mountRider = new NamespacedKey(plugin, "mount_rider");
        this.mountWidowed = new NamespacedKey(plugin, "mount_widowed");
        this.mountRidden = new NamespacedKey(plugin, "mount_ridden");
        this.pounceRoot = new NamespacedKey(plugin, "pounce_root");
        this.rideStep = new NamespacedKey(plugin, "ride_step");
        this.ultimateLaunch = new NamespacedKey(plugin, "ultimate_launch");
        this.ultimateFloatGravity = new NamespacedKey(plugin, "ultimate_float_gravity");
        this.ultimateFloatDrag = new NamespacedKey(plugin, "ultimate_float_drag");
        this.decoySpeed = new NamespacedKey(plugin, "decoy_speed");
        this.nameplateOptOut = new NamespacedKey(plugin, "nameplate_opt_out");
        this.summonOwner = new NamespacedKey(plugin, "summon_owner");
        this.summonItem = new NamespacedKey(plugin, "summon_item");
        this.waypointMarker = new NamespacedKey(plugin, "waypoint_marker");
        this.enchantData = new NamespacedKey(plugin, "enchant_data");
        this.enchantRolled = new NamespacedKey(plugin, "enchant_rolled");
        this.enchantStep = new NamespacedKey(plugin, "enchant_step");
        this.quiverLoaded = new NamespacedKey(plugin, "quiver_loaded");
        this.quiverCapacity = new NamespacedKey(plugin, "quiver_capacity");
        this.quiverReloadStartedAt = new NamespacedKey(plugin, "quiver_reload_started_at");
        this.quiverReloadCompletesAt = new NamespacedKey(plugin, "quiver_reload_completes_at");
        this.quiverReloadPending = new NamespacedKey(plugin, "quiver_reload_pending");
        this.quiverPaidShot = new NamespacedKey(plugin, "quiver_paid_shot");
        this.vanillaShot = new NamespacedKey(plugin, "vanilla_shot");
        this.armorBarOverride = new NamespacedKey(plugin, "armor_bar_override");
        this.attackSpeedOverride = new NamespacedKey(plugin, "attack_speed_override");
        this.nexus = new NamespacedKey(plugin, "nexus");
        this.buildStone = new NamespacedKey(plugin, "build_stone");
        this.angerMark = new NamespacedKey(plugin, "anger_mark");
        this.menuIcon = new NamespacedKey(plugin, MENU_ICON);
    }

    /**
     * The namespace every key above carries -- the plugin's own, whatever it is called.
     *
     * <p>Read from a key rather than written down, because {@code NamespacedKey(Plugin, String)}
     * takes it from {@code plugin.namespace()}, which is not simply the lower-cased plugin name and
     * is not ours to predict. Hardcoding {@code "rpg"} would be a literal that is right until
     * somebody renames the plugin, and then wrong in a way that shows up as "crafting stopped
     * minting" with nothing red.
     *
     * <p>Its caller is the recipe-identity claim: a claim is only consulted for a key in OUR
     * namespace, so a third-party {@code otherplugin:flint_staff} can never resolve to our weapon.
     */
    public String namespace() {
        return weaponId.getNamespace();
    }

    /**
     * The vanilla COOLDOWN GROUP a quiver weapon's reload sweep is drawn in -- one per weapon id.
     *
     * <p><b>A FACTORY AND NOT A FIELD, because the key names a piece of content.</b> Every other key
     * here is one fixed string; this one is {@code quiver_reload_<weapon id>}, and weapons are YAML
     * files that can be added without a recompile. A field per weapon would be the "hardcoding an
     * ability in Java" that CLAUDE.md bans, one layer down.
     *
     * <p><b>ONE GROUP PER WEAPON ID, WHICH IS THE POINT.</b> A cooldown on a stack that declares no
     * group falls back to the ITEM ID -- {@code minecraft:bow} -- so a reload on one bow would sweep
     * and BLOCK every bow the player is carrying. A private group per weapon is what scopes it. The
     * bytecode for that fallback, and the rest of the mechanism, is in {@code QuiverSweep}.
     *
     * <p>It is <i>per weapon id</i> and deliberately not per ITEM: two Plumes share this key, and
     * {@code QuiverSweep} handles that by always describing the weapon in the player's hand.
     */
    public NamespacedKey quiverReloadGroup(String weaponId) {
        return new NamespacedKey(plugin, "quiver_reload_" + weaponId);
    }

    /**
     * S2 (the seat's fix-round brief, 2026-12-08): THE BITE SWEEP'S OWN COOLDOWN GROUP, one per weapon id, declared on a
     * weapon whose summon bites ({@code BiteSweep}). Its own name, so the Bone Club and plain bones (whose group is the
     * item id, {@code minecraft:bone}) never sweep with the Bone Whistle, and no quiver group is ever shared with it.
     */
    public NamespacedKey summonBiteGroup(String weaponId) {
        return new NamespacedKey(plugin, "summon_bite_" + weaponId);
    }
}
