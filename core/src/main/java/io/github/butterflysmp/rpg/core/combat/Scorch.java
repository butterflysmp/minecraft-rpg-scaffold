package io.github.butterflysmp.rpg.core.combat;

/**
 * Scorch's numbers: its clock, and the defaults {@code content/statuses/scorch.yml} falls back to.
 *
 * <h2>WHAT IS TRUE NOW: THE BURN POOL (Ben, 2026-12-20)</h2>
 *
 * Each fire hit adds {@code share} (30%) of its damage, after Defense and crit included, to a burn pool on the victim,
 * times {@code 1 + Mana Burn percent / 100}. Once a second the pool pays {@code pool / seconds remaining}; the window is
 * six seconds, the first tick one second after the hit, and a new fire hit adds to the pool and sets the window back to
 * six seconds. The burn's ticks do not go through Defense again. The arithmetic is {@link BurnPool}; the state is
 * {@code paper/adapter/DotStatus}. The share and the window are CONTENT ({@code scorch.yml}'s {@code share} and
 * {@code duration_ticks}, read by {@code StatusLoader}); the two constants below are only what an absent key means.
 *
 * <p><b>DELETED 2026-12-20, with every reader:</b> the flat rate of 5% of max health a second
 * ({@code RATE_PER_SECOND}), the cap of half the hit ({@code CAP_FRACTION}), the stack gate ({@code stacksFor},
 * {@code DAMAGE_PER_STACK}) and the shared {@code DotRates} they lived in. Ben: <i>"Remove the 5%-of-max-health rule and
 * the half-the-hit cap."</i> Everything below this section is the HISTORY of that rule, kept as the record of how it was
 * ruled and measured; where it describes a rate, a cap or a stack, it describes what is gone.
 *
 * <h2>HISTORY: THE RULE BEFORE 2026-12-20</h2>
 *
 * HISTORY: Scorch's arithmetic: what one damage tick is worth, and how many stacks a hit is worth.
 *
 * Pure and dependency-free, beside {@link Defense} and for the same reason -- the numbers are the
 * design, and they are testable without a server. The STATE (stacks, the timer, the applier) lives in
 * {@code paper/adapter/ScorchStatus}; only the maths is here.
 *
 * <h2>THE RATE IS FLAT. STACKS DO NOT SCALE IT.</h2>
 *
 * The operator said both of these, in this order:
 *
 * <pre>
 *   FIRST:      "the amount of scorch stacks a target has determines the damage it takes per second"
 *   SUPERSEDED: "on second thought, let's change the numbers a bit"  -&gt;  a FLAT rate
 * </pre>
 *
 * <b>The revision is a decision, not a transcription slip, and the arithmetic is what proves it.</b>
 * The Flint Staff applies TEN stacks. At 5% per stack per second that is 50%/sec -- a two-second kill
 * on anything -- which is precisely the outcome the operator ruled out: <i>"Scorch/Ignite is NOT MEANT
 * TO BE AN EXECUTION, it's meant to be a crowd control that comes from sustained damage."</i>
 *
 * Both statements are recorded here so nobody re-derives the first one from the archive later. What
 * scorch's PRESENCE does is refresh the timer and gate the fire-tick suppression in
 * {@code RpgListeners.onEnvironmentalDamage}. What its COUNT does is nothing -- see below.
 *
 * <h2>THE STACK COUNT HAS NO CONSUMER, AND THE ACCUMULATOR WAS DELETED RATHER THAN LEFT UNREAD</h2>
 *
 * This paragraph read <i>"they carry Ignite's threshold in slice 2"</i>, which was the whole
 * justification for accumulating a count at all. <b>The operator ruled on 2026-09-09 that any mob
 * which dies while scorched ignites -- binary, no count</b> -- so that consumer will never exist.
 *
 * <p>{@code ScorchStatus.Active.stacks} and its {@code stacks(UUID)} accessor were deleted in the
 * same commit as this line, deliberately and not as tidying. <b>A write-only field is worse than a
 * deleted one:</b> the next person wanting a count would find it, read it, and get a number no
 * consumer has ever validated -- and that number carried a recorded defect, an unclamped
 * {@code +=} that let a bow pile ~30 stacks into one window. Keeping it would have preserved the
 * defect and removed the only thing that could ever have surfaced it.
 *
 * <p><b>THE RE-ADD TRIGGER, so this is a decision someone makes rather than something rediscovered:
 * a count comes back only WITH a consumer that defines what it means.</b> That is the moment the
 * unclamped-accumulation question gets answered instead of inherited.
 *
 * <p><b>THE HONEST SCORE FOR BUILDING AHEAD OF A SPEC, recorded because it is unusually clean.</b>
 * {@code ScorchStatus} shipped TWO methods built for a slice-2 consumer that did not exist yet, and
 * nothing called either of them. The ruling resolved both in the same sentence: it <b>killed</b>
 * {@code stacks(UUID)} -- ignite reads no count -- and <b>gave {@code applier(UUID)} its first
 * consumer</b>, since ignite credits whoever lit the fire. Both were speculative; exactly one
 * guessed right. That is the base rate to remember the next time a method is written for a spec that
 * has not been ruled on.
 *
 * <h2>SCORCH IS ONLY HALF THE FIRE KIT -- {@link Ignite} IS THE OTHER HALF</h2>
 *
 * The first person tuning scorch reads this file, and every scorch rate is deliberately here so they
 * find it. <b>Ignite's numbers are NOT here</b> -- radius, damage and fuse live in {@link Ignite},
 * because a propagation engine that happens to be TRIGGERED by scorch is a different mechanism, not
 * more scorch constants. Read that file too, or you have tuned the burn and left the explosion it
 * causes untouched.
 *
 * <p><b>Consequence to know before relying on {@code stacksFor}'s magnitude:</b> with the
 * accumulator gone, {@code ScorchStatus.apply} reads its {@code stacks} argument only as a GATE
 * ({@code stacks <= 0} means the hit bought none and applied nothing). So {@code stacksFor}'s
 * arithmetic is live, but only its zero / non-zero result is read today. The first consumer of the
 * count is also the first reader of the magnitude.
 *
 * <h2>THE RULING DID NOT ONLY DELETE A THRESHOLD -- IT DELETED THE COUNT'S ONLY CONSUMER</h2>
 *
 * <b>Scorch is now a boolean burn with a timer, a cap and a credit.</b> "Stacking" survives only in
 * this class's name, in prose, and in {@code scorch.yml}'s player-facing <i>"1 per 2 damage dealt"</i>
 * -- nothing computes with it.
 *
 * <p><b>THE DECISION: SCORCH STOPS BEING A STACKING STATUS.</b> Not in this commit -- collapsing it
 * reaches through {@code ScorchStatus.apply}'s signature, {@code ElementAccrual} and the content
 * prose, which is a mechanism sweep inside a slice that has not started.
 *
 * <p><b>And NOT "later", which is how {@code DEFAULT_DURATION_TICKS}, {@code ScorchStatus.stacks}
 * and {@code ScorchSinkSignatureTest} each survived a slice.</b> The trigger is exact:
 *
 * <blockquote>WHEN IGNITE'S MECHANISM LANDS AND THE COUNT STILL HAS NO READER, THE SWEEP HAPPENS IN
 * THAT SLICE'S OWN CLEANUP -- NOT A FUTURE ONE.</blockquote>
 *
 * By then it is measured from both ends and there is nothing left to wait for.
 *
 * <p><b>DO NOT invent a consumer to justify the machinery.</b> "The blast scales with stacks" would
 * make the count live again, and it is a FEATURE -- adding one to rescue a constant is the tail
 * wagging the dog, and it would re-introduce the unbounded accumulator that {@code NEXT.md} refused
 * to declare a ceiling for.
 *
 * <h2>TWO DIFFERENT SPECIES LIVE IN {@code stacksFor}, AND THEY WANT DIFFERENT TREATMENT</h2>
 *
 * <ul>
 *   <li><b>{@code DAMAGE_PER_STACK}'s VALUE has no consumer at all.</b> Its only arithmetic reader
 *       is the division in {@code stacksFor}; every other mention in the repo is prose. Since the
 *       only reader of that result is {@code stacks <= 0}, and {@code max(1, ...)} returns >= 1 for
 *       every positive input, <b>2, 7 or 1000 give IDENTICAL production behaviour.</b> This is not
 *       unreachability -- the line executes on every hit. Its output MAGNITUDE is never read. The
 *       mutation that proves it: change the constant and nothing reddens except rows asserting the
 *       number itself.</li>
 *   <li><b>The {@code max(1, ...)} FLOOR is separately CONTENT-UNREACHABLE, and is KEPT.</b> It can
 *       only matter for {@code dealt} in {@code (0, 2)}, and nothing produces that today: the
 *       smallest authored fire amount is {@code 2} ({@code solar_grenade} (deleted 2026-12-20)'s field tick), and the
 *       mitigation route below needs a scorchable target with defense > 0, which does not exist --
 *       every mob is defense 0 and nothing can scorch a player. <b>A content author writing
 *       {@code amount: 1} reaches it immediately</b>, so it owes forward cover rather than
 *       deletion: it is the only thing between such a hit and no scorch at all.</li>
 * </ul>
 *
 * <h2>THE CAP IS WHAT MAKES THE DoT RESPOND TO THE APPLIER -- the job stacks would otherwise have</h2>
 *
 * Percent-max-health scales UP with the pool, so it runs away on a boss. The cap stops it, and a
 * stronger fire weapon buys more scorch damage:
 *
 * <pre>
 *   100 HP player, 20-dmg staff -&gt; 5% = 5    cap 10 -&gt; cap NEVER binds
 *   360 HP Knell,  20-dmg staff -&gt; 5% = 18   cap 10 -&gt; CAP HOLDS IT TO 10
 *   5000 HP boss,  20-dmg staff -&gt; 5% = 250  cap 10 -&gt; CAP HOLDS IT TO 10
 * </pre>
 *
 * <h2>THIS TABLE SAID {@code cap 20} UNTIL 2026-09-21, AND TWO OF ITS THREE ROWS WERE FALSE</h2>
 *
 * {@code CAP_FRACTION} halves the hit's magnitude, so a 20-damage staff buys a cap of <b>10</b>.
 * The table was written against the PRE-halving cap and was never re-run: <b>its arithmetic went on
 * evaluating correctly for a cap the code had stopped using.</b> Re-executed row by row against
 * {@code damagePerTick} on 2026-09-21 --
 *
 * <ul>
 *   <li>the <b>100 HP</b> row SURVIVES unchanged: {@code min(5, 10) == min(5, 20) == 5};</li>
 *   <li>the <b>360 HP</b> row read <i>"barely binds"</i> where at {@code cap 20} the cap did not
 *       bind AT ALL -- {@code min(18, 20) = 18} is the percent arm. At the live cap it binds
 *       decisively, to 10;</li>
 *   <li>the <b>5000 HP</b> row quoted 20 where the code produces 10.</li>
 * </ul>
 *
 * <p><b>THE CROSSOVER IS THE FIGURE THIS TABLE WAS REACHING FOR, so it is stated outright rather
 * than left to be inferred from three points:</b> the 5% arm binds below
 * {@code max = cap / RATE_PER_SECOND}, which after halving is <b>TEN TIMES the hit's magnitude</b>.
 * For this staff that is <b>max 200</b> -- so the Knell at 360 is well past it, which is the whole
 * reason its row moved.
 *
 * <p><b>AND THE MAGNITUDE IS THE SCALED ONE, so a crossover is anchored to a gear score.</b>
 * {@code EffectApplier} feeds {@code GearScore.scaledDamage(amount, score)} into the cap basis, so
 * every figure above is <b>at score 100</b> ({@code GearScore.BASELINE}) and multiplies by
 * {@code score / 100} -- five times higher at the hard cap of 500. <b>Below the crossover the burn
 * is 5% of max per second and gear score changes it by nothing at all.</b>
 *
 * <b>AT MAX 100 THE CAP NEVER BINDS, WHICH IS WHY EVERY TEST AT THE DEFAULT MAX IS BLIND TO IT.</b> A
 * working cap and a cap deleted entirely are the same number there. {@code ScorchTest} pins it at a
 * max where it binds; anything less would pass whether this {@code min} exists or not.
 *
 * <h2>ARMOUR DELAYS THE BURN RATHER THAN BLUNTING IT</h2>
 *
 * Armour reaches scorch by three channels and the operator ruled on all three: the DoT BYPASSES
 * Defense (see {@code CombatantStats.damage}'s {@code bypassesDefense}); stack accrual is POST
 * mitigation ({@code stacksFor} is fed what actually landed); and the cap is the weapon's AUTHORED
 * number, not what it landed. So armour buys time and does not reduce the burn once it is on
 * you -- coherent with crowd control that comes from sustained damage, and the reason the DoT is not
 * "ordinary damage with extra arithmetic".
 *
 * <p><b>The heading says THE BURN, and the narrowing is deliberate.</b> It previously said SCORCH,
 * which read as a claim about everything scorch does. It is a claim about the DoT only, and the
 * reason is specific to the DoT's shape: it is a PERCENT-OF-MAX effect on a clock, so armour
 * blunting it would mean armour reducing a fraction of your own health. <b>That reasoning does not
 * transfer to anything that deals a flat number once.</b>
 *
 * <p><b>And armour does NOT delay ignition, which the old wording claimed.</b> That sentence read
 * "armour buys time to ignite", true only while ignition needed a stack COUNT to accumulate. Under
 * the 2026-09-09 ruling ignition needs one stack, and {@code stacksFor} floors at ONE for any
 * damage that lands -- so an armoured target is ignition-ready on the first hit that gets through,
 * exactly like an unarmoured one. Armour buys time on the burn. It buys none on ignition.
 */
