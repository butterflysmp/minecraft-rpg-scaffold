package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.Vec3;
import io.github.butterflysmp.rpg.core.ability.AbilityService.CastResult;
import io.github.butterflysmp.rpg.core.ability.AbilityDefinition;
import io.github.butterflysmp.rpg.core.ability.BasicMelee;
import io.github.butterflysmp.rpg.core.combat.Combatant;
import io.github.butterflysmp.rpg.core.weapon.TriggerBinding;
import io.github.butterflysmp.rpg.core.ability.CastExecutor;
import io.github.butterflysmp.rpg.core.combat.Aim;
import io.github.butterflysmp.rpg.core.combat.CombatantSnapshot;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.FireCadence;
import io.github.butterflysmp.rpg.core.weapon.JumpAttack;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponService;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.BukkitCombatant;
import io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Firing a held weapon's trigger for a player, shared by the left-click swing listener and
 * the right-click interact handler. Both do the identical dance -- held item to weapon,
 * build aim and snapshot, fire, execute a Success on the owning region -- differing only in
 * the input string and what they do with the result. Extracted here so neither duplicates
 * it, and so each caller stays a thin adapter.
 *
 * DISPATCH, not a gate. attempt() does NOT check cost or cooldown -- WeaponService.fire's
 * shared check-spend-commit tail owns that atomically. A caller must not gate either, or a
 * fast input double-spends through the check-then-fire window.
 *
 * DURABILITY is the one exception, and it is not that kind of race: a broken weapon stays broken
 * for the whole tick and spends nothing, so there is no check-then-fire window to double-spend
 * through. It is gated HERE rather than in each caller precisely so the packet swing and the
 * interact handler cannot drift apart on what "broken" means.
 *
 * DURABILITY WEAR is the other half of the same axis and rides through here too, as the use
 * listener handed to CastExecutor below. It is passed unconditionally: whether a cast charges a
 * use at all (basic attack, not ability) and whether a melee swing connected are both core's to
 * answer, so this stays the dispatch it says it is and gains no second copy of that rule.
 *
 * MUST be called on the thread that owns the player: BukkitCombatant.snapshot enforces it,
 * and CastExecutor.execute is scheduled onto the aim's owning region from there. The swing
 * listener reaches that thread via its Netty hop; the interact handler is already on it.
 */
public final class WeaponFire {

    private WeaponFire() {}

    /**
     * Fire the held weapon's {@code input} trigger.
     *
     * @return empty if the player holds no weapon of ours, or the weapon has no binding for
     *         {@code input} -- in which case nothing was checked, spent, or cancelled, and a
     *         caller should leave vanilla behaviour untouched. Otherwise the fired trigger's
     *         result (Success already executed, or OnCooldown / InsufficientResource / Broken),
     *         for the caller to react to. Presence means "this weapon binds this input", which is
     *         exactly the per-trigger signal the right-click handler cancels vanilla on -- and it
     *         is why Broken is a present result rather than an empty one: the press must still be
     *         consumed, or a broken weapon would fall through to vanilla behaviour.
     */
    public static Optional<CastResult> attempt(Player player, String input,
                                               WeaponRegistry weapons,
                                               WeaponService weaponService,
                                               AdapterContext adapters,
                                               CooldownTracker cooldowns,
                                               FireCadence cadence,
                                               io.github.butterflysmp.rpg.paper.summon.SummonService summons) {
        return attempt(player, input, weapons, weaponService, adapters, cooldowns, cadence, null, summons, CastExecutor.FULL_FORCE, null);
    }

