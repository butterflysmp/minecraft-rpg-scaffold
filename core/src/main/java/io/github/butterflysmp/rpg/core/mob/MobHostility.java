package io.github.butterflysmp.rpg.core.mob;

/**
 * WHO MAY DAMAGE OR TARGET WHOM: THE ONE TABLE (the seat's rulings H1-H8 and P1-P4, 2026-11-24; PLAN-summoner.md
 * section 2). Every core pick filter, the paper side's one classifier and the damage guard ask THIS class; no other copy of
 * the rule exists.
 *
 * <p>The table is ATTACKER SIDE x VICTIM SIDE. Every cell is a plain yes or no, except PLAYER -> PLAYER, which is
 * "per path, as today" and lives in ONE place, {@link PvpPath}:
 *
 * <pre>
 *   attacker \ victim |  PLAYER                      |  MOB  |  SUMMON
 *   ------------------+------------------------------+-------+--------
 *   PLAYER            |  PER PATH, AS TODAY (PvpPath) |  yes  |  no
 *   MOB               |  yes, unless exempt mode     |  no   |  yes
 *   SUMMON            |  no                          |  yes  |  no
 * </pre>
 *
 * <p>Before the path is asked, PLAYER -> PLAYER refuses an ALLIED victim (the party) and a FRIEND victim (Friends piece
 * 2, 2026-12-21), whatever the path: see {@link #harms}. No other cell reads either answer.
 *
 * <p>Ben: the Phage's blast hurts "Only players and Summons" (G). So MOB -> SUMMON reads the same as MOB -> PLAYER, by
 * the same row {@link #hostileTo} reads; a creative or spectator player is exempt, as in vanilla. The SUMMON cells ignore
 * the path (P4). (An {@code enum} is a fixed set of named values.)
 *
 * <p><b>THE RECORD FROM BEFORE THE SUMMONER SLICE, kept as written:</b> WHO A MOB IS HOSTILE TO: the ONE named predicate
 * (PLAN-dragon-mobs.md section 4.2 N3; the seat's ruling 24). Ben: the Phage's blast hurts "Only players and Summons"
 * (G), and every new mob capability takes a COMBATANT as its victim or target, never specifically a player (seat ruling
 * 3). Today the engine has one side marker, the {@code player} boolean on {@code HealthState} and
 * {@code CombatantSnapshot} (section 7 F-E), so today the answer is exactly "a player". A Summoner widens it HERE, by
 * adding a {@link Side}, and every capability that asks this predicate follows without a rewrite. A creative or
 * spectator player is not a mob's target, as in vanilla, whose swell already skips them
 * ({@code EntitySelector.NO_CREATIVE_OR_SPECTATOR}, section 7 F-C). <i>(2026-11-24: the snapshot's boolean is now a
 * {@code Side}; {@code HealthState} keeps its boolean, which is about stats, not sides.)</i>
 */
public final class MobHostility {

    private MobHostility() {}

    /** Which side a combatant is on. */
    public enum Side { PLAYER, MOB, SUMMON }

    /**
     * THE CORE ABILITY ENGINE'S ATTACKER: a PLAYER. READ (2a): the engine ({@code CastExecutor}, {@code EffectApplier},
     * {@code ProjectileFlight}, {@code BehaviourHits}, {@code Ignite}) is driven in paper only by a player's cast
     * ({@code StoneCaster}, {@code RpgCommand}'s cast, {@code VanillaShots}, {@code WeaponFire} twice), and Ignite's applier
     * is the id a player's scorch stored. A mob's abilities run their own paper classes and ask {@link #hostileTo}.
     *
     * <p>It is a constant, not read off the caster's own entity, because before the Summoner slice the engine never asked
     * who the attacker was: test fixtures cast from a default (mob) dummy, and reading THAT side would have turned every
     * one of their hits into MOB -> MOB. When a summon ever casts through the engine, this becomes a field of the caster.
     */
    public static final Side ENGINE_ATTACKER = Side.PLAYER;

