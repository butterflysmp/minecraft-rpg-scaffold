package io.github.butterflysmp.rpg.paper.selftest;

import io.github.butterflysmp.rpg.core.ability.ResourceCost;
import io.github.butterflysmp.rpg.core.mob.MobElementResolver;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import io.github.butterflysmp.rpg.paper.build.StoneItems;
import io.github.butterflysmp.rpg.core.mining.Spot;
import io.github.butterflysmp.rpg.paper.menu.Menu;
import io.github.butterflysmp.rpg.paper.mining.MiningService;
import io.github.butterflysmp.rpg.paper.weapon.WeaponItems;
import io.github.butterflysmp.rpg.storage.PlayerProfile;
import io.papermc.paper.event.player.PlayerArmSwingEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import io.github.butterflysmp.rpg.paper.health.MobBodyApplier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.util.RayTraceResult;

/**
 * The verbs. <b>Each one is the ONLY code that reaches its shipped path, and each says in its line what it drove</b>,
 * so a reader of the log knows which instrument stands between the click Ben would have made and the witness line.
 *
 * <p>The drivers, each read from the pinned jar ({@code PLAN-selftest.md} §1 and §8):
 * <ul>
 *   <li><b>ATTACK</b>: {@code Player#attack} → {@code CraftLivingEntity.attack} → NMS {@code Player.attack}, the
 *       method the attack packet calls. It fires {@code PrePlayerAttackEntityEvent} and
 *       {@code EntityDamageByEntityEvent} into our listeners. It SKIPS the packet's reach and minimum-charge gates,
 *       and the arm swing.</li>
 *   <li><b>USE, SWING, CLICK, HOLD's event</b>: synthetic Bukkit events into every registered listener, ours
 *       included. They SKIP the client's packet and its decode.</li>
 *   <li><b>DROP</b>: {@code HumanEntity#dropItem(false)} → {@code ServerPlayer.drop(Z)}, the Q packet's own call,
 *       which fires {@code PlayerDropItemEvent} in {@code LivingEntity.drop}. It skips the packet's drop-rate limit.</li>
 *   <li><b>CMD</b>: {@code Player#performCommand} → the server's one Brigadier dispatcher. It skips
 *       {@code PlayerCommandPreprocessEvent} and the "issued server command" log line, so it logs its own.</li>
 * </ul>
 *
 * <p>Every method runs on the player's own thread and returns a SKIPPED reason, or empty when the step ran.
 */
final class SelfTestDrivers {

    private static final double REACH = 16.0;

    private final SelfTestRun run;
    private final Keys keys;
    private final MobElementResolver mobElements;

    SelfTestDrivers(SelfTestRun run, Keys keys, MobElementResolver mobElements) {
        this.run = run;
        this.keys = keys;
        this.mobElements = mobElements;
    }