    /**
     * Fire the held weapon's {@code input} trigger as a FAN: one press, several shots.
     *
     * <p>{@code yawOffsets} are horizontal rotations of the aim in degrees, from
     * {@code DrawFan.offsetsFor}. The Dragon's Plume's release is the only caller.
     *
     * <h2>ONE PRESS IS ONE INPUT, ONE FIRE, ONE COOLDOWN AND ONE MANA CHARGE -- AND N ROUNDS</h2>
     *
     * <p><b>The alternative was calling {@link #attempt} five times, and it breaks this class's own
     * stated invariant.</b> The Q7 counters above read <i>"inputs minus fires is exactly what the
     * gates took"</i>. Five calls record FIVE inputs and five fires for one physical release, so the
     * difference stays zero while the numerator is five times too large -- and {@code /rpg firerate},
     * which is gate row P7's whole instrument, reports a cadence nobody performed.
     *
     * <p>So the press is counted once and the ROUNDS are the only thing that scales. That is not a
     * convention invented here: it is the same split {@code CastExecutor.executeFan} makes one layer
     * down, where the {@code on_cast} sound and the durability use are per-press and only the
     * dispatch is per-arrow.
     *
     * <p><b>The quiver gate and the round count are computed from reads in the SAME TICK</b>, which
     * is what makes it safe for the caller to have already capped the arrow count against the
     * magazine (R3a): nothing can spend a round between the cap and this spend, because there is no
     * suspension point between them.
     *
     * @param yawOffsets one per shot; its LENGTH is also the rounds spent. Null means a single
     *                   unrotated shot spending one round -- what every other weapon does, and what
     *                   {@link #attempt} passes.
     * @param force      the bow engine's force of the hold (the Ranger rework, T4, 2026-12-05), in (0, 1]: the
     *                   shots' damage and launch speed are the authored values x this ({@code CastExecutor.executeFan})
     */
    public static Optional<CastResult> attemptFan(Player player, String input,
                                                  double[] yawOffsets,
                                                  WeaponRegistry weapons,
                                                  WeaponService weaponService,
                                                  AdapterContext adapters,
                                                  CooldownTracker cooldowns,
                                                  FireCadence cadence,
                                                  double force) {
        return attempt(player, input, weapons, weaponService, adapters, cooldowns, cadence, yawOffsets, null, force, null);
    }

    /**
     * ONE SLINGSHOT SHOT (S4 and S5, the seat's brief, 2026-12-06): the held slingshot's {@code draw} binding, fired once
     * at full force, through every gate a bow's release passes, with the shot's numbers from the ammunition it spends.
     *
     * @param shot  the shot's speed, look, damage and crit terms ({@code SlingshotShot})
     * @param spend takes the one item, on a Success only; never run on any refusal
     */
    public static Optional<CastResult> attemptSlingshot(Player player, WeaponRegistry weapons,
                                                        WeaponService weaponService, AdapterContext adapters,
                                                        CooldownTracker cooldowns, FireCadence cadence,
                                                        io.github.butterflysmp.rpg.core.weapon.SlingshotShot shot,
                                                        Runnable spend) {
        return attempt(player, io.github.butterflysmp.rpg.core.weapon.WeaponDefinition.DRAW_TRIGGER, weapons,
                weaponService, adapters, cooldowns, cadence, new double[] {0.0}, null, CastExecutor.FULL_FORCE,
                new SlingshotPlan(shot, spend));
    }

    /**
     * What {@link #attempt} needs of a slingshot shot. A {@code record} is a small class whose fields are fixed at
     * construction and whose accessors are generated.
     */
    record SlingshotPlan(io.github.butterflysmp.rpg.core.weapon.SlingshotShot shot, Runnable spend) {

        /** The binding, flown as this shot: a projectile cast at the shot's speed and wearing its item. */
        TriggerBinding flown(TriggerBinding binding) {
            if (!(binding.ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Projectile p)) {
                return binding;   // WeaponDefinition never lets a slingshot's draw be anything else; left as authored
            }
            // S6 (2026-12-06): and carrying this shot's payload (a damage-0 ammunition's carries no targeted effect; a
            // named effect is appended).
            return new TriggerBinding(binding.input(), binding.ability().withCast(shot.cast(p))
                    .withOnHit(shot.onHit(binding.ability().onHit())));
        }
    }

    /**
     * L3 OF THE COOLDOWN-LINES BRIEF (the seat, 2026-12-12): THE ONE SEAM. Every pressed trigger's result reaches here,
     * from every input and caller, so a NAMED trigger refused on cooldown gets its cooldown line whichever path pressed
     * it ({@link WeaponCooldownNotice#onCooldown}; a nameless one, and every other result, nothing). The result is
     * returned unchanged, for the caller to react to as before. {@code held} is this press's answer from
     * {@code HeldPress.press}, taken at the input counter in {@link #attempt}: a held press starts no line.
     */
    private static Optional<CastResult> told(Player player, TriggerBinding binding, Optional<CastResult> result,
                                             CooldownTracker cooldowns, AdapterContext adapters, boolean held) {
        result.ifPresent(r -> WeaponCooldownNotice.onCooldown(player, binding, r, cooldowns, adapters.notices(), held));
        return result;
    }