public final class Scorch {

    private Scorch() {}

    /**
     * Scorch's own clock, in ticks: one burn tick a second. Fixed in code, not content (the seat's R2). TWENTY, and it
     * is owned rather than inherited.
     *
     * {@code NEXT.md:833}: a rate implemented as "deal damage while the status is active" has no clock
     * of its own and is paced entirely by the invulnerability window -- correct-looking until anything
     * writes {@code lastHurt}, then 20 Hz. That finding cost a boot, a diagnosis and an unusable test
     * world (D3/D3a).
     *
     * <b>Vanilla fire is NOT in that class</b> -- D15's traces show it ticking steadily every 20 ticks
     * under an already-poisoned {@code lastHurt}, which puts it in DROWNING's row, not LAVA's. The
     * reason not to ride it is different and simpler: {@code fireTicks} is not ours. Rain, water, a
     * second fire source and {@code /extinguish} all write it, and it can carry neither the pool, nor
     * the applier, nor the Defense bypass.
     */
    public static final int PERIOD_TICKS = 20;

    /**
     * The share of a fire hit's damage that goes into the pool when {@code scorch.yml} gives no {@code share}: 0.30.
     * Ben, 2026-12-20: <i>"Each fire-element hit adds 30% of its damage to a burn pool"</i>. Read by the loader only.
     */
    public static final double DEFAULT_SHARE = 0.30;