    /**
     * PLAYER -> PLAYER: TODAY'S BEHAVIOUR, UNRULED, OPEN FOR BEN (PvP). Ben has been asked "yes, no, or later"; until he
     * answers, nothing about player-to-player damage changes. <b>His answer is a change to THIS enum and nowhere else.</b>
     *
     * <p>Each value is what the code did before the Summoner slice, pinned by a characterisation test that was green
     * before the refactor and is green after it ({@code PvpTodayCharacterisationTest}, and the pins it names).
     */
    public enum PvpPath {
        /** A player's swing ({@code CastSpec.Melee}). */
        SWING(true, false),
        /** A ray's struck bodies. */
        RAY(true, false),
        /** A projectile's first body. */
        PROJECTILE(true, false),
        /** A cone's bodies. */
        CONE(true, true),
        /** A burst ({@code EffectSpec.Burst}). */
        BURST(true, true),
        /** An area's pulses ({@code EffectSpec.Area}). */
        AREA(true, true),
        /** A dash's line ({@code SweptLine}): "mob-only: players are not hit". */
        DASH_LINE(false, true),
        /** A thrown or travel-end burst ({@code applyToNearbyMobs}). */
        TRAVEL_END_BURST(false, true),
        /** The Tremors shockwave. */
        SHOCKWAVE(false, true),
        /** The Lapis Crystal's shot. */
        CRYSTAL_SHOT(false, true),
        /** Ignite's blast. */
        IGNITE_SPLASH(false, true),
        /** A homing projectile's choice of whom to chase. */
        HOMING_PICK(false, true),
        /** A FUSED projectile's detonation (the seat's F4, 2026-11-26, the Blast Fungus): SPARED, as TRAVEL_END_BURST. */
        FUSED_BURST(false, true),
        /**
         * A PULSE's ring ({@code CastSpec.Pulses}; Smolder, the Fire Mage's ultimate, the seat's Z4, 2026-11-27): SPARED.
         * Ben, verbatim: "Every hostile. No Summons and No players for now just like the summoner weapon. We'll expand on
         * this during the PVP pass."
         */
        PULSE(false, true),
        /**
         * A burst priced by what its cost consumed ({@code CastSpec.ConsumedBurst}; Harvester, the seat's U3, 2026-11-29):
         * SPARED, "Sides as Smolder: MOB side only, PvpPath spared entry". By area, so a passive body is spared (U1).
         */
        CONSUMED_BURST(false, true),
        /**
         * Hunger's selection ({@code CastSpec.Devour}; the seat's U4, 2026-11-29): "every MOB-side, non-passive body".
         * SPARED for players (MOB side only), by area (a passive body spared, U1).
         */
        DEVOUR(false, true),
        /**
         * An implosion. Its {@code affects:} setting is the CONTENT's choice of victims and is applied at its site before
         * this table is asked; for what that setting admits, a player's implosion lands on a player, as today, unless
         * that player is the caster's ally or friend, whom {@link MobHostility#harms} refuses whatever the path (neither
         * hurt nor pulled by its one-tick pull). A DRAGGING implosion's drag is not asked here: {@code DragVictims} moves
         * every player it admits, an ally or a friend included, unhurt.
         */
        IMPLOSION(true, true),
        /** A status a player's direct hit put on another player ticks on him (the tick itself is side-blind). */
        STATUS_TICK(true, false),
        /**
         * A set bonus's STRIKE, its first target and every link of its chain ({@code core.combat.ArmorStrikes}; the seat's
         * A4, 2026-12-03): SPARED for players ("Never a player or a summon: an area path that spares players today"), and
         * by area, so a passive body is spared (U1; Ben's WR5).
         */
        ARMOR_STRIKE(false, true);

        private final boolean landsToday;
        private final boolean selectsByRadius;

        /**
         * @param selectsByRadius the path picks its victims by where they stand (a radius, a cone, a swept line, a homing
         *                        search), not by what the caster aimed at: the AREA arm (U1) spares a passive body on it
         */
        PvpPath(boolean landsToday, boolean selectsByRadius) {
            this.landsToday = landsToday;
            this.selectsByRadius = selectsByRadius;
        }

        /**
         * Does this path select bodies by AREA? (the seat's U1, 2026-11-29). True for every path that picks victims by
         * where they stand; FALSE for the three AIMED paths (a swing's target, a ray's or a projectile's direct hit) and
         * for a status tick, which selects nobody. The classification of each constant is CC'S CALL where the brief did
         * not name it (CONE, DASH_LINE, HOMING_PICK, CRYSTAL_SHOT), listed in PLAN-undead-melee.md section 2.
         */
        public boolean selectsByRadius() {
            return selectsByRadius;
        }

        /** Does a player's hit by this path land on another player? TODAY'S BEHAVIOUR, UNRULED. */
        public boolean landsOnAPlayer() {
            return landsToday;
        }
    }