    private static Optional<CastResult> attempt(Player player, String input,
                                               WeaponRegistry weapons,
                                               WeaponService weaponService,
                                               AdapterContext adapters,
                                               CooldownTracker cooldowns,
                                               FireCadence cadence,
                                               double[] yawOffsets,
                                               io.github.butterflysmp.rpg.paper.summon.SummonService summons,
                                               double force,
                                               SlingshotPlan sling) {
        Optional<WeaponDefinition> held = WeaponItems.heldWeaponId(player, adapters.keys())
                .flatMap(weapons::find);
        if (held.isEmpty()) return Optional.empty();
        WeaponDefinition weapon = held.get();

        // Only a trigger this weapon actually BINDS may be gated below. Without this an ironblade (deleted 2026-11),
        // which binds no right_click, would return present on right-click once broken and the
        // interact handler would cancel vanilla -- doors and chests would stop working with it in
        // hand. weaponService.fire answers the same question a few lines down; asking it early is
        // what keeps the broken gate from widening the set of inputs this weapon consumes.
        // THE WEAPON'S OWN TRIGGER, OR ONE AN ACTIVE ENCHANT GRANTS IT (Lapis Crystal's D1, 2026-11-23). One resolver
        // (GrantedTriggers) for this path and the tooltip; the held weapon's behaviours are read as every cast reads them.
        // F7 (2026-11-26): read ONCE, here, at the press, and handed both to the trigger's resolver and to the stamp, so a
        // cooldown tune is the one on the weapon in hand at the press that starts the cooldown (B2).
        java.util.List<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> pressBehaviours =
                new io.github.butterflysmp.rpg.paper.adapter.PaperCombatWorld(player.getWorld(), adapters)
                        .behavioursOf(player.getUniqueId());
        Optional<TriggerBinding> resolved = io.github.butterflysmp.rpg.core.weapon.GrantedTriggers.resolve(weapon, input,
                pressBehaviours);
        if (resolved.isEmpty()) return Optional.empty();
        // THE SLINGSHOT'S SHOT (S5, 2026-12-06): the binding it resolved, flown at the spent ammunition's speed and wearing
        // its item. Everything else about the binding, and every gate below, is the bow's.
        Optional<TriggerBinding> binding = sling == null ? resolved : resolved.map(sling::flown);

        // Q7's INPUT COUNTER. The click arrived and this weapon binds it -- BEFORE the broken gate,
        // the quiver gate and the cooldown, so no gate can hide it. Counting here is what makes the
        // reading possible without editing a content file: a magazine cannot limit an input either,
        // which is why BOTH of Q7's original fixture edits are struck rather than only the cooldown
        // one. See FireCadence.
        //
        // ONE CLAUSE OF THAT STRUCK RECIPE SURVIVES AND THIS LINE IS WHERE IT IS SATISFIED: the
        // reading must be taken on a CANCELLED BINDING, because that is the configuration that
        // ships. RpgListeners:485 cancels vanilla exactly when attempt returns PRESENT.
        //
        // AND THE EXCEPTION LIST IS PROVABLY COMPLETE RATHER THAN SURVEYED. After this line the
        // paths are: broken -> present, quiver refusal -> present, isVanillaDriven -> EMPTY, then
        // `return result`. And result CANNOT be empty here -- WeaponService.fire is
        // `weapon.trigger(input).map(...)` and the line above has already proven trigger(input)
        // present. So isVanillaDriven is the ONLY empty-returning path after this counter, by
        // construction; there cannot be a second.
        //
        // THAT EXCEPTION CANNOT BE REACHED BY THE WEAPON Q7 IS ABOUT, AND THE REASON IS THE CAST
        // SHAPE, NOT THE INPUT. BasicMelee.isVanillaDriven is
        // `isBasicAttack(onHit) && cast instanceof CastSpec.Melee` -- the input is NOT in the
        // predicate, so nothing stops a weapon binding right_click to a Melee cast and reaching it.
        // A RANGED weapon cannot, because its cast is Ray or Projectile and never Melee. That
        // reason stays true if someone later binds a melee ability to right_click; "it is a
        // left-click concern" would not.
        cadence.record(player.getUniqueId(), input, FireCadence.Kind.INPUT, weapon.id());
        // A HELD PRESS (update 3, the seat's R1 and R3, a SEAT PLACEHOLDER 2026-12-17, OPEN FOR BEN): recorded HERE, beside
        // the input counter and for its reason, so EVERY press this weapon binds is recorded, fired or refused by any gate
        // below. The answer reaches the cooldown line through told(): a held press starts no weapon cooldown line.
        boolean pressHeld = io.github.butterflysmp.rpg.core.hud.HeldPress.press(cooldowns, player.getUniqueId());

        // THE BROKEN GATE, for both entry points at once -- the packet swing and the interact
        // handler both arrive here. Before the snapshot and before weaponService.fire, so a broken
        // weapon spends no resource and trips no cooldown; same standing as Locked. The weapon_id
        // is already proven by the lookup above, so this asks the item's durability only.
        if (WeaponDurability.isBroken(player.getInventory().getItemInMainHand())) {
            return Optional.of(new CastResult.Broken());
        }

        // THE QUIVER GATE, at the broken gate's standing and for its reasons. Before the snapshot
        // and before weaponService.fire, so an empty or reloading weapon spends no resource and
        // trips no cooldown; and here rather than in each caller so the packet swing and the
        // interact handler cannot drift apart on what "empty" means.
        //
        // Not the double-spend race the class javadoc warns about, for the same reason durability
        // is not: an empty store stays empty for the whole of this call and a running reload stays running,
        // so there is no check-then-fire window to slip through. The cooldown is what stops two
        // shots in one tick; this only decides whether a shot may happen at all.
        //
        // LEFT-CLICK IS EXEMPT, because on a magazine left-click is the RELOAD (a bow binds none). Gating it here would make a weapon
        // whose magazine is empty unable to do the one thing that refills it -- a deadlock whose
        // only symptom is a weapon that has stopped working.
        // Q3 (2026-12-07): "uses a store at all" -- a magazine on the item, or a bow and HIS quiver; Quivers branches.
        if (weapon.usesRounds() && !input.equals("left_click")) {
            Optional<CastResult> refusal = Quivers.resolveForShot(player, weapon, adapters);
            if (refusal.isPresent()) return refusal;
        }


        // THE RETIREMENT. Vanilla's own crosshair attack now delivers the basic melee hit -- it
        // picks the victim, and RpgListeners' EntityDamageByEntityEvent rider lands the payload. So
        // this path must not ALSO fire it from the 120-degree cone, or one click is processed twice.
        //
        // Empty, not Broken: empty means "not ours on this input, leave vanilla alone", which is
        // exactly right here -- vanilla is the thing that will fire it. Placed AFTER the broken gate
        // deliberately, so a broken melee weapon still returns Broken and still explains itself on
        // an air swing, where no damage event will ever fire to explain it instead.
        //
        // Read through BasicMelee, the same predicate landVanillaMelee below uses to SELECT the
        // trigger. One predicate, two opposite senses: if they ever disagree, either the cone comes
        // back or the hit lands twice.
        if (BasicMelee.isVanillaDriven(binding.get().ability())) return Optional.empty();

        Location eye = player.getEyeLocation();
        // ViewAim, not `new Aim(origin, direction)`: the two-argument form derives the shooter's
        // right from the direction and yields ZERO at pitch +/-90, which is where a spread's ring
        // would collapse. AimWiringSignatureTest is what keeps this line on the right constructor.
        Aim aim = ViewAim.of(eye);
        // Snapshot on the player's own thread, before the region hop below. This is also where the
        // caster's attack speed is frozen -- the swing's cadence is decided from it a moment later,
        // and reading the store after the hop would be the cross-thread read this split prevents.
        // A SLINGSHOT SHOT adds its ammunition's crit chance and its score-scaled damage, for this cast only (S5).
        CombatantSnapshot unarmed = sling == null
                ? BukkitCombatant.snapshot(player, adapters.stats(), adapters.keys())
                : BukkitCombatant.snapshot(player, adapters.stats(), adapters.keys(), sling.shot().critBonus(),
                        sling.shot().attackBonus());
        // HAZE'S BONUS (the seat's H4, 2026-12-23): asked HERE, before the fire below, whose accept ends the haze. It rides the
        // snapshot every hit of this one firing is priced from, beside the percent damage enchants (core's Hazes.arm).
        io.github.butterflysmp.rpg.core.combat.Hazes.Armed armed = io.github.butterflysmp.rpg.core.combat.Hazes.arm(
                adapters.hazed(), io.github.butterflysmp.rpg.paper.haze.HazeItems.mainHand(player, adapters.keys(), weapons,
                        adapters.enchants()), unarmed);
        CombatantSnapshot caster = armed.caster();

        // A SUMMON CAST (3b, D6) is decided by the summon service BEFORE it is charged: weaponService.fire is the charge
        // (mana and cooldown), and it is called only when SummonCap allows. The engine never runs one.
        if (binding.get().ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.Summon summonCast) {
            if (summons == null) {
                adapters.warnOnce("Weapon '" + weapon.id() + "' casts a summon through a path with no summon service");
                return Optional.of(new CastResult.SummonRefused("That summon cannot be cast this way."));
            }
            int score = GearScoreItems.heldScore(player, adapters.keys(), adapters.weapons());   // D3: read at the cast
            // C2 (2026-12-08): the summoner enchants on the SAME main hand, read at the cast and fixed on the summon.
            io.github.butterflysmp.rpg.core.summon.SummonEnchants.AtCast enchants = io.github.butterflysmp.rpg.paper.summon
                    .SummonEnchantItems.atCast(player.getInventory().getItemInMainHand(), adapters.keys(), adapters.enchants());
            return told(player, binding.get(), Optional.of(summons.cast(player, weapon, summonCast, score, enchants,
                    () -> weaponService.fire(caster, binding.get(), aim, pressBehaviours))), cooldowns, adapters, pressHeld);
        }
        // THE LEFT CLICK'S ORDER (4c, D5): picked BEFORE it is charged; nothing picked is nothing at all (empty).
        if (binding.get().ability().cast() instanceof io.github.butterflysmp.rpg.core.ability.CastSpec.DirectSummon direct) {
            if (summons == null) return Optional.empty();
            return told(player, binding.get(),
                    summons.direct(player, weapon, direct, () -> weaponService.fire(caster, binding.get(), aim, pressBehaviours)),
                    cooldowns, adapters, pressHeld);
        }
        // GUNSLINGER (2026-12-24): a Ranger weapon's own shot is stamped at his rate of fire, read at this press; every other at 1.
        double shotRate = adapters.rapidFires().shotRate(player.getUniqueId(), weapon, input);
        Optional<CastResult> result = told(player, binding.get(),
                Optional.of(weaponService.fire(caster, binding.get(), aim, pressBehaviours, shotRate)), cooldowns, adapters, pressHeld);
        result.ifPresent(r -> {
            if (r instanceof CastResult.Success success) {
                // Q7's FIRE COUNTER, the other half of the pair. Reached only on a real Success --
                // every refusal has already returned -- so inputs minus fires is exactly what the
                // gates took. A single number could not say WHICH gate, which is why there are two.
                cadence.record(player.getUniqueId(), input, FireCadence.Kind.FIRE, weapon.id());
                if (armed.bonusPercent() > 0) {   // Haze's H7: only a firing that went off
                    adapters.log().info(io.github.butterflysmp.rpg.core.combat.Hazes.bonusLine(player.getName(),
                            org.bukkit.Bukkit.getCurrentTick(), weapon.id(), armed.bonusPercent()));
                }

                // THE BLINK'S K5 MOVED (the seat's B4, 2026-12-01): a trigger that fired ends a blinked state through
                // AbilityService's ONE accept path (its cast-accepted listener, bound in RpgPlugin), which a stone's cast
                // reaches too; the summon whistle is exempt by its cast TYPE (CastSpec.endsBlink), not this weapon's class.

                // SPEND THE ROUND, on the caster's own thread and only on a Success.
                //
                // HERE rather than on CastExecutor's use listener, and the reason is a measurement
                // rather than a preference: that listener fires for BASIC ATTACKS only
                // (DamagePayload.isBasicAttack), so a quiver weapon whose shot is a plain `damage`
                // effect -- which quiver_stone's (deleted 2026-11) is, exactly as volley_stone (deleted 2026-11)'s is -- would fire
                // forever without ever spending a round. Durability can ride that seam because
                // "what costs a use" is genuinely the basic-attack question; "what costs a round"
                // is not.
                //
                // Only on Success, which is what makes it exact: a refused cast (cooldown, mana,
                // empty, reloading) returns before this line, so no round is lost to a shot that
                // never happened. Still on the player's thread -- the region hop is below.
                // N ROUNDS FOR A FANNED RELEASE, ONE FOR EVERY OTHER WEAPON -- and in ONE write,
                // because each call is a read-modify-write of a live ItemStack plus an
                // updateInventory. The subtraction itself is core's; see Quivers.spendRounds.
                // Q3 (2026-12-07): "uses a store at all" -- a magazine on the item, or a bow and HIS quiver; Quivers branches.
                if (weapon.usesRounds() && !input.equals("left_click")) {
                    Quivers.spendRounds(player, weapon, adapters,
                            yawOffsets == null ? 1 : yawOffsets.length);
                }
                // THE SLINGSHOT'S AMMUNITION, spent here for the round's reason: only on a Success, on his own thread,
                // before the region hop. Exactly one item, from the slot the pick named (S4).
                if (sling != null) sling.spend().run();
                // A dash steers by WASD, not by the look-aim built above. Resolve it HERE,
                // still on the player's thread, before the region hop -- getCurrentInput() is
                // player state and illegal past the hop. Every other cast passes through.
                CastResult.Success toRun = DashAim.resolve(player, success);
                // DURABILITY WEAR rides the executor's use listener. Nothing is decided here on
                // purpose: whether this cast charges at all, and whether a melee swing connected,
                // are both CastExecutor's to answer -- see the gate in its execute(). Passing the
                // charge unconditionally is what keeps this wiring from being a second place the
                // basic-attack rule could drift.
                //
                // Safe to touch the player's inventory from inside the hop: the region is the one
                // owning `eye`, which is the player's own, and the listener only ever runs
                // synchronously within execute(). Both halves of that are load-bearing.
                //
                // THE PRESS'S TICK, STAMPED HERE, BEFORE THE HOP (PLAN-enchant-columns.md section 19, READ from the pinned
                // jar): onRegion is the global scheduler's runDelayed(1), so the cast below runs on the NEXT tick. Carried
                // as a value to the volley's trace only; nothing decides on it.
                long pressTick = org.bukkit.Bukkit.getCurrentTick();
                adapters.scheduler().onRegion(eye, () -> {
                    CastExecutor executor = new CastExecutor(
                            new PaperCombatWorld(player.getWorld(), adapters),
                            () -> WeaponDurability.applyWearOnUse(player, adapters.keys(), cooldowns));
                    // ONE CAST ALONG N DIRECTIONS, not N casts. executeFan commits the on_cast
                    // effects and the durability use ONCE and dispatches per offset -- five
                    // execute() calls would bill the bow five times and play the release sound five
                    // times, and no test outside CastExecutorFanTest would have noticed.
                    if (yawOffsets == null) executor.execute(toRun, pressTick);
                    else executor.executeFan(toRun, yawOffsets, pressTick, force);
                });
            }
        });
        return result;
    }

