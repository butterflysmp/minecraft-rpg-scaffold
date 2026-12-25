package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.enchant.EnchantState;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.Rarity;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;

/**
 * Minting a weapon item, and recognising one. An item is one of ours IFF it carries the
 * weapon_id PDC tag -- no tag, not a weapon, and the system leaves it untouched.
 *
 * This is the only place that reads or writes the weapon_id tag. The read is on the hot
 * path: the swing packet fires for every player on every click in 1b, so heldWeaponId's
 * FIRST act is the cheapest possible reject -- no meta means not ours -- before any
 * lookup or allocation.
 */
public final class WeaponItems {

    private WeaponItems() {}

    /**
     * The vanilla melee a held item deals is a SEPARATE damage path from a weapon's trigger.
     * A left-click swing (1b) would otherwise land both -- the iron sword's vanilla ~6 AND
     * the trigger's content damage -- double-hitting. We cancel the vanilla path so the
     * trigger's number stays authoritative.
     *
     * These two are the single source of truth for that decision, kept server-free so the
     * choice is unit-testable without constructing an ItemStack (which needs a running
     * server). mint() DERIVES the Bukkit Attribute from ATTACK_DAMAGE_ATTRIBUTE below, so
     * the constant the test asserts is the same one that reaches the item -- they cannot
     * drift. The load-bearing property: this touches ONLY vanilla attack damage; the
     * weapon's own damage flows through EffectSpec.Damage -> CombatantHandle.applyDamage,
     * which never goes through an attribute (see WeaponServiceTest, which damages with no
     * item at all).
     */
    public static final String ATTACK_DAMAGE_ATTRIBUTE = "attack_damage";

    /** A player's base attack_damage is 1.0, so -1.0 brings a held swing to a flat 0. */
    public static final double VANILLA_MELEE_SUPPRESSION = -1.0;

    /** The player's base attack damage, which the ADD_NUMBER modifier below is expressed relative to. */
    public static final double VANILLA_BASE_ATTACK_DAMAGE = 1.0;

    /**
     * The attack-damage modifier a vanilla-driven melee weapon pins: enough to bring the total to
     * the weapon's declared attack damage.
     *
     * The VALUE is cosmetic -- the rider tokens the vanilla hit to 0.01, and the ATTACK_DAMAGE stat
     * is what actually damages -- but it must be strictly POSITIVE, because vanilla skips its entire
     * attack path when attack damage and enchantment bonus are both zero. That is the whole of
     * Finding 1: the old suppressor brought the total to 0, so no EntityDamageByEntityEvent ever
     * fired for a weapon-holder and the melee rider was dead code. Pinning the identity number keeps
     * the hidden attribute honest should anyone ever reveal it.
     */
    public static double attackDamageModifier(double declaredAttackDamage) {
        return declaredAttackDamage - VANILLA_BASE_ATTACK_DAMAGE;
    }

