package io.github.butterflysmp.rpg.paper.selftest;

import java.util.List;

/**
 * One gate row's scenario: the steps the instrument drives, keyed by the gate's OWN row id
 * ({@code GATE-withered-shortbow.md}'s {@code ### WB2} is {@code withered-shortbow}/{@code WB2}).
 *
 * <p>A {@code record} is a class whose fields are fixed at construction and which gets {@code equals},
 * {@code hashCode} and accessors ({@code gate()}, {@code row()}, {@code steps()}) for free.
 *
 * <p>{@link #SETUP} is not a row: it is the gate file's {@code setup:} block, run once before that gate's first row.
 */
public record Scenario(String gate, String row, List<Step> steps) {

    public static final String SETUP = "setup";

    public Scenario {
        steps = List.copyOf(steps);
    }

    /** Where the scenario is written, as the START line names it: {@code selftest/GATE-level.yml#WD1}. */
    public String source() {
        return "selftest/GATE-" + gate + ".yml#" + row;
    }

    /** One step. {@code arg} is the YAML scalar as written; each {@link Verb} says what it means. */
    public record Step(Verb verb, String arg) {}

    /**
     * The fixed vocabulary. Each verb is implemented ONCE, in {@link SelfTestDrivers}, and the drivers are the only
     * code that reaches a shipped path. A row is added in YAML; a verb is added in Java.
     */
    public enum Verb {
        /** {@code Player#performCommand}: the server's one Brigadier dispatcher, as typed. Logged as a CMD line. */
        CMD,
        /** Real ticks on the player's own scheduler. The only way a scenario waits. */
        WAIT,
        /** Turn {@code /rpg mobtrace} ON (it has no setter; the toggle is read back). */
        TRACE,
        /** {@code Player#attack} on the nearest entity carrying this scoreboard tag. */
        ATTACK,
        /**
         * Turn the player's EYE to the eye of the nearest living entity carrying this tag ({@link SelfTestAim}).
         * Not {@code tp … facing entity … eyes}: a player's command source anchors at the FEET, so that aims 1.62 high.
         */
        AIM,
        /** A synthetic {@code PlayerInteractEvent RIGHT_CLICK_AIR, HAND} into every listener, ours included. */
        USE,
        /** A synthetic {@code PlayerArmSwingEvent(HAND)}: the stone's Left. */
        SWING,
        /**
         * {@code HumanEntity#resetCooldown} alone (GATE-bone-club, 2026-11-26): the attack-strength reset a real click's arm
         * swing does on the server ({@code ServerPlayer.swing} → {@code resetAttackStrengthTicker}). Logs
         * {@code DRIVE reset_charge cooldown=<before>-><after>}.
         *
         * <p><b>A DOCUMENTED NO-OP AFTER AN {@code attack} (CORRECTED 2026-11-26, the seat's R3).</b> This said that
         * {@code ATTACK}'s {@code Player#attack} does not reset the ticker. FALSE: the boot of {@code 1f447197} read every
         * {@code reset_charge} line as {@code 0.0200->0.0200}, and READ (javap, the pinned 26.1.2 build 74 server jar):
         * {@code Player.attack} offset 124 calls {@code onAttack(target)}, and Paper's {@code Player.onAttack} fires
         * {@code PlayerAttackEntityCooldownResetEvent} and, unless it is cancelled, calls
         * {@code resetOnlyAttackStrengthTicker()} ({@code attackStrengthTicker = 0}). The first READ searched
         * {@code attack}'s own body for {@code resetAttackStrengthTicker} and missed a reset one call down under another
         * (Paper's) name. KEPT (CC'S CALL, accepted): the rows that use it read its {@code before->after} as the witness
         * that the hit itself reset the charge, and the next hit's {@code charge=} is still the time since that hit.
         */
        RESET_CHARGE,
        /**
         * {@code <tag>}: a synthetic {@code PlayerInteractAtEntityEvent(HAND)} on the nearest entity carrying the tag, into
         * every listener (GATE-bone-club M2, 2026-11-26). It is the event a real right click on an entity raises (READ:
         * {@code ServerGamePacketListenerImpl.handleInteract}), but nothing vanilla follows it: no {@code interactOn}, so no
         * {@code mobInteract}. It reads the SERVER'S VERDICT only, as {@link #USE} does:
         * {@code INTERACT result cancelled=<b> tamed=<b|-> held=<item> amount=<n>}, read after every listener ran.
         */
        INTERACT_ENTITY,
        /** {@code HumanEntity#dropItem(false)}: the Q key's own {@code ServerPlayer.drop}. */
        DROP,
        /** Select a hotbar slot holding this ({@code stone}, {@code empty} or a weapon id), firing {@code PlayerItemHeldEvent}. */
        HOLD,
        /**
         * A weapon id: leave ONLY that weapon in the hotbar, held. Every other hotbar item is MOVED into an empty slot of
         * the main inventory (9-35), never dropped or destroyed; the weapon is found anywhere in the inventory, put in
         * hotbar slot 0 and selected through {@code PlayerItemHeldEvent}, as {@link #HOLD} does. With too few empty
         * slots the row is SKIPPED by name. The gate-boundary restore and the run's restore put the whole inventory
         * back. Added 2026-11-22 (the seat's brief, PR 1): {@code GATE-knell-beam.md} HF1R2 sampled the Knell Beam
         * from slot 1 when the row meant the staff in slot 0.
         */
        HOLD_ONLY,
        /** Log the held slot and the held item's weapon id, {@code HELDID slot=<n> item=<id>}: cheap, for a long wait's ends. */
        PROBE_HELD,
        /** GATE-armor-sets (2026-11-25): log each worn slot, {@code ARMOR slot=<HEAD|CHEST|LEGS|FEET> item=<id> damage=<d> max=<m> broken=<b>}. */
        PROBE_ARMOR,
        /**
         * {@code "held"} or {@code "<slot 0-40>"} (GATE-third-update, the seat's G11, 2026-12-18): READ-ONLY. One line for
         * the item in that inventory slot: its id, material, which of our gear tags it carries, its VANILLA enchantments at their levels, its
         * damage and whether vanilla's enchantment lines are hidden ({@link SelfTestEnchantProbe#line}). Changes nothing.
         */
        PROBE_ENCHANTS,
        /**
         * One LEFT-CLICK as the shipped left-click handler takes it: {@code WeaponLeftClickListener.swing}, the same method
         * its {@code PlayerArmSwingEvent(HAND)} handler calls, on the player's own thread. So a quiver weapon RELOADS (or
         * refuses, with its notice) on the shipped path. It SKIPS the event, its main-hand check and the arm-swing animation (an AUTO
         * reading of the server, never the client). Logged {@code DRIVE reload}. Added 2026-11-22 (the Breacher's brief,
         * PR 2): a reload was only Ben's input before (GATE-deft-hands.md DH2, DH4). ON A BOW IT REFUSES, loudly, and skips its
         * row with the reason (2026-12-23: bows no longer reload).
         */
        RELOAD,
        /**
         * {@code <ticks>} (the Ranger rework's N6, 2026-12-05): RELEASE the bow in his main hand as though he had held its
         * draw for that many ticks. Enters at {@code RpgListeners.releaseBow}, the method the
         * {@code PlayerStopUsingItemEvent} handler calls with {@code getTicksHeldFor()}, so everything past the ticks is
         * a real release's: the force, the shot, the rounds. It never starts or touches vanilla's use state, so it
         * witnesses neither his client's draw nor vanilla's ammunition gate. Logs {@code DRIVE release weapon=<id>
         * ticks=<n>}.
         */
        RELEASE,
        /**
         * {@code <material>}: count that vanilla item in the player's STORAGE slots (the slots a reload draws from,
         * {@code getStorageContents()}), {@code ITEMS material=<m> count=<n> gear=<n> slots=<i:n,...> nexus=<n>}. Gear
         * of that material is counted and marked {@code gear=<n>}. Added 2026-11-22 (the Breacher's brief, PR 2): what
         * a reload took.
         *
         * <p>{@code nexus=<n>} (S12, 2026-12-06, owed by GATE-ranger-rework's notes): how many of {@code count} are the
         * Nexus item itself (its quiver MIRROR is arrows), found by its tag. {@code count} still INCLUDES them, so every
         * line a frozen gate binds reads as it did; the new field is appended at the END for that reason. His own items
         * are {@code count - nexus}.
         */
        PROBE_ITEMS,
        /**
         * {@code off} or {@code restore} (S9, 2026-12-06): stage the stored {@code starEnabled} field of his live profile.
         * {@code off} remembers the field's current value and writes {@code false} through
         * {@code ProfileService.setStarEnabled}; {@code restore} writes back what {@code off} remembered ({@code true}
         * when the file had no key, since a write cannot put an absence back; both read as on, and since S9 nothing reads
         * either). Logs {@code STARFIELD set=<off|restore> before=<true|false|absent> wrote=<true|false> ok=<bool>}.
         * Exists so a gate can show that a stored OFF is read as ON: the always-on rule is an absence in code.
         */
        STAR_FIELD,
        /**
         * Log the Nexus item, found by its TAG anywhere in his inventory: {@code NEXUS slot=<i> material=<m> amount=<n>},
         * or {@code NEXUS none}. The star or its quiver MIRROR (2026-11-22, GATE-vanilla-bows): which, and how many.
         */
        PROBE_NEXUS,
        /** A synthetic left {@code InventoryClickEvent} on the open menu's first slot whose name starts with this text. */
        CLICK,
        /** The same, on the first slot of this material. */
        CLICK_MATERIAL,
        /**
         * {@link #CLICK} with a RIGHT click ({@code InventoryClickEvent RIGHT PICKUP_HALF}), on the one slot whose name starts
         * with the label (ambiguity refused, as {@code click:}'s). Added 2026-12-03 (the Catalogue): a filter button's
         * right click is "previous", and only a right click reads it.
         */
        CLICK_RIGHT,
        /**
         * {@code "<top|bottom> <weapon id>"}: a synthetic {@code InventoryClickEvent SHIFT_LEFT MOVE_TO_OTHER_INVENTORY}
         * on the first slot of that half of the open view holding that weapon. {@code MenuRouting} PERFORMS a shift-move
         * itself ({@code shiftMove}: clear the source, write the destination), so this moves the item for real, on the
         * shipped path; a plain left place is only PERMITTED and would be applied by nothing. GATE-nexus-back.md: an
         * item into a menu's input slot, and back out of a vault cell.
         */
        SHIFT_CLICK,
        /**
         * {@code "<material>"} (GATE-fourth-update, the seat's amendment 1, driver D2, 2026-12-19): the same
         * {@code InventoryClickEvent SHIFT_LEFT MOVE_TO_OTHER_INVENTORY} as {@link #SHIFT_CLICK}, on the first slot of the
         * view's BOTTOM half (his own inventory) holding a stack of that vanilla material that carries no persistent key of
         * ours, so {@code MenuRouting.shiftMove} moves the whole stack into the open menu ({@link SelfTestShiftMaterial}).
         * The Anvil screen's repair material (#605). Logs {@code DRIVE shift-click-material ...}.
         */
        SHIFT_CLICK_MATERIAL,
        /**
         * {@code "<dx> <dy> <dz>"} (GATE-fourth-update, the seat's amendment 1, driver D1, 2026-12-19): break the ONE block
         * at that offset from his block with his main-hand item, through {@code Player#breakBlock}, which reaches
         * {@code ServerPlayerGameMode.destroyBlock}: {@code BlockBreakEvent}, then vanilla's block wear
         * ({@code ItemStack.mineBlock}) and the drops. It skips the dig time, the reach check, the client's dig packets,
         * {@code BlockDamageEvent} and the swing ({@link SelfTestBreakBlock}). Logs {@code DRIVE break_block ...}.
         */
        BREAK_BLOCK,
        /** {@code Player#closeInventory}. */
        CLOSE,
        /** Log the open screen ({@code menu}) or the held item ({@code held}): names, lore, colours as the server built them. */
        DUMP,
        /**
         * {@code "<tag>"} or {@code "<tag> <reach>"}: log every entity within the reach (16 when none is written; 1-64)
         * carrying this tag: uuid, type, custom HP, fire ticks, distance. The reach is the scenario's to state since
         * 2026-11-23 (the seat's rule 4): EC8's F stood 30 out and a reach of 16 could never read it.
         */
        PROBE,
        /** Log the inventory slots holding this weapon id. */
        PROBE_INVENTORY,
        /** {@code "<MATERIAL> dx1 dy1 dz1 dx2 dy2 dz2"}: count that block in a box relative to the player's block. */
        PROBE_BLOCKS,
        /** {@code "<entity type> <radius>"}: count those entities near the player. */
        PROBE_ENTITIES,
        /**
         * {@code "<entity type> <radius>"}: log each of those entities' position RELATIVE TO THE PLAYER'S FEET, so a
         * sample taken each tick shows where a body was last seen (GATE-legacy-b.md LB5's impact witness).
         */
        PROBE_POSITIONS,
        /**
         * Log the PLAYER'S own state, which {@link #PROBE} cannot see ({@code getNearbyEntities} excludes the
         * player): custom HP, feet, on-ground, fall distance. GATE-sunder.md's fall-damage and landing rows read it.
         */
        PROBE_SELF,
        /**
         * {@code <attribute key>} ({@code attack_speed}): the player's attribute AS THE SERVER HOLDS IT, value and base, to three
         * decimals: {@code ATTRIBUTE <key> value=<v> base=<b>}. Added 2026-11-26 (BB2R): vanilla's {@code attribute … get}
         * reply reaches our log through PacketEvents, which decodes a numeric argument as an int (READ), so 1.6 read as 1.
         * An unknown key SKIPS the row by name.
         */
        PROBE_ATTRIBUTE,
        /**
         * Log the PLAYER'S mana, {@code MANA current=<c> max=<m> tick=<t>} (tick= since W4, 2026-11-27), from the pool every cast spends from. Added
         * 2026-11-21 (the seat's brief, PR 1): a cast's price is READ from two of these, not inferred from source.
         */
        PROBE_MANA,
        /**
         * Log the PLAYER'S Strength, {@code STRENGTH current=<c> max=<m> tick=<t>}, from the pool the swing stamps and the
         * jump attack spends. Added 2026-12-08 (str/c, for GATE-strength's SG1), PROBE_MANA's twin.
         */
        PROBE_STRENGTH,
        PROBE_BODY,
        /**
         * For THIS ROW ONLY, sets {@code keep_inventory} and {@code immediate_respawn} true, and lets the player die
         * without aborting the run: the run waits for the respawn instead. The values the row found go back at the
         * row's end, and the run's restore holds both as they were at RUN START. GATE-sunder.md SU8 (a death
         * mid-leap, the seat's ruling 2026-11-10) is its one user; the death itself is an ordinary {@code kill @s}
         * step, the server's own damage-to-death path.
         */
        DEATH_RULES,
        /** {@code "dx1 dy1 dz1 dx2 dy2 dz2"}: remember those blocks, so the run's restore puts them back. */
        SAVE_BLOCKS,
        /** {@code "<class> <element>"}: SKIPPED unless the profile's Build cell is this one. */
        EXPECT_CELL,
        /** {@code "<row>"}: SKIPPED unless that row ran, unskipped, immediately before this one in the same run. */
        AFTER,
        /**
         * {@code "dx dy dz FACE"}: turn the player's EYE to the middle of that face of the block at that offset from the
         * player's block ({@link SelfTestMiningAim#faceCentre}), by {@code teleportAsync}, as {@link #AIM} turns it.
         * GATE-mining-auto.md: the wall a slot is placed on (its NORTH face), a floor's UP face, a slot block outside
         * the patch. Wait 2 ticks after it before anything reads the aim.
         */
        AIM_BLOCK,
        /**
         * {@code "live" | "spot <i>" | "pixel <u> <v>" | "beside"}: turn the EYE to a point on the caller's patch at
         * the slot the eye already looks at. It READS the patch from {@code MiningService#peek} (the real book, read-only)
         * and logs what it read and where it aimed. While the slot is regrowing there is no patch: it logs that and
         * leaves the aim alone, so a following DIG reads NOT_LIVE.
         */
        AIM_PATCH,
        /**
         * One mining click, as the shipped path sees one: a {@code BlockDamageEvent} for the block the eye ray meets
         * within the player's block-interaction range, with its face and the MAIN-HAND item, into every listener
         * ({@code RpgListeners} hands it to {@code MiningService}); then {@code Player#resetCooldown}, the reset the
         * click's arm swing does on the server ({@code ServerPlayer.swing} → {@code resetAttackStrengthTicker}).
         * It SKIPS the dig packet, its reach check and the swing animation.
         */
        DIG,
        /** {@code "on"}: turn the player's {@code /rpg mining trace} ON through the shipped toggle, only if it is off. */
        MINING_TRACE,
        /**
         * {@code "<tag> <frozen|live> <mob> [stage <n>] [<gs>]"}: {@code /rpg spawn}'s own path at the player's feet,
         * with the row's tag, {@code t} and {@code selftest} added INSIDE the pre-spawn consumer, and {@code frozen}
         * switching the AI off there too ({@link SelfTestSpawn}). The mob is tagged by identity, so it is never in the
         * world untagged and never confused with the last row's (GATE-dragon-fix.md, D2). Logged as a DRIVE line
         * carrying its uuid; the command's own reply follows as a REPLY line.
         */
        SPAWN,
        /**
         * {@code "<n> <timeout ticks> <question>"}: show the numbered yes/no question in the player's chat, wait for
         * his next chat line or the timeout, and log question and answer verbatim on ONE line ({@link SelfTestAsk}).
         * It never interprets the answer and never judges it.
         */
        ASK,
        /**
         * {@code "<peaceful|easy|normal|hard>"}: the difficulty this gate's rows need, in its {@code setup:}. Logs
         * the difficulty it found and sets this one; the run's one restore puts back what it found at RUN START, on
         * every exit path (GATE-dragon-fix.md, C5). Wait 2 ticks after it: it is set on the global scheduler.
         */
        DIFFICULTY,
        /** Log, for each entity carrying this tag within 16 blocks, what its AI is targeting: {@code self}, none, or a type and uuid. */
        PROBE_TARGET,
        /**
         * {@code "<reach>"} (the Summoner slice, 4d): for each summon of HIS the store owns, one line
         * (Since GATE-blaze-lantern, 2026-12-01, the line ENDS {@code entity=<type> scale=<v|none>}, after every older field;
         * since summon copies, 2026-12-20, then {@code item=<the casting item's first 8>|-}, last.)
         * {@code SUMMONPROBE weapon=<w> body=<u> alive=<b> health=<cur>/<max> at=x y z dist_him=<d> within=<reach>:<b>
         * target=<u|none> directed=<u|none>}. The reach is the row's own radius for a MOVING summon, so the line reads
         * the same wherever it happens to stand inside it (the lint requires a number). It never judges.
         */
        PROBE_SUMMON,
        /**
         * {@code "<tag>"} (4d): the nearest living mob carrying this tag within 16 blocks TARGETS HIM now
         * ({@code Mob#setTarget}), so "a mob targeting him" is staged, not hoped for. Its attack is staged by its own NBT
         * (the lint's MOB_ACT_UNSTAGED). Logged {@code DRIVE mob_target <uuid>}.
         */
        MOB_TARGET,
        /**
         * Teleport the player back to where the run began (the row-start clean's spot), so a box probed relative to
         * the player's block is the box it was before he was pushed. Wait 2 ticks after it: the teleport is async.
         */
        RETURN,
        /** {@code <tag>}: blow the tagged creeper with {@code Creeper#explode()} (dragon-mobs R3; {@link SelfTestBlast}). */
        DETONATE,
        /** {@code <tag>}: {@code Creeper#ignite()} on the tagged creeper, flint and steel's route ({@link SelfTestBlast}). */
        IGNITE,
        /** {@code <tag>}: log each tagged creeper's FUSE line, its swell over its fuse ({@link SelfTestBlast}). */
        PROBE_FUSE,
        /** {@code "<tag> <min fuse> <timeout ticks>"}: wait until the tagged creeper's swell reaches min ({@link SelfTestBlast}). */
        AWAIT_FUSE,
        /**
         * {@code <tag>}: switch each tagged mob's AI back ON, the instrument's own thaw (the owed finding,
         * PLAN-dragon-mobs.md section 8 F4), in place of a vanilla {@code data merge ... {NoAI:0b}}. Logs
         * {@code DRIVE thaw tag=<t> <uuid> ai=<read back>} ({@link SelfTestBlast}).
         */
        THAW,
        /**
         * {@code <tag>}: log each tagged mob's VELOCITY, {@code MOTION tag=<t> <uuid> vx= vy= vz=}. A frozen mob cannot be
         * moved by a push, so a push on one shows here and never in its position ({@link SelfTestBlast}).
         */
        PROBE_MOTION,
        /**
         * {@code <tag>}: make each tagged beam mob within 48 blocks begin a beam NOW at its normal choice of target
         * (dragon-mobs step R5, the brief's ruling 8), as DETONATE does a blast. Logs
         * {@code DRIVE beam tag=<t> <uuid>} and, if it did not take, why ({@link SelfTestBeam}).
         */
        BEAM,
        /**
         * {@code <tag>}: log each tagged mob's feet, {@code AT tag=<t> <uuid> x= y= z=} to three places, so a row can
         * read whether it moved ({@link SelfTestBeam}).
         */
        PROBE_AT,
        /**
         * {@code "<tag> <right|left> <degrees>"}: fix the side and the first angle of each tagged Knell's NEXT teleport
         * decision (dragon-mobs step R6, the brief's ruling 8), so a row predicts exact coordinates. Logs
         * {@code DRIVE teleport_draw tag=<t> <uuid> side=<s> first=<a>} ({@link SelfTestBeam}).
         */
        TELEPORT_DRAW,
        /**
         * {@code <tag>}: make each tagged Phalanx within 48 blocks FIRE its shot on its next tick, frozen or not
         * (dragon-mobs step R7a, the seat's ruling 10). Logs {@code DRIVE shot tag=<t> <uuid>}, or why it did not take;
         * the shot's own {@code [Rpg] SHOT fired ...} line follows from the Phalanx's loop.
         */
        SHOT,
        /**
         * {@code <tag>}: log each live shot of each tagged Phalanx within 48 blocks: its position, AGE in ticks, the
         * straight line from its origin ({@code flown}) and its velocity ({@code [Rpg]}-less {@code SHOT at ...}).
         */
        PROBE_SHOT,
        /** {@code on|off}: while on, log every arm swing, attack and interact of the player against the nearest live shot ({@link SelfTestStrike}). */
        WATCH_SWINGS,
        /** {@code <tag>}: turn the player's EYE to the centre of the VISIBLE shape riding the nearest carrier with this tag, as AIM does. */
        AIM_SHAPE,
        /** {@code <tag>}: ray-cast from the player's eye ALONG HIS LOOK, out to his entity interaction range, and {@code Player#attack} what it picks. */
        STRIKE_LOOK,
        /** {@code "<tag> <age> <timeout ticks>"}: wait until the tagged shot's age reaches {@code age}, then in that tick ray-cast from his eye toward its shape's centre and attack what it picks. */
        STRIKE_AT_AGE,
        /** {@code <tag>}: launch a real arrow, the player its shooter, from his eye toward the tagged shot's shape centre (speed 2.0 blocks a tick). */
        SHOOT_ARROW,
        /**
         * {@code "<tag> <angle> <distance>"}: each tagged Phalanx within 48 blocks BLINKS on its next tick, frozen or not,
         * every attempt this one draw (step R7b). Its own {@code [Rpg] BLINK ...} line is the reading.
         */
        BLINK,
        /** {@code <tag>}: log each tagged mob's one-hit shield, {@code SHIELD tag=<t> <uuid> up=<b> offhand=<item>} (step R7b). */
        PROBE_SHIELD,
        /**
         * {@code <tag>}: each tagged Skreel pair within 48 blocks (its mount or its rider carrying the tag) begins a WIND-UP
         * on its next tick, aimed at the player's FEET as they stand now: a fixed aim (dragon-mobs step R8). Logs
         * {@code DRIVE pounce tag=<t> <uuid> aim=<x y z>}, or why it did not take; the pair's own {@code SKREEL windup}
         * line follows from its loop.
         */
        POUNCE,
        /** {@code <tag>}: one {@code PAIR ...} line for each tagged mob: what it rides or carries, the cycle's stage, its speed (step R8). */
        PROBE_PAIR,
        /**
         * {@code <text>}: show the text to the player in GOLD chat, the ASK prompt's colour, and log
         * {@code TELL <text>}. It does not wait. A Ben row says what to do with it BEFORE the thing it asks about
         * (GATE-implosion-drag.md, 2026-11-18: watch that Phage; walk away from the next one).
         */
        TELL,
        /**
         * {@code <tag>}: LIGHT each tagged Phage's own fuse now, however far its target is, and keep it lit to the blast
         * (the instrument's forced fuse, {@code MobFuse#light}; GATE-implosion-drag.md's Part D row). Its START shows
         * as one {@code SWELL ... reason=light} line, its end as the usual {@code FUSED}; nothing about its distance
         * lights or resets it. Logs {@code DRIVE light tag=<t> <uuid>}, or why it did not take.
         */
        LIGHT,
        /**
         * {@code "on"}: turn the drag's per-tick instrument ON ({@code DragTrace}; GATE-drag-additive.md, Part D): one
         * {@code DRAGTICK} line per player victim per drag tick. The run's restore turns it OFF. Logs
         * {@code DRIVE drag_tick on=true}.
         */
        DRAG_TICK,
        /**
         * {@code "<ceiling ticks>"}: wait, a tick at a time, until the dev command's fight is no longer running, or the
         * ceiling; logs {@code AWAIT fight ended ticks=<n>} or {@code AWAIT fight ceiling ticks=<c> still running}
         * ({@link SelfTestAwaitFight}; GATE-fight-site.md).
         */
        AWAIT_FIGHT,
        /**
         * {@code ""}: EMPTY every storage slot (0-35) but the Nexus item's, so the row's gives land in his hotbar and
         * the row asks nothing of his inventory (the seat's rule 1, 2026-11-23: nine rows of the boot of e774d4b8
         * SKIPPED for want of an empty hotbar slot). Armour and the off hand are left alone: they are his gear, and a
         * damage sum's class bonus and his health read them. The snapshot holds his inventory from RUN START, and the
         * gate-boundary restore and the run's restore (every exit path, the disable's included) put it back. Logs
         * {@code STAGE clear_inventory cleared=<n> kept=<nexus slot|none>}.
         */
        CLEAR_INVENTORY,
        /**
         * {@code ""}: forget his per-player combat state, so a row presses from a CLEARED cooldown and a fresh record
         * (the seat's rule 2): every cooldown ({@code CooldownTracker#clear}; his quit's call until 2026-12-17), his behaviour
         * enchants' hit streaks ({@code ShockwaveStreaks#forgetPlayer}, his quit's), and his Lapis Crystal orb, if one
         * stands ({@code OrbRemovals#remove}, cause {@code selftest}, which writes its own {@code ORB removed} line).
         * Logs {@code STAGE clear_state cooldowns=cleared streaks=forgotten orb=<removed|none>}, and the fields later
         * appended after it; the last, since R1 (2026-12-18), {@code voidshots=<n>}: the Whisper of the Void's arrow counts
         * it forgot, summed.
         */
        CLEAR_STATE,
        /**
         * {@code "<east from> <south from> <east to> <south to>"}, whole blocks from the player's block, in a gate's
         * {@code setup:}: MEASURE the ground before any row runs ({@link SelfTestPreflight}): air at his feet and head
         * height, and a SOLID floor (not air, not water or any liquid, not waterlogged, not soft). A bad spot runs NO
         * row: he is told what is wrong and where, in two lines, the run ends at once and the snapshot restores. Logs
         * {@code PREFLIGHT ok …} or {@code PREFLIGHT fail …} with the counts. The seat's brief B, 2026-11-23.
         */
        PREFLIGHT,
        /**
         * {@code ""}, in a gate's {@code setup:}, before its preflight: THE PAD (Ben's ruling A, 2026-11-23, "The test
         * builds its own ground"). After the snapshot is taken, the pad's chunks are loaded, the pad is built or checked
         * cell by cell ({@link SelfTestPad}, {@link SelfTestPadShape}), the block under the stand point is confirmed
         * solid, and only then is he teleported to the stand point, facing east. From then on every row's start clean
         * returns him THERE, not to where he typed the command; the run's restore still returns him to where he was.
         * Any failure: no teleport, a plain chat line, the run ends and the snapshot restores. Logs the {@code PAD} line.
         */
        PAD,
        /**
         * {@code "<class token>"} ({@code melee}, {@code ranger}, {@code mage} or {@code none}): set his PROFILE class
         * through the Build screen's own write ({@code BuildRules.elementAfterClassPick}, then
         * {@code ProfileService.setCell}, then the stone's lore). (Until 2026-12-20 a class accessory was gated on it; nothing is.) The
         * run's restore puts his cell back. Logs {@code STAGE class found=<c> set=<c> element=<e> ok=<bool>}. H15, the
         * Healing Tome's gate.
         */
        CLASS,
        /**
         * {@code "equip <slot 0-3>"}: put the accessory in his main hand into that slot through {@code AccessoryService.write}
         * (the Equipment screen's own store write), after {@code AccessorySlots.canEquip}'s verdict; the hand is emptied. A
         * refused verdict, an occupied slot, or a hand that is not an accessory is logged and changes nothing.
         * {@code "clear"}: empty every occupied slot through the same write. The run's restore puts his four slots back
         * exactly (H15). Logs {@code STAGE accessory ...}.
         */
        ACCESSORY,
        /**
         * {@code "<saturation>"}: set his saturation, which picks his health regeneration's tier
         * ({@code HealthRegenSystem}: saturated x5). The run's restore puts it back. Logs
         * {@code STAGE saturation found=<f> set=<f>}.
         */
        SATURATION,
        /**
         * {@code ""}: put the Ability Stone in his hotbar by the join's own call ({@code NexusSlots.converge} with
         * {@code Stones.lockedItem}, at his stone slot), so a row that emptied his storage with {@code clear_inventory}
         * can still cast from the stone (GATE-smolder, 2026-11-27: nothing else mints it but a join or a respawn). A
         * stone already there is kept. The run's restore puts his own inventory back. Logs
         * {@code STAGE stone slot=<n> found=<0|1> held=<0|1>}.
         */
        STONE,
        /**
         * {@code ""}: his health regeneration as the store holds it: {@code REGEN rate=<per second> saturation=<s>
         * customHP=<c>/<m>}. With the HEALED lines (every heal the store makes to him, logged at the heal), a health
         * reading names every term between two readings.
         */
        PROBE_REGEN,
        /**
         * {@code ""} (the Blink Tome's gate, 2026-11-26): his invisibility as the server holds it, and the engine's blinked
         * state: {@code INVIS present=<b> ticks=<remaining|-1 infinite|0 none> amp=<a> particles=<b> blinked=<b>}. The
         * server's reading, never the client's: what he LOOKS like is not read here.
         */
        PROBE_INVISIBILITY,
        /**
         * {@code ""} (the Clump of Gold (2026-12-12: now the Piglin Belt, id still clump_of_gold)'s gate, 2026-11-30): his Fire Resistance as the server holds it:
         * {@code FIRERES present=<b> ticks=<remaining|-1 infinite|0 none> ambient=<b> particles=<b>}. One of Us's effect is
         * ambient with no particles (core OneOfUs); a potion's is not. The server's reading, never the client's.
         */
        PROBE_FIRE_RESISTANCE,
        /**
         * {@code "<blue_dye|lapis_block|trim> <held|plain>"} (the Mana Necklace's gate, N2, 2026-11-30): open a REAL vanilla
         * view on him ({@code HumanEntity#openWorkbench} or {@code #openSmithingTable}, at his feet, forced) and place the
         * inputs one lapis use takes, built by the driver: {@code held} uses a COPY of his main-hand item where the lapis
         * goes, {@code plain} a plain {@code lapis_lazuli} (the control). blue dye: the copy in the grid's first cell; lapis
         * block: the copy and eight plain lapis (or nine plain); trim: a coast trim template, a plain iron chestplate and
         * the copy as the addition. READ (javap, 26.1.2 build 74): a crafting cell's {@code setItem} calls
         * {@code slotsChanged} at once, and a smithing input's {@code setChanged} runs {@code createResult}, so every
         * listener's prepare verdict lands before the read. Logs {@code VANILLA use=<u> input=<held id|lapis_lazuli>
         * result=<MATERIAL xN|none>}, then EMPTIES every input before closing the view, so nothing is handed back and his
         * inventory is untouched. It never judges.
         *
         * <p>{@code "netherite <held|plain>"} (GATE-tools, 2026-12-02): the netherite upgrade on the same smithing table: the
         * netherite template, the base (a COPY of his main-hand item, or for {@code plain} an unminted item of its material,
         * logged {@code input=plain:<material>}) and one netherite ingot. Its line adds the offer, whole: {@code id=<weapon
         * or tool id|none> wear=<damage>/<max> enchant_data=<raw|null> rolled=<b> name=<styled> lore=[…]}, then the base's
         * {@code input_wear=<damage>/<max> input_enchant_data=<raw|null> input_rolled=<b>}. The offer is what the table
         * shows, never a take, so no SMITH line follows.
         */
        VANILLA_USE,
        /**
         * {@code "<east from> <south from> <east to> <south to> <dy from> <dy to>"}, whole blocks from the player's block, in a
         * gate's {@code setup:} after its pad (the tomes' gate, the seat's landing rule for a blink at range up to 28): MEASURE
         * that no column OUTSIDE the pad's footprint (its interior and rim, {@link SelfTestPadShape}) holds a SOLID block at
         * those heights, which is every floor a blink's landing could stand on there ({@code Blinks.search} needs a solid
         * floor). A column in an UNLOADED chunk is counted and never read (the search never lands in one either). Any solid
         * block runs NO row, as PREFLIGHT's failure does. Logs {@code PREFLIGHT void …} with the counts
         * ({@link SelfTestVoid}).
         */
        PREFLIGHT_VOID,
        /**
         * {@code ""} (the tomes' gate, the seat's F1c): make the accessory in his main hand an OLD-FORM item, as every tome
         * minted before 2026-12-01 is: its enchant state and rolled mark removed, its lore replaced by one line,
         * {@code (old form)}. Its accessory id is kept. Logs {@code STAGE old_form id=<id> enchant_state=<none|present>
         * lore=[…]}. A hand that is not one of our accessories is logged and changes nothing.
         */
        OLD_FORM,
        /**
         * {@code ""} (the tomes' gate, the seat's F1c: "the store's bytes are unchanged by merely looking"): for each of his
         * four accessory slots, the STORED text's length and CRC-32, read from the store without decoding it. Logs
         * {@code ACCSTORE slot=<s> empty} or {@code ACCSTORE slot=<s> bytes=<n> crc=<8 hex>}. It reads, never writes.
         */
        PROBE_ACCESSORIES,
        /**
         * {@code ""} (GATE-parties, 2026-12-02, the seat's new tooling): HIS sidebar as he was last SENT it
         * ({@code SidebarService.lastSent}), every line in order, by named fields: {@code SIDEBAR lines=<n>
         * l0="<text>" [<colour>[ bold], ...] l1=...}, one colour per span, left to right; a blank line reads {@code ""
         * []}. {@code SIDEBAR none} when nothing was sent. It reads, never sends.
         */
        PROBE_SIDEBAR,
        /** A line for the reader. Changes nothing. */
        /**
         * {@code <weapon>} (the rideable wolf, PR 5, D1): a synthetic {@code PlayerInteractEntityEvent}, {@code HAND}, on
         * HIS summon of that weapon, into every listener; the shipped mount path decides ({@link SelfTestRide}). Logs
         * {@code DRIVE mount ... cancelled= vehicle=}, read back after the event.
         */
        MOUNT,
        /**
         * {@code "<forward> <backward> <left> <right> <jump>"}, each 0 or 1 (D1): a synthetic {@code PlayerInputEvent}
         * into every listener, the ride's own key route (R5). Sneak and sprint are false.
         */
        RIDE_INPUT,
        /** {@code on|off} (D1): {@code Player#setSneaking}, the shift vanilla's {@code rideTick} reads to dismount him. */
        SNEAK,
        /**
         * {@code <weapon>} (D1): {@code RIDEPROBE} his vehicle, the body's passengers, both positions, the body's yaw, its
         * STEP_HEIGHT and whether it is on the ground. It never judges.
         */
        PROBE_RIDE,
        /**
         * {@code <weapon> <cadence>} (ride/l-probes, GATE-rideable-wolf-R): {@code BITESWEEP} his item cooldown on the
         * weapon's bite group ({@code HumanEntity#getCooldown(Key)}, the sweep his hotbar draws) beside his summon's bite
         * clock ({@code SummonStore#biteRemaining} at {@code cadence}). It never judges.
         */
        PROBE_BITE_SWEEP,
        NOTE
    }
}