    /**
     * Land the basic melee hit on the victim VANILLA chose, for the EntityDamageByEntityEvent rider.
     *
     * <p>The counterpart to the retirement in {@link #attempt}: that path refuses a vanilla-driven
     * melee trigger, this one delivers it. Both ask {@link BasicMelee} through
     * {@link WeaponDefinition#vanillaMeleeTrigger()}, so a weapon cannot be skipped by one and
     * unresolved by the other -- which would be a weapon that simply never hits anything.
     *
     * <p>Weapon resolution stays in this class rather than moving into the listener, so there is
     * still exactly one place that turns a held item into a fired trigger.
     *
     * <p>DURABILITY rides the executor's use listener, exactly as {@link #attempt} passes it: whether
     * this cast charges a use at all remains CastExecutor's question, not the wiring's. Wear now
     * lands on a CONNECTING vanilla hit, which is strictly more vanilla than the cone was -- vanilla
     * charges a sword when it hits something, never on a swing through air.
     *
     * <p>No broken-weapon gate here: the rider cancels the vanilla event outright for a broken
     * weapon and returns before reaching this, so a broken weapon deals nothing and wears nothing.
     * The gate lives there because cancelling is what also suppresses the flash and the i-frames.
     *
     * <p>THREADING: runs on the thread owning the attacker, which is where the damage event fires.
     * The victim is within vanilla's ~3-block reach, so it is in the same region -- the same standing
     * onMobMeleeAttack already relies on when it snapshots across the pair.
     *
     * <p>RETURNS what it actually DEALT, for the sweep rider to take a fraction of. Observed through
     * {@code EffectApplier}'s damage seam rather than recomputed here, which is the whole reason the
     * seam exists: a second site would have to re-derive the enchant multiplier, the class bonus, the
     * charge and the arm's liveness gate, and would drift the day any of them moved. Empty means
     * NOTHING WAS DEALT -- no weapon, no melee trigger, an unarmed caster, a target already dead --
     * and the sweep rider fails closed on it, so a swing that dealt nothing sweeps nothing.
     *
     * <p>FIRST-WINS on a payload carrying more than one damage effect, the same rule
     * {@code DamagePayload.of} already applies so that two systems cannot disagree about one weapon.
     * No shipped melee payload has more than one; this is the rule written down for the one that does.
     */
    /**
     * What one melee hit landed: the amount dealt and the element it wore.
     *
     * <p><b>ONE VALUE, so the two cannot be sourced separately.</b> The sink below could as easily
     * have kept a double and a String in two slots, and nothing in the type system would object --
     * but then a payload reporting twice could leave the first amount beside the second element.
     * Capturing the pair makes that arrangement unwritable rather than merely unwritten.
     */
    public record Landed(double amount, String element) {}