    /**
     * The item a weapon is carried in. Its display name is coloured by RARITY, unconditionally
     * (see {@link #displayName}), it carries weapon_id in its PDC -- the whole of its identity --
     * and it carries the vanilla attribute block its melee behaviour needs.
     *
     * Takes the whole AdapterContext rather than just Keys because the lore needs the element
     * registry to colour a weapon's element from that element's own content.
     */
    public static ItemStack mint(WeaponDefinition weapon, AdapterContext adapters) {
        Keys keys = adapters.keys();
        ItemStack item = new ItemStack(materialOf(weapon.material()));
        Attribute attackDamage = Registry.ATTRIBUTE.getOrThrow(
                NamespacedKey.minecraft(ATTACK_DAMAGE_ATTRIBUTE));

        // Does a VANILLA crosshair attack deliver this weapon's basic hit? Resolved through the one
        // predicate the swing path and the rider also read, so an item's attributes and its hit
        // routing cannot drift apart. attackDamage > 0 is part of the question: a melee trigger on a
        // weapon declaring 0 deals nothing anyway (EffectApplier's amount>0 guard), so there is
        // nothing to let vanilla through for.
        boolean vanillaDrivenMelee =
                weapon.vanillaMeleeTrigger().isPresent() && weapon.attackDamage() > 0;

        item.editMeta(meta -> {
            meta.displayName(displayName(weapon.displayName(), weapon.rarity()));
            meta.getPersistentDataContainer().set(keys.weaponId, PersistentDataType.STRING, weapon.id());
            // A weapon is a SINGLE item, always. Two freshly minted staffs are byte-identical --
            // ember_staff (deleted 2026-11) mints on a blaze_rod and the Flint Staff on a stick, both
            // stackable -- so without this, /rpg give ember_staff twice (it was deleted 2026-11) produces a stack of two
            // and every per-item thing we do becomes ambiguous: one enchant write would edit both,
            // and a re-mint (which returns a fresh stack of one) would silently collapse it.
            //
            // Fixed at the SOURCE rather than only guarded at the enchant table, because durability,
            // enchants and instance data are all per-item and the table is not the only thing that
            // will ever read them. remint() calls mint(), so it inherits this.
            meta.setMaxStackSize(1);

            // A QUIVER WEAPON CARRIES ITS OWN VANILLA COOLDOWN GROUP, FROM MINT.
            //
            // It is what scopes the reload sweep to THIS weapon: a cooldown on a stack that declares
            // no group falls back to the ITEM ID, so one on a Plume would sweep -- and block the use
            // of -- every bow in the hotbar. QuiverSweep carries the bytecode.
            //
            // HERE rather than only at reload time because remint() builds a FRESH item from mint()
            // and copies only what carryInstanceData carries. A group stamped only when a reload
            // starts would be dropped by the next join, and every join re-mints. The reload path
            // stamps it too, which is what heals weapons minted before this existed.
            //
            // Gated on usesRounds() (hasReload() until 2026-12-23) and NOT on a comparison against the authored size. A sword has no
            // magazine, can never own a reload, and must not carry a group it would never use -- but
            // WeaponDefinition owns that predicate in exactly one place, and QuiversSignatureTest
            // fails the build when a sixth file reads the authored number. IT CAUGHT THIS LINE.
            // A BOW KEEPS THE GROUP TOO, AND SINCE 2026-12-23 (u8/e-bow-refill, the seat's R5) NOTHING OF A BOW USES IT: a bow
            // has no reload to sweep. It stays so that no bow's stamp changes at a re-mint and no item already held changes shape.
            if (weapon.usesRounds()) {
                QuiverSweep.ensureGroup(meta, weapon.id(), keys);
            } else if (adapters.biteSweep().bites(weapon.id())) {
                // S2 (the seat's fix-round brief, 2026-12-08): A WEAPON WHOSE SUMMON BITES CARRIES THE BITE SWEEP'S OWN GROUP,
                // from mint, for the reload's reason above (a re-mint copies no component). The bite heals one minted
                // before this (BiteSweep.heal). `else`: one component holds one group; no weapon both reloads and bites.
                io.github.butterflysmp.rpg.paper.summon.BiteSweep.ensureGroup(meta, weapon.id(), keys);
            }

            if (vanillaDrivenMelee) {
                // Let vanilla's attack RUN: it is what picks the victim now, and it only runs at all
                // if attack damage is positive. The item pins NO attack speed -- that is reconciled
                // onto the PLAYER from the weapon's authored cadence and their attack-speed stat, so
                // a boost can move it. Pinning it here would freeze the swing rate at mint.
                meta.addAttributeModifier(attackDamage, new AttributeModifier(
                        keys.meleeSuppressor, attackDamageModifier(weapon.attackDamage()),
                        AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
            } else {
                // No melee hit of ours to deliver (ember_staff (deleted 2026-11), hunters_bow (deleted 2026-11)), so
                // vanilla's swing stays suppressed to a flat 0 and a staff still cannot melee.
                meta.addAttributeModifier(attackDamage, new AttributeModifier(
                        keys.meleeSuppressor, VANILLA_MELEE_SUPPRESSION,
                        AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
            }

            // The custom lore block IS the stat display. Hide vanilla's, or the tooltip carries two
            // sets of numbers saying different things: the pinned attack damage is deliberately
            // cosmetic, and the attack speed vanilla would show is the reconciled total, which
            // includes whatever boost the holder happens to carry -- exactly the drift the lore rule
            // exists to prevent.
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

            // THE MAGAZINE, STAMPED FULL AND EXPLICITLY. A no-op for the weapons that carry none.
            //
            // BEFORE applyLore, AND THE RULE IS THE MECHANISM, NOT TODAY'S CONSEQUENCE OF IT:
            //
            //     applyLore renders whatever the meta HOLDS WHEN IT RUNS, so anything it must
            //     render has to be written before it.
            //
            // That is true whether or not a quiver line exists, and stays true when the next
            // per-item field arrives. Stated that way on purpose -- see below.
            //
            // AND IT NEEDS A SECOND HALF, WHICH THE BOOT FOUND BY THE ONLY MEANS AVAILABLE. The rule
            // above is about ORDER WITHIN A RENDER. It is silent on the case where THE RENDER NEVER
            // RUNS AGAIN -- and applyLore executes only from mint() and remint(), so a value written
            // while the item is in play was correct on the tooltip exactly once, at mint. Boot row V1:
            // the bolt fired, the stored count went 9 -> 8, and "the number doesn't change in the
            // lore of the item".
            //
            //     A per-item value that is RENDERED must be RE-RENDERED wherever it is WRITTEN.
            //
            // Both halves were needed the moment the lore line landed, and the first one alone reads
            // as complete -- which is why it is extended here rather than replaced. QuiverItems
            // .setLoaded makes the second half structural: write and render are one call, so a later
            // write site cannot express one without the other.
            //
            // THE HISTORY IS KEPT BECAUSE IT IS THE EVIDENCE. This comment has been wrong TWICE, in
            // OPPOSITE directions, about these same three lines:
            //
            //   v1  "the tooltip renders the STAMPED count"  -- false when it was written; no lore
            //                                                   line read the count yet
            //   v2  "the ordering is free"                   -- false the moment the lore line
            //                                                   landed, one commit later
            //
            // BOTH described the ordering's CONSEQUENCE IN THE TREE AS IT THEN STOOD, and a
            // consequence goes stale when the code around it moves. The mechanism above would have
            // needed no correction in any of the three states. That is the transferable lesson, and
            // it generalises past comments -- see NEXT.md on claims asserted wider than what was
            // checked.
            //
            // This is the MIRROR of the enchant-block ordering note in remint() below, not the same
            // trap -- and the difference is why this call cannot simply sit wherever the enchant
            // write does. Enchants are safe at mint because an empty container renders NOTHING
            // ("which was a no-op", in that note's own words) and because applyLore runs TWICE per
            // re-mint, so the second pass sees the carried state and corrects the first. A QUIVER
            // INVERTS BOTH HALVES: absence renders a NUMBER, and a fresh mint has no second pass.
            QuiverItems.stampAtMint(meta, weapon, keys);

            // T6 (the Ranger rework, 2026-12-05): a drawn bow wears its own pull frames (BowModels).
            BowModels.modelOf(weapon).ifPresent(meta::setItemModel);
            // S4 (2026-12-06): a slingshot wears its own wind-up frames (SlingshotItems).
            SlingshotItems.modelOf(weapon).ifPresent(meta::setItemModel);
            // 2026-12-20 (the Blast Fungus item piece): a weapon that is not a Ranger weapon wears its own model: (WeaponModel).
            WeaponModel.modelOf(weapon).ifPresent(meta::setItemModel);
            // Ben, 2026-12-19: every durable weapon carries its RARITY's maximum as its own (GearItems.applyDurability); a
            // slingshot stays a stick and is durable because it is a slingshot (W1, 2026-12-12, until then its authored
            // max_damage). Before applyLore and before remint's carry, which reads this maximum (GearItems.carryWear).
            GearItems.applyDurability(meta, weapon, item.getType(), adapters.durability());

            // Derived stats + authored flavour, plus any enchant block the item's own state calls
            // for. Purely additive; the block above is untouched.
            applyLore(meta, weapon, adapters);
        });
        // F13 (a), 2026-12-06: a slingshot's wind-up is a data component, written on the stack after its meta.
        SlingshotItems.applyWindUp(item, weapon);
        return item;
    }

    /**
     * Write this item's whole lore: current content, plus the enchant block THIS ITEM's own state
     * calls for.
     *
     * <p><b>REBUILDS rather than appends</b>, and that is the point. Calling it twice produces the
     * same lore, so no edit path can double the enchant block or strand a stale line, and it needs
     * no block-boundary detection to promise that -- the base is regenerated from the definition
     * every time, so it is never lore that already contains an enchant block.
     *
     * <p>It is also where the ordering problem dies. {@code mint} builds display from current
     * content and cannot know this item's enchants; {@code remint} carries the raw blob across
     * (2026-12-19: raw unless it is a canonical {@code v1} string the candidate cap cuts; see {@code carryEnchants})
     * FIRST and calls this after, so lore is never built before the state it describes has arrived.
     * Getting this backwards -- the obvious arrangement, where remint prepends onto whatever mint
     * produced -- is fine today and doubles the block the moment the roster pass gives {@code mint}
     * a roll of its own to render.
     *
     * <p>At a fresh mint the container is empty, {@code lines} is empty, and {@code applied}
     * returns the base list untouched. So this call is live and exercised from day one rather than
     * commented, and the roster pass's mint-time roll is a write ABOVE it and nothing else.
     */
    /**
     * Re-render a weapon's tooltip onto meta that is already in play, without rebuilding the item.
     *
     * <p>The narrow, public door onto {@link #applyLore}, opened for {@link QuiverItems#setLoaded}:
     * a per-item value that is RENDERED has to be re-rendered wherever it is WRITTEN, or the display
     * is only ever correct at mint. That was the boot gate's V1 failure — the stored count moved and
     * the tooltip did not.
     *
     * <p><b>Deliberately NOT {@code remint}</b>, which was the call already to hand. {@code remint}
     * returns a NEW {@code ItemStack}; this mutates the meta you already hold. Replacing the held
     * stack on every shot would churn item identity mid-combat at up to the input repeat rate. See
     * {@link QuiverItems#setLoaded} for the full argument.
     *
     * <p>Renders DISPLAY only — lore and glint, both pure functions of the definition plus what the
     * meta already carries. It stamps nothing, rolls nothing, and touches no attribute, so calling it
     * on a live item cannot change what that item IS.
     */
    public static void refreshLore(ItemMeta meta, WeaponDefinition weapon, AdapterContext adapters) {
        applyLore(meta, weapon, adapters);
    }

    /**
     * THE WEAPON'S TOOLTIP, pure (the seat's O1 and O4, 2026-12-12): its blocks ({@code WeaponLore.blocks}, over the stack's
     * own active enchant terms) with the enchant names closing the HEAD, assembled by {@link Tooltip}. {@link #applyLore}
     * writes exactly this, and the order test executes it over every shipped weapon.
     */
    public static List<Component> tooltip(WeaponDefinition weapon, io.github.butterflysmp.rpg.paper.content.ElementRegistry elements,
                                          java.util.OptionalInt loaded, java.util.OptionalInt capacity,
                                          java.util.OptionalInt score, EnchantState state,
                                          io.github.butterflysmp.rpg.paper.content.EnchantRegistry enchants) {
        return WeaponLore.blocks(weapon, elements, loaded, capacity, score, ItemEnchantTermsReader.of(state, weapon, enchants))
                .withEnchants(EnchantLore.lines(state, enchants, GearItems.gearClassOf(weapon))).lines();
    }

    private static void applyLore(ItemMeta meta, WeaponDefinition weapon, AdapterContext adapters) {
        // THE COUNT COMES OFF THE META BEING BUILT, which is why the stamp must already have
        // happened -- see the ordering note in mint(). At a re-mint carryInstanceData has run first,
        // so this reads the CARRIED count and not the freshly minted full one.
        EnchantState state = EnchantItems.read(meta, adapters.keys());
        // D1 (2026-11-23, B5): a trigger an ACTIVE enchant grants this weapon shows as any ability does, and only while
        // active. The same resolver the firing path asks (GrantedTriggers), over the same behaviour reading.
        // TRUE TOOLTIPS (2026-11-26, T1): the stack's own ACTIVE enchant terms, read by the engine's resolvers
        // (ItemEnchantTermsReader), so every stat and ability line is the effective item's. The granted triggers come
        // from the same terms (GrantedTriggers.granted, inside WeaponLore).
        meta.lore(tooltip(weapon, adapters.elements(),
                QuiverItems.loadedInMeta(meta, adapters.keys()),
                QuiverItems.capacityInMeta(meta, adapters.keys()),
                GearScoreItems.readMeta(meta, adapters.keys()),
                state, adapters.enchants()));

        // THE GLINT. Our enchants live in the PDC, not in the item's vanilla enchantment list, so
        // vanilla has nothing to shimmer over and an enchanted weapon looked exactly like a plain
        // one. Driven by state.effective() -- the SAME list the lore block above renders -- so the
        // shimmer and the enchant lines can never disagree about whether this item is enchanted.
        //
        // Set explicitly in BOTH directions, unlike EnchantMenu's icons, which set true and leave
        // the false case unset on purpose. Not because a stale glint is known to survive a re-mint
        // -- carryInstanceData moves weapon_id, wear and the enchant blob, and pointedly not this --
        // but because an explicit false makes the glint a pure function of the enchant state rather
        // than of how the meta happened to arrive. applyLore already runs twice per remint (once
        // against an empty container, once against the carried state), and it is the kind of call
        // order that gets rearranged later by someone who does not know it is load-bearing.
        meta.setEnchantmentGlintOverride(!state.effective().isEmpty());

        // LUNGE (the seat's N2, 2026-12-14): vanilla's own lunge, carried at our active Lunge level and only on the weapons
        // it names, from the SAME state the lines above render, so the enchant line and the lunge cannot disagree.
        VanillaLungeItems.sync(meta, weapon, state, adapters.enchants().all());
        // LOOTING (the seat's brief of 2026-12-20): vanilla's own looting, carried at the vanilla level our active Looting
        // writes, from the same state. AFTER the lunge, whose sync clears the shared hide flag when it carries nothing.
        VanillaLootingItems.sync(meta, weapon, state, adapters.enchants().all());
    }

    /**
     * A weapon's item name: the authored text, in its RARITY's colour, always. Rarity owns this
     * colour outright -- an authored colour in the content no longer wins, because "the name is
     * the tier" is only readable if it is true every time. It was previously
     * {@code colorIfAbsent(...)}, under which Hunter's Bow (deleted 2026-11) (authored gold, rarity uncommon) and
     * Ember Staff (authored gold, rarity rare) both rendered gold, and the two weapons that DID
     * look right did so by coincidence.
     *
     * Extracted from mint() so it is unit-testable: {@code new ItemStack(...)} needs a running
     * server, but this is pure Adventure. Same reason the suppressor constants above are constants.
     *
     * The plain-text round trip is not a detour: it is what makes this hold for EVERY authored
     * string, not just the easy ones. Where a tag wraps the whole name ("<gold>Hunter's Bow</gold>", a dev weapon deleted 2026-11)
     * MiniMessage compacts the colour onto the root, and a plain {@code .color(rarity)} would in
     * fact override it. But a PARTIAL tag ("Hunter's <gold>Bow</gold>"), a nested tag, or a gradient
     * puts colour on CHILD components that a root-level {@code .color} does not touch -- so that
     * approach would work on today's content and silently fail the first time someone authored a
     * name with a coloured word in it. Measured, not reasoned: reverting this to {@code .color()}
     * leaves the two whole-tag tests green and fails only the partial-tag one, with gold surviving
     * on a child. Flattening to text and rebuilding cannot be defeated that way.
     *
     * The cost, accepted deliberately: this also drops authored bold/underline/gradient. No shipped
     * weapon uses one, and styled names would need their own mechanism regardless.
     */
    public static Component displayName(String authoredName, Rarity rarity) {
        String plain = PlainTextComponentSerializer.plainText()
                .serialize(MiniMessage.miniMessage().deserialize(authoredName));
        return Component.text(plain, RarityColors.of(rarity))
                // Item names render italic by default; a weapon name should read plainly.
                .decoration(TextDecoration.ITALIC, false);
    }

    /**
     * Resolve a weapon's material string ("bow", "iron_sword") to a Bukkit Material. An
     * unknown material falls back to a sword rather than crashing the give -- a wrong item
     * is visible in-game, where it can be fixed, and never blocks a boot.
     */
    private static Material materialOf(String material) {
        Material resolved = Material.matchMaterial(material);
        return resolved != null ? resolved : Material.IRON_SWORD;
    }

    /**
     * The weapon id of the player's main-hand item, if it is one of ours.
     *
     * Delegates to {@link #weaponId} so there is still exactly ONE place that reads the tag. The
     * untagged fast-path reject lives there and is unchanged: an empty hand, a dirt block, a
     * vanilla sword all lack item meta and return empty having cost nothing. This is the shape
     * 1b's packet listener calls, so it must stay allocation-free on a miss.
     */
    public static Optional<String> heldWeaponId(Player player, Keys keys) {
        return weaponId(player.getInventory().getItemInMainHand(), keys);
    }

    /**
     * The weapon id of ANY item, if it is one of ours -- the same read {@link #heldWeaponId} does,
     * widened from the main hand to an arbitrary stack so the Lore Refresher can walk every
     * inventory slot.
     *
     * The null guard is the one addition. {@code getItemInMainHand()} never returns null, but
     * {@code Inventory#getContents()} is full of nulls for empty slots, and an inventory is mostly
     * empty slots. Same shape as the sibling item readers ({@code ClassDamageModifierItems.grantOf},
     * {@code AttackSpeedModifierItems.boostAmount}).
     */
    public static Optional<String> weaponId(ItemStack item, Keys keys) {
        return GearItems.idOf(item, keys.weaponId);
    }

    /**
     * Rebuild an existing weapon item's DISPLAY from the definition loaded NOW, keeping everything
     * the item itself earned. This is the Lore Refresher's mechanism.
     *
     * A full re-mint rather than a lore patch, on purpose: MATERIAL is baked at mint too, so a
     * weapon that changed from iron_sword to diamond_sword in content cannot be brought up to date
     * by rewriting meta on the old stack -- it is a different item. Minting fresh and carrying the
     * instance data over is the only shape that covers every baked field, which is exactly why the
     * carry-forward has to be explicit rather than incidental.
     */
    /**
     * THE SMITHING UPGRADE (the seat's brief, part g): {@code base} re-minted AS {@code into}, a different weapon. It is
     * {@link #remint}, so the base's instance data is carried by {@link GearItems#carryInstanceData}: its enchants, its
     * gear score, its quiver, and its wear, as the same share of the bar onto {@code into}'s maximum (Ben, 2026-12-19: "Keep the same share of the bar"). Then the
     * id is re-stamped, because the carry copied the BASE's id and the item is now {@code into}.
     */
    public static ItemStack upgrade(ItemStack base, WeaponDefinition into, AdapterContext adapters) {
        ItemStack fresh = remint(base, into, adapters);
        fresh.editMeta(meta -> meta.getPersistentDataContainer().set(adapters.keys().weaponId,
                org.bukkit.persistence.PersistentDataType.STRING, into.id()));
        return fresh;
    }

    public static ItemStack remint(ItemStack old, WeaponDefinition current, AdapterContext adapters) {
        ItemStack fresh = mint(current, adapters);
        ItemMeta oldMeta = old.getItemMeta();
        if (oldMeta == null) return fresh;   // no meta means no tag; the caller would not have got here
        fresh.editMeta(meta -> {
            GearItems.carryInstanceData(oldMeta, meta, adapters.keys().weaponId,
                    adapters.keys(), old.getType(), fresh.getType());
            // ...and only NOW render the enchant block, from the state that just arrived. mint()
            // above already ran applyLore against an empty container, which was a no-op; this is
            // the call that can actually see this item's enchants. Order is load-bearing.
            applyLore(meta, current, adapters);
        });
        return fresh;
    }

    /**
     * Copy the old item's INSTANCE data onto the freshly minted one -- the explicit half of the
     * refresh contract, and the half that decides whether this pass needs rewriting later.
     *
     * Everything NOT copied here is DISPLAY, and is deliberately rebuilt from current content. This
     * roster is what separates the two, so a future rarity or enchant roll is one more line in this
     * method and no change anywhere else.
     *
     * Today it is two things:
     *
     *  - the weapon id, which mint() already regenerated from the current definition's id -- the
     *    same value, since that is the id we looked the definition up BY. Copied anyway, so the
     *    step is a real mechanism rather than a comment describing one;
     *  - the item's accumulated wear, which mint() cannot know. This is what keeps the refresh
     *    strictly display-only. Resetting it would silently repair every weapon on every login:
     *    a gameplay change smuggled into a presentation pass, and a relog-to-repair exploit.
     *    Whether custom weapons should wear at all is a separate, deferred decision -- if they
     *    later mint unbreakable, this carry-forward quietly becomes a no-op.
     *
     * ...and, since Enchant Pass 1, a third: the item's enchant state. That is the line this
     * method's javadoc predicted ("a future rarity or enchant roll is one more line in this
     * method"), and it turned out to be exactly that.
     */

    /**
     * Carry the item's enchant state across the re-mint. THE INVARIANT ENCHANT PASS 1 PROTECTS
     * ABOVE ALL: a re-mint regenerates DISPLAY and never touches enchant state, so a content edit,
     * a {@code /rpg refresh} or a rejoin cannot cost a player an unlock they earned.
     *
     * <p><b>The RAW STRING moves. It is deliberately not decoded and re-encoded, and that is the
     * guarantee rather than an optimisation.</b> A blob written by a future build, in a grammar
     * this one cannot parse, arrives on the fresh item byte for byte -- so a version skew degrades
     * to "renders as unenchanted until you update" instead of "silently rewritten into the old
     * grammar, losing whatever the new one added". Only READERS parse; the carry moves bytes.
     *
     * <p><b>EXCEPT ONE CASE, SINCE 2026-12-19</b> (Ben's "Bottom one, no refund"): a CANONICAL {@code v1} string whose
     * candidate cap cuts a column is rewritten to the cut alone ({@code GearItems.carriedEnchantData}, via
     * {@code EnchantCodec.recapped}). Every other string, a future grammar's included, still moves byte for byte.
     *
     * <p>It is also what makes {@code EnchantCodec.decode}'s unknown-version arm safe to write as
     * "return empty": that arm would be data loss if this method round-tripped through it.
     *
     * <p>The two keys are carried INDEPENDENTLY, and a half-tagged item is NOT rejected -- unlike
     * {@code ClassDamageModifierItems.grantOf}, whose two keys are two halves of one value. State
     * without the flag is an item enchanted by hand before any roll existed; the flag without state
     * is a roll that came up empty. Both are legal, and discarding either would be precisely the
     * data loss this method exists to prevent.
     */

    /**
     * Carry accumulated durability damage across the re-mint.
     *
     * The RAW damage value moves, not the wear fraction: if content also changed the material, 50
     * damage out of iron's 250 becomes 50 out of diamond's 1561, so the item reads as less worn
     * than it was. Accepted deliberately -- material changes are rare and the discrepancy is
     * cosmetic.
     *
     * The clamp is NOT cosmetic, and is why this is a method rather than a line. A material change
     * in the other direction -- iron (250) to gold (32) -- would copy a damage value past the new
     * maximum, and an item damaged beyond its maximum is a BROKEN item. Without the clamp, a
     * DISPLAY refresh could destroy a player's weapon outright: the exact class of failure this
     * pass exists to avoid, arriving through the fix rather than the bug.
     *
     * The clamp ITSELF is not here: it is {@link Durability#clamp}, the same floor the durability
     * pass's break gate and its dev commands apply. One definition of "a damage value that never
     * destroys the item", unit-tested in core, rather than a second copy of the arithmetic living
     * in a method no unit test can reach (an ItemStack needs a running server). This method keeps
     * only the item I/O. Worst case is a weapon one use from broken rather than one already gone.
     */
}