    Optional<String> execute(Player p, Scenario.Step step) {
        String a = step.arg().trim();
        return switch (step.verb()) {
            case CMD -> command(p, a);
            case WAIT -> Optional.empty();   // the run schedules it; it never reaches a driver
            case TRACE -> trace();
            case ATTACK -> attack(p, a);
            case AIM -> aim(p, a);
            case USE -> use(p);
            case SWING -> swing(p);
            case INTERACT_ENTITY -> interactEntity(p, a);
            case RESET_CHARGE -> {
                // The server half of a real click's arm swing (Scenario.Verb.RESET_CHARGE): Player#attack never resets it.
                float before = p.getAttackCooldown();
                p.resetCooldown();
                run.log(resetChargeLine(before, p.getAttackCooldown()));
                yield Optional.empty();
            }
            case DROP -> drop(p);
            case HOLD -> hold(p, a);
            case HOLD_ONLY -> holdOnly(p, a);
            case PROBE_HELD -> {
                PlayerInventory inv = p.getInventory();
                run.log("HELDID slot=" + inv.getHeldItemSlot() + " item=" + itemId(inv.getItemInMainHand())
                        + " offhand=" + itemId(inv.getItemInOffHand()));
                yield Optional.empty();
            }
            case PROBE_ARMOR -> {
                // The worn pieces' own damage, read by the weapons' helpers (D1'), so a wear row reads the items, not a story.
                for (org.bukkit.inventory.EquipmentSlot s : new org.bukkit.inventory.EquipmentSlot[] {
                        org.bukkit.inventory.EquipmentSlot.HEAD, org.bukkit.inventory.EquipmentSlot.CHEST,
                        org.bukkit.inventory.EquipmentSlot.LEGS, org.bukkit.inventory.EquipmentSlot.FEET}) {
                    org.bukkit.inventory.ItemStack piece = p.getInventory().getItem(s);
                    java.util.OptionalInt max = io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.maxOf(piece);
                    run.log("ARMOR slot=" + s.name() + " item=" + itemId(piece)
                            + " damage=" + io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.damageOf(piece)
                            + " max=" + (max.isPresent() ? max.getAsInt() : 0)
                            + " broken=" + io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.isBroken(piece));
                }
                yield Optional.empty();
            }
            case PROBE_ENCHANTS -> probeEnchants(p, a);   // GATE-third-update (G11): read-only
            case RELOAD -> {
                // A BOW NO LONGER RELOADS (u8/e-bow-refill; Ben, 2026-12-23): an old row that reloads one fails LOUDLY, here and
                // in its verdict, instead of driving a left-click that does nothing and timing out as if the game were wrong.
                boolean bow = io.github.butterflysmp.rpg.paper.weapon.WeaponItems.heldWeaponId(p, run.adapters().keys())
                        .flatMap(run.adapters().weapons()::find).map(w -> w.roundStore().players()).orElse(false);
                if (bow) {
                    run.log("DRIVE reload REFUSED: held=" + itemId(p.getInventory().getItemInMainHand())
                            + " is a bow, and bows no longer reload (2026-12-23); nothing was driven");
                    yield Optional.of("RELOAD on a bow: bows no longer reload (2026-12-23), so this row needs restating");
                }
                run.log("DRIVE reload held=" + itemId(p.getInventory().getItemInMainHand()));
                run.leftClick().accept(p);
                yield Optional.empty();
            }
            case RELEASE -> {
                int ticks = Integer.parseInt(a.trim());
                ItemStack held = p.getInventory().getItemInMainHand();
                run.log(SelfTestStaging.releaseLine(itemId(held), ticks));
                run.release().release(p, held, ticks);
                yield Optional.empty();
            }
            case PROBE_ITEMS -> probeItems(p, a);
            case STAR_FIELD -> starField(p, a.trim());
            case PROBE_NEXUS -> {
                var inv = p.getInventory();
                String line = "NEXUS none";
                for (int i = 0; i < inv.getSize(); i++) {
                    ItemStack it = inv.getItem(i);
                    if (io.github.butterflysmp.rpg.paper.nexus.NexusItems.isNexus(it, keys)) {
                        line = "NEXUS slot=" + i + " material=" + it.getType().name().toLowerCase(java.util.Locale.ROOT)
                                + " amount=" + it.getAmount();
                        break;
                    }
                }
                run.log(line);
                yield Optional.empty();
            }
            case CLICK -> clickNamed(p, a);
            case CLICK_RIGHT -> clickNamed(p, a, ClickType.RIGHT, InventoryAction.PICKUP_HALF);
            case CLICK_MATERIAL -> click(p, a, item -> item.getType().name().equalsIgnoreCase(a), "material=" + a);
            case SHIFT_CLICK -> shiftClick(p, a);
            case SHIFT_CLICK_MATERIAL -> shiftClickMaterial(p, a);   // GATE-fourth-update, amendment 1, D2
            case BREAK_BLOCK -> breakBlock(p, a);                    // GATE-fourth-update, amendment 1, D1
            case CLOSE -> { p.closeInventory(); run.log("DRIVE close"); yield Optional.empty(); }
            case DUMP -> dump(p, a);
            case PROBE -> probe(p, a);
            case PROBE_INVENTORY -> probeInventory(p, a);
            case PROBE_BLOCKS -> probeBlocks(p, a);
            case PROBE_ENTITIES -> probeEntities(p, a);
            case PROBE_POSITIONS -> probePositions(p, a);
            case PROBE_SELF -> probeSelf(p);
            case PROBE_ATTRIBUTE -> probeAttribute(p, a);
            case PROBE_MANA -> {
                var pool = run.resources();
                run.log(manaLine(pool.current(p.getUniqueId(), ResourceCost.DEFAULT_RESOURCE),
                        pool.max(p.getUniqueId(), ResourceCost.DEFAULT_RESOURCE), Bukkit.getCurrentTick()));
                yield Optional.empty();
            }
            case PROBE_STRENGTH -> {
                var pool = run.resources();
                run.log(strengthLine(pool.current(p.getUniqueId(), ResourceCost.STRENGTH),
                        pool.max(p.getUniqueId(), ResourceCost.STRENGTH), Bukkit.getCurrentTick()));
                yield Optional.empty();
            }
            case PROBE_BODY -> probeBody(p, a);
            case DEATH_RULES -> { run.deathRules(); yield Optional.empty(); }
            case SAVE_BLOCKS -> saveBlocks(p, a);
            case EXPECT_CELL -> expectCell(p, a);
            case AFTER -> run.previousRow().equals(a)
                    ? Optional.empty()
                    : Optional.of("it reads the state " + a + " leaves, and " + a + " did not run just before it");
            case AIM_BLOCK -> aimBlock(p, a);
            case AIM_PATCH -> aimPatch(p, a);
            case DIG -> dig(p);
            case MINING_TRACE -> miningTrace(p);
            case DRAG_TICK -> {
                if (!a.equals("on")) yield Optional.of("drag_tick takes \"on\", was \"" + a + "\"");
                run.dragTrace().set(true);
                run.log("DRIVE drag_tick on=" + run.dragTrace().on());
                yield Optional.empty();
            }
            case VANILLA_USE -> vanillaUse(p, a);
            case NOTE -> { run.log("NOTE " + a); yield Optional.empty(); }
            case PROBE_SIDEBAR -> {
                run.log(sidebarLine(run.sidebar().apply(p.getUniqueId())));
                yield Optional.empty();
            }
            case CLEAR_INVENTORY -> clearInventory(p);
            case CLEAR_STATE -> clearState(p);
            case PREFLIGHT -> Optional.empty();   // the run measures it and may end there; it never reaches a driver
            case PREFLIGHT_VOID -> Optional.empty();   // the run measures it, as PREFLIGHT
            case PAD -> Optional.empty();         // the run builds it and moves him; it never reaches a driver
            case TELL -> {
                p.sendMessage(net.kyori.adventure.text.Component.text(a,
                        net.kyori.adventure.text.format.NamedTextColor.GOLD));
                run.log("TELL " + a);
                yield Optional.empty();
            }
            case SPAWN -> spawn(p, a);
            case ASK -> Optional.empty();   // the run puts the question and waits; it never reaches a driver
            case DIFFICULTY -> difficulty(p, a);
            case PROBE_TARGET -> probeTarget(p, a);
            case PROBE_SUMMON -> probeSummon(p, a);
            case MOUNT -> mount(p, a);   // the rideable wolf, PR 5 (D1)
            case RIDE_INPUT -> rideInput(p, a);
            case SNEAK -> sneak(p, a);
            case PROBE_RIDE -> probeRide(p, a);
            case PROBE_BITE_SWEEP -> probeBiteSweep(p, a);   // GATE-rideable-wolf-R (ride/l-probes)
            case MOB_TARGET -> mobTarget(p, a);
            case RETURN -> returnToStart(p);
            // Through the fuser's one detonation path (the void implosion's Part C): the prime it raises is marked as
            // ours, so the backstop does not refuse it.
            case DETONATE -> creepers(p, a, "detonate", c -> run.fuser().detonate(c));
            case IGNITE -> creepers(p, a, "ignite", c -> c.ignite());
            // Our own fuse, lit by the instrument and held lit (the Part D row of GATE-implosion-drag.md): it shows the
            // swell to every viewer and blows by the fuse's own end, wherever its target stands.
            case LIGHT -> creepers(p, a, "light", c -> {
                if (!run.fuser().light(c)) run.log("DRIVE light tag=" + a + " " + c.getUniqueId() + " no fuse of ours");
            });
            case PROBE_FUSE -> creepers(p, a, null, c -> run.log(SelfTestBlast.fuseLine(a, c.getUniqueId(),
                    run.fuser().state(c.getUniqueId()), c.isIgnited())));
            case AWAIT_FUSE -> Optional.empty();   // the run polls it; it never reaches a driver
            case AWAIT_FIGHT -> Optional.empty();  // the run polls it; it never reaches a driver
            case THAW -> tagged(p, a, "thaw", e -> {
                if (e instanceof org.bukkit.entity.Mob m) m.setAI(true);
                run.log(SelfTestBlast.thawLine(a, e.getUniqueId(), e.hasAI()));   // READ BACK, after the act
            });
            case PROBE_MOTION -> tagged(p, a, "motion", e -> {
                org.bukkit.util.Vector v = e.getVelocity();
                run.log(SelfTestBlast.motionLine(a, e.getUniqueId(), v.getX(), v.getY(), v.getZ()));
            });
            case BEAM -> beam(p, a);
            case PROBE_AT -> probeAt(p, a);
            case TELEPORT_DRAW -> teleportDraw(p, a);
            case SHOT -> shoot(p, a);
            case PROBE_SHOT -> probeShot(p, a);
            case WATCH_SWINGS -> { run.watchSwings(a.equals("on")); run.log("DRIVE watch_swings " + a); yield Optional.empty(); }
            case AIM_SHAPE -> aimShape(p, a);
            case STRIKE_LOOK -> strikeAlong(p, a, "strike_look", p.getEyeLocation().getDirection());
            case STRIKE_AT_AGE -> Optional.empty();   // the run polls it; it never reaches a driver
            case SHOOT_ARROW -> shootArrow(p, a);
            case BLINK -> blink(p, a);
            case PROBE_SHIELD -> tagged(p, a, "shield", e -> {
                org.bukkit.inventory.ItemStack off = e instanceof LivingEntity l && l.getEquipment() != null
                        ? l.getEquipment().getItemInOffHand() : null;
                run.log(io.github.butterflysmp.rpg.paper.health.MobShielder.probeLine(a, e.getUniqueId(),
                        e.getPersistentDataContainer().has(keys.mobShield),
                        off == null || off.getType().isAir() ? null : off.getType().getKey().getKey()));
            });
            case CLASS -> stageClass(p, a);
            case ACCESSORY -> stageAccessory(p, a);
            case STONE -> stageStone(p);
            case OLD_FORM -> stageOldForm(p);
            case PROBE_ACCESSORIES -> probeAccessories(p);
            case SATURATION -> {
                float before = p.getSaturation();
                p.setSaturation(Float.parseFloat(a.trim()));   // the loader refused anything but a number in 0..20
                run.log(String.format(Locale.ROOT, "STAGE saturation found=%.1f set=%.1f", before, p.getSaturation()));
                yield Optional.empty();
            }
            case PROBE_REGEN -> {
                java.util.UUID id = p.getUniqueId();
                if (!run.stats().tracks(id)) yield Optional.of("he is not tracked by the health store");
                run.log(String.format(Locale.ROOT, "REGEN rate=%.3f saturation=%.1f customHP=%.3f/%.3f",
                        run.stats().healthRegenValue(id), p.getSaturation(), run.stats().current(id), run.stats().max(id)));
                yield Optional.empty();
            }
            case PROBE_FIRE_RESISTANCE -> {
                org.bukkit.potion.PotionEffect e = p.getPotionEffect(org.bukkit.potion.PotionEffectType.FIRE_RESISTANCE);
                run.log(SelfTestStaging.fireResistanceLine(e != null, e == null ? 0 : (e.isInfinite() ? -1 : e.getDuration()),
                        e != null && e.isAmbient(), e != null && e.hasParticles()));
                yield Optional.empty();
            }
            case PROBE_INVISIBILITY -> {
                org.bukkit.potion.PotionEffect e = p.getPotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY);
                run.log(SelfTestStaging.invisibilityLine(e != null,
                        e == null ? 0 : (e.isInfinite() ? -1 : e.getDuration()), e == null ? 0 : e.getAmplifier(),
                        e != null && e.hasParticles(), run.adapters().blinked().isBlinked(p.getUniqueId())));
                yield Optional.empty();
            }
            case POUNCE -> pounce(p, a);
            case PROBE_PAIR -> {
                List<LivingEntity> found = taggedWithin48(p, a);
                if (found.isEmpty()) run.log(SelfTestBeam.noneLine(a, "PAIR", (int) SelfTestBeam.REACH));
                for (LivingEntity e : found) run.scheduler().onEntity(e, () -> run.log(run.pounces().probe(a, e)));
                yield Optional.empty();
            }
        };
    }

    /**
     * STONE (GATE-smolder, 2026-11-27): the Ability Stone into his hotbar by the join's own call, so a row that
     * cleared his storage can cast from it. {@code NexusSlots.converge} keeps a stone already there and mints one where
     * there is none, at his stone slot, exactly as {@code RpgListeners.convergeStone} does at a join (without that
     * method's switched-off guard: the row needs the stone whatever his setting, and the run's restore puts his own
     * inventory back).
     */
    private Optional<String> stageStone(Player p) {
        java.util.UUID id = p.getUniqueId();
        Optional<io.github.butterflysmp.rpg.storage.PlayerProfile> profile = run.profiles().profile(id);
        if (profile.isEmpty()) return Optional.of("his profile is not loaded");
        boolean found = false;
        for (ItemStack it : p.getInventory().getStorageContents()) {
            if (it != null && StoneItems.isStone(it, keys)) found = true;
        }
        int slot = io.github.butterflysmp.rpg.paper.nexus.NexusSlots.stoneSlotOf(profile.get());
        run.adapters().stones().refreshLore(p, profile);
        io.github.butterflysmp.rpg.paper.nexus.NexusSlots.converge(p, run.adapters().stones().lockedItem(id, profile), slot);
        boolean held = false;
        for (ItemStack it : p.getInventory().getStorageContents()) {
            if (it != null && StoneItems.isStone(it, keys)) held = true;
        }
        run.log("STAGE stone slot=" + slot + " found=" + (found ? 1 : 0) + " held=" + (held ? 1 : 0));
        return held ? Optional.empty() : Optional.of("the stone did not converge into his inventory");
    }

    /**
     * CLASS (H15, the Healing Tome's gate): his profile class through the Build screen's own write -- the element kept
     * where the new class has a pool for it, else cleared ({@code BuildRules.elementAfterClassPick}), then
     * {@code ProfileService.setCell}, then the stone's lore -- so a row that changes his class reads what a real
     * pick writes. Nothing is granted.
     */
    private Optional<String> stageClass(Player p, String a) {
        java.util.UUID id = p.getUniqueId();
        Optional<io.github.butterflysmp.rpg.storage.PlayerProfile> profile = run.profiles().profile(id);
        if (profile.isEmpty()) return Optional.of("his profile is not loaded");
        String classId = a.trim();
        String found = profile.get().archetypeId();
        String element = io.github.butterflysmp.rpg.core.build.BuildRules.elementAfterClassPick(
                run.adapters().stones().pools().all(), classId, profile.get().elementId(),
                io.github.butterflysmp.rpg.storage.PlayerProfile.NONE);
        boolean ok = run.profiles().setCell(id, classId, element);
        run.adapters().stones().refreshLore(p, run.profiles().profile(id));
        run.log("STAGE class found=" + found + " set=" + classId + " element=" + element + " ok=" + ok);
        return ok ? Optional.empty() : Optional.of("the class write was refused (profile unavailable)");
    }

    /**
     * ACCESSORY (H15): {@code equip <slot>} from his main hand, or {@code clear}, through {@code AccessoryService.write},
     * the store write the Equipment screen makes. The verdict is {@code AccessorySlots.canEquip}'s, as the screen asks it.
     * The cache is set by the call itself, so the reconcile pass after it reads the new slot; the disk write settles on the
     * storage queue and its result is logged when it does.
     */
    /**
     * THE SEAT'S V7 (a), 2026-11-27: EVERY PAD GATE'S SETUP CLEARS HIS ACCESSORY SLOTS, in the pad step's own completion once
     * he stands on the pad ({@code SelfTestRun.pad}), through the same store write {@code accessory: clear} makes. Returns
     * the line saying what it cleared. The run's snapshot captured them at the run's start and puts them back at its end
     * (H15). A row that wants an accessory equips it itself.
     */
    String clearAccessoriesOnPad(Player p) {
        java.util.UUID id = p.getUniqueId();
        io.github.butterflysmp.rpg.paper.accessory.AccessoryService service = run.adapters().accessories().service();
        Optional<io.github.butterflysmp.rpg.storage.PlayerAccessories> stored = service.accessories(id);
        if (stored.isEmpty()) return SelfTestStaging.ACCESSORIES_NOT_LOADED;
        List<String> before = new java.util.ArrayList<>();
        for (int s = 0; s < io.github.butterflysmp.rpg.core.accessory.AccessorySlots.COUNT; s++) {
            Optional<String> text = stored.get().item(s);
            if (text.isEmpty()) {
                before.add(null);
                continue;
            }
            before.add(SelfTestSnapshot.accessoryName(text.get(), run.adapters()));
            final int slot = s;
            service.write(id, slot, null, ok -> run.log("PAD accessory settled slot=" + slot + " ok=" + ok));
        }
        return SelfTestStaging.accessoriesClearedLine(before);
    }

    private Optional<String> stageAccessory(Player p, String a) {
        java.util.UUID id = p.getUniqueId();
        io.github.butterflysmp.rpg.paper.accessory.AccessoryService service = run.adapters().accessories().service();
        Optional<io.github.butterflysmp.rpg.storage.PlayerAccessories> stored = service.accessories(id);
        if (stored.isEmpty()) return Optional.of("his accessory store is not loaded or unusable");
        String[] parts = a.trim().split("\\s+");
        if (parts[0].equals("clear")) {
            int cleared = 0;
            for (int s = 0; s < io.github.butterflysmp.rpg.core.accessory.AccessorySlots.COUNT; s++) {
                if (stored.get().item(s).isEmpty()) continue;
                final int slot = s;
                service.write(id, slot, null, ok -> run.log("STAGE accessory settled slot=" + slot + " ok=" + ok));
                cleared++;
            }
            run.log("STAGE accessory clear cleared=" + cleared);
            return Optional.empty();
        }
        int slot = Integer.parseInt(parts[1]);   // the loader refused anything but "equip <0-3>"
        org.bukkit.inventory.ItemStack hand = p.getInventory().getItemInMainHand();
        Optional<String> accessoryId = io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.accessoryId(hand, keys);
        if (accessoryId.isEmpty()) return Optional.of("his main hand holds no accessory");
        Optional<io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition> def =
                run.adapters().accessories().registry().find(accessoryId.get());
        if (def.isEmpty()) return Optional.of("no accessory '" + accessoryId.get() + "' is loaded");
        if (stored.get().item(slot).isPresent()) return Optional.of("slot " + slot + " is occupied; clear it first");
        // 2026-12-20: the kind alone decides (no class is read); a refusal logs WRONG_SLOT_KIND, the only one left.
        io.github.butterflysmp.rpg.core.accessory.AccessorySlots.Verdict verdict =
                io.github.butterflysmp.rpg.core.accessory.AccessorySlots.canEquip(slot, def.get());
        if (verdict != io.github.butterflysmp.rpg.core.accessory.AccessorySlots.Verdict.OK) {
            run.log("STAGE accessory equip slot=" + slot + " id=" + accessoryId.get() + " REFUSED " + verdict);
            return Optional.empty();
        }
        String text = io.github.butterflysmp.rpg.paper.vault.VaultCodec.encode(hand);
        if (!service.write(id, slot, text, ok -> run.log("STAGE accessory settled slot=" + slot + " ok=" + ok))) {
            return Optional.of("the store refused the write");
        }
        p.getInventory().setItemInMainHand(null);
        // E6's witness (the Mana Necklace's gate, 2026-11-30): " stored=" is the slot's text as the snapshot names it, so an
        // enchantable accessory's stored level is printed ("mana_necklace(mana_bank=3)"); the eight print their bare id.
        run.log("STAGE accessory equip slot=" + slot + " id=" + accessoryId.get() + " tick=" + org.bukkit.Bukkit.getCurrentTick()
                + " stored=" + SelfTestSnapshot.accessoryName(text, run.adapters()));
        return Optional.empty();
    }

    /**
     * POUNCE (dragon-mobs step R8): each tagged pair begins a wind-up on its next tick, aimed at the player's FEET as he
     * stands at this step (a fixed aim: the pair never re-aims). Forced on the tagged mob's OWN thread; a pair is found
     * once, through whichever of its two tagged halves comes first (the rider rides on the mount's thread).
     */
    private Optional<String> pounce(Player p, String tag) {
        List<LivingEntity> found = taggedWithin48(p, tag);
        if (found.isEmpty()) {
            run.log(SelfTestBeam.noneLine(tag, "DRIVE pounce", (int) SelfTestBeam.REACH));
            return Optional.empty();
        }
        Location feet = p.getLocation();
        io.github.butterflysmp.rpg.core.Vec3 aim = new io.github.butterflysmp.rpg.core.Vec3(feet.getX(), feet.getY(), feet.getZ());
        // One force per PAIR: the mount carries the loop, so a tagged rider on a tagged mount is skipped.
        for (LivingEntity e : found) {
            if (e.getVehicle() != null && found.contains(e.getVehicle())) continue;
            run.scheduler().onEntity(e, () -> {
                Optional<String> refused = run.pounces().force(e, aim);
                String head = String.format(Locale.ROOT, "DRIVE pounce tag=%s %s aim=%.3f %.3f %.3f", tag,
                        e.getUniqueId(), aim.x(), aim.y(), aim.z());
                run.log(refused.map(why -> head + " refused=" + why).orElse(head));
            });
        }
        return Optional.empty();
    }

    /** BLINK (step R7b): each tagged Phalanx blinks on its next tick, every attempt the given draw. */
    private Optional<String> blink(Player p, String arg) {
        SelfTestBlink.Forced f = SelfTestBlink.parse(arg).orElseThrow(
                () -> new IllegalStateException("blink: the loader admitted '" + arg + "'"));
        List<LivingEntity> found = taggedWithin48(p, f.tag());
        if (found.isEmpty()) {
            run.log(SelfTestBeam.noneLine(f.tag(), "DRIVE blink", (int) SelfTestBeam.REACH));
            return Optional.empty();
        }
        for (LivingEntity e : found) {
            run.scheduler().onEntity(e, () -> {
                Optional<String> refused = run.shots().forceBlink(e, f.draw());
                String head = String.format(java.util.Locale.ROOT, "DRIVE blink tag=%s %s angle=%.3f distance=%.3f",
                        f.tag(), e.getUniqueId(), f.draw().angleDegrees(), f.draw().distance());
                run.log(refused.map(why -> head + " refused=" + why).orElse(head));
            });
        }
        return Optional.empty();
    }

    /** The visible shape's centre of the nearest carrier tagged {@code tag}, and that carrier; empty when none. */
    private Optional<java.util.Map.Entry<Entity, io.github.butterflysmp.rpg.core.Vec3>> shapeOf(Player p, String tag) {
        Optional<Entity> c = nearestTagged(p, tag);
        if (c.isEmpty()) return Optional.empty();
        return io.github.butterflysmp.rpg.paper.health.MobShooter.shapeCentre(c.get())
                .map(v -> java.util.Map.entry(c.get(), v));
    }

    /** AIM_SHAPE (step R7a, the seat's ruling 4 on #201): the eye to the VISIBLE shape's centre, by teleportAsync. */
    private Optional<String> aimShape(Player p, String tag) {
        var s = shapeOf(p, tag);
        if (s.isEmpty()) return Optional.of("no shot tagged '" + tag + "' carrying a shape within " + (int) REACH + " blocks");
        Location feet = p.getLocation();
        var c = s.get().getValue();
        SelfTestAim.Rotation r = SelfTestAim.at(feet.getX(), feet.getY(), feet.getZ(), p.getEyeHeight(), c.x(), c.y(), c.z());
        Location turned = feet.clone();
        turned.setYaw(r.yaw());
        turned.setPitch(r.pitch());
        run.log("DRIVE aim_shape teleportAsync eye->shape target=" + s.get().getKey().getUniqueId() + " shape="
                + fmt(c.x()) + " " + fmt(c.y()) + " " + fmt(c.z()) + " yaw=" + fmt(r.yaw()) + " pitch=" + fmt(r.pitch()));
        p.teleportAsync(turned);
        return Optional.empty();
    }

    /**
     * STRIKE_LOOK and STRIKE_AT_AGE's strike (the seat's ruling 4 on #201): the server ray-casts from his eye along
     * {@code dir}, out to his ENTITY_INTERACTION_RANGE, against blocks and every living body but him, and
     * {@code Player#attack}s what it picks. A box that is not where the shape is reads as a pick of nothing.
     */
    Optional<String> strikeAlong(Player p, String tag, String what, org.bukkit.util.Vector dir) {
        Location eye = p.getEyeLocation();
        var range = p.getAttribute(org.bukkit.attribute.Attribute.ENTITY_INTERACTION_RANGE);
        double reach = range == null ? 3.0 : range.getValue();
        org.bukkit.util.RayTraceResult hit = p.getWorld().rayTrace(eye, dir.clone().normalize(), reach,
                org.bukkit.FluidCollisionMode.NEVER, true, 0.0, e -> e instanceof LivingEntity && !e.equals(p)
                        && !io.github.butterflysmp.rpg.paper.fight.FightCopies.isCopy(e)); // F9e a: never aim at a copy
        Entity picked = hit == null ? null : hit.getHitEntity();
        String at = hit == null ? "none" : fmt(hit.getHitPosition().distance(eye.toVector()));
        run.log("DRIVE " + what + " tag=" + tag + " reach=" + fmt(reach) + " picked="
                + (picked == null ? (hit != null && hit.getHitBlock() != null ? "block " + hit.getHitBlock().getType().getKey().getKey() : "none")
                        : picked.getUniqueId() + " " + picked.getType().getKey().getKey()) + " at=" + at);
        if (picked != null) p.attack(picked);
        return Optional.empty();
    }

    /** SHOOT_ARROW (step R7a): a real arrow, the player its shooter, from his eye toward the shot's shape. */
    private Optional<String> shootArrow(Player p, String tag) {
        var s = shapeOf(p, tag);
        if (s.isEmpty()) return Optional.of("no shot tagged '" + tag + "' carrying a shape within " + (int) REACH + " blocks");
        Location eye = p.getEyeLocation();
        var c = s.get().getValue();
        org.bukkit.util.Vector dir = new org.bukkit.util.Vector(c.x() - eye.getX(), c.y() - eye.getY(), c.z() - eye.getZ());
        double d = dir.length();
        org.bukkit.entity.Arrow arrow = p.launchProjectile(org.bukkit.entity.Arrow.class, dir.normalize().multiply(2.0));
        arrow.addScoreboardTag(SelfTestSnapshot.MOB_TAG);
        arrow.setPickupStatus(org.bukkit.entity.AbstractArrow.PickupStatus.DISALLOWED);
        run.log("DRIVE shoot_arrow tag=" + tag + " arrow=" + arrow.getUniqueId() + " shooter=" + p.getUniqueId()
                + " d=" + fmt(d));
        return Optional.empty();
    }

    /** The tagged living entities within the beam steps' 48 blocks, nearest first. */
    private List<LivingEntity> taggedWithin48(Player p, String tag) {
        double r = SelfTestBeam.REACH;
        List<LivingEntity> found = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(r, r, r)) {
            if (e instanceof LivingEntity l && e.getScoreboardTags().contains(tag)) found.add(l);
        }
        found.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        return found;
    }

    /** SHOT (dragon-mobs step R7a): each tagged Phalanx fires on its next tick; forced on its OWN thread. */
    private Optional<String> shoot(Player p, String tag) {
        List<LivingEntity> found = taggedWithin48(p, tag);
        if (found.isEmpty()) {
            run.log(SelfTestBeam.noneLine(tag, "DRIVE shot", (int) SelfTestBeam.REACH));
            return Optional.empty();
        }
        for (LivingEntity e : found) {
            run.scheduler().onEntity(e, () -> {
                Optional<String> refused = run.shots().force(e);
                run.log(refused.map(why -> "DRIVE shot tag=" + tag + " " + e.getUniqueId() + " refused=" + why)
                        .orElse("DRIVE shot tag=" + tag + " " + e.getUniqueId()));
            });
        }
        return Optional.empty();
    }

    /** PROBE_SHOT (dragon-mobs step R7a): every live shot of each tagged Phalanx, read on the Phalanx's thread. */
    private Optional<String> probeShot(Player p, String tag) {
        List<LivingEntity> found = taggedWithin48(p, tag);
        if (found.isEmpty()) {
            run.log(SelfTestBeam.noneLine(tag, "SHOT", (int) SelfTestBeam.REACH));
            return Optional.empty();
        }
        for (LivingEntity e : found) {
            run.scheduler().onEntity(e, () -> {
                List<String> lines = run.shots().probe(e);
                if (lines.isEmpty()) run.log("SHOT tag=" + tag + " " + e.getUniqueId() + " live=0");
                for (String line : lines) run.log(line);
            });
        }
        return Optional.empty();
    }

    /** TELEPORT_DRAW (dragon-mobs step R6): fix each tagged Knell's next draw, on its own thread, and say so. */
    private Optional<String> teleportDraw(Player p, String arg) {
        SelfTestBeam.Draw d = SelfTestBeam.parseDraw(arg).orElseThrow(
                () -> new IllegalStateException("teleport_draw: the loader admitted '" + arg + "'"));
        double r = SelfTestBeam.REACH;
        List<LivingEntity> found = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(r, r, r)) {
            if (e instanceof LivingEntity l && e.getScoreboardTags().contains(d.tag())) found.add(l);
        }
        if (found.isEmpty()) {
            run.log(SelfTestBeam.noneLine(d.tag(), "DRIVE teleport_draw", (int) r));
            return Optional.empty();
        }
        for (LivingEntity e : found) {
            run.scheduler().onEntity(e, () -> {
                run.teleports().fix(e.getUniqueId(), d.draw());
                run.log(SelfTestBeam.drawLine(d.tag(), e.getUniqueId(), d.draw()));
            });
        }
        return Optional.empty();
    }

    /** PROBE_AT (dragon-mobs step R5): each tagged living mob within {@link SelfTestBeam#REACH}, nearest first. */
    private Optional<String> probeAt(Player p, String tag) {
        double r = SelfTestBeam.REACH;
        List<LivingEntity> found = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(r, r, r)) {
            if (e instanceof LivingEntity l && e.getScoreboardTags().contains(tag)) found.add(l);
        }
        if (found.isEmpty()) {
            run.log(SelfTestBeam.noneLine(tag, "AT", (int) r));
            return Optional.empty();
        }
        found.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        for (LivingEntity e : found) {
            org.bukkit.Location l = e.getLocation();
            run.log(SelfTestBeam.atLine(tag, e.getUniqueId(), l.getX(), l.getY(), l.getZ()));
        }
        return Optional.empty();
    }

    /**
     * BEAM (dragon-mobs step R5): each tagged living mob within {@link SelfTestBeam#REACH} blocks, nearest first, is
     * forced on its OWN thread ({@code Scheduler.onEntity}), so the force never writes another thread's clock. The DRIVE
     * line is logged there too, so it says whether the force took.
     */
    private Optional<String> beam(Player p, String tag) {
        double r = SelfTestBeam.REACH;
        List<LivingEntity> found = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(r, r, r)) {
            if (e instanceof LivingEntity l && e.getScoreboardTags().contains(tag)) found.add(l);
        }
        if (found.isEmpty()) {
            run.log(SelfTestBeam.noneLine(tag, "DRIVE beam", (int) r));
            return Optional.empty();
        }
        found.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        for (LivingEntity e : found) {
            run.scheduler().onEntity(e, () -> {
                Optional<String> refused = run.beams().force(e);
                run.log(refused.map(why -> SelfTestBeam.refusedLine(tag, e.getUniqueId(), why))
                        .orElse(SelfTestBeam.driveLine(tag, e.getUniqueId())));
            });
        }
        return Optional.empty();
    }

    /**
     * THAW and PROBE_MOTION (the follow-up of 2026-11-17): act on every LIVING entity carrying {@code tag} within
     * reach, nearest first, or log that there was none. Unlike {@link #creepers}, any mob: a husk's motion is read too.
     */
    private Optional<String> tagged(Player p, String tag, String what, java.util.function.Consumer<LivingEntity> act) {
        List<LivingEntity> found = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(REACH, REACH, REACH)) {
            if (e instanceof LivingEntity l && e.getScoreboardTags().contains(tag)) found.add(l);
        }
        if (found.isEmpty()) {
            // Each caller's own line head (step R7b: PROBE_SHIELD's is SHIELD; before it, this said MOTION for every
            // caller but thaw).
            run.log((what.equals("thaw") ? "DRIVE thaw" : what.equals("shield") ? "SHIELD" : "MOTION") + " tag=" + tag
                    + " none within " + (int) REACH + " blocks");
            return Optional.empty();
        }
        found.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        for (LivingEntity e : found) act.accept(e);
        return Optional.empty();
    }

    // --- the steps added for dragon-mobs step R3 (GATE-dragon-blast.md; SelfTestBlast) -----------------------------

    /**
     * DETONATE, IGNITE and PROBE_FUSE: act on every creeper carrying {@code tag} within reach, nearest first. A
     * driving verb logs {@code DRIVE <verb> <uuid>} BEFORE it acts, so the line precedes whatever the act logs.
     */
    private Optional<String> creepers(Player p, String tag, String verb,
                                      java.util.function.Consumer<org.bukkit.entity.Creeper> act) {
        List<org.bukkit.entity.Creeper> found = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(REACH, REACH, REACH)) {
            if (e instanceof org.bukkit.entity.Creeper c && e.getScoreboardTags().contains(tag)) found.add(c);
        }
        if (found.isEmpty()) {
            run.log((verb == null ? "FUSE" : "DRIVE " + verb) + " tag=" + tag + " none within " + (int) REACH + " blocks");
            return Optional.empty();
        }
        found.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        for (org.bukkit.entity.Creeper c : found) {
            if (verb != null) run.log("DRIVE " + verb + " tag=" + tag + " " + c.getUniqueId());
            act.accept(c);
        }
        return Optional.empty();
    }

    // --- the steps added after the 2026-11-15 boot (GATE-dragon-fix.md) -------------------------------------------

    /**
     * SPAWN: {@code /rpg spawn}'s own path ({@code RpgCommand.spawnFor}), with the row's tag, {@code t} and
     * {@code selftest} added inside the pre-spawn consumer, and the AI switched off there when {@code frozen}
     * ({@code setAI(false)} is NoAI; {@code setRemoveWhenFarAway(false)} is PersistenceRequired, as the old
     * {@code data merge} lines set). The mob is tagged by identity, so there is nothing for a selector to confuse.
     */
    private Optional<String> spawn(Player p, String arg) {
        SelfTestSpawn.Spec spec = SelfTestSpawn.parse(arg).orElseThrow(
                () -> new IllegalStateException("spawn: the loader admitted '" + arg + "'"));
        Optional<LivingEntity> spawned = run.spawner().spawn(p, spec.mob(), spec.stage(), spec.gearScore(), entity -> {
            entity.addScoreboardTag(spec.tag());
            entity.addScoreboardTag("t");
            entity.addScoreboardTag(SelfTestSnapshot.MOB_TAG);
            if (spec.frozen()) entity.setAI(false);
            entity.setRemoveWhenFarAway(false);
        });
        run.log(spawned.map(e -> "DRIVE spawn tag=" + spec.tag() + " " + e.getUniqueId() + " " + spec.mob()
                        + (spec.frozen() ? " frozen" : " live"))
                .orElse("DRIVE spawn tag=" + spec.tag() + " REFUSED " + spec.mob()));
        return Optional.empty();
    }

    /** DIFFICULTY: log what the world has and what this gate declares, and set it on the global scheduler. */
    private Optional<String> difficulty(Player p, String arg) {
        org.bukkit.Difficulty want = SelfTestStaging.difficulty(arg).orElseThrow(
                () -> new IllegalStateException("difficulty: the loader admitted '" + arg + "'"));
        org.bukkit.World world = p.getWorld();
        run.log("DIFFICULTY found=" + world.getDifficulty() + " set=" + want);
        run.scheduler().onGlobal(() -> world.setDifficulty(want));
        return Optional.empty();
    }

    /** PROBE_TARGET: what each tagged mob's AI is after. {@code self} is the run's player. */
    /** The body's {@code Attribute.SCALE} value to three places, or {@code none} (no body, or no such attribute). */
    static String scaleOf(Entity body) {
        if (!(body instanceof LivingEntity l)) return "none";
        org.bukkit.attribute.AttributeInstance a = l.getAttribute(org.bukkit.attribute.Attribute.SCALE);
        return a == null ? "none" : String.format(java.util.Locale.ROOT, "%.3f", a.getValue());
    }

    /** PROBE_SUMMON (4d): one line per summon of his the store owns; the row's reach is printed, never judged. */
    private Optional<String> probeSummon(Player p, String arg) {
        double reach = Double.parseDouble(arg.trim());
        var adapters = run.adapters();
        int n = 0;
        for (var s : adapters.summons().all()) {
            if (!s.owner().equals(p.getUniqueId())) continue;
            n++;
            Entity body = org.bukkit.Bukkit.getEntity(s.body());
            boolean alive = body instanceof LivingEntity l && !l.isDead() && l.isValid();
            String health = adapters.stats().tracks(s.body())
                    ? String.format(java.util.Locale.ROOT, "%.3f/%.3f", adapters.stats().current(s.body()), adapters.stats().max(s.body()))
                    : "untracked";
            String at = body == null ? "unknown" : String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f",
                    body.getLocation().getX(), body.getLocation().getY(), body.getLocation().getZ());
            double d = body == null || !body.getWorld().equals(p.getWorld()) ? -1 : body.getLocation().distance(p.getLocation());
            LivingEntity target = body instanceof org.bukkit.entity.Mob m ? m.getTarget() : null;
            run.log("SUMMONPROBE weapon=" + s.weaponId() + " body=" + s.body() + " alive=" + alive + " health=" + health
                    + " at=" + at + String.format(java.util.Locale.ROOT, " dist_him=%.2f within=%.1f:%b", d, reach, d >= 0 && d <= reach)
                    + " target=" + adapters.summons().current(s.body()).map(java.util.UUID::toString).orElse("none")   // R3: OUR guard's
                    + " tier=" + adapters.summons().currentTier(s.body()).map(w -> w.name().toLowerCase(java.util.Locale.ROOT)).orElse("none")   // G7: the tier it holds it at
                    + " vanilla_target=" + (target == null ? "none" : target.getUniqueId())   // the body's own, kept
                    + " directed=" + adapters.summons().directed(s.body()).map(java.util.UUID::toString).orElse("none")
                    // GATE-blaze-lantern (2026-12-01): which body and its size, as the server holds them. LAST, so every
                    // older field reads as before. The scale is the attribute's VALUE (what the body is drawn at).
                    + " entity=" + (body == null ? "unknown" : body.getType().getKey().getKey())
                    + " scale=" + scaleOf(body)
                    // SUMMON COPIES (C6, 2026-12-20): which copy cast it, so a gate can tell two copies' summons apart (one
                    // line per summon of his, as before). LAST, so every older field reads as before.
                    + " " + io.github.butterflysmp.rpg.core.summon.SummonTrace.itemToken(s.itemId()));
        }
        if (n == 0) run.log("SUMMONPROBE none owner=" + p.getUniqueId() + " store=" + adapters.summons().all().size());
        return Optional.empty();
    }

    // ------------------------------------------------------------------------------------------------ the ride (PR 5, D1)

    /** MOUNT (D1): the synthetic main-hand right click on HIS summon of this weapon, into every listener. */
    private Optional<String> mount(Player p, String weapon) {
        Optional<java.util.UUID> id = run.adapters().summons().bodyOf(p.getUniqueId(), weapon.trim());
        Entity body = id.map(Bukkit::getEntity).orElse(null);
        if (body == null) {
            run.log(SelfTestRide.mountNoneLine(weapon.trim()));
            return Optional.of("no summon of his for " + weapon.trim());
        }
        var event = new org.bukkit.event.player.PlayerInteractEntityEvent(p, body, org.bukkit.inventory.EquipmentSlot.HAND);
        Bukkit.getPluginManager().callEvent(event);
        Entity vehicle = p.getVehicle();
        run.log(SelfTestRide.mountLine(weapon.trim(), body.getUniqueId(), event.isCancelled(),
                vehicle == null ? null : vehicle.getUniqueId(), Bukkit.getCurrentTick()));
        return Optional.empty();
    }

    /** RIDE_INPUT (D1): the synthetic key change, into every listener (R5's route). */
    private Optional<String> rideInput(Player p, String arg) {
        SelfTestRide.Keys k = SelfTestRide.parseKeys(arg).orElseThrow();   // the loader refused anything else
        Bukkit.getPluginManager().callEvent(new org.bukkit.event.player.PlayerInputEvent(p, SelfTestRide.Input.of(k)));
        run.log(SelfTestRide.inputLine(k, Bukkit.getCurrentTick()));
        return Optional.empty();
    }

    /** SNEAK (D1): his shift, as the server holds it; read back after. */
    private Optional<String> sneak(Player p, String arg) {
        boolean on = SelfTestRide.parseSneak(arg).orElseThrow();   // the loader refused anything else
        p.setSneaking(on);
        run.log(SelfTestRide.sneakLine(on, p.isSneaking(), Bukkit.getCurrentTick()));
        return Optional.empty();
    }

    /** PROBE_RIDE (D1): his ride as the server holds it. It never judges. */
    private Optional<String> probeRide(Player p, String weapon) {
        Entity vehicle = p.getVehicle();
        java.util.UUID vid = vehicle == null ? null : vehicle.getUniqueId();
        Entity body = run.adapters().summons().bodyOf(p.getUniqueId(), weapon.trim()).map(Bukkit::getEntity).orElse(null);
        if (body == null) {
            run.log(SelfTestRide.probeNoneLine(weapon.trim(), vid));
            return Optional.empty();
        }
        org.bukkit.attribute.AttributeInstance step = body instanceof LivingEntity l
                ? l.getAttribute(org.bukkit.attribute.Attribute.STEP_HEIGHT) : null;
        org.bukkit.Location h = p.getLocation();
        org.bukkit.Location b = body.getLocation();
        run.log(SelfTestRide.probeLine(weapon.trim(), body.getUniqueId(), vid,
                body.getPassengers().stream().map(Entity::getUniqueId).toList(), h.getX(), h.getY(), h.getZ(),
                b.getX(), b.getY(), b.getZ(), b.getYaw(), step == null ? Double.NaN : step.getValue(), body.isOnGround(),
                Bukkit.getCurrentTick()));
        return Optional.empty();
    }

    /**
     * PROBE_BITE_SWEEP (ride/l-probes): his item cooldown on the weapon's bite group, the sweep his hotbar draws
     * ({@code BiteSweep}), beside his summon's bite clock. READ, the 26.3 server jar: {@code CraftHumanEntity.getCooldown(Key)}
     * returns {@code ItemCooldowns.getRemainingCooldown}, {@code max(0, endTime - tickCount)}. It never judges.
     */
    private Optional<String> probeBiteSweep(Player p, String a) {
        SelfTestRide.SweepArg arg = SelfTestRide.parseSweep(a).orElseThrow();   // the loader refused anything else
        org.bukkit.NamespacedKey group = run.adapters().keys().summonBiteGroup(arg.weapon());
        int item = p.getCooldown(group);   // HumanEntity#getCooldown(Key): the group's remaining ticks, READ
        long now = Bukkit.getCurrentTick();
        java.util.UUID body = run.adapters().summons().bodyOf(p.getUniqueId(), arg.weapon()).orElse(null);
        Long clock = body == null ? null
                : run.adapters().summons().biteRemaining(body, now, arg.cadence());
        Entity vehicle = p.getVehicle();
        run.log(SelfTestRide.sweepLine(arg.weapon(), group.toString(), item, clock, arg.cadence(), body,
                vehicle == null ? null : vehicle.getUniqueId(), now));
        return Optional.empty();
    }

    /** MOB_TARGET (4d): the nearest living mob with this tag targets him now. */
    private Optional<String> mobTarget(Player p, String arg) {
        // G-S2 (the summon fix's gate, 2026-11-26): "<tag> clear" makes the mob target NOBODY, through the same seam (a
        // null target is never refused), so "the reason lapses" is staged, not hoped for.
        String[] f = arg.trim().split("\\s+");
        String tag = f[0];
        boolean clear = f.length == 2 && f[1].equals("clear");
        if (f.length > 2 || (f.length == 2 && !clear)) return Optional.of("MOB_TARGET wants '<tag>' or '<tag> clear', got '" + arg + "'");
        Entity best = null;
        for (Entity e : p.getNearbyEntities(REACH, REACH, REACH)) {
            if (!(e instanceof org.bukkit.entity.Mob) || !e.getScoreboardTags().contains(tag) || e.isDead()) continue;
            if (best == null || e.getLocation().distanceSquared(p.getLocation()) < best.getLocation().distanceSquared(p.getLocation())) {
                best = e;
            }
        }
        if (best == null) {
            run.log("DRIVE mob_target tag=" + tag + " none within " + (int) REACH + " blocks");
            return Optional.of("no mob tagged " + tag + " within " + (int) REACH + " blocks");
        }
        // Through the engine's one targeting seam (the Blink Tome's K7): refused while he is blinked, and the refusal
        // writes its own BLINK REFUSED-TARGET line. The DRIVE line says which happened.
        boolean set = io.github.butterflysmp.rpg.paper.adapter.MobTargets.set((org.bukkit.entity.Mob) best, clear ? null : p,
                run.adapters().targetGuard());
        run.log("DRIVE mob_target " + best.getUniqueId() + " tag=" + tag + (clear ? " clear" : set ? "" : " refused")
                + " tick=" + Bukkit.getCurrentTick());
        return Optional.empty();
    }

    private Optional<String> probeTarget(Player p, String tag) {
        List<Entity> tagged = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(REACH, REACH, REACH)) if (e.getScoreboardTags().contains(tag)) tagged.add(e);
        if (tagged.isEmpty()) {
            run.log("TARGET tag=" + tag + " none within " + (int) REACH + " blocks");
            return Optional.empty();
        }
        tagged.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        for (Entity e : tagged) {
            if (!(e instanceof org.bukkit.entity.Mob mob)) continue;
            LivingEntity target = mob.getTarget();
            String who = target == null ? "none"
                    : target.getUniqueId().equals(p.getUniqueId()) ? "self"
                    : target.getType().getKey().getKey() + " " + target.getUniqueId();
            // The Clump of Gold (2026-12-12: now the Piglin Belt, id still clump_of_gold)'s gate (2026-11-30): a piglin's or brute's brain ANGRY_AT, the server's own "provoked"
            // (G2b), appended for those kinds alone, so every other mob's TARGET line keeps its shape.
            String anger = "";
            if (mob instanceof org.bukkit.entity.PiglinAbstract) {
                java.util.UUID angry = mob.getMemory(org.bukkit.entity.memory.MemoryKey.ANGRY_AT);
                anger = " angry_at=" + (angry == null ? "none" : angry.equals(p.getUniqueId()) ? "self" : angry.toString());
            }
            run.log("TARGET tag=" + tag + " " + mob.getUniqueId() + " type=" + mob.getType().getKey().getKey()
                    + " target=" + who + " dead=" + mob.isDead() + anger);
        }
        return Optional.empty();
    }

    /** RETURN: back to where the run began, so a box relative to the player's block is the row's box again. */
    private Optional<String> returnToStart(Player p) {
        // The run's STAGE point: where it began, or the pad's stand point once a PAD step has moved him (2026-11-23).
        org.bukkit.Location start = run.stage();
        p.teleportAsync(start);
        run.log("DRIVE return " + String.format(Locale.ROOT, "%.2f %.2f %.2f", start.getX(), start.getY(), start.getZ()));
        return Optional.empty();
    }

    private Optional<String> command(Player p, String text) {
        run.log("CMD /" + text);
        // X6 (b): a command that reads where he looks (ScenarioLint.readsLook) names the view it reads, as the press lines do.
        if (ScenarioLint.readsLook(new Scenario.Step(Scenario.Verb.CMD, text))) {
            run.log(lookCommandLine(p.getLocation().getYaw(), p.getLocation().getPitch()));
        }
        boolean handled = p.performCommand(text);
        if (!handled) run.log("CMD-UNHANDLED /" + text);   // a fact the dispatcher returned, not a judgement
        return Optional.empty();
    }

    private Optional<String> trace() {
        if (!run.nameplates().tracing()) run.nameplates().toggleTrace();
        run.log("DRIVE trace on=" + run.nameplates().tracing());
        return Optional.empty();
    }

    private Optional<String> attack(Player p, String tag) {
        Optional<Entity> target = nearestTagged(p, tag);
        if (target.isEmpty()) return Optional.of("no entity tagged '" + tag + "' within " + (int) REACH + " blocks");
        Entity e = target.get();
        var attr = p.getAttribute(org.bukkit.attribute.Attribute.ATTACK_DAMAGE);
        double attackDamage = attr == null ? 0.0 : attr.getValue();
        run.log("DRIVE attack Player#attack target=" + e.getUniqueId() + " " + e.getType().getKey().getKey()
                + " d=" + fmt(p.getLocation().distance(e.getLocation())) + " charge=" + fmt(p.getAttackCooldown())
                + " attack_damage=" + fmt(attackDamage));
        // WHAT THIS INSTRUMENT CANNOT DO (GATE-fight-mage.md MG2): with no attack damage, Player.attack raises NO damage
        // event at all. READ, Player.attack: it hurts only if the base or the enchanted damage is above 0. And a held
        // weapon with no melee of ours (a staff, a bow) pins ATTACK_DAMAGE to 0 (WeaponItems' melee suppressor). So the
        // zero is said out loud: a row that means a melee hit must hold a melee weapon first.
        if (!(attackDamage > 0.0)) {
            run.log("DRIVE attack NO_DAMAGE_EVENT attack_damage=" + fmt(attackDamage)
                    + ": Player.attack raises no damage event with no attack damage; hold a melee weapon");
        }
        p.attack(e);
        return Optional.empty();
    }

    private Optional<String> aim(Player p, String tag) {
        Optional<Entity> target = nearestTagged(p, tag);
        if (target.isEmpty()) return Optional.of("no entity tagged '" + tag + "' within " + (int) REACH + " blocks");
        Entity e = target.get();
        Location feet = p.getLocation();
        Location eye = e instanceof LivingEntity l ? l.getEyeLocation() : e.getLocation();
        SelfTestAim.Rotation r = SelfTestAim.at(feet.getX(), feet.getY(), feet.getZ(), p.getEyeHeight(),
                eye.getX(), eye.getY(), eye.getZ());
        Location turned = feet.clone();
        turned.setYaw(r.yaw());
        turned.setPitch(r.pitch());
        run.log("DRIVE aim teleportAsync eye->eye target=" + e.getUniqueId() + " " + e.getType().getKey().getKey()
                + " d=" + fmt(horizontal(p, e)) + " yaw=" + fmt(r.yaw()) + " pitch=" + fmt(r.pitch()));
        p.teleportAsync(turned);
        return Optional.empty();
    }

    private Optional<String> use(Player p) {
        ItemStack held = p.getInventory().getItemInMainHand();
        PlayerInteractEvent event = new PlayerInteractEvent(p, Action.RIGHT_CLICK_AIR,
                held.isEmpty() ? null : held, null, BlockFace.SELF, EquipmentSlot.HAND);
        run.log("DRIVE use PlayerInteractEvent RIGHT_CLICK_AIR HAND item=" + itemId(held)
                + " yaw=" + fmt(p.getLocation().getYaw()) + " pitch=" + fmt(p.getLocation().getPitch())
                + " cadence=excluded");
        // THE INSTRUMENT'S OWN PRESS IS KEPT OUT OF THE FIRE-CADENCE SAMPLE (2026-11-22, the seat's brief, PR 1): the
        // event is synchronous, and WeaponFire.attempt records inside it, so the mark covers exactly this press.
        // GATE-knell-beam.md HF1R2's cleared sample mixed presses like this one with Ben's own.
        run.fireCadence().excluding(p.getUniqueId(), () -> Bukkit.getPluginManager().callEvent(event));
        // WHAT EVERY LISTENER LEFT OF THE PRESS (GATE-broken-bottle.md, 2026-11-25): an AUTO reading of the server's
        // verdict, never of what vanilla then does (this event is synthetic; no packet follows it). READ, the pinned API:
        // the event starts at useItemInHand=DEFAULT and, with no block, useInteractedBlock=DENY.
        run.log(useResultLine(event.useItemInHand().name(), event.useInteractedBlock().name()));
        return Optional.empty();
    }

    /** INTERACT_ENTITY (Scenario.Verb): the server's verdict on a right click on the tagged entity. Nothing vanilla follows. */
    private Optional<String> interactEntity(Player p, String tag) {
        Optional<Entity> target = nearestTagged(p, tag);
        if (target.isEmpty()) return Optional.of("no entity tagged '" + tag + "' within " + (int) REACH + " blocks");
        Entity e = target.get();
        ItemStack held = p.getInventory().getItemInMainHand();
        run.log("DRIVE interact_entity PlayerInteractAtEntityEvent HAND item=" + itemId(held) + " target=" + e.getUniqueId()
                + " " + e.getType().getKey().getKey());
        var event = new org.bukkit.event.player.PlayerInteractAtEntityEvent(p, e, new org.bukkit.util.Vector(0, 0.5, 0),
                EquipmentSlot.HAND);
        Bukkit.getPluginManager().callEvent(event);
        ItemStack after = p.getInventory().getItemInMainHand();
        String tamed = e instanceof org.bukkit.entity.Tameable t ? String.valueOf(t.isTamed()) : "-";
        run.log(interactResultLine(event.isCancelled(), tamed, itemId(after), after.isEmpty() ? 0 : after.getAmount()));
        return Optional.empty();
    }

    /** The INTERACT_ENTITY driver's line. Pure, pinned. */
    static String interactResultLine(boolean cancelled, String tamed, String held, int amount) {
        return "INTERACT result cancelled=" + cancelled + " tamed=" + tamed + " held=" + held + " amount=" + amount;
    }

    /** The RESET_CHARGE driver's line: {@code DRIVE reset_charge cooldown=<before>-><after>}, four decimals. Pure, pinned. */
    static String resetChargeLine(float before, float after) {
        return String.format(Locale.ROOT, "DRIVE reset_charge HumanEntity#resetCooldown cooldown=%.4f->%.4f", before, after);
    }

    /** The USE driver's second line: {@code USE result useItemInHand=<r> useInteractedBlock=<r>}. Pure, pinned. */
    static String useResultLine(String useItemInHand, String useInteractedBlock) {
        return "USE result useItemInHand=" + useItemInHand + " useInteractedBlock=" + useInteractedBlock;
    }

    private Optional<String> swing(Player p) {
        run.log("DRIVE swing PlayerArmSwingEvent HAND item=" + itemId(p.getInventory().getItemInMainHand()));
        Bukkit.getPluginManager().callEvent(new PlayerArmSwingEvent(p, EquipmentSlot.HAND));
        return Optional.empty();
    }

    /**
     * THE DROP DRIVER'S LINE (X6 (b), 2026-11-28: the yaw and pitch the cast reads, as the use line has carried them):
     * {@code DRIVE drop HumanEntity#dropItem(false) item=<i> returned=<b> heldAfter=<i> yaw=<y> pitch=<p>}. Pure, pinned.
     */
    static String dropLine(String before, boolean dropped, String after, float yaw, float pitch) {
        return "DRIVE drop HumanEntity#dropItem(false) item=" + before + " returned=" + dropped + " heldAfter=" + after
                + " yaw=" + fmt(yaw) + " pitch=" + fmt(pitch);
    }

    /** X6 (b): the line before a look-reading command, {@code DRIVE look yaw=<y> pitch=<p>}. Pure, pinned. */
    static String lookCommandLine(float yaw, float pitch) {
        return "DRIVE look yaw=" + fmt(yaw) + " pitch=" + fmt(pitch);
    }

    private Optional<String> drop(Player p) {
        String before = itemId(p.getInventory().getItemInMainHand());
        boolean dropped = p.dropItem(false);
        run.log(dropLine(before, dropped, itemId(p.getInventory().getItemInMainHand()), p.getLocation().getYaw(),
                p.getLocation().getPitch()));
        return Optional.empty();
    }

    /**
     * Select a hotbar slot holding {@code what}. A weapon outside the hotbar is MOVED into an empty hotbar slot first
     * (staging, logged as STAGE); the stone is never moved, because its slot is the player's choice. WITH NO EMPTY
     * HOTBAR SLOT (2026-11-21, PR B item 3), the weapon is SWAPPED with the first hotbar slot that is not the stone
     * ({@link SelfTestStaging#hotbarPlan}): the displaced item takes the weapon's old slot, nothing is dropped or
     * destroyed, and the run's inventory restore puts both back. Before this, a full hotbar skipped the row. The slot change
     * is the client's order: {@code PlayerItemHeldEvent} first, then the slot only if no listener cancelled it
     * ({@code ServerGamePacketListenerImpl.handleSetCarriedItem}, read from the jar). The charge reset that follows
     * is vanilla's own, in {@code Player.tick}, whatever changed the slot.
     */
    private Optional<String> hold(Player p, String what) {
        PlayerInventory inv = p.getInventory();
        Predicate<ItemStack> match = switch (what) {
            case "empty" -> item -> item == null || item.isEmpty();
            case "stone" -> item -> item != null && StoneItems.isStone(item, keys);
            // An accessory by its id too (the Healing Tome's gate, 2026-11-26): an accessory carries no weapon id.
            // And a minted tool by its tool id (GATE-tools, 2026-12-02).
            default -> item -> item != null && (WeaponItems.weaponId(item, keys).filter(what::equals).isPresent()
                    || io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.accessoryId(item, keys).filter(what::equals).isPresent()
                    || io.github.butterflysmp.rpg.paper.weapon.ToolItems.toolId(item, keys).filter(what::equals).isPresent());
        };
        int slot = -1;
        for (int i = 0; i < 9 && slot < 0; i++) if (match.test(inv.getItem(i))) slot = i;
        if (slot < 0 && !what.equals("empty") && !what.equals("stone")) {
            int from = -1;
            for (int i = 9; i < 36 && from < 0; i++) if (match.test(inv.getItem(i))) from = i;
            boolean[] empty = new boolean[9];
            boolean[] stone = new boolean[9];
            for (int i = 0; i < 9; i++) {
                ItemStack it = inv.getItem(i);
                empty[i] = it == null || it.isEmpty();
                stone[i] = it != null && StoneItems.isStone(it, keys);
            }
            SelfTestStaging.HotbarPlan plan = SelfTestStaging.hotbarPlan(from, empty, stone);
            if (plan.kind() == SelfTestStaging.HotbarPlan.Kind.MOVE) {
                inv.setItem(plan.to(), inv.getItem(plan.from()));
                inv.setItem(plan.from(), null);
                run.log("STAGE moved " + what + " from slot " + plan.from() + " to hotbar " + plan.to());
                slot = plan.to();
            } else if (plan.kind() == SelfTestStaging.HotbarPlan.Kind.SWAP) {
                // An EXCHANGE of the two slots, never a drop: the displaced item takes the weapon's old slot.
                ItemStack displaced = inv.getItem(plan.to());
                inv.setItem(plan.to(), inv.getItem(plan.from()));
                inv.setItem(plan.from(), displaced);
                run.log("STAGE swapped " + what + " from slot " + plan.from() + " with hotbar " + plan.to()
                        + ", which held " + itemId(displaced) + " (now in slot " + plan.from() + ")");
                slot = plan.to();
            }
        }
        if (slot < 0) return Optional.of("no hotbar slot holds " + what);
        int previous = inv.getHeldItemSlot();
        if (previous != slot) {
            PlayerItemHeldEvent event = new PlayerItemHeldEvent(p, previous, slot);
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled()) return Optional.of("PlayerItemHeldEvent " + previous + "->" + slot + " was cancelled");
            inv.setHeldItemSlot(slot);
        }
        run.log("DRIVE hold PlayerItemHeldEvent+setHeldItemSlot " + previous + "->" + slot + " item=" + itemId(inv.getItem(slot)));
        return Optional.empty();
    }

    /**
     * HOLD_ONLY (2026-11-22, the seat's brief, PR 1): leave ONLY {@code weaponId} in the hotbar and hold it. The plan is
     * {@link SelfTestStaging#hotbarOnlyPlan}: every other hotbar item, the stone included, MOVES to an empty main slot;
     * with too few, nothing moves and the row is skipped. The weapon, if it was in the main inventory, goes to hotbar
     * slot 0. Then {@link #hold} selects it, through {@code PlayerItemHeldEvent}, and logs its usual line. The gate-boundary
     * and run restores put the inventory back as it was. Each move is logged as a STAGE line; the off hand is logged and
     * left alone (an off-hand right-click is vanilla's, never a weapon fire: {@code RpgListeners.onRightClick}).
     */
    private Optional<String> holdOnly(Player p, String weaponId) {
        PlayerInventory inv = p.getInventory();
        Predicate<ItemStack> isWeapon = item -> item != null
                && WeaponItems.weaponId(item, keys).filter(weaponId::equals).isPresent();
        int keep = -1;
        int fromMain = -1;
        for (int i = 0; i < 9 && keep < 0; i++) if (isWeapon.test(inv.getItem(i))) keep = i;
        if (keep < 0) for (int i = 9; i < 36 && fromMain < 0; i++) if (isWeapon.test(inv.getItem(i))) fromMain = i;
        if (keep < 0 && fromMain < 0) return Optional.of("no inventory slot holds " + weaponId);

        boolean[] occupied = new boolean[9];
        for (int i = 0; i < 9; i++) occupied[i] = inv.getItem(i) != null && !inv.getItem(i).isEmpty();
        boolean[] mainEmpty = new boolean[27];
        for (int i = 0; i < 27; i++) mainEmpty[i] = inv.getItem(9 + i) == null || inv.getItem(9 + i).isEmpty();
        Optional<int[]> plan = SelfTestStaging.hotbarOnlyPlan(occupied, keep, mainEmpty);
        if (plan.isEmpty()) return Optional.of("too few empty inventory slots to clear the hotbar for " + weaponId);
        int[] dest = plan.get();
        for (int i = 0; i < 9; i++) {
            if (dest[i] < 0) continue;
            ItemStack moved = inv.getItem(i);
            inv.setItem(dest[i], moved);
            inv.setItem(i, null);
            run.log("STAGE hold_only moved " + itemId(moved) + " from hotbar " + i + " to slot " + dest[i]);
        }
        if (fromMain >= 0) {
            inv.setItem(0, inv.getItem(fromMain));
            inv.setItem(fromMain, null);
            run.log("STAGE hold_only moved " + weaponId + " from slot " + fromMain + " to hotbar 0");
        }
        int left = 0;
        for (int i = 0; i < 9; i++) if (inv.getItem(i) != null && !inv.getItem(i).isEmpty()) left++;
        run.log("STAGE hold_only hotbar items=" + left + " offhand=" + itemId(inv.getItemInOffHand()));
        return hold(p, weaponId);
    }

    /**
     * R2 (the seat, 2026-12-01): CLICK by a NAME. Every top-menu slot whose plain name starts with the label is a match; more
     * than one is refused ({@link SelfTestClick#ambiguity}), logged as {@code DRIVE click AMBIGUOUS …}, and the row is
     * SKIPPED with that line. Exactly one is clicked by {@link #click}.
     */
    private Optional<String> clickNamed(Player p, String a) {
        return clickNamed(p, a, ClickType.LEFT, InventoryAction.PICKUP_ALL);
    }

    /** {@link #clickNamed(Player, String)} with the click and action given: LEFT PICKUP_ALL, or RIGHT PICKUP_HALF. */
    private Optional<String> clickNamed(Player p, String a, ClickType type, InventoryAction action) {
        InventoryView view = p.getOpenInventory();
        Inventory top = view.getTopInventory();
        // A slot matches by its visible name OR its menu-given SELFTEST NAME (the seat's amendment 1, ruling 2, 2026-12-21:
        // the Build screen's restyled cells answer to the names frozen scenarios click). A menu that gives none: as before.
        Menu menu = top.getHolder() instanceof Menu m ? m : null;
        if (menu != null) {
            List<SelfTestClick.Match> matches = new ArrayList<>();
            for (int raw = 0; raw < top.getSize(); raw++) {
                ItemStack item = top.getItem(raw);
                if (item == null || item.isEmpty()) continue;
                String name = plain(item.effectiveName());
                if (SelfTestClick.matches(name, menu.selftestName(raw), a)) matches.add(new SelfTestClick.Match(raw, name));
            }
            Optional<String> refused = SelfTestClick.ambiguity(a, matches);
            if (refused.isPresent()) {
                run.log("DRIVE click AMBIGUOUS " + refused.get());
                return refused;
            }
        }
        return click(p, a, (raw, item) -> SelfTestClick.matches(plain(item.effectiveName()),
                menu == null ? Optional.empty() : menu.selftestName(raw), a), "name^=\"" + a + "\"", type, action);
    }

    /** A plain left click, routed exactly as the client's is: {@code RpgListeners.onMenuClick} → {@code Menu.handleClick}. */
    private Optional<String> click(Player p, String arg, Predicate<ItemStack> match, String label) {
        return click(p, arg, match, label, ClickType.LEFT, InventoryAction.PICKUP_ALL);
    }

    /** {@link #click(Player, String, Predicate, String)} with the click and action given. */
    private Optional<String> click(Player p, String arg, Predicate<ItemStack> match, String label, ClickType type,
                                   InventoryAction action) {
        return click(p, arg, (raw, item) -> match.test(item), label, type, action);
    }

    /** The same click, matched on the slot's raw index as well as its item (a menu's selftest name is per slot). */
    private Optional<String> click(Player p, String arg, java.util.function.BiPredicate<Integer, ItemStack> match,
                                   String label, ClickType type, InventoryAction action) {
        InventoryView view = p.getOpenInventory();
        Inventory top = view.getTopInventory();
        if (!(top.getHolder() instanceof Menu)) return Optional.of("no menu is open to click " + label);
        for (int raw = 0; raw < top.getSize(); raw++) {
            ItemStack item = top.getItem(raw);
            if (item == null || item.isEmpty() || !match.test(raw, item)) continue;
            run.log("DRIVE click InventoryClickEvent " + type + " " + action + " slot=" + raw + " "
                    + SelfTestLines.styled(item.effectiveName()));
            Bukkit.getPluginManager().callEvent(new InventoryClickEvent(view, InventoryType.SlotType.CONTAINER, raw,
                    type, action));
            return Optional.empty();
        }
        return Optional.of("no slot of " + top.getHolder().getClass().getSimpleName() + " matches " + label);
    }

    /**
     * A shift-click on the first slot of one half of the open view holding {@code weaponId}, routed as the client's is:
     * {@code RpgListeners.onMenuClick} → {@code Menu.handleClick} → {@code MenuRouting.shiftMove}, which performs the
     * move itself. The raw slot and its slot type come from the view, so {@code getClickedInventory()} names the half
     * the client's click would.
     */
    private Optional<String> shiftClick(Player p, String arg) {
        String[] f = arg.split("\\s+");
        if (f.length != 2 || !(f[0].equals("top") || f[0].equals("bottom"))) {
            return Optional.of("SHIFT_CLICK wants '<top|bottom> <weapon or armor id>', got '" + arg + "'");
        }
        InventoryView view = p.getOpenInventory();
        Inventory top = view.getTopInventory();
        if (!(top.getHolder() instanceof Menu)) return Optional.of("no menu is open to shift-click " + arg);
        boolean inTop = f[0].equals("top");
        int from = inTop ? 0 : top.getSize();
        int to = inTop ? top.getSize() : view.countSlots();
        for (int raw = from; raw < to; raw++) {
            ItemStack item = view.getItem(raw);
            if (item == null || item.isEmpty() || WeaponItems.weaponId(item, keys)   // armor too: GATE-armor-sets AS13, 2026-11-25
                    .or(() -> io.github.butterflysmp.rpg.paper.weapon.ArmorItems.armorId(item, keys))
                    // an accessory too: GATE-mana-necklace, 2026-11-30 (into the table, and out of the Equipment screen)
                    .or(() -> io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.accessoryId(item, keys))
                    .filter(f[1]::equals).isEmpty()) continue;
            run.log("DRIVE shift-click InventoryClickEvent SHIFT_LEFT MOVE_TO_OTHER_INVENTORY " + f[0] + " slot=" + raw
                    + " " + f[1] + " x" + item.getAmount());
            Bukkit.getPluginManager().callEvent(new InventoryClickEvent(view, view.getSlotType(raw), raw,
                    ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY));
            return Optional.empty();
        }
        return Optional.of("no " + f[0] + " slot of " + top.getHolder().getClass().getSimpleName() + " holds " + f[1]);
    }

    /**
     * SHIFT_CLICK_MATERIAL (GATE-fourth-update, amendment 1, D2): {@link #shiftClick}'s event, on the first slot of the
     * BOTTOM half holding a plain stack of the named vanilla material (no persistent key in our namespace), so
     * {@code MenuRouting.shiftMove} performs the move ({@link SelfTestShiftMaterial}).
     */
    private Optional<String> shiftClickMaterial(Player p, String arg) {
        String name = SelfTestShiftMaterial.parse(arg).orElseThrow();   // the loader refused anything else
        Material material = Material.matchMaterial(name);
        if (material == null || !material.isItem()) return Optional.of("shift_click_material: no item material '" + name + "'");
        InventoryView view = p.getOpenInventory();
        Inventory top = view.getTopInventory();
        if (!(top.getHolder() instanceof Menu)) return Optional.of("no menu is open to shift-click " + name);
        String ours = keys.weaponId.getNamespace();
        for (int raw = top.getSize(); raw < view.countSlots(); raw++) {
            ItemStack item = view.getItem(raw);
            if (item == null || item.isEmpty() || item.getType() != material) continue;
            if (item.hasItemMeta() && item.getItemMeta().getPersistentDataContainer().getKeys().stream()
                    .anyMatch(k -> k.getNamespace().equals(ours))) continue;   // ours: never a "vanilla material"
            run.log(SelfTestShiftMaterial.line(raw, name, item.getAmount()));
            Bukkit.getPluginManager().callEvent(new InventoryClickEvent(view, view.getSlotType(raw), raw,
                    ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY));
            return Optional.empty();
        }
        return Optional.of("no bottom slot of " + top.getHolder().getClass().getSimpleName() + " holds a plain " + name);
    }

    /**
     * BREAK_BLOCK (GATE-fourth-update, amendment 1, D1): the one named block, broken by his main-hand item through
     * {@code Player#breakBlock} ({@link SelfTestBreakBlock}); the held item's damage read before and after.
     */
    private Optional<String> breakBlock(Player p, String arg) {
        SelfTestBreakBlock.Offset o = SelfTestBreakBlock.parse(arg).orElseThrow();   // the loader refused anything else
        Block b = p.getLocation().getBlock().getRelative(o.dx(), o.dy(), o.dz());
        String was = b.getType().name();
        ItemStack before = p.getInventory().getItemInMainHand();
        String item = itemId(before);
        int damageBefore = io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.damageOf(before);
        boolean broke = p.breakBlock(b);
        int damageAfter = io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.damageOf(p.getInventory().getItemInMainHand());
        run.log(SelfTestBreakBlock.line(b.getX(), b.getY(), b.getZ(), was, item, damageBefore, damageAfter, broke,
                b.getType().name(), Bukkit.getCurrentTick()));
        return Optional.empty();
    }

    /**
     * VANILLA_USE (N2, the Mana Necklace's gate): one lapis use on a REAL vanilla view, its inputs built here (a COPY of
     * the main hand for {@code held}, plain lapis for {@code plain}), the result read, every input emptied, the view closed.
     * See {@link Scenario.Verb#VANILLA_USE}. His inventory is never read from or written to beyond the copy.
     */
    private Optional<String> vanillaUse(Player p, String arg) {
        String[] f = arg.trim().split("\\s+");
        String use = f[0];
        if (GOLD_USES.contains(use)) return vanillaUseGold(p, f);
        boolean held = f[1].equals("held");
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (held && (hand == null || hand.isEmpty())) return Optional.of("vanilla_use held: his main hand is empty");
        // netherite plain: an UNMINTED item of his held material (GATE-tools TL3's control), so it needs a held item too.
        if (use.equals("netherite") && (hand == null || hand.isEmpty())) return Optional.of("vanilla_use netherite: his main hand is empty");
        ItemStack input = held ? hand.clone()
                : use.equals("netherite") ? new ItemStack(hand.getType()) : new ItemStack(Material.LAPIS_LAZULI);
        input.setAmount(1);
        String inputName = held ? itemId(hand) : use.equals("netherite") ? "plain:" + hand.getType().getKey().getKey() : "lapis_lazuli";
        ItemStack result;
        if (use.equals("trim")) {
            InventoryView view = p.openSmithingTable(p.getLocation(), true);
            if (view == null || !(view.getTopInventory() instanceof org.bukkit.inventory.SmithingInventory smith)) {
                return Optional.of("vanilla_use: no smithing view opened");
            }
            smith.setInputTemplate(new ItemStack(Material.COAST_ARMOR_TRIM_SMITHING_TEMPLATE));
            smith.setInputEquipment(new ItemStack(Material.IRON_CHESTPLATE));
            smith.setInputMineral(input);
            result = smith.getResult();
            smith.setInputMineral(null);
            smith.setInputEquipment(null);
            smith.setInputTemplate(null);
        } else if (use.equals("netherite")) {
            // GATE-tools TL3 and TL4 (2026-12-02): the netherite upgrade on the same REAL smithing table. The base is the
            // input (a copy of his held item, or a plain one of its material); the template and the ingot are built here.
            InventoryView view = p.openSmithingTable(p.getLocation(), true);
            if (view == null || !(view.getTopInventory() instanceof org.bukkit.inventory.SmithingInventory smith)) {
                return Optional.of("vanilla_use: no smithing view opened");
            }
            smith.setInputTemplate(new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
            smith.setInputEquipment(input);
            smith.setInputMineral(new ItemStack(Material.NETHERITE_INGOT));
            result = smith.getResult();
            smith.setInputMineral(null);
            smith.setInputEquipment(null);
            smith.setInputTemplate(null);
        } else {
            InventoryView view = p.openWorkbench(p.getLocation(), true);
            if (view == null || !(view.getTopInventory() instanceof org.bukkit.inventory.CraftingInventory grid)) {
                return Optional.of("vanilla_use: no crafting view opened");
            }
            ItemStack[] matrix = new ItemStack[9];
            if (use.equals("blue_dye")) {
                matrix[0] = input;
            } else {
                matrix[0] = input;
                for (int i = 1; i < 9; i++) matrix[i] = new ItemStack(Material.LAPIS_LAZULI);
            }
            grid.setMatrix(matrix);
            result = grid.getResult();
            grid.setMatrix(new ItemStack[9]);
        }
        String shown = result == null || result.isEmpty() ? "none" : result.getType() + " x" + result.getAmount()
                + (result.getItemMeta() instanceof org.bukkit.inventory.meta.ArmorMeta armor && armor.hasTrim()
                ? " trim=" + armor.getTrim().getMaterial().key().value() : "");
        if (use.equals("netherite") && result != null && !result.isEmpty()) shown += offer(result, input);
        p.closeInventory();
        run.log("VANILLA use=" + use + " input=" + inputName + " result=" + shown);
        return Optional.empty();
    }

    /**
     * The smithing table's OFFER, whole (GATE-tools TL3, TL4, TL5): {@code id=<weapon, tool or armor id|none> wear=<damage>/<max>
     * enchant_data=<the raw container|null> rolled=<true|false> name=<styled> lore=[...]}, read off the result slot, never
     * off a taken item; then the BASE it was offered for, {@code input_wear=<damage>/<max> input_enchant_data=<raw|null>
     * input_rolled=<true|false>}, so the carry reads as equality on one line.
     */
    private String offer(ItemStack result, ItemStack input) {
        return " id=" + WeaponItems.weaponId(result, keys)
                        .or(() -> io.github.butterflysmp.rpg.paper.weapon.ToolItems.toolId(result, keys))
                        .or(() -> io.github.butterflysmp.rpg.paper.weapon.ArmorItems.armorId(result, keys)).orElse("none")
                + " wear=" + wearOf(result) + " enchant_data=" + enchantDataOf(result)
                + " rolled=" + io.github.butterflysmp.rpg.paper.weapon.EnchantItems.isRolled(result, keys)
                + " name=" + SelfTestLines.styled(result.effectiveName()) + " lore=" + lore(result)
                + " input_wear=" + wearOf(input) + " input_enchant_data=" + enchantDataOf(input)
                + " input_rolled=" + io.github.butterflysmp.rpg.paper.weapon.EnchantItems.isRolled(input, keys);
    }

    private static String wearOf(ItemStack item) {
        return (item.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable d ? d.getDamage() : -1)
                + "/" + io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.maxOf(item).orElse(0);   // the stack's own maximum first (2026-12-19)
    }

    private String enchantDataOf(ItemStack item) {
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        return meta == null ? null : meta.getPersistentDataContainer().get(keys.enchantData,
                org.bukkit.persistence.PersistentDataType.STRING);
    }

    /** The Clump of Gold's raw-gold uses (G5, 2026-11-30); the lapis uses above are unchanged. */
    private static final java.util.Set<String> GOLD_USES =
            java.util.Set.of("raw_gold_block", "furnace_load", "furnace_read", "pickup", "pickup_read");

    /** pickup: the item each tag's drop left, for its pickup_read. */
    private final java.util.Map<String, java.util.UUID> dropped = new java.util.HashMap<>();

    /**
     * VANILLA_USE, raw gold (G5): {@code raw_gold_block <held|plain>} on a real workbench view (the copy and eight plain raw
     * gold, or nine plain); {@code furnace_load <held|plain> <dx> <dy> <dz>} puts the input and one coal into the furnace,
     * smoker or blast furnace at that cell from his block; {@code furnace_read <dx> <dy> <dz>} logs that furnace's three
     * slots and its burn and cook times, then EMPTIES it (nothing drops when the cell is restored); {@code pickup <held|plain>
     * <tag>} drops the input at the nearest tagged mob's feet with no velocity and no pickup delay; {@code pickup_read <tag>}
     * logs whether that item still lies there and what the mob holds, then removes the item. {@code held} is a COPY of his
     * main hand; {@code plain} a plain raw gold (the control). His inventory is never written to.
     */
    private Optional<String> vanillaUseGold(Player p, String[] f) {
        String use = f[0];
        if (use.equals("furnace_read")) {
            org.bukkit.block.Block b = p.getLocation().getBlock().getRelative(Integer.parseInt(f[1]), Integer.parseInt(f[2]),
                    Integer.parseInt(f[3]));
            if (!(b.getState(false) instanceof org.bukkit.block.Furnace furnace)) {
                return Optional.of("vanilla_use furnace_read: no furnace at " + f[1] + "," + f[2] + "," + f[3]);
            }
            org.bukkit.inventory.FurnaceInventory inv = furnace.getInventory();
            run.log("VANILLA furnace_read at=" + f[1] + "," + f[2] + "," + f[3] + " block=" + b.getType()
                    + " input=" + slotName(inv.getSmelting()) + " fuel=" + stackName(inv.getFuel())
                    + " result=" + stackName(inv.getResult()) + " burn=" + furnace.getBurnTime() + " cook=" + furnace.getCookTime());
            inv.clear();
            return Optional.empty();
        }
        if (use.equals("pickup_read")) {
            java.util.UUID id = dropped.remove(f[1]);
            Entity item = id == null ? null : org.bukkit.Bukkit.getEntity(id);
            boolean present = item != null && item.isValid();
            LivingEntity mob = nearestTaggedLiving(p, f[1]);
            String hands = mob == null ? "mob=none" : "mob=" + mob.getUniqueId()
                    + " mainhand=" + stackName(mob.getEquipment() == null ? null : mob.getEquipment().getItemInMainHand())
                    + " offhand=" + stackName(mob.getEquipment() == null ? null : mob.getEquipment().getItemInOffHand());
            run.log("VANILLA pickup_read tag=" + f[1] + " item=" + id + " present=" + present + " " + hands);
            if (present) item.remove();
            return Optional.empty();
        }
        boolean held = f[1].equals("held");
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (held && (hand == null || hand.isEmpty())) return Optional.of("vanilla_use " + use + " held: his main hand is empty");
        ItemStack input = held ? hand.clone() : new ItemStack(Material.RAW_GOLD);
        input.setAmount(1);
        String inputName = held ? itemId(hand) : "raw_gold";
        switch (use) {
            case "raw_gold_block" -> {
                InventoryView view = p.openWorkbench(p.getLocation(), true);
                if (view == null || !(view.getTopInventory() instanceof org.bukkit.inventory.CraftingInventory grid)) {
                    return Optional.of("vanilla_use: no crafting view opened");
                }
                ItemStack[] matrix = new ItemStack[9];
                matrix[0] = input;
                for (int i = 1; i < 9; i++) matrix[i] = new ItemStack(Material.RAW_GOLD);
                grid.setMatrix(matrix);
                ItemStack result = grid.getResult();
                grid.setMatrix(new ItemStack[9]);
                p.closeInventory();
                run.log("VANILLA use=raw_gold_block input=" + inputName + " result=" + stackName(result));
            }
            case "furnace_load" -> {
                org.bukkit.block.Block b = p.getLocation().getBlock().getRelative(Integer.parseInt(f[2]), Integer.parseInt(f[3]),
                        Integer.parseInt(f[4]));
                if (!(b.getState(false) instanceof org.bukkit.block.Furnace furnace)) {
                    return Optional.of("vanilla_use furnace_load: no furnace at " + f[2] + "," + f[3] + "," + f[4]);
                }
                furnace.getInventory().setSmelting(input);
                furnace.getInventory().setFuel(new ItemStack(Material.COAL));
                run.log("VANILLA furnace_load at=" + f[2] + "," + f[3] + "," + f[4] + " block=" + b.getType() + " input=" + inputName);
            }
            case "pickup" -> {
                LivingEntity mob = nearestTaggedLiving(p, f[2]);
                if (mob == null) return Optional.of("vanilla_use pickup: no mob tagged " + f[2] + " within " + (int) REACH);
                org.bukkit.entity.Item item = mob.getWorld().dropItem(mob.getLocation(), input);
                item.setVelocity(new org.bukkit.util.Vector());
                item.setPickupDelay(0);
                dropped.put(f[2], item.getUniqueId());
                run.log("VANILLA pickup item=" + inputName + " dropped=" + item.getUniqueId() + " at=" + mob.getUniqueId());
            }
            default -> {
                return Optional.of("vanilla_use: unknown use " + use);
            }
        }
        return Optional.empty();
    }

    private static String stackName(ItemStack s) {
        return s == null || s.isEmpty() ? "none" : s.getType() + " x" + s.getAmount();
    }

    private String slotName(ItemStack s) {
        return s == null || s.isEmpty() ? "none" : itemId(s);
    }

    private LivingEntity nearestTaggedLiving(Player p, String tag) {
        LivingEntity best = null;
        for (Entity e : p.getNearbyEntities(REACH, REACH, REACH)) {
            if (!(e instanceof LivingEntity l) || !e.getScoreboardTags().contains(tag) || l.isDead()) continue;
            if (best == null || e.getLocation().distanceSquared(p.getLocation())
                    < best.getLocation().distanceSquared(p.getLocation())) best = l;
        }
        return best;
    }

    private Optional<String> dump(Player p, String what) {
        if (what.equals("held")) {
            ItemStack held = p.getInventory().getItemInMainHand();
            run.log("HELD " + itemId(held) + " " + held.getType() + " x" + held.getAmount() + " name="
                    + SelfTestLines.styled(held.effectiveName()) + " lore=" + lore(held));
            return Optional.empty();
        }
        InventoryView view = p.getOpenInventory();
        Inventory top = view.getTopInventory();
        if (!(top.getHolder() instanceof Menu menu)) {
            run.log("SCREEN none (open view type " + view.getType() + ")");
            return Optional.empty();
        }
        run.log("SCREEN " + menu.getClass().getSimpleName() + " title=" + SelfTestLines.styled(view.title()));
        for (int raw = 0; raw < top.getSize(); raw++) {
            ItemStack item = top.getItem(raw);
            if (item == null || item.isEmpty()) continue;
            String name = plain(item.effectiveName());
            // Filler panes carry a blank name; they are chrome, not content, and would bury the row in noise.
            if (name.isBlank() && item.getType().name().endsWith("GLASS_PANE")) continue;
            run.log("SLOT " + raw + " " + item.getType() + " name=" + SelfTestLines.styled(item.effectiveName())
                    + " lore=" + lore(item));
        }
        return Optional.empty();
    }

    /**
     * CLEAR_INVENTORY (the seat's rule 1, 2026-11-23): every storage slot but the Nexus item's emptied, by
     * {@link SelfTestStaging#clearPlan}. The snapshot holds the run start's inventory; the gate-boundary restore and the
     * run's restore put it back. Armour and the off hand are not storage slots and are not touched.
     */
    private Optional<String> clearInventory(Player p) {
        PlayerInventory inv = p.getInventory();
        boolean[] occupied = new boolean[36];
        boolean[] nexus = new boolean[36];
        int kept = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack it = inv.getItem(i);
            occupied[i] = it != null && !it.isEmpty();
            nexus[i] = occupied[i] && io.github.butterflysmp.rpg.paper.nexus.NexusItems.isNexus(it, keys);
            if (nexus[i] && kept < 0) kept = i;
        }
        int[] plan = SelfTestStaging.clearPlan(occupied, nexus);
        for (int slot : plan) inv.setItem(slot, null);
        run.log("STAGE clear_inventory cleared=" + plan.length + " kept=" + (kept < 0 ? "none" : "nexus@" + kept));
        return Optional.empty();
    }

    /**
     * CLEAR_STATE (the seat's rule 2, 2026-11-23): his quit's own three forgettings, so a row presses from a cleared
     * cooldown and a fresh record, whatever ran before it: every cooldown, his behaviour enchants' streaks, and his orb.
     * (Since 2026-12-17 his quit keeps his live cooldowns; this clear of every cooldown stays, for the row's sake.)
     */
    private Optional<String> clearState(Player p) {
        java.util.UUID id = p.getUniqueId();
        var cooldowns = run.cooldowns();
        if (cooldowns == null) return Optional.of("clear_state: the cooldown tracker is not bound");
        cooldowns.clear(id);
        var adapters = run.adapters();
        adapters.behaviourHits().streaks().forgetPlayer(id);
        // Wildfire's chains too (2026-11-24): a row must not inherit the previous row's chain on a mob of the same id.
        adapters.behaviourHits().chains().forgetPlayer(id);
        // Drumming Beat's streak too (the Bone Club's M5, 2026-11-26): logged as the n that was forgotten.
        int drum = adapters.behaviourHits().drums().of(id).n();
        adapters.behaviourHits().drums().forget(id);
        // The Whisper of the Void's arrow counts too (R1; the seat's ruling, 2026-12-18): a row starts from a known count.
        int voidShots = adapters.behaviourHits().shotCounts().total(id);
        adapters.behaviourHits().shotCounts().forget(id);
        boolean orb = adapters.orbs().of(id).isPresent();
        io.github.butterflysmp.rpg.paper.weapon.OrbRemovals.remove(adapters, id, "selftest");
        int fused = io.github.butterflysmp.rpg.paper.weapon.FusedRemovals.removeAllOf(adapters, id, "selftest");   // F2: his fused chunks, never to go off
        // SMOLDER'S PENDING PULSES (the seat's Z5, 2026-11-27): ended, each with its <LABEL> cancelled ... cause=selftest line.
        io.github.butterflysmp.rpg.paper.weapon.PulseRemovals.end(adapters, id, "selftest");
        io.github.butterflysmp.rpg.paper.weapon.OrbitRemovals.end(adapters, id, "selftest");   // Inferno, I9: his ring, bodies and bar
        int summoned = io.github.butterflysmp.rpg.paper.summon.SummonRemovals.removeAllOf(adapters, id,
                io.github.butterflysmp.rpg.core.summon.SummonRemoval.CLEAR);   // 3b, D7: clear_state
        // THE BLINK (the Blink Tome's K9, 2026-11-26): its cooldown went with every other above; its state ends now, taking
        // off only the invisibility it applied (BLINK END reason=cleared), through the same sink an attack tells.
        boolean blink = adapters.blinked().isBlinked(id);
        adapters.attacks().attacked(p, io.github.butterflysmp.rpg.core.accessory.Blinks.EndReason.CLEARED);
        run.log("STAGE clear_state cooldowns=cleared streaks=forgotten chains=forgotten orb=" + (orb ? "removed" : "none")
                + " summons=" + summoned + " fused=" + fused + " drum=" + drum + " blink=" + (blink ? "ended" : "none") + " voidshots=" + voidShots);
        return Optional.empty();
    }

    /**
     * PREFLIGHT (the seat's brief B, 2026-11-23): each column of the box, from his block, read into a
     * {@link SelfTestPreflight.Tally}: feet and head height (dy 0, 1) and the floor (dy -1). The run decides what follows.
     */
    SelfTestPreflight.Tally preflight(Player p, SelfTestPreflight.Box box) {
        Block base = p.getLocation().getBlock();
        SelfTestPreflight.Tally t = new SelfTestPreflight.Tally(box);
        for (int dx = box.x1(); dx <= box.x2(); dx++) {
            for (int dz = box.z1(); dz <= box.z2(); dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    Block b = base.getRelative(dx, dy, dz);
                    t.body(dx, dz, b.getType().isAir(), name(b));
                }
                Block f = base.getRelative(dx, -1, dz);
                boolean wet = f.isLiquid()
                        || (f.getBlockData() instanceof org.bukkit.block.data.Waterlogged w && w.isWaterlogged());
                t.floor(dx, dz, SelfTestPreflight.floor(f.getType().isAir(), wet, f.getType().isSolid()), name(f));
            }
        }
        return t;
    }

    /**
     * PREFLIGHT_VOID (the tomes' gate, 2026-12-01): every column of the box OUTSIDE the pad's footprint, from his block,
     * into a {@link SelfTestVoid.Tally}: a column in an unloaded chunk is counted and never read (reading a block there
     * would load it); in a loaded one each height of the box is read for a SOLID block. The run decides what follows.
     */
    SelfTestVoid.Tally preflightVoid(Player p, SelfTestVoid.Box box) {
        Block base = p.getLocation().getBlock();
        org.bukkit.World w = p.getWorld();
        SelfTestVoid.Tally t = new SelfTestVoid.Tally(box);
        for (int dx = box.x1(); dx <= box.x2(); dx++) {
            for (int dz = box.z1(); dz <= box.z2(); dz++) {
                if (!SelfTestVoid.outsideFootprint(dx, dz)) continue;
                int x = base.getX() + dx;
                int z = base.getZ() + dz;
                boolean loaded = w.isChunkLoaded(x >> 4, z >> 4);
                t.column(loaded);
                if (!loaded) continue;
                for (int dy = box.dy1(); dy <= box.dy2(); dy++) {
                    Block b = base.getRelative(dx, dy, dz);
                    t.block(dx, dz, dy, b.getType().isSolid(), name(b));
                }
            }
        }
        return t;
    }

    /**
     * OLD_FORM (the tomes' gate, the seat's F1c): the accessory in his main hand made into an OLD-FORM item, as every tome
     * minted before 2026-12-01 is: no enchant state and no rolled mark, its lore one line, {@code (old form)}. The id stays.
     */
    private Optional<String> stageOldForm(Player p) {
        ItemStack held = p.getInventory().getItemInMainHand();
        Optional<String> id = io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.accessoryId(held, keys);
        if (id.isEmpty()) return Optional.of("old_form: his main hand holds no accessory of ours");
        held.editMeta(meta -> {
            meta.getPersistentDataContainer().remove(keys.enchantData);
            meta.getPersistentDataContainer().remove(keys.enchantRolled);
            meta.setEnchantmentGlintOverride(null);
            meta.lore(java.util.List.of(net.kyori.adventure.text.Component.text("(old form)")));
        });
        p.getInventory().setItemInMainHand(held);
        ItemStack now = p.getInventory().getItemInMainHand();
        boolean none = io.github.butterflysmp.rpg.paper.weapon.EnchantItems.read(now, keys).slots().isEmpty();
        run.log("STAGE old_form id=" + id.get() + " enchant_state=" + (none ? "none" : "present") + " lore=" + lore(now));
        return Optional.empty();
    }

    /** PROBE_ACCESSORIES (F1c): each slot's stored text, measured, never decoded and never written. */
    private Optional<String> probeAccessories(Player p) {
        Optional<io.github.butterflysmp.rpg.storage.PlayerAccessories> stored =
                run.adapters().accessories().service().accessories(p.getUniqueId());
        if (stored.isEmpty()) return Optional.of("his accessory store is not loaded or unusable");
        for (int s = 0; s < io.github.butterflysmp.rpg.core.accessory.AccessorySlots.COUNT; s++) {
            run.log(storeLine(s, stored.get().item(s)));
        }
        return Optional.empty();
    }

    /** One stored slot as PROBE_ACCESSORIES logs it: empty, or its UTF-8 length and CRC-32. */
    static String storeLine(int slot, Optional<String> text) {
        if (text.isEmpty()) return "ACCSTORE slot=" + slot + " empty";
        byte[] bytes = text.get().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(bytes);
        return String.format(Locale.ROOT, "ACCSTORE slot=%d bytes=%d crc=%08x", slot, bytes.length, crc.getValue());
    }

    private static String name(Block b) {
        return b.getType().getKey().getKey();
    }

    private Optional<String> probe(Player p, String arg) {
        SelfTestStaging.ProbeArg pa = SelfTestStaging.probeArg(arg).orElseThrow(
                () -> new IllegalStateException("probe: the loader admitted '" + arg + "'"));
        String tag = pa.tag();
        double reach = pa.reach();
        List<Entity> tagged = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(reach, reach, reach)) if (e.getScoreboardTags().contains(tag)) tagged.add(e);
        if (tagged.isEmpty()) {
            run.log("PROBE tag=" + tag + " none within " + pa.reach() + " blocks");
            return Optional.empty();
        }
        tagged.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        for (Entity e : tagged) {
            String hp = run.stats().tracks(e.getUniqueId())
                    ? fmt(run.stats().current(e.getUniqueId())) + "/" + fmt(run.stats().max(e.getUniqueId()))
                    : "untracked";
            run.log("PROBE tag=" + tag + " " + e.getUniqueId() + " " + e.getType().getKey().getKey()
                    + " customHP=" + hp + " fireTicks=" + e.getFireTicks()
                    + " dead=" + (e instanceof LivingEntity l && l.isDead())
                    + " d=" + fmt(horizontal(p, e)) + " dy=" + fmt(e.getLocation().getY() - p.getLocation().getY()));
        }
        return Optional.empty();
    }

    /**
     * PROBE_BODY &lt;tag&gt;: a tagged mob's BODY as the SERVER holds it (PLAN-dragon-mobs.md step R1). One BODY line per
     * tagged mob within reach, nearest first: its type, its {@code mob_id} and {@code mob_stage} tags, the value of
     * its {@code SCALE} attribute, its hitbox height ({@code Entity#getHeight}), its movement speed's base and the
     * type's default and their ratio, its custom-store max health and stored gear score, and the element the one
     * resolver gives it. It reads; it never judges, and it never writes.
     */
    private Optional<String> probeBody(Player p, String tag) {
        List<Entity> tagged = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(REACH, REACH, REACH)) if (e.getScoreboardTags().contains(tag)) tagged.add(e);
        if (tagged.isEmpty()) {
            run.log("BODY tag=" + tag + " none within " + (int) REACH + " blocks");
            return Optional.empty();
        }
        tagged.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
        for (Entity e : tagged) {
            if (!(e instanceof LivingEntity mob)) continue;
            var pdc = mob.getPersistentDataContainer();
            String mobId = pdc.get(keys.mobId, org.bukkit.persistence.PersistentDataType.STRING);
            Integer stage = pdc.get(keys.mobStage, org.bukkit.persistence.PersistentDataType.INTEGER);
            Integer gs = pdc.get(keys.mobGearScore, org.bukkit.persistence.PersistentDataType.INTEGER);
            var scale = mob.getAttribute(Attribute.SCALE);
            var speed = mob.getAttribute(Attribute.MOVEMENT_SPEED);
            String typeKey = mob.getType().getKey().getKey();
            String maxHp = run.stats().tracks(mob.getUniqueId()) ? fmt(run.stats().max(mob.getUniqueId())) : "untracked";
            run.log("BODY tag=" + tag + " " + mob.getUniqueId() + " type=" + typeKey
                    + " mob=" + (mobId == null ? "-" : mobId) + " stage=" + (stage == null ? "-" : stage)
                    + " scale=" + (scale == null ? "none" : fmt(scale.getValue()))
                    + " height=" + fmt(mob.getHeight())
                    + " speedBase=" + (speed == null ? "none" : String.format(Locale.ROOT, "%.4f", speed.getBaseValue()))
                    // speedType: the ENTITY TYPE's own base, the quantity the applier scales from (GATE-dragon-fix.md,
                    // D1). This was speedDefault, printed from the attribute's registry default (0.7 for every mob),
                    // until the 2026-11-15 boot showed it; the rename is so no old line can be mistaken for a new one.
                    + " speedType=" + String.format(Locale.ROOT, "%.4f", MobBodyApplier.typeBaseSpeed(mob))
                    + " speedX=" + (speed == null ? "none" : fmt(speed.getBaseValue() / MobBodyApplier.typeBaseSpeed(mob)))
                    + " maxHP=" + maxHp + " gs=" + (gs == null ? "-" : gs)
                    + " element=" + mobElements.elementOf(mobId, typeKey).orElse("none")
                    + " dead=" + mob.isDead());
        }
        return Optional.empty();
    }

    private Optional<String> probeInventory(Player p, String weaponId) {
        List<String> slots = new ArrayList<>();
        ItemStack[] contents = p.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            // A weapon by its weapon id, and since 2026-12-02 a minted tool by its tool id (GATE-tools).
            if (item != null && WeaponItems.weaponId(item, keys)
                    .or(() -> io.github.butterflysmp.rpg.paper.weapon.ToolItems.toolId(item, keys))
                    .filter(weaponId::equals).isPresent()) {
                slots.add(i + "x" + item.getAmount());
            }
        }
        run.log("INVENTORY " + weaponId + " slots=" + slots);
        return Optional.empty();
    }

    /** PROBE_ITEMS: one vanilla material, counted over the STORAGE slots a reload draws from (Scenario's javadoc). */
    private Optional<String> probeItems(Player p, String arg) {
        Material material = Material.matchMaterial(arg);
        if (material == null) return Optional.of("unknown material " + arg);
        int count = 0;
        int gear = 0;
        int nexus = 0;
        List<String> slots = new ArrayList<>();
        ItemStack[] contents = p.getInventory().getStorageContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType() != material || item.getAmount() <= 0) continue;
            count += item.getAmount();
            if (io.github.butterflysmp.rpg.paper.menu.CraftMatrixScreen.isGear(item, keys)) gear += item.getAmount();
            if (io.github.butterflysmp.rpg.paper.nexus.NexusItems.isNexus(item, keys)) nexus += item.getAmount();
            slots.add(i + ":" + item.getAmount());
        }
        // S12: nexus= is APPENDED, after every field a frozen gate binds (Scenario.PROBE_ITEMS's javadoc).
        run.log(SelfTestStaging.itemsLine(material.name().toLowerCase(java.util.Locale.ROOT), count, gear, slots, nexus));
        return Optional.empty();
    }

    /** STAR_FIELD's remembered value: what {@code off} found, for {@code restore}. Null until {@code off} runs. */
    private String starFieldBefore;

    /** STAR_FIELD (S9): stage the stored star field (Scenario's javadoc). */
    private Optional<String> starField(Player p, String arg) {
        java.util.UUID id = p.getUniqueId();
        Optional<PlayerProfile> profile = run.profiles().profile(id);
        if (profile.isEmpty()) return Optional.of("star_field needs his profile loaded");
        Boolean stored = profile.get().starEnabledOrNull();
        String now = stored == null ? "absent" : stored.toString();
        boolean write;
        if (arg.equals("off")) {
            starFieldBefore = now;
            write = false;
        } else {
            if (starFieldBefore == null) return Optional.of("star_field restore before any star_field off");
            write = !starFieldBefore.equals("false");
        }
        boolean ok = run.profiles().setStarEnabled(id, write);
        run.log("STARFIELD set=" + arg + " before=" + now + " wrote=" + write + " ok=" + ok);
        return Optional.empty();
    }

    private Optional<String> probeBlocks(Player p, String arg) {
        String[] f = arg.split("\\s+");
        if (f.length != 7) return Optional.of("PROBE_BLOCKS wants '<MATERIAL> dx1 dy1 dz1 dx2 dy2 dz2', got '" + arg + "'");
        Material material = Material.matchMaterial(f[0]);
        if (material == null) return Optional.of("unknown material " + f[0]);
        int count = 0;
        for (Block b : box(p, f, 1)) if (b.getType() == material) count++;
        run.log("BLOCKS " + material + " count=" + count + " box=" + String.join(" ", List.of(f).subList(1, 7)));
        return Optional.empty();
    }

    private Optional<String> probeEntities(Player p, String arg) {
        String[] f = arg.split("\\s+");
        if (f.length != 2) return Optional.of("PROBE_ENTITIES wants '<type> <radius>', got '" + arg + "'");
        EntityType type;
        try { type = EntityType.valueOf(f[0].toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { return Optional.of("unknown entity type " + f[0]); }
        double r = Double.parseDouble(f[1]);
        // A body in its 20 death ticks is still in the world (READ: LivingEntity.tickDeath removes it only at deathTime
        // 20; CraftEntity.isDead is !isAlive, and isAlive is health > 0). GATE-fight-mage.md's FR7R2 and MG4 counted
        // one. So a dying body is LEFT OUT of the count, by the settle step's own test, and the line says how many were.
        long count = 0;
        long dying = 0;
        List<String> types = new ArrayList<>();   // R4 (2026-11-26): an item's type, so a stray is told from a chunk
        for (Entity e : p.getNearbyEntities(r, r, r)) {
            if (e.getType() != type) continue;
            if (SelfTestStaging.dying(e instanceof LivingEntity, e instanceof LivingEntity l && l.isDead())) dying++;
            else count++;
            if (e instanceof org.bukkit.entity.Item) types.add(itemType(e).trim());
        }
        run.log("ENTITIES " + type + " count=" + count + " radius=" + f[1] + " dying=" + dying
                + (type == EntityType.ITEM ? " types=" + SelfTestStaging.itemTypes(types) : ""));
        return Optional.empty();
    }

    /** BB2R: the attribute the server holds, as a double (see {@link Scenario.Verb#PROBE_ATTRIBUTE}). */
    private Optional<String> probeAttribute(Player p, String arg) {
        String key = arg == null ? "" : arg.trim().toLowerCase(Locale.ROOT);
        Attribute attribute = org.bukkit.Registry.ATTRIBUTE.get(org.bukkit.NamespacedKey.minecraft(key));
        if (attribute == null) return Optional.of("PROBE_ATTRIBUTE: no attribute '" + key + "'");
        org.bukkit.attribute.AttributeInstance instance = p.getAttribute(attribute);
        if (instance == null) return Optional.of("PROBE_ATTRIBUTE: the player has no '" + key + "'");
        run.log(attributeLine(key, instance.getValue(), instance.getBaseValue()));
        return Optional.empty();
    }

    /** {@code ATTRIBUTE <key> value=<v> base=<b>}, three decimals, Locale.ROOT. Pure, pinned. */
    static String attributeLine(String key, double value, double base) {
        return String.format(Locale.ROOT, "ATTRIBUTE %s value=%.3f base=%.3f", key, value, base);
    }

    /**
     * PROBE_SIDEBAR's line (GATE-parties): {@code SIDEBAR lines=<n> l0="<text>" [<colour>[ bold], ...] ...}, or
     * {@code SIDEBAR none}. Pure, pinned ({@code SidebarProbeLineTest}).
     */
    static String sidebarLine(Optional<List<io.github.butterflysmp.rpg.core.hud.Sidebar.Line>> sent) {
        if (sent.isEmpty()) return "SIDEBAR none";
        List<io.github.butterflysmp.rpg.core.hud.Sidebar.Line> lines = sent.get();
        StringBuilder b = new StringBuilder("SIDEBAR lines=").append(lines.size());
        for (int i = 0; i < lines.size(); i++) {
            List<String> spans = new ArrayList<>();
            for (var s : lines.get(i).spans()) {
                spans.add(s.colour().name().toLowerCase(Locale.ROOT) + (s.bold() ? " bold" : ""));
            }
            b.append(" l").append(i).append("=\"").append(lines.get(i).plain()).append("\" [")
                    .append(String.join(", ", spans)).append("]");
        }
        return b.toString();
    }

    private Optional<String> probeSelf(Player p) {
        String hp = run.stats().tracks(p.getUniqueId())
                ? fmt(run.stats().current(p.getUniqueId())) + "/" + fmt(run.stats().max(p.getUniqueId()))
                : "untracked";
        Location l = p.getLocation();
        run.log("SELF customHP=" + hp + " at=" + String.format(Locale.ROOT, "%.2f %.2f %.2f", l.getX(), l.getY(), l.getZ())
                + " onGround=" + p.isOnGround() + " fall=" + fmt(p.getFallDistance()));
        return Optional.empty();
    }

    private Optional<String> probePositions(Player p, String arg) {
        String[] f = arg.split("\\s+");
        if (f.length != 2) return Optional.of("PROBE_POSITIONS wants '<type> <radius>', got '" + arg + "'");
        EntityType type;
        try { type = EntityType.valueOf(f[0].toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { return Optional.of("unknown entity type " + f[0]); }
        double r = Double.parseDouble(f[1]);
        Location feet = p.getLocation();
        List<String> at = new ArrayList<>();
        for (Entity e : p.getNearbyEntities(r, r, r)) {
            if (e.getType() != type) continue;
            Location l = e.getLocation();
            at.add(String.format(Locale.ROOT, "%.2f %.2f %.2f",
                    l.getX() - feet.getX(), l.getY() - feet.getY(), l.getZ() - feet.getZ()) + itemType(e));
        }
        run.log("POSITIONS " + type + " n=" + at.size() + " at=[" + String.join("; ", at) + "] radius=" + f[1]);
        return Optional.empty();
    }

    /**
     * R4 (2026-11-26): " <material>" for an Item entity, then " fused" for a fused chunk's body and " marker" for a marker
     * of ours; "" for anything that is not an item. The type is the item's own ({@code getItemStack().getType()}).
     */
    private String itemType(Entity e) {
        if (!(e instanceof org.bukkit.entity.Item item)) return "";
        var pdc = e.getPersistentDataContainer();
        return " " + item.getItemStack().getType().getKey().getKey()
                + (pdc.has(run.adapters().keys().fused) ? " fused" : "")
                + (pdc.has(run.adapters().keys().markerEntity) ? " marker" : "");
    }

    private Optional<String> saveBlocks(Player p, String arg) {
        String[] f = ("x " + arg).split("\\s+");
        if (f.length != 7) return Optional.of("SAVE_BLOCKS wants 'dx1 dy1 dz1 dx2 dy2 dz2', got '" + arg + "'");
        // A fight's own world is deleted at the fight's end, so a block saved there could never be put back: the run's
        // restore would write into a world that no longer exists (the seat's ruling 2b). Refused by name, row skipped.
        if (io.github.butterflysmp.rpg.paper.fight.FightWorlds.isFightWorld(p.getWorld())) {
            return Optional.of("SAVE_BLOCKS refused in a fight world: it is deleted at the fight's end");
        }
        int n = 0;
        for (Block b : box(p, f, 1)) { run.snapshot().saveBlock(b.getState()); n++; }
        run.log("STAGE saved " + n + " blocks for the restore, box=" + arg);
        return Optional.empty();
    }

    private Optional<String> expectCell(Player p, String arg) {
        String[] want = arg.split("\\s+");
        Optional<PlayerProfile> profile = run.profiles().profile(p.getUniqueId());
        String cls = profile.map(PlayerProfile::archetypeId).orElse("?");
        String el = profile.map(PlayerProfile::elementId).orElse("?");
        run.log("CELL class=" + cls + " element=" + el);
        if (want.length == 2 && want[0].equalsIgnoreCase(cls) && want[1].equalsIgnoreCase(el)) return Optional.empty();
        return Optional.of("the Build cell is " + cls + "/" + el + ", and this row is staged for " + arg);
    }

    // --- mining (GATE-mining-auto.md) ---------------------------------------------------------------------------

    /** How far AIM_PATCH looks along the eye for the slot it aims within. The placements are 1.5 blocks away. */
    private static final double SLOT_LOOKUP_REACH = 6.0;

    private Optional<String> aimBlock(Player p, String arg) {
        String[] f = arg.split("\\s+");
        if (f.length != 4) return Optional.of("AIM_BLOCK wants 'dx dy dz FACE', got '" + arg + "'");
        BlockFace face;
        try { face = BlockFace.valueOf(f[3].toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { return Optional.of("unknown face " + f[3]); }
        Block b = p.getLocation().getBlock().getRelative(Integer.parseInt(f[0]), Integer.parseInt(f[1]), Integer.parseInt(f[2]));
        double[] t = SelfTestMiningAim.faceCentre(b.getX(), b.getY(), b.getZ(), face.getModX(), face.getModY(), face.getModZ());
        turnEyeTo(p, t, "DRIVE aim_block teleportAsync eye->face block=" + b.getX() + "," + b.getY() + "," + b.getZ()
                + " " + b.getType().getKey().getKey() + " face=" + face);
        return Optional.empty();
    }

    private Optional<String> aimPatch(Player p, String arg) {
        RayTraceResult hit = p.rayTraceBlocks(SLOT_LOOKUP_REACH);
        if (hit == null || hit.getHitBlock() == null) {
            return Optional.of("the eye meets no block within " + (int) SLOT_LOOKUP_REACH + ", so no slot to aim at");
        }
        Optional<MiningService.PatchView> found = run.mining().peek(p, hit.getHitBlock());
        if (found.isEmpty()) return Optional.of("the looked-at block is under no mining slot");
        MiningService.PatchView view = found.get();
        if (!view.live()) {
            // Regrowing (or never shown): there is no patch to aim within. The aim stays where it is, so a DIG that
            // follows is judged on the slot as a real click would be: NOT_LIVE.
            run.log("DRIVE aim_patch slot=" + view.slotId() + " patch=none aim unchanged");
            return Optional.empty();
        }
        double[] uv;
        try { uv = SelfTestMiningAim.target(arg, view.frame(), view.spots(), view.liveIndex()); }
        catch (IllegalArgumentException e) { return Optional.of(e.getMessage()); }
        double[] w = view.frame().patchToWorld(uv[0], uv[1], 0.0);
        StringBuilder spots = new StringBuilder();
        for (Spot s : view.spots()) spots.append(spots.isEmpty() ? "" : ";").append(s.cu()).append(',').append(s.cv());
        turnEyeTo(p, w, "DRIVE aim_patch teleportAsync eye->patch slot=" + view.slotId() + " size=" + view.sizeId()
                + " spots=" + spots + " live=" + (view.liveIndex() + 1) + "/" + view.spots().size()
                + " target=" + arg.trim() + " pixel=" + String.format(Locale.ROOT, "%.2f,%.2f", uv[0], uv[1]));
        return Optional.empty();
    }

    /** Turns the eye to a world point, as AIM does ({@link SelfTestAim}, from the EYE), and logs where. */
    private void turnEyeTo(Player p, double[] t, String what) {
        Location feet = p.getLocation();
        SelfTestAim.Rotation r = SelfTestAim.at(feet.getX(), feet.getY(), feet.getZ(), p.getEyeHeight(), t[0], t[1], t[2]);
        Location turned = feet.clone();
        turned.setYaw(r.yaw());
        turned.setPitch(r.pitch());
        run.log(what + " at=" + String.format(Locale.ROOT, "%.3f %.3f %.3f", t[0], t[1], t[2])
                + " yaw=" + fmt(r.yaw()) + " pitch=" + fmt(r.pitch()));
        p.teleportAsync(turned);
    }

    /**
     * One click on the block the eye meets, as the dig START reaches the server: {@code BlockDamageEvent} with the
     * face and the main-hand item, into every listener; then the arm swing's server-side reset. The event is the
     * shipped read site (PLAN-mining.md 5.4), so {@code MiningService} reads the charge, the aim and the item from the
     * player exactly as for Ben's click. The DRIVE line's {@code cooldown} is read before the event, the value the
     * MINING click line must repeat.
     */
    private Optional<String> dig(Player p) {
        var rangeAttribute = p.getAttribute(Attribute.BLOCK_INTERACTION_RANGE);
        double range = rangeAttribute == null ? 4.5 : rangeAttribute.getValue();
        RayTraceResult hit = p.rayTraceBlocks(range);
        if (hit == null || hit.getHitBlock() == null || hit.getHitBlockFace() == null) {
            return Optional.of("the eye meets no block within the block-interaction range " + fmt(range));
        }
        Block b = hit.getHitBlock();
        ItemStack item = p.getInventory().getItemInMainHand();
        var speedAttribute = p.getAttribute(Attribute.ATTACK_SPEED);
        float before = p.getAttackCooldown();
        BlockDamageEvent event = new BlockDamageEvent(p, b, hit.getHitBlockFace(), item, false);
        Bukkit.getPluginManager().callEvent(event);
        p.resetCooldown();
        run.log("DRIVE dig BlockDamageEvent block=" + b.getX() + "," + b.getY() + "," + b.getZ() + " face="
                + hit.getHitBlockFace() + " item=" + itemId(item) + " cooldown=" + String.format(Locale.ROOT, "%.4f", before)
                + " attack_speed=" + (speedAttribute == null ? "?" : fmt(speedAttribute.getValue()))
                + " cancelled=" + event.isCancelled() + " then resetCooldown cooldown=" + String.format(Locale.ROOT, "%.4f", p.getAttackCooldown()));
        return Optional.empty();
    }

    private Optional<String> miningTrace(Player p) {
        MiningService mining = run.mining();
        if (!mining.isTracing(p)) mining.trace(p);   // the shipped toggle, which logs its own MINING trace line
        run.log("DRIVE mining_trace on=" + mining.isTracing(p));
        return Optional.empty();
    }

    // --- helpers -------------------------------------------------------------------------------------------------

    private static Optional<Entity> nearestTagged(Player p, String tag) {
        return p.getNearbyEntities(REACH, REACH, REACH).stream()
                .filter(e -> e.getScoreboardTags().contains(tag) && !(e instanceof LivingEntity l && l.isDead()))
                .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())));
    }

    /** The blocks of a box given as offsets from the player's block, fields {@code f[from..from+5]}. */
    private static List<Block> box(Player p, String[] f, int from) {
        Block origin = p.getLocation().getBlock();
        int x1 = Integer.parseInt(f[from]), y1 = Integer.parseInt(f[from + 1]), z1 = Integer.parseInt(f[from + 2]);
        int x2 = Integer.parseInt(f[from + 3]), y2 = Integer.parseInt(f[from + 4]), z2 = Integer.parseInt(f[from + 5]);
        List<Block> blocks = new ArrayList<>();
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                    blocks.add(origin.getRelative(x, y, z));
        return blocks;
    }

    /**
     * PROBE_ENCHANTS (GATE-third-update, the seat's G11, 2026-12-18): READ-ONLY, one {@link SelfTestEnchantProbe#line} for
     * the item in one inventory slot. It reads the stack, its meta and its persistent data, and writes nothing back.
     */
    private Optional<String> probeEnchants(Player p, String arg) {
        int asked = SelfTestEnchantProbe.parseSlot(arg).orElseThrow();   // the loader refused anything else
        int slot = asked == SelfTestEnchantProbe.HELD ? p.getInventory().getHeldItemSlot() : asked;
        String named = asked == SelfTestEnchantProbe.HELD ? "held:" + slot : Integer.toString(slot);
        ItemStack item = p.getInventory().getItem(slot);
        java.util.Map<String, Integer> vanilla = new java.util.TreeMap<>();
        String gear = "none";
        boolean hide = false;
        if (item != null && !item.isEmpty()) {
            item.getEnchantments().forEach((enchantment, level) -> vanilla.put(enchantment.getKey().getKey(), level));
            if (item.hasItemMeta()) {
                var meta = item.getItemMeta();
                var pdc = meta.getPersistentDataContainer();
                hide = meta.hasItemFlag(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
                org.bukkit.persistence.PersistentDataType<String, String> s = org.bukkit.persistence.PersistentDataType.STRING;
                if (pdc.has(keys.weaponId, s)) gear = "weapon:" + pdc.get(keys.weaponId, s);
                else if (pdc.has(keys.toolId, s)) gear = "tool:" + pdc.get(keys.toolId, s);
                else if (pdc.has(keys.armorId, s)) gear = "armor:" + pdc.get(keys.armorId, s);
                else if (pdc.has(keys.shieldId, s)) gear = "shield:" + pdc.get(keys.shieldId, s);
            }
        }
        run.log(SelfTestEnchantProbe.line(named, itemId(item), item == null ? "AIR" : item.getType().name(), gear, vanilla,
                io.github.butterflysmp.rpg.paper.weapon.WeaponDurability.damageOf(item), hide));
        return Optional.empty();
    }

    private String itemId(ItemStack item) {
        if (item == null || item.isEmpty()) return "empty";
        if (StoneItems.isStone(item, keys)) return "stone";
        Optional<String> accessory = io.github.butterflysmp.rpg.paper.weapon.AccessoryItems.accessoryId(item, keys);
        if (accessory.isPresent()) return accessory.get();   // the Healing Tome's gate: HELD healing_tome BOOK x1
        return WeaponItems.weaponId(item, keys).orElse(item.getType().getKey().getKey());
    }

    private static String lore(ItemStack item) {
        List<Component> lines = item.lore();
        if (lines == null || lines.isEmpty()) return "[]";
        List<String> out = new ArrayList<>();
        for (Component line : lines) out.add(SelfTestLines.styled(line));
        return "[" + String.join("; ", out) + "]";
    }

    private static String plain(Component c) {
        return c == null ? "" : PlainTextComponentSerializer.plainText().serialize(c);
    }

    private static double horizontal(Player p, Entity e) {
        double dx = p.getLocation().getX() - e.getLocation().getX();
        double dz = p.getLocation().getZ() - e.getLocation().getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    /** {@code probe_mana}'s line (SelfTestManaProbeTest pins it word for word); W4, 2026-11-27: ends with the server tick. */
    static String manaLine(double current, double max, int tick) {
        return "MANA current=" + fmt(current) + " max=" + fmt(max) + " tick=" + tick;
    }

    /** {@code probe_strength}'s line (SelfTestStrengthProbeTest pins it word for word), manaLine's twin. */
    static String strengthLine(double current, double max, int tick) {
        return "STRENGTH current=" + fmt(current) + " max=" + fmt(max) + " tick=" + tick;
    }
}