    /**
     * THE TABLE. May a combatant on side {@code attacker} damage or target one on side {@code victim}?
     *
     * <p><b>THE AREA ARM, PLAYER -> MOB (the seat's U1, 2026-11-29; Ben: "5. Yes", area abilities spare passive animals
     * and villagers).</b> A PASSIVE mob-side body is not selected by a path that {@link PvpPath#selectsByRadius selects
     * by area}; an AIMED path still lands on it ("he can still kill a cow"). Every other cell ignores {@code passive}.
     * There is no per-ability flag: every area ability reaches this arm by asking this table.
     *
     * <p><b>ALLEGIANCE, PLAYER -> PLAYER (the seat's A2, 2026-12-02; Ben: "No party members cannot hurt each other").</b>
     * An ALLIED victim (the same player, or the same party: {@code core.party.Allegiance}) is refused WHATEVER the path; a
     * victim who is not allied gets {@code path.landsOnAPlayer()}, UNCHANGED (Ben: "2. A", party protection only). No other
     * cell reads it: the three SUMMON cells stay as they are (Ben: "3. A"), and no mob is ever anyone's ally. Every caller
     * passes it from the port; none decides it.
     *
     * <p><b>FRIENDSHIP, PLAYER -> PLAYER (Friends piece 2, 2026-12-21; the owner: "Friends can't hurt each other", the option
     * reading "Your attacks, blasts and summons never damage a friend, the way they never damage a party member today").</b>
     * A FRIEND victim ({@code core.friend.Friendship}) is refused exactly as an allied one is: whatever the path. It is read
     * HERE, beside the party answer, and in no other cell: a summon is never a player's victim nor a player a summon's, so
     * a friend's summon and one's own summons' attacks on a friend are already refused by the cells above. Allegiance keeps
     * its meaning (the party), so nothing that HELPS (a heal, a cleanse, a summon's defence) is widened to a friend.
     *
     * @param victimExempt the victim is a player in creative or spectator (read only by the MOB row)
     * @param victimPassive the victim is a passive mob-side body ({@code CombatantSnapshot.passive}); read only by the area
     *                      arm of PLAYER -> MOB
     * @param victimAllied the port's answer for (attacker, victim) ({@code Allegiance.allied}); read only by PLAYER -> PLAYER
     * @param victimFriend the friendship port's answer for (attacker, victim) ({@code Friendship.friends}); read only by
     *                     PLAYER -> PLAYER
     * @param path         which path is asking; read for PLAYER -> PLAYER, where it is required, and by the area arm
     * @throws IllegalArgumentException a PLAYER -> PLAYER question that names no path: there is no answer without one
     */
    public static boolean harms(Side attacker, Side victim, boolean victimExempt, boolean victimPassive,
                                boolean victimAllied, boolean victimFriend, PvpPath path) {
        return switch (attacker) {
            case PLAYER -> switch (victim) {
                case PLAYER -> {
                    if (path == null) throw new IllegalArgumentException("PLAYER -> PLAYER is per path; name one");
                    yield !victimAllied && !victimFriend && path.landsOnAPlayer();
                }
                case MOB -> !(victimPassive && path != null && path.selectsByRadius());
                case SUMMON -> false;
            };
            case MOB -> switch (victim) {
                case PLAYER -> !victimExempt;
                case MOB -> false;
                case SUMMON -> true;
            };
            case SUMMON -> victim == Side.MOB;
        };
    }

    /**
     * THE TABLE WITH NO FRIEND ({@code victimFriend} false). Kept so the tests that pin the table as it stood before
     * Friends stay unedited. <b>No main code calls it</b>: every harm caller names a friend answer, which
     * {@code FriendsSparedTest.everyHarmsCallInMainCodePassesAFriendAnswer} reads off the sources.
     */
    public static boolean harms(Side attacker, Side victim, boolean victimExempt, boolean victimPassive,
                                boolean victimAllied, PvpPath path) {
        return harms(attacker, victim, victimExempt, victimPassive, victimAllied, false, path);
    }

    /**
     * The three cells the damage guard refuses whatever the path (H3, P4): PLAYER -> SUMMON, SUMMON -> PLAYER and
     * SUMMON -> SUMMON. Read off {@link #harms}, never restated. False for every cell without a summon in it, so the
     * guard can never switch off player-to-player damage.
     */
    public static boolean refusedSummonCell(Side attacker, Side victim) {
        boolean summonInIt = attacker == Side.SUMMON || victim == Side.SUMMON;
        return summonInIt && !harms(attacker, victim, false, false, false, false, null);
    }

    /**
     * THE SUMMON ROW of {@link #harms}: may a summon damage or target this victim? It takes NO allegiance input because no
     * SUMMON cell reads one (Ben: "3. A": no summon hurts any player, mobs only), so there is nothing for a caller to pass.
     * CC'S CALL (2026-12-02): the three summon-side callers ask this instead of {@link #harms}, so the decisions they feed
     * are not edited. The day the PvP pass makes a SUMMON cell read allegiance, this method gains the input and the
     * compiler names every caller.
     */
    public static boolean summonHarms(Side victim, boolean victimPassive) {
        return harms(Side.SUMMON, victim, false, victimPassive, false, false, null);
    }

    /**
     * True when a mob treats this combatant as an enemy: its blast hurts it, its shot seeks it. THE MOB ROW of
     * {@link #harms}.
     *
     * @param exemptMode the combatant is a player in creative or spectator
     */
    public static boolean hostileTo(Side side, boolean exemptMode) {
        return harms(Side.MOB, side, exemptMode, false, false, false, null);   // a mob is no one's ally (A2) or friend
    }

    /**
     * NOT THE TABLE: does a hit on this victim count for the attacker's behavioural enchants, the scorch stamp and the
     * PLAYERHIT trace? Only a hit on a MOB does, as before the Summoner slice ("only what his abilities may hurt counts,
     * and that is mobs"). Kept apart from {@link #harms} on purpose: a player's ray LANDS on a player today and must not
     * start counting for his enchants because the table says it lands.
     */
    public static boolean countsAsAMobHit(Side victim) {
        return victim == Side.MOB;
    }
}