    /**
     * WITH VANILLA'S CRITICAL VERDICT AND HIS STRENGTH (the seat's JA2 and JA3, 2026-12-08).
     *
     * <p>{@code critical} is {@code EntityDamageByEntityEvent.isCritical()}, vanilla's own judgement of this swing (READ,
     * {@code docs/accounts/strength-reads.md}). When {@link JumpAttack#decide} casts, the held weapon's
     * {@code jump_attack} on_hit lands IN PLACE OF the left click's: one hit, one payload, the cost spent once. Otherwise
     * the left click's payload lands exactly as before and nothing is spent. Every other step below is unchanged, on
     * either payload (the drumming beat, the snapshot and its crit roll, durability, the sweep stash).
     */
    public static Optional<Landed> landVanillaMelee(Player attacker, LivingEntity victim,
                                        double charge, boolean critical, StrengthStamps strength,
                                        WeaponRegistry weapons, AdapterContext adapters, CooldownTracker cooldowns,
                                        Runnable oursCharged) {
        double chargeScale = io.github.butterflysmp.rpg.core.combat.AttackCharge.scale(charge);
        boolean charged = charge >= io.github.butterflysmp.rpg.core.combat.AttackCharge.FULL_CHARGE;
        return land(attacker, victim, chargeScale, charged, critical, strength, weapons, adapters, cooldowns, oursCharged);
    }