    /**
     * The window when {@code scorch.yml} gives no {@code duration_ticks}: 120 ticks, six seconds, so six burn ticks at
     * t=20..120. Ben, 2026-12-20: <i>"Duration is 6 seconds; first tick 1 second after the hit."</i> Read by the loader
     * only; a hit reads the loaded status.
     *
     * <p>HISTORY: this superseded an "8 SECONDS BY DEFAULT" ruling (160 -> 120), and it became the only window when the
     * content pass stripped the nine explicit {@code status: scorch} sites, so every scorch comes from accrual.
     */
    public static final int DEFAULT_DURATION_TICKS = 120;

    /**
     * The damage a status route treats as the hit when the payload that applied Scorch or Wither declared none: 2.0.
     * The pool gains {@code share x 2.0}, loudly ({@code BukkitCombatant.applyStatus} warns once). Only the dev
     * {@code /rpg apply} reaches it: no shipped content authors {@code type: status} with {@code scorch} or
     * {@code withering}.
     *
     * <p>HISTORY: this was {@code UNDECLARED_CAP}, the CAP an undeclared applier's burn was held to, so that a payload
     * with no damage could not get an uncapped 5%-of-max burn. The cap is gone (2026-12-20); the figure is kept, as the
     * BASIS of the pool, on the seat's R10. 2.0 was {@code solar_grenade} (deleted 2026-12-20)'s field tick, the
     * smallest authored fire damage of its day. ABSENCE IS NOT A NEUTRAL VALUE: a missing damage must not mean 0 (no
     * burn at all, silently) and must not mean the victim's health.
     */
    public static final double UNDECLARED_DAMAGE = 2.0;
}
