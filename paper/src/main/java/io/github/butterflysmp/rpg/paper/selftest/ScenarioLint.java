package io.github.butterflysmp.rpg.paper.selftest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THE SCENARIO LINT (the seat's brief A, 2026-11-23): what a scenario file can be checked for before any boot, read off
 * its steps alone. Every rule is one the boot of {@code e774d4b8} ran into, and the seat had read the scenario and passed
 * all of them. It is REQUIRED green for {@code GATE-enchant-columns.yml}; every older gate's findings are REPORTED, not
 * fixed ({@code SelfTestScenariosTest}).
 *
 * <p>Pure: a list of findings from a list of scenarios. It never judges a reading, and it cannot see the world: a row
 * that passes it can still meet a wall. That is the preflight's to catch.
 */
final class ScenarioLint {

    private ScenarioLint() {}

    enum Rule {
        /** A row gives an item ({@code rpg give}) or selects an empty slot ({@code hold: empty}) before clearing the inventory. */
        HOTBAR,
        /** A press follows a turn with no {@code wait:} between: the press reads the facing before the turn (EC12). */
        TURN_THEN_PRESS,
        /** A probe's mob stands beyond the probe's reach, less one block of margin (EC8's F at 30, a reach of 16). */
        PROBE_REACH,
        /** A row presses without turning him or holding a weapon itself, probes or aims at a mob it did not summon, or chains. */
        SELF_STAGED,
        /** A summon outside the ground the gate's preflight measures, or summons in a gate that declares no preflight. */
        GROUND,
        /** {@code rpg enchant candidate <s>} for a slot the cleared item does not have yet ({@code EnchantState.addCandidate}). */
        ENCHANT_ORDER,
        /**
         * L1 (the seat's ruling, 2026-11-24): a command that reads or writes the held item through a scheduled task
         * ({@link #readsHeldLater}) followed, with no {@code wait:} between, by a step that changes the held item or the
         * inventory ({@link #changesHeld}). The task runs a tick later and sees the changed hand: MG1's Flint Staff.
         */
        HELD_READ_THEN_CHANGE,
        /**
         * 4d (the seat, 2026-11-24): a row that lets a mob ACT names its staged attack. A {@code cmd: summon} with no
         * {@code NoAI:1b} must carry {@code attack_damage} in its NBT, so what it can deal him is written, not hoped for.
         */
        MOB_ACT_UNSTAGED,
        /** 4d: a {@code probe_summon} names its reach (a number), so a moving summon's line does not depend on where it stands. */
        PROBE_SUMMON_REACH,
        /**
         * X1 (the seat, 2026-11-25): EVERY ROW IS SELF-STAGED. A row that reads a summon ({@link #usesSummon}) with no cast of
         * its own earlier in the row (a {@code use} after a {@code clear_state}) reads one an earlier row left.
         *
         * <p>WHAT THE RUN PUTS BACK, so a row may change it: his inventory, his five worn slots, his xp and level, his class
         * and element, his accessory slots (H15), his max-summons base, his saturation, his mana, the blocks a row saved,
         * and (the seat's D2, 2026-11-27) HIS STORED BUILDS, whole ({@code SelfTestBuilds}). <b>So a row that CLICKS A PICK
         * in the Build screen (SM1, SF1) is allowed, and flagged by nothing here, BECAUSE the snapshot restores his builds
         * at the run's end and on an abort</b>; without that restore it would write into his own build and be refused.
         */
        SUMMON_UNSTAGED,
        /**
         * THE LEVEL SEAM (the seat, 2026-11-25, after the boot of {@code 732c4e02}): his RPG level is carried from row to
         * row, and nothing at a row start resets it. Once a row sets a level ({@code rpg playerxp set @s ...}) other than
         * the setup's, every later row that is not chained stages its own. AS13 set 13 and AS14-AS19 ran at it.
         */
        LEVEL_UNSTAGED,
        /**
         * A LEVEL-GATED MENU IS A STAGING HAZARD (the seat, 2026-11-26, after AS15R SKIPPED at a locked {@code /recipes}): a
         * command that opens a level-gated screen ({@code NexusScreens.Screen#unlockLevel}) runs at a staged level at least
         * that screen's, set BEFORE it, in the row or carried. Only commands are read; a station clicked in the hub is not.
         */
        LEVEL_GATED_MENU,
        /**
         * AN ASK THAT NEEDS HIM TO DO SOMETHING FIRST GETS THE LONGER WINDOW (the seat, 2026-11-26, after TT19 read
         * {@code NOT STATED after 1200 ticks} on the boot of 88f1d4eb and Ben ran the whole gate again to answer it): an
         * {@code ask:} whose question tells him to hover, click, right-click or look waits at least
         * {@link SelfTestAsk#DO_FIRST_TICKS}. The window is the ask's own second number; this reads it.
         */
        ASK_WINDOW_SHORT,
        /**
         * THE HEALING TOME'S GATE (H15, 2026-11-26): a row that EQUIPS an accessory stages, before the equip and in the row
         * itself, all three things the pulse and the class gate read: his class ({@code class:}), his slots
         * ({@code accessory: clear}) and his level ({@code rpg playerxp set @s <n> levels}). Nothing is carried from a row
         * before, so a row reorder cannot change what a pulse heals.
         */
        ACCESSORY_UNSTAGED,
        /**
         * THE SEAT'S R2 (2026-11-26, the readings of the boot of {@code 1f447197}): a row that has EQUIPPED an accessory
         * and staged a {@code mob_target} takes the accessory off ({@code accessory: clear}, then {@code wait:} at least
         * {@link #ACCESSORY_SETTLE_TICKS} in all) before any {@code clear_state} and before the row ends. BT3 and BT5 ended
         * with {@code clear_state} while the Blink Tome was on and a NoAI zombie still targeted him: the cleared cooldown let
         * him blink again from a spot no enumeration covered. CC'S CALL: the rule covers ANY equipped accessory (the lint
         * holds no content table to tell a Blink from another); the alternative keys on the Blink's ids. A row that stages
         * no {@code mob_target} is not a finding: nothing can trigger.
         */
        ACCESSORY_ARMED_AT_CLEAR,
        /**
         * THE SEAT'S P5 (2026-11-27, after CC's F5 stop): a gate's SETUP BEGINS WITH {@code pad:}. Before a pad step a
         * run touches nothing in the world (P1), so a step ahead of it, or a gate with none, runs on Ben's own ground. The
         * gates that predate ruling A are reported as KNOWN ({@code PadFirstLintTest}, by name); no new gate may add one.
         */
        PAD_FIRST,
        /**
         * THE SEAT'S X6 (b) (2026-11-28, after SF4's shots met the floor at Ben's own pitch and WA6's {@code rpg mobdamage}
         * replied "Look at a mob."): HIS VIEW IS SET BEFORE EVERY ACT THAT READS IT. A step that reads his look
         * ({@link #readsLook}: a press, the stone's {@code drop}, or a look-reading command) has a view-setting step
         * ({@link #turns}: a {@code tp} with a rotation, an {@code aim}) no more than {@link #VIEW_WINDOW_TICKS} ticks
         * before it in the row. Applied to every gate but the ones it found when it was written
         * ({@link #VIEW_RULE_PREDATES}, frozen readings), so no new gate can ship without it.
         */
        VIEW_UNSET,
        /**
         * THE SEAT'S D3 (2026-11-28, GATE-souls's review: "every cleanup is bounded to the pad's box"): after a {@code pad:}
         * step, a {@code kill @e[...]} that names an entity {@code type=} and carries NO {@code tag=} and NO volume
         * ({@code dx=}/{@code dy=}/{@code dz=}) is a finding: a distance sphere from his feet reaches past the pad's box
         * (8 from F reaches x -8 and 8 below the floor), so it can remove what is not the row's. A selector with any
         * {@code tag=} (the setups' {@code tag=!selftest} mob sweeps, a row's {@code tag=selftest}) is NOT this rule's: it
         * names whose entities it means. Applied to every gate but the ones it found when it was written
         * ({@link #KILL_RULE_PREDATES}, frozen readings).
         */
        UNBOUNDED_KILL,
        /**
         * THE SEAT'S K1 (2026-11-29): A PROBE IN A SWING'S OWN TICK IS HOLLOW. READ on the boot of {@code 1f93b036}
         * (GATE-undead-melee UM4): a {@code swing}'s cast lands ONE TICK AFTER the press, where a right-click's lands in the
         * press's tick. So a resource reading ({@link #readsResource}: {@code probe_mana}, a bare {@code rpg souls}) after a
         * {@code swing} with no {@code wait:} of at least 1 between reads before the cost: equal whether or not it was spent.
         * Applied to every gate but the ones it found when it was written ({@link #SWING_READ_RULE_PREDATES}, frozen).
         */
        READ_IN_SWING_TICK,
        /**
         * R2 (the seat, 2026-12-01, after GATE-tomes TB3): a {@code click:} label that is a PREFIX of the name of an item the
         * row put in the open menu itself ({@code shift_click: "bottom <id>"}, until a {@code close:}). {@code click:} matches
         * by prefix, so the label can match the item before the cell it names. Not in {@link #lint}: it needs the items'
         * names, which only content knows ({@link #clickLabels}). The run refuses the same click at run time
         * ({@code SelfTestClick}), where the menu's real names are known.
         */
        CLICK_LABEL_PREFIX
    }

    /**
     * R2's static half: for each row, the names of the items it put in the open menu with {@code shift_click: "bottom <id>"}
     * (forgotten at a {@code close:}), and every {@code click:} label that is a prefix of one. {@code nameOf} gives an item's
     * plain name from its id, or empty when it cannot be known statically; an unknown name is not judged.
     */
    static List<Finding> clickLabels(String gate, List<Scenario> scenarios,
                                     java.util.function.Function<String, Optional<String>> nameOf) {
        List<Finding> out = new ArrayList<>();
        for (Scenario s : scenarios) {
            Map<String, String> inMenu = new java.util.LinkedHashMap<>();
            for (Scenario.Step st : s.steps()) {
                switch (st.verb()) {
                    case SHIFT_CLICK -> {
                        if (st.arg().startsWith("bottom ")) {
                            String id = st.arg().substring(7).trim();
                            nameOf.apply(id).ifPresent(n -> inMenu.put(id, n));
                        }
                    }
                    case CLOSE -> inMenu.clear();
                    case CLICK, CLICK_RIGHT -> inMenu.forEach((id, name) -> {
                        if (name.startsWith(st.arg())) {
                            out.add(new Finding(gate, s.row(), Rule.CLICK_LABEL_PREFIX, "click \"" + st.arg()
                                    + "\" is a prefix of \"" + name + "\", which the row put in the menu (shift_click bottom "
                                    + id + ")"));
                        }
                    });
                    default -> { }
                }
            }
        }
        return List.copyOf(out);
    }

    /**
     * K1: THE GATES READ_IN_SWING_TICK FOUND WHEN IT WAS WRITTEN (2026-11-29), by name; frozen, not re-staged here, OWED to
     * the seat. Edited by NOBODY but a ruling. Pinned, with its count, by {@code SwingTickReadLintTest}.
     */
    static final java.util.Set<String> SWING_READ_RULE_PREDATES = java.util.Set.of("undead-melee");

    /**
     * K1: a step that reads a resource: {@code probe_mana}, {@code probe_strength} (2026-12-08), or the dev reply
     * {@code rpg souls} (a write is not a read).
     */
    static boolean readsResource(Scenario.Step step) {
        return step.verb() == Scenario.Verb.PROBE_MANA
                || step.verb() == Scenario.Verb.PROBE_STRENGTH
                || (step.verb() == Scenario.Verb.CMD && step.arg().trim().equals("rpg souls"));
    }

    /** READ_IN_SWING_TICK over one gate (K1). */
    static void swingTickReads(String gate, List<Scenario> scenarios, List<Finding> out) {
        if (SWING_READ_RULE_PREDATES.contains(gate)) return;
        swingTickReadsIgnoringPredates(gate, scenarios, out);
    }

    /** The rule itself, for any gate (the predating list's own test runs it on the named gates). */
    static void swingTickReadsIgnoringPredates(String gate, List<Scenario> scenarios, List<Finding> out) {
        for (Scenario s : scenarios) {
            boolean swungThisTick = false;   // a swing since the last wait of 1 or more, in this row
            for (Scenario.Step st : s.steps()) {
                if (st.verb() == Scenario.Verb.SWING) swungThisTick = true;
                if (st.verb() == Scenario.Verb.WAIT && Long.parseLong(st.arg().trim()) >= 1) swungThisTick = false;
                if (swungThisTick && readsResource(st)) {
                    out.add(new Finding(gate, s.row(), Rule.READ_IN_SWING_TICK, describe(st.verb(), st.arg().trim())
                            + " in a swing's own tick: the swing's cast lands a tick later, so wait at least 1 before reading"));
                }
            }
        }
    }

    /**
     * D3: THE GATES UNBOUNDED_KILL FOUND WHEN IT WAS WRITTEN (2026-11-28), by name; frozen, not re-staged here, OWED to the
     * seat's ruling. Edited by NOBODY but a ruling. Pinned, with its count, by {@code UnboundedKillLintTest}.
     */
    static final java.util.Set<String> KILL_RULE_PREDATES = java.util.Set.of("summoner");

    /** D3: a {@code kill @e[...]} selector's inside, or null for any other command. */
    private static final Pattern KILL_SELECTOR = Pattern.compile("^kill @e\\[(.*)]$");

    /** D3: an untagged, volume-less kill of an entity type: the shape UNBOUNDED_KILL flags. */
    static boolean unboundedKill(String command) {
        var m = KILL_SELECTOR.matcher(command.trim());
        if (!m.find()) return false;
        String sel = m.group(1);
        return sel.contains("type=") && !sel.contains("tag=")
                && !sel.contains("dx=") && !sel.contains("dy=") && !sel.contains("dz=");
    }

    /** UNBOUNDED_KILL over one gate: every such kill after its setup's pad step (and in every row of a pad gate). */
    static void unboundedKills(String gate, List<Scenario> scenarios, List<Finding> out) {
        if (KILL_RULE_PREDATES.contains(gate)) return;
        unboundedKillsIgnoringPredates(gate, scenarios, out);
    }

    /** The rule itself, for any gate (the predating list's own test runs it on every gate). */
    static void unboundedKillsIgnoringPredates(String gate, List<Scenario> scenarios, List<Finding> out) {
        boolean padSeen = false;
        for (Scenario s : scenarios) {
            boolean setup = s.row().equals(Scenario.SETUP);
            for (Scenario.Step st : s.steps()) {
                if (st.verb() == Scenario.Verb.PAD) padSeen = true;
                if (!padSeen || (setup && st.verb() == Scenario.Verb.PAD)) continue;
                if (st.verb() == Scenario.Verb.CMD && unboundedKill(st.arg())) {
                    out.add(new Finding(gate, s.row(), Rule.UNBOUNDED_KILL, "'" + st.arg().trim()
                            + "' kills an entity type with no tag and no volume: bound it inside the pad's box"));
                }
            }
        }
    }

    /** X6 (b): a view-setting step at most this many ticks before an act that reads his look (the seat's "two ticks"). */
    static final long VIEW_WINDOW_TICKS = 2;

    /**
     * VIEW_UNSET'S ONE NAMED EXCEPTION (the seat's U1, amendment 3 to the Strength brief, 2026-12-09): an {@code attack}
     * that follows a LIFT ({@link #isLift}) may follow it by up to this many ticks, so a driven falling hit lands mid-fall.
     * READ ({@code docs/accounts/strength-reads.md}, T1): the server ignores his movement until he acknowledges the
     * teleport, and a 3-block fall lands on fall-tick 9. Any other act, and any other turn, keeps {@link #VIEW_WINDOW_TICKS}.
     */
    static final long LIFT_ATTACK_WINDOW_TICKS = 5;

    /** A lift: {@code tp @s ~ ~<up> ~ <yaw> <pitch>}, alone, its x and z unmoved and its yaw and pitch written as numbers. */
    private static final Pattern LIFT = Pattern.compile(
            "^tp\\s+@s\\s+~\\s+~(-?\\d+(?:\\.\\d+)?)\\s+~\\s+-?\\d+(?:\\.\\d+)?\\s+-?\\d+(?:\\.\\d+)?$");

    /** U1: is this command a lift, one that raises him (above 0), keeps his x and z, and sets his yaw and pitch? */
    static boolean isLift(String cmd) {
        Matcher m = LIFT.matcher(cmd.trim());
        return m.matches() && Double.parseDouble(m.group(1)) > 0;
    }

    /**
     * X6 (b): THE GATES VIEW_UNSET FOUND WHEN IT WAS WRITTEN (2026-11-28), by name; their rows are frozen readings and are not
     * re-staged. Edited by NOBODY but a ruling. Pinned, with its count, by {@code ViewUnsetLintTest}.
     */
    static final java.util.Set<String> VIEW_RULE_PREDATES = java.util.Set.of("armor-sets", "blast-fungus", "bone-club",
            "breacher", "breacher-rework", "broken-bottle", "crystal-shard-staff", "drag-additive", "dragon-blink", "dragon-shot",
            "enchant-changes", "enchant-columns", "fight-site", "focused-beam", "held-target", "knell-beam", "legacy-b", "level",
            "living-lantern", "mage-guaranteed", "melee-cell", "mining-auto", "shatter-caps", "smolder", "solar-flare",
            "summoner", "sunder", "sword-convert", "sword-tiers", "true-tooltips", "unique-enchant-slot", "vanilla-bows");

    /** The commands that read where he looks (READ, {@code RpgCommand}: each ray-traces his eye or takes his aim). */
    private static final Pattern LOOK_COMMAND = Pattern.compile("^rpg (mobdamage|mobheal|mobinfo|apply|cast)\\b");

    /** X6 (b): a step that reads his look: a press, the stone's Q ({@code drop}), or a look-reading command. */
    static boolean readsLook(Scenario.Step step) {
        return presses(step.verb()) || step.verb() == Scenario.Verb.DROP
                || step.verb() == Scenario.Verb.RIDE_INPUT   // PR 5 (D2): the ride steers and leaps along his yaw
                || (step.verb() == Scenario.Verb.CMD && LOOK_COMMAND.matcher(step.arg().trim()).find());
    }

    /** VIEW_UNSET over one gate (X6 (b)): every look-reading step has a view set in the row at most two ticks before it. */
    static void viewSet(String gate, List<Scenario> scenarios, List<Finding> out) {
        if (VIEW_RULE_PREDATES.contains(gate)) return;
        viewSetIgnoringPredates(gate, scenarios, out);
    }

    /** The rule itself, for any gate (the predating list's own test runs it on the named gates). */
    static void viewSetIgnoringPredates(String gate, List<Scenario> scenarios, List<Finding> out) {
        for (Scenario s : scenarios) {
            long since = -1;   // ticks waited since the last view-setting step in this row; -1 before any
            boolean afterLift = false;   // U1: the last view-setting step was a lift
            for (Scenario.Step st : s.steps()) {
                if (turns(st)) {
                    since = 0;
                    afterLift = st.verb() == Scenario.Verb.CMD && isLift(st.arg());
                }
                if (st.verb() == Scenario.Verb.WAIT && since >= 0) since += Long.parseLong(st.arg().trim());
                long window = afterLift && st.verb() == Scenario.Verb.ATTACK ? LIFT_ATTACK_WINDOW_TICKS : VIEW_WINDOW_TICKS;
                if (readsLook(st) && (since < 0 || since > window)) {
                    out.add(new Finding(gate, s.row(), Rule.VIEW_UNSET, describe(st.verb(), st.arg().trim())
                            + (since < 0 ? " with no view set before it in the row" : " " + since + " ticks after the view was set,"
                            + " over " + window) + ": set his yaw and pitch (a tp with a rotation, or aim) one tick before"));
                }
            }
        }
    }

    /**
     * R2: the ticks after an {@code accessory: clear} before the accessory counts as off: one more than the reconcile pass's
     * period (READ, {@code PlayerHealthSystem.RECONCILE_PERIOD_TICKS} = 5), so the pass that stops its clock has run.
     */
    static final long ACCESSORY_SETTLE_TICKS = 6;

    /**
     * The instruction verbs that mean he must DO something before he can answer (the seat's list, 2026-11-26), IN THE
     * IMPERATIVE POSITION: opening the question or a sentence of it. CC'S CALL: the bare word matched seven asks over the
     * 51 gates and three were prose, not instructions ("Does the copy look like", "as wide as they looked", "the
     * empty-quiver click"); the alternative, the bare word, flags those too.
     */
    private static final Pattern DO_FIRST = Pattern.compile("(?i)(^|[.!?:]\\s+)(hover|right-click|click|look)\\b");

    /** Is this ask a do-something-first question whose window is under {@link SelfTestAsk#DO_FIRST_TICKS}? */
    static boolean askWindowShort(String arg) {
        return SelfTestAsk.parse(arg)
                .filter(ask -> DO_FIRST.matcher(ask.question()).find())
                .filter(ask -> ask.timeoutTicks() < SelfTestAsk.DO_FIRST_TICKS)
                .isPresent();
    }

    /** The level a step stages: the text after {@code rpg playerxp set @s}, such as {@code 13 levels}. */
    private static final Pattern LEVEL = Pattern.compile("^rpg playerxp set @s\\s+(.+)$");

    /** The level this row leaves him at: its LAST {@code rpg playerxp set @s}, or empty when it sets none. */
    static Optional<String> levelSet(Scenario s) {
        String last = null;
        for (Scenario.Step st : s.steps()) {
            if (st.verb() != Scenario.Verb.CMD) continue;
            Matcher m = LEVEL.matcher(st.arg().trim());
            if (m.matches()) last = m.group(1).trim();
        }
        return Optional.ofNullable(last);
    }

    /**
     * LEVEL_UNSTAGED over one gate, in file order. The baseline is the setup's level (none when the setup sets none, which
     * is then his own level as the run found it). A row starting at a carried level that differs from the baseline, and
     * setting none of its own, is a finding. A chained row ({@code after:}) is not: it reads what the row before it left,
     * on purpose, and SELF_STAGED already names it. CC'S CALL: the row's set may sit anywhere in the row (AS13 sets first).
     */
    private static void levelSeam(String gate, List<Scenario> scenarios, List<Finding> out) {
        String baseline = null;
        String carried = null;
        String from = Scenario.SETUP;
        for (Scenario s : scenarios) {
            Optional<String> set = levelSet(s);
            if (s.row().equals(Scenario.SETUP)) {
                baseline = set.orElse(null);
                carried = baseline;
                continue;
            }
            if (!java.util.Objects.equals(carried, baseline) && set.isEmpty() && !SelfTestStaging.chained(s)) {
                out.add(new Finding(gate, s.row(), Rule.LEVEL_UNSTAGED, "starts at level '" + carried + "', left by "
                        + from + ", not the setup's '" + baseline + "', and stages none of its own"));
            }
            if (set.isPresent()) {
                carried = set.get();
                from = s.row();
            }
        }
    }

    /**
     * LEVEL_GATED_MENU over one gate, in file order and step order, carrying the staged level across rows as the run does.
     * The level is the number of the last {@code rpg playerxp set @s <n> levels} before the step; any other form is
     * unknown, and so is "never set".
     */
    private static void levelGatedMenu(String gate, List<Scenario> scenarios, List<Finding> out) {
        Integer level = null;
        for (Scenario s : scenarios) {
            for (Scenario.Step st : s.steps()) {
                if (st.verb() != Scenario.Verb.CMD) continue;
                String c = st.arg().trim();
                Matcher m = LEVEL.matcher(c);
                if (m.matches()) {
                    Matcher n = Pattern.compile("^(\\d+)\\s+levels?$").matcher(m.group(1).trim());
                    level = n.matches() ? Integer.valueOf(n.group(1)) : null;
                    continue;
                }
                String first = (c.startsWith("/") ? c.substring(1) : c).split("\\s+", 2)[0].toLowerCase(java.util.Locale.ROOT);
                for (io.github.butterflysmp.rpg.paper.menu.NexusScreens.Screen screen
                        : io.github.butterflysmp.rpg.paper.menu.NexusScreens.Screen.values()) {
                    // NexusScreens.Screen.unlockLevel(): the station's level, or 1 for an ungated screen, which any level meets.
                    int needs = screen.unlockLevel();
                    if (!screen.command().equals(first) || needs <= 1) continue;
                    if (level == null) {
                        out.add(new Finding(gate, s.row(), Rule.LEVEL_GATED_MENU, "'" + first + "' needs level " + needs
                                + ", and no level is staged"));
                    } else if (level < needs) {
                        out.add(new Finding(gate, s.row(), Rule.LEVEL_GATED_MENU, "'" + first + "' needs level " + needs
                                + ", and the staged level is " + level));
                    }
                }
            }
        }
    }

    /**
     * L2: THE ONE LIST OF HELD-ITEM COMMANDS THAT RUN LATER. READ, {@code RpgCommand}: exactly three of its handlers hop
     * through {@code adapters.scheduler().onEntity(player, …)} and touch the hand or the inventory there: {@code enchant}
     * (every op: show, pool, rollstats, clear, candidate, level, active, …; each reads {@code getItemInMainHand()} in the
     * task), {@code durability} (damage, repair, set; the same), and {@code refresh} ({@code GearRefresher.refresh} over
     * his inventory). No other command class hops (READ by grep over {@code paper/.../command/}).
     */
    static boolean readsHeldLater(String cmd) {
        return readsHeldLaterImpl(cmd);
    }

    /** MOB_ACT_UNSTAGED: a vanilla {@code summon} that leaves the mob its AI and names no attack_damage. */
    static boolean mobActsUnstaged(String cmd) {
        String c = cmd.trim().toLowerCase(java.util.Locale.ROOT);
        if (!c.startsWith("summon ")) return false;
        boolean frozen = c.replace(" ", "").contains("noai:1b") || c.replace(" ", "").contains("noai:true");
        return !frozen && !c.contains("attack_damage");
    }

    /**
     * X1: the entity selectors that name a shipped summon, one per summon entity (`SummonLintSelectorsTest` pins it equal to
     * the shipped summons' entities). CC'S CALL: a fixed list, so the lint stays pure (the alternative: pass the registry).
     */
    static final java.util.Set<String> SUMMON_SELECTORS = java.util.Set.of("type=minecraft:wolf",
            "type=minecraft:blaze",   // GATE-blaze-lantern, 2026-12-01: the Blaze Lantern's Blaze
            "type=minecraft:iron_golem",   // GATE-mini-golem, 2026-12-01: the Mini Golem Seeds' golem
            "type=minecraft:guardian",   // R2, 2026-12-18: the Voidren Eye
            "type=minecraft:pig",   // 2026-12-22: the Beehive's hive (its invisible body). No gate names this selector (grep, 2026-12-22)
            "type=minecraft:bee");   // 2026-12-22 (u7/be-bees): the Beehive's bees. No gate names this selector (grep, 2026-12-22)

    /**
     * X1: THE GATES SUMMON_UNSTAGED FOUND WHEN {@code type=minecraft:guardian} JOINED {@link #SUMMON_SELECTORS} (R2, the
     * Voidren Eye, 2026-12-18; the seat's amendment 1 to brief R2), by name; frozen, not re-staged here. Each is a scenario
     * that predates the Voidren Eye and sweeps vanilla guardians in its SETUP
     * ({@code kill @e[type=minecraft:guardian,distance=..64,tag=!selftest]}): a bestiary sweep of a vanilla type that
     * happens to be a summon's entity, not a read of a summon. The rule is NOT relaxed for that shape (the seat's ruling);
     * these gates are named instead. Edited by NOBODY but a ruling. Pinned, with its count and its one finding per gate, by
     * {@code SummonUnstagedLintTest}. EXECUTED at the base {@code 33d56347}: 0 SUMMON_UNSTAGED findings over all 99 gates;
     * with the guardian selector, exactly these five, each its setup's guardian sweep.
     */
    static final java.util.Set<String> SUMMON_RULE_PREDATES = java.util.Set.of("breacher", "breacher-rework", "knell-beam",
            "living-lantern", "vanilla-bows");

    /** SUMMON_UNSTAGED alone, for any gate, the predating list ignored (the predating list's own test runs it). */
    static List<Finding> summonUnstagedIgnoringPredates(String gate, List<Scenario> scenarios) {
        List<Finding> all = new ArrayList<>();
        for (Scenario s : scenarios) row(gate, s, Optional.empty(), false, all);
        return all.stream().filter(f -> f.rule() == Rule.SUMMON_UNSTAGED).toList();
    }

    /** X1: does this step read a summon: a {@code probe_summon}, or a command whose selector names a summon's entity. */
    static boolean usesSummon(Scenario.Verb v, String a) {
        if (v == Scenario.Verb.PROBE_SUMMON) return true;
        if (v == Scenario.Verb.MOUNT || v == Scenario.Verb.PROBE_RIDE) return true;   // PR 5 (D2): each reads his summon
        if (v == Scenario.Verb.PROBE_BITE_SWEEP) return true;   // ride/l-probes: it reads his summon's bite clock
        return v == Scenario.Verb.CMD && SUMMON_SELECTORS.stream().anyMatch(a::contains);
    }

    static boolean isPositiveNumber(String a) {
        try {
            return Double.parseDouble(a.trim()) > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean readsHeldLaterImpl(String cmd) {
        String c = cmd.trim();
        return c.startsWith("rpg enchant ") || c.equals("rpg enchant") || c.startsWith("rpg durability ")
                || c.equals("rpg durability") || c.equals("rpg refresh") || c.startsWith("rpg refresh ");
    }

    /**
     * L1's other half: the steps that change the held item or the inventory AT ONCE, in the pass they run in (READ,
     * {@code SelfTestDrivers}): {@code hold} and {@code hold_only} (the slot), {@code clear_inventory}, {@code drop}
     * ({@code Player#dropItem}), {@code click}, {@code click_material} and {@code shift_click} (a menu moves items); and the
     * commands {@code rpg give}, vanilla {@code give}, {@code clear} and {@code item}, and {@code rpg gearscore} (it writes
     * the held item at once: READ, it does not hop). A scheduled command is NOT a changer: it queues behind the read.
     */
    static boolean changesHeld(Scenario.Verb v, String arg) {
        return switch (v) {
            case HOLD, HOLD_ONLY, CLEAR_INVENTORY, DROP, CLICK, CLICK_RIGHT, CLICK_MATERIAL, SHIFT_CLICK -> true;
            case SHIFT_CLICK_MATERIAL -> true;   // D2, GATE-fourth-update (2026-12-19): a menu moves the stack
            case CMD -> {
                String c = arg.trim();
                yield c.startsWith("rpg give ") || c.startsWith("give ") || c.startsWith("clear ") || c.equals("clear")
                        || c.startsWith("item ") || c.startsWith("rpg gearscore ");
            }
            default -> false;
        };
    }

    record Finding(String gate, String row, Rule rule, String detail) {
        String line() {
            return "LINT " + gate + "#" + row + " " + rule + " " + detail;
        }
    }

    /** A summon's offset from where the row stands him, and its scoreboard tags. */
    record Summon(double dx, double dy, double dz, List<String> tags) {}

    private static final Pattern SUMMON = Pattern.compile(
            "^summon\\s+\\S+\\s+(~\\S*)\\s+(~\\S*)\\s+(~\\S*)(?:\\s+(.*))?$");
    private static final Pattern TAGS = Pattern.compile("Tags:\\[([^\\]]*)\\]");
    private static final Pattern QUOTED = Pattern.compile("\"([^\"]*)\"");
    /** A {@code tp} that carries a rotation: {@code tp @s <x> <y> <z> <yaw> <pitch>}, alone or after {@code run}. */
    private static final Pattern TP_TURN = Pattern.compile("(?:^|\\s)tp\\s+@s\\s+\\S+\\s+\\S+\\s+\\S+\\s+\\S+\\s+\\S+");
    /**
     * A {@code rotate @s <yaw> <pitch>} (PR 5, 2026-12-08): it turns him with NO teleport, so it is the one view-setting
     * step that keeps him in a saddle. READ, the server jar: {@code RotateCommand.rotate} calls
     * {@code Entity.forceSetRotation}, which on a {@code ServerPlayer} sets the rotation and sends
     * {@code ClientboundPlayerRotationPacket}; neither calls {@code stopRiding}. A {@code tp} or an {@code aim}
     * ({@code teleportAsync}) is a teleport, which a ride must not be put through.
     */
    private static final Pattern ROTATE_TURN = Pattern.compile("^rotate\\s+@s\\s+\\S+\\s+\\S+$");
    private static final Pattern CANDIDATE = Pattern.compile("^rpg enchant candidate\\s+(\\d+)\\s+\\S+$");

    /** A relative summon's offset and tags; empty for anything but {@code summon <type> ~ ~ ~ [nbt]}. */
    static Optional<Summon> summon(String cmd) {
        Matcher m = SUMMON.matcher(cmd.trim());
        if (!m.matches()) return Optional.empty();
        double[] d = new double[3];
        for (int i = 0; i < 3; i++) {
            String rel = m.group(i + 1).substring(1);
            try {
                d[i] = rel.isEmpty() ? 0 : Double.parseDouble(rel);
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
        }
        List<String> tags = new ArrayList<>();
        if (m.group(4) != null) {
            Matcher t = TAGS.matcher(m.group(4));
            if (t.find()) {
                Matcher q = QUOTED.matcher(t.group(1));
                while (q.find()) tags.add(q.group(1));
            }
        }
        return Optional.of(new Summon(d[0], d[1], d[2], List.copyOf(tags)));
    }

    /** A step that turns him: an aim of any kind, a return to the run's start, or a {@code tp} with a rotation. */
    static boolean turns(Scenario.Step step) {
        return switch (step.verb()) {
            case AIM, AIM_BLOCK, AIM_PATCH, AIM_SHAPE, RETURN -> true;
            case CMD -> TP_TURN.matcher(step.arg().trim()).find() || step.arg().contains(" facing ")
                    || ROTATE_TURN.matcher(step.arg().trim()).matches();   // PR 5: the turn that keeps him in a saddle
            default -> false;
        };
    }

    /** A step that presses: fires, swings, attacks, digs or shoots, reading his facing as it stands. */
    static boolean presses(Scenario.Verb verb) {
        return switch (verb) {
            case USE, RELOAD, RELEASE, SWING, ATTACK, DIG, STRIKE_LOOK, SHOOT_ARROW -> true;
            default -> false;
        };
    }

    /** Every finding in one gate's scenarios, in file order (setup first, as the loader puts it). */
    static List<Finding> lint(String gate, List<Scenario> scenarios) {
        List<Finding> out = new ArrayList<>();
        Optional<SelfTestPreflight.Box> box = Optional.empty();
        boolean pad = false;
        for (Scenario s : scenarios) {
            if (!s.row().equals(Scenario.SETUP)) continue;
            for (Scenario.Step st : s.steps()) {
                if (st.verb() == Scenario.Verb.PREFLIGHT) box = SelfTestPreflight.parse(st.arg());
                if (st.verb() == Scenario.Verb.PAD) pad = true;
            }
        }
        // THE PAD (the seat's P9, 2026-11-23): a gate that stands on it measures, and summons, only inside its interior.
        if (pad && box.isPresent()) {
            SelfTestPreflight.Box b = box.get();
            if (!SelfTestPadShape.inInterior(b.x1(), b.z1()) || !SelfTestPadShape.inInterior(b.x2(), b.z2())) {
                out.add(new Finding(gate, Scenario.SETUP, Rule.GROUND, "the preflight's " + b.label()
                        + " is not inside the pad's interior"));
            }
        }
        boolean anySummon = false;
        for (Scenario s : scenarios) {
            anySummon |= row(gate, s, box, pad, out);
        }
        // X1's predating gates (R2 amendment 1, 2026-12-18): SUMMON_UNSTAGED is not reported for them, as each other
        // rule's predating gates are skipped; SummonUnstagedLintTest pins what the rule finds in them.
        if (SUMMON_RULE_PREDATES.contains(gate)) out.removeIf(f -> f.rule() == Rule.SUMMON_UNSTAGED);
        if (anySummon && box.isEmpty()) {
            out.add(new Finding(gate, Scenario.SETUP, Rule.GROUND, "the gate summons mobs and declares no preflight"));
        }
        levelSeam(gate, scenarios, out);
        levelGatedMenu(gate, scenarios, out);
        accessoryStaged(gate, scenarios, out);
        accessoryArmedAtClear(gate, scenarios, out);
        padFirst(gate, scenarios, out);
        viewSet(gate, scenarios, out);
        unboundedKills(gate, scenarios, out);
        swingTickReads(gate, scenarios, out);
        return List.copyOf(out);
    }

    /**
     * A setup that BEGINS with {@code pad:}. The one predicate both PAD_FIRST and the run's refusal ask (the seat's V7 (e),
     * {@link SelfTestGateList#padRefusal}), so the lint and the refusal cannot disagree about which gates predate the pad.
     */
    static boolean beginsWithPad(Scenario setup) {
        return !setup.steps().isEmpty() && setup.steps().getFirst().verb() == Scenario.Verb.PAD;
    }

    /** PAD_FIRST over one gate: its setup's FIRST step is {@code pad:}. */
    static void padFirst(String gate, List<Scenario> scenarios, List<Finding> out) {
        for (Scenario s : scenarios) {
            if (!s.row().equals(Scenario.SETUP)) continue;
            if (!beginsWithPad(s)) {
                out.add(new Finding(gate, s.row(), Rule.PAD_FIRST, "the setup does not begin with pad: what runs before a pad"
                        + " step runs on his own ground"));
            }
        }
    }

    /** ACCESSORY_ARMED_AT_CLEAR over one gate: no {@code clear_state}, and no row end, while armed and targeted. */
    static void accessoryArmedAtClear(String gate, List<Scenario> scenarios, List<Finding> out) {
        for (Scenario s : scenarios) {
            if (s.row().equals(Scenario.SETUP)) continue;
            boolean armed = false;
            boolean targeted = false;
            long settling = -1;   // ticks waited since the last accessory: clear while armed; -1 when none is pending
            boolean reported = false;   // one finding per row: the first place it is armed and targeted
            for (Scenario.Step st : s.steps()) {
                String a = st.arg().trim();
                if (st.verb() == Scenario.Verb.MOB_TARGET) targeted = true;
                if (st.verb() == Scenario.Verb.ACCESSORY && a.startsWith("equip")) {
                    armed = true;
                    settling = -1;
                }
                if (st.verb() == Scenario.Verb.ACCESSORY && a.equals("clear") && armed) settling = 0;
                if (st.verb() == Scenario.Verb.WAIT && settling >= 0) {
                    settling += Long.parseLong(a);
                    if (settling >= ACCESSORY_SETTLE_TICKS) {
                        armed = false;
                        settling = -1;
                    }
                }
                if (st.verb() == Scenario.Verb.CLEAR_STATE && armed && targeted && !reported) {
                    reported = true;
                    out.add(new Finding(gate, s.row(), Rule.ACCESSORY_ARMED_AT_CLEAR, "'clear_state' with an accessory "
                            + "equipped and a mob staged targeting him: take it off first (accessory: clear, then wait: "
                            + ACCESSORY_SETTLE_TICKS + ")"));
                }
            }
            if (armed && targeted && !reported) {
                out.add(new Finding(gate, s.row(), Rule.ACCESSORY_ARMED_AT_CLEAR, "the row ends with an accessory equipped "
                        + "and a mob staged targeting him: take it off first (accessory: clear, then wait: "
                        + ACCESSORY_SETTLE_TICKS + ")"));
            }
        }
    }

    /** ACCESSORY_UNSTAGED over one gate: every equip is preceded, in its own row, by class, clear and a level. */
    static void accessoryStaged(String gate, List<Scenario> scenarios, List<Finding> out) {
        for (Scenario s : scenarios) {
            if (s.row().equals(Scenario.SETUP)) continue;
            boolean classSet = false;
            boolean cleared = false;
            boolean level = false;
            for (Scenario.Step st : s.steps()) {
                String a = st.arg().trim();
                if (st.verb() == Scenario.Verb.CLASS) classSet = true;
                if (st.verb() == Scenario.Verb.ACCESSORY && a.equals("clear")) cleared = true;
                if (st.verb() == Scenario.Verb.CMD && LEVEL.matcher(a).matches()) level = true;
                if (st.verb() == Scenario.Verb.ACCESSORY && a.startsWith("equip")) {
                    List<String> missing = new ArrayList<>();
                    if (!classSet) missing.add("class");
                    if (!cleared) missing.add("accessory: clear");
                    if (!level) missing.add("a level (rpg playerxp set @s <n> levels)");
                    if (!missing.isEmpty()) {
                        out.add(new Finding(gate, s.row(), Rule.ACCESSORY_UNSTAGED, "'" + a + "' before the row stages "
                                + String.join(", ", missing)));
                    }
                }
            }
        }
    }

    /** One row's findings, added to {@code out}; true when the row summons anything. */
    private static boolean row(String gate, Scenario s, Optional<SelfTestPreflight.Box> box, boolean pad, List<Finding> out) {
        String r = s.row();
        boolean cleared = false;
        boolean turned = false;
        boolean held = false;
        boolean turnPending = false;
        boolean summoned = false;
        boolean pressed = false;
        boolean clearedState = false;   // X1: clear_state seen in this row
        boolean castOwn = false;        // X1: a use after that clear_state: the row's own summon
        int enchantSlots = -1;   // unknown until a clear, then the slots the dev command has built
        String heldReadPending = null;   // L1: the last scheduled held-item command not yet followed by a wait
        Map<String, double[]> mobs = new HashMap<>();
        for (Scenario.Step st : s.steps()) {
            String a = st.arg().trim();
            Scenario.Verb v = st.verb();
            if (heldReadPending != null && changesHeld(v, a)) {
                out.add(new Finding(gate, r, Rule.HELD_READ_THEN_CHANGE, describe(v, a) + " after '" + heldReadPending
                        + "' with no wait: the read runs a tick later (scheduler.onEntity) and would see the changed hand"));
                heldReadPending = null;   // one finding per read
            }
            if (v == Scenario.Verb.WAIT && Long.parseLong(a) >= 1) heldReadPending = null;
            if (v == Scenario.Verb.CMD && readsHeldLater(a)) heldReadPending = a;
            if (v == Scenario.Verb.CMD && mobActsUnstaged(a)) {
                out.add(new Finding(gate, r, Rule.MOB_ACT_UNSTAGED, "'" + a + "' lets a mob act with no staged attack_damage"));
            }
            if (v == Scenario.Verb.PROBE_SUMMON && !isPositiveNumber(a)) {
                out.add(new Finding(gate, r, Rule.PROBE_SUMMON_REACH, "probe_summon '" + a + "' names no reach"));
            }
            if (v == Scenario.Verb.AFTER) {
                out.add(new Finding(gate, r, Rule.SELF_STAGED, "chains on " + a + ": it reads what that row left"));
            }
            if (v == Scenario.Verb.ASK && askWindowShort(a)) {
                out.add(new Finding(gate, r, Rule.ASK_WINDOW_SHORT, "an ask that has him act first waits "
                        + SelfTestAsk.parse(a).orElseThrow().timeoutTicks() + " ticks, under " + SelfTestAsk.DO_FIRST_TICKS));
            }
            if (v == Scenario.Verb.CLEAR_INVENTORY) cleared = true;
            // X1 (the seat, 2026-11-25): a summon the row reads is one the row cast itself, after clearing any it carried.
            if (v == Scenario.Verb.CLEAR_STATE) clearedState = true;
            if (v == Scenario.Verb.USE && clearedState) castOwn = true;
            if (!castOwn && usesSummon(v, a)) {
                out.add(new Finding(gate, r, Rule.SUMMON_UNSTAGED, describe(v, a)
                        + ": reads a summon with no cast of its own earlier in the row (clear_state, then use)"));
            }
            if (v == Scenario.Verb.HOLD && a.equals("empty") && !cleared) {
                out.add(new Finding(gate, r, Rule.HOTBAR, "hold: empty before clear_inventory"));
            }
            if (v == Scenario.Verb.CMD && a.startsWith("rpg give ") && !cleared) {
                out.add(new Finding(gate, r, Rule.HOTBAR, "'" + a + "' before clear_inventory"));
            }
            if ((v == Scenario.Verb.HOLD || v == Scenario.Verb.HOLD_ONLY) && !a.equals("empty")) held = true;
            // V7 (a) (the seat, 2026-11-27): every pad gate's pad step clears his accessory slots, so a row that wants an
            // accessory EQUIPS IT ITSELF, from an item it holds in the row (the equip takes the main hand), never one carried.
            if (v == Scenario.Verb.ACCESSORY && a.startsWith("equip") && !held) {
                out.add(new Finding(gate, r, Rule.SELF_STAGED, "'accessory: " + a + "' before the row holds an item of its"
                        + " own: a row that wants an accessory gives, holds and equips it itself"));
            }
            if (v == Scenario.Verb.WAIT && Long.parseLong(a) >= 1) turnPending = false;
            if (turns(st)) {
                turned = true;
                turnPending = true;
            }
            if (v == Scenario.Verb.CMD) {
                if (a.equals("rpg enchant clear")) enchantSlots = 0;
                Matcher c = CANDIDATE.matcher(a);
                if (c.matches() && enchantSlots >= 0) {
                    int slot = Integer.parseInt(c.group(1));
                    if (slot > enchantSlots) {
                        out.add(new Finding(gate, r, Rule.ENCHANT_ORDER, "'" + a + "' after rpg enchant clear: the item"
                                + " has " + enchantSlots + " slot(s), and only slot " + enchantSlots + " can be added"));
                    } else {
                        enchantSlots = Math.max(enchantSlots, slot + 1);
                    }
                }
                Optional<Summon> sm = summon(a);
                if (sm.isPresent()) {
                    summoned = true;
                    Summon m = sm.get();
                    for (String tag : m.tags()) mobs.put(tag, new double[] {m.dx(), m.dy(), m.dz()});
                    if (box.isPresent() && !inside(box.get(), m)) {
                        out.add(new Finding(gate, r, Rule.GROUND, "summon at " + fmt(m.dx()) + " east " + fmt(m.dz())
                                + " south, outside the preflight's " + box.get().label()));
                    }
                    if (pad && !SelfTestPadShape.inInterior((int) Math.floor(m.dx()), (int) Math.floor(m.dz()))) {
                        out.add(new Finding(gate, r, Rule.GROUND, "summon at " + fmt(m.dx()) + " east " + fmt(m.dz())
                                + " south, outside the pad's interior"));
                    }
                }
            }
            if (v == Scenario.Verb.SPAWN) {
                summoned = true;
                SelfTestSpawn.parse(a).ifPresent(spec -> mobs.put(spec.tag(), new double[] {0, 0, 0}));
            }
            if (presses(v)) {
                if (turnPending) {
                    out.add(new Finding(gate, r, Rule.TURN_THEN_PRESS, v.name().toLowerCase(Locale.ROOT)
                            + " in the same pass as the turn before it: wait at least 1 tick between"));
                }
                if (!pressed && !turned) {
                    out.add(new Finding(gate, r, Rule.SELF_STAGED, "presses without turning him in the row"));
                }
                if (!pressed && !held) {
                    out.add(new Finding(gate, r, Rule.SELF_STAGED, "presses without holding a weapon in the row"));
                }
                pressed = true;
            }
            if (v == Scenario.Verb.PROBE || v == Scenario.Verb.AIM) {
                String tag;
                int reach;
                if (v == Scenario.Verb.PROBE) {
                    Optional<SelfTestStaging.ProbeArg> pa = SelfTestStaging.probeArg(a);
                    if (pa.isEmpty()) continue;   // the loader refuses it by name
                    tag = pa.get().tag();
                    reach = pa.get().reach();
                } else {
                    tag = a;
                    reach = SelfTestStaging.PROBE_DEFAULT_REACH;
                }
                double[] d = mobs.get(tag);
                if (d == null) {
                    out.add(new Finding(gate, r, Rule.SELF_STAGED, v.name().toLowerCase(Locale.ROOT) + " " + tag
                            + ": no mob of that tag was summoned in the row"));
                } else {
                    double far = Math.max(Math.abs(d[0]), Math.max(Math.abs(d[1]), Math.abs(d[2])));
                    if (far + 1 > reach) {
                        out.add(new Finding(gate, r, Rule.PROBE_REACH, v.name().toLowerCase(Locale.ROOT) + " " + tag
                                + ": " + fmt(far) + " out, reach " + reach + " (one block of margin)"));
                    }
                }
            }
        }
        return summoned;
    }

    /** A step as the finding names it: the verb, and for a command its text. */
    private static String describe(Scenario.Verb v, String a) {
        return v == Scenario.Verb.CMD ? "'" + a + "'" : v.name().toLowerCase(Locale.ROOT);
    }

    private static boolean inside(SelfTestPreflight.Box b, Summon m) {
        return m.dx() >= b.x1() && m.dx() <= b.x2() && m.dz() >= b.z1() && m.dz() <= b.z2();
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }
}
