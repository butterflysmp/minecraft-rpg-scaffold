package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.ability.RapidFire;
import io.github.butterflysmp.rpg.core.combat.CooldownTracker;
import io.github.butterflysmp.rpg.core.combat.DrawCharge;
import io.github.butterflysmp.rpg.core.combat.DrawFan;
import io.github.butterflysmp.rpg.core.combat.DrawRelease;
import io.github.butterflysmp.rpg.core.combat.FireCadence;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponRegistry;
import io.github.butterflysmp.rpg.core.weapon.WeaponService;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * THE DRAGON'S PLUME'S DRAW: the vanilla bow is an INPUT DEVICE, and this reads it.
 *
 * <p><b>SINCE 2026-12-05 THIS IS EVERY BOW'S DRAW: THE BOW ENGINE</b> (the Ranger rework, T4; the seat's F2 (b): "the
 * Plume's path made general"). Every {@code ranger_type: bow} weapon binds {@code draw}, so {@link #drawManaged} takes
 * them all; a release fires the bow's draw binding at {@code BowForce.force} of the hold over the bow's own
 * {@code draw_ticks}, and only a {@code charge_fan} bow (the Plume) ticks and fans. The class keeps its name to keep
 * the diff readable; the history below is the Plume's, and true of every bow where it speaks of the lever.
 *
 * <p>The input layer, and since slice H2b <b>the release as well</b>. Every DECISION in here lives
 * in {@code core} -- {@link DrawCharge} for the charge, {@link DrawRelease} for what a release
 * fires, {@link DrawFan} for where the arrows point -- so a test reaches all of it without a server.
 * This class reads a live player, schedules, makes a noise, and hands a decision to
 * {@link WeaponFire}.
 *
 * <h2>THE RELEASE ROUTE, AND THE ONE THAT WAS TRIED FIRST AND CANNOT WORK</h2>
 *
 * <p><b>The first route considered was {@code EntityShootBowEvent}: cancel the shot, keep the
 * arrow.</b> It cannot work, and the reason is an ORDERING that is invisible unless stated. Read off
 * the pinned jar:
 *
 * <pre>
 * BowItem.releaseUsing
 *    71:  draw(...)     &lt;- the arrow is CONSUMED in here, via useAmmo
 *   133:  shoot(...)    &lt;- and EntityShootBowEvent is constructed and fired inside THIS
 * </pre>
 *
 * <p><b>The arrow is gone before the event object exists.</b> Cancelling calls {@code remove()} on
 * the projectile and nothing else: it suppresses the SHOT, never the SPEND. Nor can the flag help --
 * {@code shouldConsumeItem()} is read <b>0</b> times in {@code BowItem}, <b>0</b> in
 * {@code ProjectileWeaponItem} and <b>0</b> in {@code CraftEventFactory}, against <b>2</b> in
 * {@code CrossbowItem}, which is what a working consume-flag path looks like.
 *
 * <p><b>So R5 -- one arrow in the off-hand, forever -- would have died on the first shot.</b> (R5 itself is gone: since
 * 2026-12-23 no arrow of his own is asked for, and the one vanilla would eat is the Nexus slot's.) It does
 * not, because of what sits one layer up:
 *
 * <pre>
 * LivingEntity.releaseUsingItem
 *    67:  PlayerStopUsingItemEvent.callEvent()
 *    70:  pop                     &lt;- the return is DISCARDED; the event is not cancellable
 *    72:  getfield useItem        &lt;- RE-READ FROM THE FIELD, after our handler has run
 *    84:  ItemStack.releaseUsing(...)   &lt;- which would be BowItem.releaseUsing, and therefore draw()
 * </pre>
 *
 * <p><b>That re-read is the lever.</b> {@link Player#clearActiveItem()} inside the handler is
 * {@code LivingEntity.stopUsingItem()}, which sets {@code useItem = ItemStack.EMPTY}. The re-read at
 * 72 then yields EMPTY, {@code ItemStack.releaseUsing} calls {@code Items.AIR.releaseUsing}, and
 * {@code Item.releaseUsing} is {@code iconst_0; ireturn} -- <b>a pure no-op, which {@code AirItem}
 * does not override.</b> No {@code draw()}, no {@code useAmmo}, no vanilla arrow, no consumption.
 *
 * <p><b>NOT MEASURED, AND IT IS THIS SLICE'S BOOT THAT ANSWERS IT:</b> that
 * {@code clearActiveItem()} called from inside that handler behaves live as the bytecode reads. The
 * handler runs on the main thread inside the same call, so it <i>should</i> -- and <b>"should" is
 * what the boot is for.</b>
 *
 * <h2>IT WRITES A PLATFORM FIELD THREE FILES ALREADY READ</h2>
 *
 * <p>Held-use state is read today by {@code RpgListeners}, {@code ShieldBlock} and
 * {@code ShieldItems.shieldHand}, which calls {@code getActiveItemHand()} -- <b>the same state
 * {@code clearActiveItem()} empties. This is the first thing in the project to WRITE it.</b>
 *
 * <p><b>They cannot overlap, and the reason is that the field is SINGULAR.</b> A player has one
 * active item. If the Plume is being drawn, no shield is raised in that state, and the clear below
 * runs only when the RELEASED item is one of our bows -- so {@code shieldHand} can never observe a
 * clear this class caused. The same sentence is recorded at {@code ShieldItems.shieldHand}, so
 * whoever next touches either side meets it.
 *
 * <p><b>That claim is about the platform's state machine, and this is the layer that has already
 * been wrong once in this project:</b> {@code ShieldBlock} records {@code isBlocking()} as
 * DIRECTION-BLIND, boot-witnessed at 107 and 160 degrees off the victim's facing -- a predicate that
 * did not mean what its name said, found at a boot rather than in a file. So the negative boot row
 * exists: eat, block, fire an ordinary bow, and confirm H1 broke none of them.
 *
 * <h2>THE GATE IS ON THE ITEM, NOT ON THE EVENT</h2>
 *
 * <p>{@code PlayerStopUsingItemEvent} fires for <b>every</b> item release -- eating, drinking,
 * shields, crossbows, tridents, spyglasses. An ungated {@code clearActiveItem()} there would break
 * all of them, silently, on a server where nobody is testing the Plume. Same shape as
 * {@code RpgListeners}'s main-hand check on the interact event, and for the same reason: a general
 * event firing for a case nobody pictured.
 *
 * <h2>H1 FIRED NOTHING, AND THAT WAS THE POINT OF THE SPLIT RATHER THAN AN UNFINISHED EDGE</h2>
 *
 * <p>A bow that ticks and does not shoot. <b>Every high-risk unknown in this weapon was in this
 * layer</b> -- does {@code getActiveItemUsedTime} behave live as the jar reads, does the release
 * event arrive when expected, does an arrow the player carries satisfy the draw gate in play (it was
 * his own, in the off-hand, then; it is the Nexus slot's now), does the clear leave the arrow alone.
 *
 * <p><b>All four were answered by a bow that only ticks</b>, and H-3 answered the hardest of them.
 * Layering firing, homing, damage and round-spending on top first would have made the boot a
 * debugging session with four candidate causes for every symptom.
 *
 * <p><b>H2 ADDED THE SHOTS ON TOP OF THAT ANSWER.</b> {@link #onRelease} now asks
 * {@link DrawRelease#decide} and fires: R4'''s tap on one of three tap inputs (gone 2026-12-05), the charged step on
 * {@link #CHARGED_INPUT}, fanned by {@link DrawFan} and dispatched through
 * {@code WeaponFire.attemptFan} -- one press, one input, one cooldown, N rounds.
 *
 * <h2>AND R10's FLOOR IS NOT INHERITED FROM THE PLATFORM -- THIS CLASS IS WHY</h2>
 *
 * <p><b>That sentence used to end <i>"vanilla's own floor, taken from the platform rather than
 * reimplemented"</i>, and it was FALSIFIED BY THE LINE BELOW.</b>
 *
 * <p>The floor is the power gate inside {@code BowItem.releaseUsing}: no shot when
 * {@code getPowerForTime(heldTicks) < 0.1}, measured at {@code t=3 -> 0.1075} in
 * {@code PLAN-dragons-plume.md} §3.1. <b>{@link #onRelease}'s {@code clearActiveItem()} makes the
 * re-read at offset 72 yield EMPTY, so {@code BowItem.releaseUsing} never runs and the gate inside
 * it never executes.</b> H-3 measured exactly that on a server -- arrow YES, log YES.
 *
 * <p>So R10 was ruled <i>keep vanilla's behaviour</i> on an assumption this class then broke, and
 * the floor is now a DERIVED CONSTANT that can drift from vanilla silently:
 * {@link io.github.butterflysmp.rpg.core.combat.DrawRelease#MIN_RELEASE_TICKS}, with the measurement
 * beside it and a core row pinning it against a transcription of vanilla's own curve.
 *
 * <p><b>A comment asserting the platform supplies something it no longer supplies is worse than no
 * comment -- it is the reason nobody would look.</b>
 */
public final class PlumeDraw {

    /**
     * THE CHARGE TICK'S SOUND -- RULED, AFTER A LISTEN, WHICH IS THE ONLY INSTRUMENT THERE IS.
     *
     * <p><b>{@code block.note_block.hat}, ruled 2026-09-14: Ben heard it and it suits the weapon.</b>
     * It is the third key this tick has worn. It shipped as {@code block.note_block.pling} on the
     * reasoning that a clean pitched tone is the right shape for a ratio ladder -- withdrawn on a
     * listen, <i>"the piano doesn't suit it, try snare or kick"</i> -- and then as
     * {@code block.note_block.basedrum}, the kick, which this replaces.
     *
     * <h2>THE RULING IS ON FEEL, AND IT DOES NOT DISCHARGE R13</h2>
     *
     * <p>R13's property is that a player can tell <b>HOW CHARGED THEY ARE</b> -- knowing your
     * POSITION on the ladder, nameable by ear, having possibly started listening late. <b>A feel
     * judgement does not establish that</b>, and no position trial has been run on any candidate:
     * {@code GATE-plume-draw.md}'s <b>H-1b is still OPEN</b>, and what it now owes is the position
     * reading <b>on this key</b>.
     *
     * <p><b>Do not read the ruling as the row.</b> A verdict standing in for a measurement is a
     * failure that gate page has already recorded three times.
     *
     * <h2>THE ARGUMENT THAT CHOSE THE KICK IS WITHDRAWN, NOT RETARGETED AT THE HAT</h2>
     *
     * <p>The kick was argued for: <i>a snare's sharper transient is easier to COUNT, a kick carries
     * the rise more legibly and so tells you WHICH STEP you are on.</i> That argument selected a
     * different key from the one now ruled, so <b>it is withdrawn rather than rewritten to land on
     * the hat.</b> Ben's stated reason is that it suits the weapon; manufacturing a mechanism for a
     * feel judgement would be putting an argument in his mouth, and a rationale nobody gave reads a
     * month later exactly like one somebody did.
     *
     * <p><b>ONE RECORDED PROPERTY OF THIS KEY PREDATES THE RULING, AND IT IS NOT THE REASON FOR
     * IT.</b> The deleted {@code /rpg drawsound} candidate list described the hat as <i>the
     * note-block family's own click, and the only candidate designed to be pitched across the full
     * range</i> -- written while the list was being assembled, before any listen. It is kept because
     * it is a fact about the sound and it bears on the fifth step (see {@link DrawCharge}'s ceiling
     * note). <b>It is not evidence for the ruling, and it did not produce it.</b>
     *
     * <p>The precedent for choosing a note-block sound and proving it by ear is
     * {@code BrokenNotice}'s {@code block.note_block.bass}.
     *
     * <h2>A CONSTANT AGAIN, AND THE INSTRUMENT IS GONE</h2>
     *
     * <p>This was a mutable instance field for exactly as long as the sweep needed one.
     * {@code /rpg drawsound} was born with a written deletion trigger -- <i>the charge tick's sound
     * is ruled</i> -- naming the same commit as the ruling, in three places. <b>It was honoured as
     * written: the field, its two accessors and the subcommand all went with this line.</b>
     *
     * <p><b>The cost is real and is recorded rather than glossed:</b> re-auditioning a key now costs
     * an edit, a rebuild, a redeploy and a boot again, which is exactly the cost the command existed
     * to remove. <b>If the sound reopens, re-adding it is a small slice.</b> An instrument that
     * outlives its trigger is the thing this project keeps finding.
     */
    public static final String TICK_SOUND = "block.note_block.hat";

    private static final float TICK_VOLUME = 0.7f;

    /** The material whose vanilla draw this reads. Content authors it as {@code material: bow}. */
    private static final String DRAW_MATERIAL = "bow";

    private final WeaponRegistry weapons;
    private final AdapterContext adapters;

    /**
     * WHAT THE RELEASE NEEDS TO ACTUALLY FIRE, and every one of them is {@code WeaponFire}'s
     * parameter rather than this class's business.
     *
     * <p>They are threaded through rather than reached for, because {@code WeaponFire} is the one
     * place that turns a held item into a fired trigger and its gates -- broken, quiver, cooldown,
     * mana -- must not be duplicated here. <b>This class decides WHICH input and HOW MANY arrows;
     * it decides nothing about whether the shot is allowed.</b>
     */
    private final WeaponService weaponService;
    private final CooldownTracker cooldowns;
    private final FireCadence cadence;

    /**
     * Which STEP each drawing player has been TOLD they are on.
     *
     * <p>Not the step itself: the step is a pure function of the time held and the live magazine,
     * recomputed every tick, which is what makes R3's cap apply <b>as it climbs</b> rather than once
     * at the end. (Nothing raises the cap mid-draw: a bow has no reload, and his quiver does not refill
     * while he draws, 2026-12-23.)
     * This map remembers only what has already been ANNOUNCED, so a sound plays once per step
     * gained rather than once per tick.
     *
     * <p><b>STEPS, NOT ARROWS, SINCE R1's AMENDMENT -- and while a step was one arrow this map held
     * both at once without anyone choosing.</b> Under 1/3/5 they are different numbers and only one
     * of them is what the ladder is indexed by: three sounds, at
     * {@link DrawCharge#pitchFor(int) pitchFor(1..3)}. Holding arrows here and converting at the
     * sound would have played five ticks on a three-rung ladder.
     *
     * <p>An INSTANCE field on a listener-owned object, never a static: player state in a static map
     * is the singleton this project refuses.
     */
    private final Map<UUID, Told> announced = new ConcurrentHashMap<>();

    /** The step last sounded, and the rate of fire it was counted at (Gunslinger, 2026-12-24: 1.5 while it is on, else 1). */
    private record Told(int step, double rate) {
        static final Told NOTHING = new Told(0, RapidFire.NORMAL);
    }

    public PlumeDraw(WeaponRegistry weapons, AdapterContext adapters, WeaponService weaponService,
                     CooldownTracker cooldowns, FireCadence cadence) {
        this.weapons = weapons;
        this.adapters = adapters;
        this.weaponService = weaponService;
        this.cooldowns = cooldowns;
        this.cadence = cadence;
    }

    /**
     * A weapon of OURS whose vanilla draw we read: bow material, and it binds no {@code right_click}.
     *
     * <p><b>The second half is what makes the gate exact rather than approximate.</b> A bow-material
     * weapon that BINDS right-click has its vanilla interaction cancelled by {@code RpgListeners}
     * before {@code BowItem.use} ever runs -- {@code hunters_bow} (deleted 2026-11) is exactly that -- so its draw
     * never starts and this class has nothing to read. Including such a weapon in the gate would be
     * harmless but untrue; excluding it says what the gate MEANS.
     *
     * <p><b>NO SHIPPED CONTENT REACHES THIS TODAY.</b> The only bow in the project is
     * {@code hunters_bow} (deleted 2026-11), which binds {@code right_click}. The first weapon that matches is the
     * Dragon's Plume, whose file is the content chat's seat -- so H1's boot rows are written and
     * NOT RUN, exactly as {@code GATE-locust.md} row 1 was.
     */
    private Optional<WeaponDefinition> drawWeapon(ItemStack item) {
        return WeaponItems.weaponId(item, adapters.keys())
                .flatMap(weapons::find)
                .filter(PlumeDraw::drawManaged);
    }

    /**
     * IS THIS A WEAPON WHOSE DRAW WE MANAGE? A bow that binds the {@code draw} trigger (the seat's ruling 11, exemption
     * 3, 2026-11-22). It read "a bow that binds no right_click" until then, which would have captured the vanilla-driven
     * Bow (it binds no right_click either) and cleared its draw. Keyed on the weapon's OWN draw trigger, so a bow that
     * vanilla draws is never taken over.
     */
    public static boolean drawManaged(WeaponDefinition weapon) {
        return DRAW_MATERIAL.equalsIgnoreCase(weapon.material()) && weapon.trigger(CHARGED_INPUT).isPresent();
    }

    /**
     * The player right-clicked with a draw weapon. Start watching, one tick later.
     *
     * <p><b>One tick later, and that is not a rounding.</b> {@code PlayerInteractEvent} fires BEFORE
     * {@code ServerPlayerGameMode.useItem} -- measured, offsets 252/385 against 512 -- so at this
     * moment {@code hasActiveItem()} is still false and the draw has not begun. The first tick that
     * can see it is the next one.
     */
    public void onDrawStarted(Player player) {
        if (drawWeapon(player.getInventory().getItemInMainHand()).isEmpty()) return;
        announced.remove(player.getUniqueId());
        adapters.scheduler().onEntityLater(player, () -> tick(player, 0), 1);
    }

    /**
     * One tick of a draw: recompute, announce what is new, and reschedule.
     *
     * <p>Stops -- and forgets the player -- the moment the draw is over, which is any of: gone
     * offline, no longer using an item, or no longer holding a draw weapon. There is no separate
     * "cancel" path, because every way a draw can end is one of those three.
     *
     * <h2>{@code ticksWatched} SEPARATES "NEVER STARTED" FROM "JUST ENDED", AND THEY LOOK IDENTICAL</h2>
     *
     * <p><b>{@code hasActiveItem()} is false for both</b>, and they want opposite treatment: a draw
     * that ENDED is the ordinary way every release finishes and must be silent, while a draw that
     * NEVER STARTED was refused by vanilla for want of an arrow, and the refusal is completely
     * silent because {@code BowItem.use} returned FAIL and no event was ever raised. <b>The arrow
     * vanilla looks for is the Nexus slot's</b>, which shows his quiver's count as arrows and the
     * star at 0 ({@code NexusMirror}), so a player needs none of his own (Ben, 2026-12-23: "Bows do
     * not need arrows in the inventory.") and a bow that does not draw means his quiver is empty.
     *
     * <p><b>The first scheduled tick is the whole discriminator.</b> {@link #onDrawStarted} runs on
     * the interact, one tick BEFORE the draw can possibly be visible; so if the very next tick still
     * sees no active item, the draw did not begin. Any later tick seeing the same thing is watching
     * a draw end.
     *
     * <p><b>WHY THIS COUNT IS NOT IN {@code core}, said rather than left</b> -- the standing rule is
     * that decisions live in {@code core}, and this one does not. {@code ticksWatched} is a property
     * of THIS SCHEDULING LOOP: core has no notion of "the first tick after an interact", and a
     * predicate over a number only paper can produce would be a core function with a paper-shaped
     * hole in it. <b>What IS in core is the decision the release makes</b> -- {@code DrawRelease},
     * whose {@code Reason} carries {@code NO_ROUNDS} precisely so this class does not decide it.
     *
     * @param ticksWatched how many ticks this watch has already run. ZERO on the first, which is the
     *                     only tick at which an absent draw means a refused one rather than a finished one.
     */
    private void tick(Player player, int ticksWatched) {   // see also refusedForWantOfARound, its one spoken refusal
        UUID id = player.getUniqueId();
        if (!player.isOnline() || !player.hasActiveItem()) {
            announced.remove(id);
            // B7a, AND ONLY ON THE FIRST TICK: he right-clicked a bow and it did not draw. If his quiver is empty, that is why,
            // and he is told. If it holds an arrow he is told NOTHING (refusedForWantOfARound is the decision).
            //
            // Gated on isOnline too -- a player who logged out between the interact and this tick
            // has not been refused anything, and sendMessage to an offline player is a write to
            // nobody that still stamps the throttle.
            if (player.isOnline() && refusedForWantOfARound(ticksWatched, Quivers.playerQuiver(player, adapters)
                    .map(q -> java.util.OptionalInt.of(q.count())).orElse(java.util.OptionalInt.empty()))) {
                PlumeNotice.noDraw(player, cooldowns, adapters.notices());
            }
            return;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        Optional<WeaponDefinition> weapon = drawWeapon(held);
        if (weapon.isEmpty()) {
            announced.remove(id);
            return;
        }

        // THE CHARGE TICKS ARE THE PLUME'S ALONE (the seat's F5, 2026-12-05): a bow that authors no charge_fan has no
        // steps to announce, so it is watched (for the first tick's refusal) and stays silent.
        if (!weapon.get().chargeFan()) {
            adapters.scheduler().onEntityLater(player, () -> tick(player, ticksWatched + 1), 1);
            return;
        }

        // cap() reads for itself, so `held` is deliberately not passed -- see cap()'s own note.
        // GUNSLINGER (2026-12-24): counted at his rate NOW, as a release on this tick would be. If it ends mid-draw the step falls
        // back with it, and is sounded again when the draw earns it again.
        double rate = adapters.rapidFires().rate(id);
        int ready = DrawCharge.affordableStep(
                DrawCharge.stepsFor(RapidFire.counted(player.getActiveItemUsedTime(), rate), weapon.get().drawTicks()),
                cap(weapon.get(), player));

        int alreadyTold = announced.getOrDefault(id, Told.NOTHING).step();
        // ONE SOUND PER STEP GAINED, not per tick, and the loop covers a tick that crosses two
        // thresholds at once -- which a lagging server can produce.
        for (int n = alreadyTold + 1; n <= ready; n++) {
            player.playSound(player.getLocation(), TICK_SOUND, TICK_VOLUME, DrawCharge.pitchFor(n));
        }
        announced.put(id, new Told(ready, rate));

        adapters.scheduler().onEntityLater(player, () -> tick(player, ticksWatched + 1), 1);
    }

    /**
     * B7a (the seat's R4, 2026-12-23): DOES A DRAW THAT IS NOT RUNNING OWE HIM "Your quiver is empty."? Only when it never
     * STARTED (the watch's first tick) and his quiver is at 0. With an arrow in it: silence. Not yet seeded (empty): silence,
     * since nothing is known. Plain values, so it is a unit row.
     */
    static boolean refusedForWantOfARound(int ticksWatched, java.util.OptionalInt count) {
        return ticksWatched == 0 && count.isPresent() && count.getAsInt() == 0;
    }

    /**
     * R3'S CAP, READ LIVE: A BOW'S IS HIS QUIVER'S COUNT, which since 2026-12-23 has no reload in it to settle (Ben: "Bows
     * no longer reload."). Everything below about settling is a magazine's, and the record of the bug it fixed. Slice G built
     * {@code roundsRemaining()}; this is its first caller.
     *
     * <p>A weapon with no quiver is capped only by {@link DrawCharge#MAX_ARROWS} -- there is no
     * magazine to run out, so nothing is being promised that cannot be paid.
     *
     * <h2>*** IT SETTLES A MATURED RELOAD BEFORE IT READS, AND THE MISSING CALL WAS A SHIPPED BUG ***</h2>
     *
     * <p><b>Reported by Ben on #147's boot:</b> <i>"Arrows are taken, the sweep appears. When it
     * finishes the quiver still says 0, the bow won't fire, until left-click, then it fires without a
     * second reload."</i>
     *
     * <p>The reload is settled LAZILY -- {@code Quivers}' whole design -- and the rounds sit in
     * {@code quiver_reload_pending} until something reaches {@code finishReload}. This method read
     * {@code Quivers.stateOf(...).roundsRemaining()}, which reports the LOADED count and nothing else,
     * so a matured reload read as <b>0</b>. {@code DrawRelease.decide} then returned
     * {@code Nothing(NO_ROUNDS)}, {@link PlumeNotice#noRounds} said the quiver was empty, and
     * <b>{@code WeaponFire.attemptFan} was never reached -- so nothing settled the reload either.</b>
     *
     * <p><b>THE REFUSAL WAS THE THING THAT KEPT IT BROKEN.</b> The lazy design's promise is <i>"the
     * next read settles it"</i>, and that promise is void for a reader whose answer is "no". The
     * weapon stayed dead until a left-click reached {@code Quivers.beginReload}'s own
     * {@code RELOAD_MATURED} arm -- which is exactly why it presented as firing after a left-click
     * with no second reload.
     *
     * <p>On master since {@code e9e657a} (#78, slice H1): #147 did not introduce it, and the
     * "sometimes" in the report is whether a shot happened to settle the reload first.
     *
     * <h2>AND THE STALE STACK IS NOW UNREPRESENTABLE RATHER THAN GUARDED</h2>
     *
     * <p><b>This took an {@code ItemStack} parameter and no longer does.</b> Settling REWRITES the main
     * hand, so a caller that read the stack, settled, and passed the stack it was already holding would
     * read the pre-settle copy and be back where it started -- <b>a fix that looks applied and is
     * not.</b> Reading the hand here, after the settle, removes the parameter that could be stale.
     * Same move as {@code QuiverState.reloadVerdict} taking no capacity: not forbidden, unexpressible.
     */
    private int cap(WeaponDefinition weapon, Player player) {
        // Q9 (2026-12-07): A BOW'S CAP IS HIS ROUNDS, read through the one read. Not yet seeded (his profile has not
        // loaded): 0, so nothing fires.
        if (weapon.roundStore().players()) {
            return Quivers.playerQuiver(player, adapters).map(q -> q.count()).orElse(0);
        }
        if (!weapon.hasQuiver()) return DrawCharge.MAX_ARROWS;
        // BEFORE the read, and it is the whole fix. Idempotent, so the once-a-tick call from tick()
        // costs one write per reload and not one per tick -- see Quivers.settleMaturedReload.
        Quivers.settleMaturedReload(player, weapon, adapters);
        return Quivers.stateOf(player.getInventory().getItemInMainHand(), adapters.keys(), weapon)
                .roundsRemaining();
    }

    /**
     * THE INPUT A CHARGED RELEASE FIRES. Content binds it as {@code draw:} -- the gesture, not the
     * moment, which is the convention {@code left_click} and {@code right_click} already follow.
     */
    public static final String CHARGED_INPUT = "draw";



    /**
     * THE RELEASE. Take the draw, suppress vanilla's, and fire what the charge earned.
     *
     * <p>Every DECISION here is {@link DrawRelease}'s, in {@code core}: what the hold earned, what
     * the magazine can pay for, whether it is a tap or a charged step, and whether it is anything at
     * all. This method reads a live player, dispatches, and does no arithmetic of its own.
     *
     * <h2>THE TRACKER IS NOT WHAT FIRES, AND THE DIFFERENCE IS DELIBERATE</h2>
     *
     * <p>{@code announced} is what the player was TOLD -- the steps that made a sound. The release
     * asks {@link DrawRelease#decide} from the platform's own {@code ticksHeldFor} and a fresh
     * magazine read, so <b>a release fires what the draw earned rather than what the tracker
     * happened to have announced.</b> The two are compared once, below, and a disagreement is
     * REPORTED rather than reconciled -- see {@link DrawCharge#disagreement} for why that comparison
     * is one-directional.
     *
     * @param released the item the event says was let go; the gate is on THIS, not on the event
     */
    public void onRelease(Player player, ItemStack released, int ticksHeldFor) {
        Optional<WeaponDefinition> weapon = drawWeapon(released);
        if (weapon.isEmpty()) return;

        Told tracked = announced.remove(player.getUniqueId());
        Told tracker = tracked == null ? Told.NOTHING : tracked;

        // THE TWO MEASURES, CHECKED AGAINST EACH OTHER ONCE. The tracker is authoritative -- it is
        // the one carrying R3's cap -- and this only ever REPORTS. See DrawCharge.disagreement for
        // why the comparison is one-directional, and why it is in STEPS: the tracker's own unit is
        // the step, so comparing arrows would check the conversion as much as the quantity.
        // Only a charge_fan bow has a tracker to compare (the Plume, whose N is 20: disagreement measures from 20).
        if (weapon.get().chargeFan()) {
            DrawCharge.disagreement(tracker.step(), ticksHeldFor, tracker.rate())
                    .ifPresent(complaint -> adapters.log().warning("[plume] " + complaint));
        }

        // THE MEASURED ROUTE, AND IT MUST STAY ABOVE THE DISPATCH. This is what stops vanilla's own
        // releaseUsing running -- and therefore what stops an arrow being consumed (H-3).
        // Firing first and clearing second would leave a window in which the bow has both fired ours
        // and kept vanilla's path alive.
        player.clearActiveItem();

        // THE RELEASE'S CAP, read fresh: his quiver's count now.
        // THE BOW ENGINE (the Ranger rework, T4, 2026-12-05): the force of THIS bow's draw, its own N.
        // GUNSLINGER (2026-12-24): his rate of fire AT THE RELEASE; every held tick counts at it (1 without it).
        double rate = adapters.rapidFires().rate(player.getUniqueId());
        DrawRelease decided = DrawRelease.decide(RapidFire.counted(ticksHeldFor, rate), weapon.get().drawTicks(),
                cap(weapon.get(), player), weapon.get().chargeFan());
        // N6 (2026-12-05): THE RELEASE'S LINE, under /rpg mobtrace: what the hold was and what it decided, for a gate to read
        // by named field, whether the release was driven (selftest RELEASE) or his own.
        if (adapters.mobTrace().getAsBoolean()) {
            adapters.log().info(releaseLine(player.getName(), weapon.get().id(), ticksHeldFor, rate, weapon.get().drawTicks(),
                    decided));
        }
        fire(player, weapon.get(), decided);
    }

    /**
     * N6: {@code BOWRELEASE player=<p> weapon=<id> ticks=<h> draw=<N> result=<shot|below_threshold|no_rounds> force=<f>
     * arrows=<a>}, and {@code rate=<r>} after it only while Gunslinger is on ({@code ticks=} stays the ticks he really held).
     */
    static String releaseLine(String player, String weaponId, int ticks, double rate, int drawTicks, DrawRelease decided) {
        String result = switch (decided) {
            case DrawRelease.Shot shot -> String.format(java.util.Locale.ROOT, "shot force=%.3f arrows=%d",
                    shot.force(), shot.arrows());
            case DrawRelease.Nothing nothing -> nothing.reason().name().toLowerCase(java.util.Locale.ROOT)
                    + " force=" + String.format(java.util.Locale.ROOT, "%.3f",
                    io.github.butterflysmp.rpg.core.combat.BowForce.force(RapidFire.counted(ticks, rate), drawTicks)) + " arrows=0";
        };
        return "BOWRELEASE player=" + player + " weapon=" + weaponId + " ticks=" + ticks + " draw=" + drawTicks
                + " result=" + result + RapidFire.traced(rate);
    }

    /**
     * Turn the decision into shots. The whole of {@code paper}'s part in the release.
     *
     * <p><b>{@code Nothing}'s TWO REASONS ARE NOT THE SAME SILENCE, AND ONLY ONE OF THEM IS ONE.</b>
     *
     * <pre>
     * BELOW_VANILLA_FLOOR   SILENT, by design. A twitch vanilla would not have fired either.
     * NO_ROUNDS             {@link PlumeNotice#noRounds} -- the charge was earned and unpayable.
     * </pre>
     *
     * <p><b>The silence is the half that is easy to get wrong</b>, and it is why
     * {@code DrawRelease.decide} checks the floor FIRST: a sub-floor twitch on an empty magazine
     * must not become a lecture about ammunition for an input the player may not know they made.
     *
     * <p><b>THIS ARM WAS DELIBERATELY EMPTY IN b2b AND IS NOW FILLED</b> -- the {@code Reason} was
     * carried before the notice existed, and this class's previous javadoc said so rather than
     * letting an unfinished arm read as a decision. {@link PlumeNotice#noDraw} is NOT here: it fires
     * from {@link #tick}, because there is no release to switch on when the bow never moved.
     */
    private void fire(Player player, WeaponDefinition weapon, DrawRelease release) {
        switch (release) {
            case DrawRelease.Nothing nothing -> {
                if (nothing.reason() == DrawRelease.Reason.NO_ROUNDS) {
                    PlumeNotice.noRounds(player, cooldowns, adapters.notices());
                }
            }

            // ONE release on the bow's own draw binding, at the hold's force: one arrow, or the Plume's 1/3/5 past full
            // draw. offsetsFor(1) is {0}. The tap bands that sat here until 2026-12-05 are gone (the seat's F5).
            case DrawRelease.Shot shot ->
                    release(player, CHARGED_INPUT, DrawFan.offsetsFor(shot.arrows()), shot.force());
        }
    }

    /** One press, one input, one fan, one force. {@code WeaponFire} owns every gate from here. */
    private void release(Player player, String input, double[] yawOffsets, float force) {
        WeaponFire.attemptFan(player, input, yawOffsets, weapons, weaponService, adapters,
                cooldowns, cadence, force);
    }

    /**
     * THE BELT-AND-BRACES GUARD, AND ITS FIRING IS THE SIGNAL.
     *
     * <p>With the clear working there is no vanilla arrow to cancel and this never runs. <b>It is
     * kept anyway, and it is LOUD, because if it ever fires the clear did not take and the player
     * has just lost an arrow</b> -- one of his own, or the Nexus slot's -- and it is the one mechanism
     * in this weapon that nothing else can watch.
     *
     * <p><b>A silent cancel would hide exactly the failure it exists for.</b> A guard that logs when
     * it fires cannot be hollow: its firing IS the detector.
     *
     * @return true if this was one of ours and the shot was suppressed
     */
    public boolean suppressManagedBowShot(Player player, ItemStack bow) {
        Optional<WeaponDefinition> weapon = drawWeapon(bow);
        if (weapon.isEmpty()) return false;

        adapters.log().warning(
                "[plume] EntityShootBowEvent fired for managed bow '" + weapon.get().id()
                        + "' held by " + player.getName() + " -- THE RELEASE CLEAR DID NOT TAKE."
                        + " Vanilla reached BowItem.releaseUsing, which means draw() ran and AN"
                        + " ARROW HAS ALREADY BEEN CONSUMED from the player's inventory; the shot is"
                        + " suppressed here but the arrow is gone."
                        + " See PlumeDraw's release-route section.");
        return true;
    }

}