    /**
     * A SPEAR'S CHARGE LANDING (the seat's C4 and C5, 2026-12-14): the SAME seam as a jab and a sword's swing, with the
     * full-bar hit times {@code factor} (core's {@code SpearCharge.price}) in place of the bar's scale. The attack bar is
     * ignored, as vanilla ignores it for a charge, so the hit counts as a full one. OUR CRIT APPLIES (the seat's RULING 1):
     * the snapshot below rolls it exactly as for a sword. Vanilla's own crit never fires on a stab (READ), so
     * {@code critical} is false and a charge never casts a jump attack. It wears the spear as any landed melee hit does.
     */
    public static Optional<Landed> landSpearCharge(Player attacker, LivingEntity victim, double factor,
                                                   StrengthStamps strength, WeaponRegistry weapons,
                                                   AdapterContext adapters, CooldownTracker cooldowns,
                                                   Runnable oursCharged) {
        return land(attacker, victim, factor, true, false, strength, weapons, adapters, cooldowns, oursCharged);
    }

    /** The one landing both entries share: {@code chargeScale} multiplies the full-bar hit; {@code charged} is a full bar. */
    private static Optional<Landed> land(Player attacker, LivingEntity victim, double chargeScale, boolean charged,
                                         boolean critical, StrengthStamps strength,
                                         WeaponRegistry weapons, AdapterContext adapters, CooldownTracker cooldowns,
                                         Runnable oursCharged) {
        Optional<String> heldId = WeaponItems.heldWeaponId(attacker, adapters.keys());
        Optional<WeaponDefinition> held = heldId.flatMap(weapons::find);
        Optional<AbilityDefinition> trigger = held.flatMap(WeaponDefinition::vanillaMeleeTrigger);
        if (trigger.isEmpty()) return Optional.empty();
        // JA3: decided BEFORE the snapshot and the landing, so the hit lands one payload. The lines are written always
        // (JA6), the stamp's line alone is under the trace switch. Short of Strength he is told nothing.
        if (strength != null) {
            JumpAttack.Outcome outcome = JumpAttack.decide(critical, held.get().trigger(WeaponDefinition.JUMP_ATTACK),
                    strength.purse(attacker.getUniqueId()));
            long tick = org.bukkit.Bukkit.getCurrentTick();
            switch (outcome) {
                case JumpAttack.Outcome.Cast cast -> {
                    trigger = Optional.of(cast.trigger());
                    adapters.log().info(JumpAttack.castLine(attacker.getName(), heldId.get(), cast,
                            victim.getUniqueId().toString(), tick));
                }
                case JumpAttack.Outcome.Refused refused ->
                        adapters.log().info(JumpAttack.refusedLine(attacker.getName(), heldId.get(), refused, tick));
                case JumpAttack.Outcome.Plain plain -> { }
            }
        }
        // DRUMMING BEAT (the Bone Club's M4 to M8, 2026-11-26): decided HERE, before the snapshot, because the snapshot is
        // the one place a melee hit's crit is rolled (M6). "Full charge" is the charge term's own reading: the
        // pre-attack getAttackCooldown(), which clamps at 1.0, equal to AttackCharge.FULL_CHARGE (exactly 1.0). Only a hit
        // on a MOB (B4's MobHostility.countsAsAMobHit) is asked; any other victim neither counts nor resets. A hit with a
        // weapon no Drumming Beat names means the club has left his hand: the streak is forgotten (M5c).
        java.util.UUID id = attacker.getUniqueId();
        var drums = adapters.behaviourHits().drums();
        boolean club = DrummingBeatHits.drums(heldId.get(), adapters.enchants());
        if (!club) drums.forget(id);
        boolean onMob = io.github.butterflysmp.rpg.core.mob.MobHostility.countsAsAMobHit(
                io.github.butterflysmp.rpg.paper.adapter.CombatSides.of(victim, adapters.keys()));
        Optional<io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour> beat = club && onMob
                ? DrummingBeatHits.active(attacker, heldId.get(), adapters) : Optional.empty();
        var beatBehaviour = beat.map(b -> (io.github.butterflysmp.rpg.core.enchant.EnchantBehaviour.DrummingBeat) b.behaviour())
                .orElse(null);
        int level = beat.map(io.github.butterflysmp.rpg.core.enchant.ActiveBehaviour::level).orElse(0);
        io.github.butterflysmp.rpg.core.enchant.DrumBeats.Decision drum = club && onMob
                ? io.github.butterflysmp.rpg.core.enchant.DrumBeats.decide(drums.of(id), org.bukkit.Bukkit.getCurrentTick(),
                        charged, beatBehaviour, level)
                : null;
        double critBonus = drum == null ? 0.0 : drum.bonus();

        CombatantSnapshot caster = BukkitCombatant.snapshot(attacker, adapters.stats(), adapters.keys(), critBonus);
        Combatant target = BukkitCombatant.of(victim, adapters);

        // A one-slot sink rather than a running total: FIRST-WINS, per the javadoc above. It holds
        // the PAIR, not an amount and an element in two slots, so no ordering of reports can put one
        // hit's number beside another hit's element. The array is the plain Java idiom for writing to a
        // local from a lambda; it is written and read on this one thread, synchronously, within the
        // landBasicMelee call below.
        Landed[] landed = {null};
        new CastExecutor(new PaperCombatWorld(victim.getWorld(), adapters),
                () -> {
                    WeaponDurability.applyWearOnUse(attacker, adapters.keys(), cooldowns);
                    oursCharged.run();   // H1: the hit is charged, so vanilla's after-hit point for it is cancelled (HitWear)
                },
                (amount, element) -> { if (landed[0] == null) landed[0] = new Landed(amount, element); })
                .landBasicMelee(trigger.get(), caster, target, chargeScale);
        // The streak moves only on a hit that LANDED (M4); a swing that dealt nothing neither counts nor resets.
        if (drum != null && landed[0] != null) {
            drums.put(id, drum.after());
            DrummingBeatHits.feedback(attacker, drum, beatBehaviour, adapters);
            // M8: the line, while trace is on. The chance is the resolved stat plus the bonus, unclamped: the same two
            // reads the snapshot summed, on this thread, in this tick.
            if (adapters.mobTrace().getAsBoolean()) {
                double step = beatBehaviour == null ? 0.0 : beatBehaviour.stepPercentFor(level);
                adapters.log().info(io.github.butterflysmp.rpg.core.enchant.DrumBeats.line(drum, step,
                        adapters.stats().critChanceValue(id) + critBonus, charged));
            }
        }
        return Optional.ofNullable(landed[0]);
    }

    private static Vec3 toVec3(Location location) {
        return new Vec3(location.getX(), location.getY(), location.getZ());
    }

    private static Vec3 toVec3(org.bukkit.util.Vector vector) {
        return new Vec3(vector.getX(), vector.getY(), vector.getZ());
    }
}
