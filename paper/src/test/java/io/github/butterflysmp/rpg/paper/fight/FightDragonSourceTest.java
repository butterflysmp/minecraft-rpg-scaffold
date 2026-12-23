package io.github.butterflysmp.rpg.paper.fight;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F9, THE DRAGON's wiring sits behind a real dragon and real events, so no unit test runs it. This pins it from the
 * source, comments stripped first, each method bounded STRUCTURALLY (from its signature to the next member's), never by
 * a line count. The pure halves are core's ({@code DragonCrossingsTest}, {@code RingFixtureTest}) and
 * {@code LiveTargetsTest} (a part resolves to its dragon).
 */
class FightDragonSourceTest {

    private static final Path PAPER = Path.of("src/main/java/io/github/butterflysmp/rpg/paper");

    private static String code(String file) throws IOException {
        String src = Files.readString(PAPER.resolve(file)).replace("\r\n", "\n");
        src = src.replaceAll("(?s)/\\*.*?\\*/", "");
        return src.replaceAll("//[^\\n]*", "");
    }

    private static String body(String code, String signature) {
        int from = code.indexOf(signature);
        assertTrue(from >= 0, "found: " + signature);
        int to = code.length();
        for (String next : new String[] {"@Override", "@EventHandler", "\n    public ", "\n    private ", "\n    void ",
                "\n    static ", "\n    FightInstance("}) {
            int i = code.indexOf(next, from + signature.length());
            if (i >= 0 && i < to) to = i;
        }
        return code.substring(from, to);
    }

    private static String instance() throws IOException {
        return code("fight/FightInstance.java");
    }

    /** The fireball cancel is scoped to THIS fight's dragon: the id check comes before the cancel. */
    @Test
    void theFireballCancelIsForTheFightsOwnDragonOnly() throws IOException {
        String b = body(instance(), "public boolean onFireball(");
        int check = b.indexOf("!event.getEntity().getUniqueId().equals(dragon.getUniqueId())) return false;");
        int cancel = b.indexOf("event.setCancelled(true);");
        assertTrue(check > 0 && cancel > check, "another dragon's fireball is never cancelled: " + b);
        assertTrue(b.contains("FIGHT fireball-cancelled"), "and each cancel is logged");
        assertTrue(body(code("listener/RpgListeners.java"), "public void onFightDragonFireball(")
                .contains("fights.onFireball(event);"), "the one listener hands every fireball to the fights");
    }

    /** The dragon is removed at EVERY ending: the one cleanup every ending shares removes it. */
    @Test
    void theDragonIsRemovedAtEveryEnding() throws IOException {
        String i = instance();
        assertTrue(body(i, "private void finish(String why)").contains("removeDragon(why);"),
                "finish is the one ending every route shares");
        String r = body(i, "private void removeDragon(String why)");
        assertTrue(r.contains("dragon.remove();") && r.contains("adapters.gate().release(dragon.getUniqueId());")
                && r.contains("hideBar(v, \"fight-ended\")"), "removed, released and its bar hidden: " + r);
    }

    /** The win: drops and experience suppressed, the ring stopped, the return scheduled win_return_ticks later. */
    @Test
    void theDragonsDeathIsTheWinAndTheReturnFollowsAfterTheContentsTicks() throws IOException {
        String w = body(instance(), "private void onDragonDeath(EntityDeathEvent event)");
        for (String needle : new String[] {"event.setDroppedExp(0);", "event.getDrops().clear();", "fixture.stop();",
                "port.tell(", "finish(\"win\");", "fight.dragon().winReturnTicks()"}) {
            assertTrue(w.contains(needle), "the win " + needle + ": " + w);
        }
        assertTrue(w.indexOf("onRegionLater(") < w.indexOf("finish(\"win\");"), "the end is SCHEDULED, not immediate");
        assertTrue(body(instance(), "public void onDeath(EntityDeathEvent event)").contains("onDragonDeath(event);"));
    }

    /**
     * IMMUNE while a Mage is alive OR OWED (F9b, section 1; Ben: "No it can't be hurt while a mage is owed"): the gate
     * asks core's one rule, {@code DragonCrossings.refusal}, and names its reason in the refused line.
     */
    @Test
    void theDragonsGateRuleIsNoMageAliveAndNoneOwed() throws IOException {
        // Bounded by the NEXT METHOD, not by body(): the rule is an anonymous class whose @Override would end body() early.
        String i = instance();
        int from = i.indexOf("private void spawnDragon()");
        int to = i.indexOf("private void trackBossBar()");
        assertTrue(from > 0 && to > from, "spawnDragon, then trackBossBar");
        String s = i.substring(from, to);
        assertTrue(s.contains("return queue.refusal(ring.mageAlive()) == DragonCrossings.Refusal.NONE;"), s);
        assertTrue(s.contains("ring.dragonRefused(amount, source, queue.refusal(ring.mageAlive()).logName());"),
                "its own refused line with the reason, the Mage's cue");
        assertFalse(s.contains("return !ring.mageAlive();"), "the F9 rule (alive only) is gone");
        assertTrue(s.contains("e.setPersistent(false);") && s.contains("e.setPodium(podium);"),
                "not persisted, its podium the centre floor");
        assertTrue(s.contains("dragon.setPhase(org.bukkit.entity.EnderDragon.Phase.CIRCLING);"),
                "told to fly: a new dragon HOVERS, and aiStep moves nothing while it does (READ)");
    }

    /** The queue releases a Mage only when IDLE with no Mage alive, and pays the crossing only once he has landed. */
    @Test
    void aQueuedMageLandsOnlyWhenIdleAndIsPaidOnlyOnceLanded() throws IOException {
        String q = body(instance(), "private void releaseQueuedMage(RingFixture ring)");
        assertTrue(q.contains("crossings.due(ring.phase() == MageCycle.Phase.IDLE && !ring.mageAlive())"), q);
        int land = q.indexOf("landRandom(0.0);");
        int paid = q.indexOf("crossings.landed();");
        assertTrue(land > 0 && paid > land && q.contains("if (ring.phase() == MageCycle.Phase.FAST_CLOSE)"),
                "paid only after a landing that began the fast close: " + q);
    }

    /**
     * UPDATE 7 (2026-12-21, Ben: the Mage "spawned inside of where the dragon perches"; "At least 16 blocks"): EVERY random
     * landing (the queue's release, the dev {@code land random}, the dev {@code play <min>}) goes through the one private
     * {@code landRandom}, which keeps the content's least distance (the larger of it and a dev minimum) and DRAWS over the
     * ring: no try is thrown away for distance. {@code land <dx> <dz>} (exact) does not pass through it.
     */
    @Test
    void everyRandomLandingKeepsTheContentsLeastDistanceAndDrawsOverTheRing() throws IOException {
        String code = instance();
        String r = body(code, "private String landRandom(double minDistanceBlocks)");
        assertTrue(r.contains("double min = Math.max(minDistanceBlocks, fight.settings().minLandingDistanceBlocks());"), r);
        assertTrue(r.contains("RandomLanding.pick(min, max, random)"), "drawn over the ring: " + r);
        assertFalse(r.contains("RandomLanding.pick(max, random)"), "never the disc: " + r);
        assertFalse(r.contains("continue;"), "no try is thrown away for distance: " + r);
        assertTrue(body(code, "public String landRandom()").contains("return landRandom(0.0);"));
        assertTrue(body(code, "public String play(double minDistanceBlocks, boolean safe)")
                .contains("String landed = landRandom(minDistanceBlocks);"));
        assertTrue(body(code, "private void releaseQueuedMage(RingFixture ring)").contains("landRandom(0.0);"));
        assertFalse(body(code, "public String land(double dxBlocks, double dzBlocks)").contains("landRandom"),
                "the exact landing is unchanged and may place him anywhere");
    }

    /**
     * Update 7's tidy (T12): a minimum past the maximum, or a NaN (only a dev {@code play} can ask either), leaves no band
     * to land in, so no try is made, and the console line says so instead of claiming 20 tries for want of ground. The
     * check comes BEFORE the loop; the old "after 20 tries" line is kept for the loop's own refusal, after it. The reply
     * to the dev's command is unchanged. Bounded by the next member, as {@link #body} bounds every method here.
     */
    @Test
    void noBandToLandInIsSaidAndNoTryIsClaimed() throws IOException {
        String r = body(instance(), "private String landRandom(double minDistanceBlocks)");
        // Control: the bound is landRandom's own body, not the file's rest (the next member, mageDie, is outside it).
        assertFalse(r.contains("public String mageDie()"), r);
        int guard = r.indexOf("if (!(min <= max)) {");
        int band = r.indexOf("random result=REFUSED_NO_GROUND no band to land in: min=%.3f max=%.3f, no try made");
        int loop = r.indexOf("for (int i = 0; i < RANDOM_TRIES; i++) {");
        int tries = r.indexOf("\" random result=REFUSED_NO_GROUND after \"");
        assertTrue(guard >= 0 && band > guard && loop > band && tries > loop,
                "the band is checked before any try, and its own line said: " + r);
        assertEquals(1, count(r, "REFUSED_NO_GROUND no band to land in"), r);
    }

    /**
     * VANILLA'S PER-PART SCALING IS NEVER APPLIED TO OUR NUMBER (the seat: our store's number is the number). READ, the
     * pinned jar: a hit on any part but the head is scaled to amount/4 + min(amount, 1) before the damage event (on 26.3,
     * any part but the head AND THE NECK: READ, {@code EnderDragon.hurt}, 2026-12-04). The
     * melee rider TOKENS that amount and lands the weapon's own figure, so the scaling touches only the token: the
     * rider must never read the event's amount.
     *
     * <p><b>ONE NAMED EXCEPTION, RESTATED 2026-12-14 (the seat's RULING 2, C1 and C6).</b> A spear's CHARGE recovers its
     * closing speed from vanilla's amount. So the rule now reads: (1) the rider tokens vanilla's amount and lands our own
     * figure; (2) the amount is read NOWHERE for a swing or a jab: not in the rider, not in the landing it calls; (3) it is
     * read in exactly ONE place, {@code SpearHits.chargeAmount}, behind core's {@code SpearCharge.readsAmount(kind,
     * multiPart)} (a CHARGE, on a body that is NOT multi-part: never a dragon's part, whose amount is the scaled one this
     * rule exists for), called once, before the token. {@code SpearChargeTest} executes the guard's truth table; this holds
     * where it sits. A method reference counts as a read ({@code getDamage} is matched without its parentheses), so the read
     * cannot be moved behind another name and pass. The CONTROL below feeds the same scan a second read and requires it
     * to be seen.
     */
    @Test
    void theMeleeRiderTokensVanillasAmountAndNeverReadsIt() throws IOException {
        String listener = code("listener/RpgListeners.java");
        String spear = code("weapon/SpearHits.java");
        String fire = code("weapon/WeaponFire.java");
        assertEquals(List.of(), amountReads(listener, spear, fire), "the rule and its one exception, on the shipped source");

        // The counter itself: a damager is not an amount; a call and a reference each are.
        assertEquals(0, reads("event.getDamager();"));
        assertEquals(3, reads("event.getDamage(); event::getDamage; event.getFinalDamage();"));
        // CONTROL: each way a second read could arrive is SEEN by the same scan.
        String inRider = listener.replace("event.setDamage(TOKEN_DAMAGE);", "double v = event.getDamage(); event.setDamage(TOKEN_DAMAGE);");
        String byReference = listener.replace("event.setDamage(TOKEN_DAMAGE);", "java.util.function.DoubleSupplier v = event::getDamage; event.setDamage(TOKEN_DAMAGE);");
        String secondCall = listener.replace("floorSoTokenCannotKill(victim);", "floorSoTokenCannotKill(victim); SpearHits.chargeAmount(event, spearKind, multiPart);");
        String inSpear = spear.replace("return event.getDamage();", "double again = event.getFinalDamage(); return event.getDamage();");
        String unguarded = spear.replace("if (!SpearCharge.readsAmount(kind, multiPart)) return Double.NaN;", "");
        String inLanding = fire.replace("Optional<String> heldId = WeaponItems.heldWeaponId(attacker, adapters.keys());",
                "Optional<String> heldId = WeaponItems.heldWeaponId(attacker, adapters.keys()); attacker.getLastDamageCause().getDamage();");
        for (String[] c : new String[][] {{"a read in the rider", inRider, spear, fire},
                {"a read by method reference", byReference, spear, fire},
                {"a second call of the one read", secondCall, spear, fire},
                {"a second read in SpearHits", listener, inSpear, fire},
                {"the read without its guard", listener, unguarded, fire},
                {"a read in the landing", listener, spear, inLanding}}) {
            assertTrue(!c[1].equals(listener) || !c[2].equals(spear) || !c[3].equals(fire), "CONTROL applied: " + c[0]);
            assertFalse(amountReads(c[1], c[2], c[3]).isEmpty(), "CONTROL, the scan sees " + c[0]);
        }
    }

    /** The violations of the rule and its one exception; empty when it holds. Every string is comment-stripped source. */
    private static List<String> amountReads(String listener, String spear, String fire) {
        List<String> v = new java.util.ArrayList<>();
        String m = body(listener, "public void onPlayerMeleeAttack(EntityDamageByEntityEvent event)");
        int token = m.indexOf("event.setDamage(TOKEN_DAMAGE);");
        int land = m.indexOf("WeaponFire.landVanillaMelee(");
        if (!(token > 0 && land > token)) v.add("(1) not tokened, then our own figure landed");
        if (reads(m) != 0) v.add("(2) the rider reads the amount " + reads(m) + " time(s)");
        int call = m.indexOf("SpearHits.chargeAmount(event, spearKind, multiPart);");
        if (count(m, "chargeAmount(") != 1 || !(call > 0 && call < token)) {
            v.add("(3) the one read is not called exactly once, before the token: " + count(m, "chargeAmount("));
        }
        for (String sig : new String[] {"public static Optional<Landed> landVanillaMelee(",
                "public static Optional<Landed> landSpearCharge(", "private static Optional<Landed> land("}) {
            if (reads(body(fire, sig)) != 0) v.add("(2) the landing " + sig + " reads the amount");
        }
        if (reads(spear) != 1) v.add("(3) SpearHits reads the amount " + reads(spear) + " time(s), not once");
        String one = body(spear, "public static double chargeAmount(");
        int guard = one.indexOf("if (!SpearCharge.readsAmount(kind, multiPart)) return Double.NaN;");
        int read = one.indexOf("return event.getDamage();");
        if (!(guard > 0 && read > guard)) v.add("(3) the one read is not behind its guard");
        return v;
    }

    /** Every read of an event's amount, called or referenced; {@code getDamager()} is not one (the word must end there). */
    private static int reads(String code) {
        java.util.regex.Matcher r = java.util.regex.Pattern.compile("get(Final|Original)?Damage(?![A-Za-z0-9_])").matcher(code);
        int n = 0;
        while (r.find()) n++;
        return n;
    }

    private static int count(String code, String needle) {
        int n = 0;
        for (int i = code.indexOf(needle); i >= 0; i = code.indexOf(needle, i + 1)) n++;
        return n;
    }

    /** Every landed hit is logged from the store's one seam, and the tap sits before mobDeath in the composite. */
    @Test
    void theLandedHitLineComesFromTheStoresSeamBeforeTheDeath() throws IOException {
        String plugin = code("RpgPlugin.java");
        int tap = plugin.indexOf("selfTestDamage, fightHits, mobDeath, summonFeeds,");   // the summon feed (4b), then (2026-11-25) the armor wear listener, appended after
        assertTrue(tap > 0, "the tap is in the composite, before mobDeath");
        // Since the waypoints (2026-12-03) the tap's one sink feeds the fights AND the channel: the fights' call is first.
        int bind = plugin.indexOf("fightHits.bind(change -> {");
        assertTrue(bind > 0, "the tap is bound once, to one sink");
        String sink = plugin.substring(bind, plugin.indexOf("});", bind));
        assertTrue(sink.contains("fightFixtures.onHealthChange(change);"), "and bound to the fights: " + sink);
        String h = body(instance(), "public void onHealthChange(");
        assertTrue(h.contains("FIGHTHIT t=%d target=%s") && h.contains("crossings.observe("), h);
    }

    /**
     * F9b, section 7: a landed hit on the DRAGON names its vanilla phase at the hit (DB1 could not say whether a hit
     * landed in the air or perched). A hit on the Mage carries no phase: it is not the dragon's.
     */
    @Test
    void aLandedHitOnTheDragonNamesItsPhase() throws IOException {
        String h = body(instance(), "public void onHealthChange(");
        assertTrue(h.contains("target.equals(\"dragon\") ? \" phase=\" + dragon.getPhase() : \"\""), h);
    }
}
