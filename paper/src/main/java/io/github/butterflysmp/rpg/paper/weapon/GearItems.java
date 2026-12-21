package io.github.butterflysmp.rpg.paper.weapon;

import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;
import io.github.butterflysmp.rpg.core.weapon.ArmorDefinition;
import io.github.butterflysmp.rpg.core.weapon.GearDefinition;
import io.github.butterflysmp.rpg.core.weapon.ShieldDefinition;
import io.github.butterflysmp.rpg.core.weapon.ToolDefinition;
import io.github.butterflysmp.rpg.core.weapon.WeaponDefinition;
import io.github.butterflysmp.rpg.core.weapon.Durability;
import io.github.butterflysmp.rpg.core.weapon.DurabilityTable;
import io.github.butterflysmp.rpg.core.weapon.GearClass;
import io.github.butterflysmp.rpg.paper.adapter.AdapterContext;
import io.github.butterflysmp.rpg.paper.adapter.Keys;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Optional;

/**
 * The item plumbing every gear kind mints and re-mints through. One copy of what
 * {@link WeaponItems}, {@link ShieldItems} and {@link ArmorItems} each held privately.
 *
 * <p>Everything here was verified byte-identical across all three before it moved -- {@code md5sum}
 * on the extracted method bodies, not a reading of them. That matters because these are the methods
 * whose divergence would be silent: a carry-forward that dropped the enchant blob on one kind and
 * not the others costs a player an unlock they earned, and nothing throws.
 *
 * <h2>What stays per-kind, and why the abstraction stops here</h2>
 *
 * <p><b>Read this as being about the BODIES, not the dispatch.</b> {@link #mint} and {@link #remint}
 * below are one-line exhaustive switches that choose which body to call, and that much IS mechanical
 * and belongs here -- it is the sealed type earning its keep. What follows is why the three bodies
 * they dispatch TO are still three bodies.
 *
 * <ul>
 *   <li><b>{@code mint}'s BODY.</b> A weapon pins an attack-damage modifier and hides it; a shield
 *       pins nothing; armor pins nothing and hides vanilla's armor lines. Three different answers to
 *       "what attributes does this item carry". (Until 2026-12-17 the shield also hid nothing and its
 *       javadoc argued AGAINST the flag; since then every kind hides vanilla's attribute block, on Ben's
 *       word, so the flag is shared and the modifiers are still not.)
 *   <li><b>{@code materialOf}.</b> Three different fallbacks, each load-bearing for its own reason:
 *       a weapon falls back to a sword so a give never crashes, a shield to {@code SHIELD} because
 *       anything else would mint fine and then never block, and armor PER SLOT because a single
 *       fallback would put a chestplate in a {@code head} definition.
 *   <li><b>{@code applyLore}.</b> Different lore inputs -- the element registry, the Bulwark
 *       percent, nothing.
 * </ul>
 *
 * <p>So this is the mechanical half: the tag, the wear and the enchant container. The half with a
 * decision in it stays where the decision is documented.
 */
public final class GearItems {

    private GearItems() {}

    /**
     * The gear id on ANY item under {@code key}, if it carries one.
     *
     * <p>Null-guarded because {@code Inventory#getContents()} is mostly nulls and this is called
     * against arbitrary slots. The three tag keys stay SEPARATE rather than becoming one
     * {@code gear_id} plus a kind byte: a single key would let one item answer to two registries
     * during any future migration, and the boot-time collision warning is what currently keeps ids
     * unique ACROSS the three.
     */
    public static Optional<String> idOf(ItemStack item, NamespacedKey key) {
        if (item == null || !item.hasItemMeta()) return Optional.empty();
        return Optional.ofNullable(item.getItemMeta().getPersistentDataContainer()
                .get(key, PersistentDataType.STRING));
    }

    /** Copy the gear's own id tag across a re-mint, if the old meta carried one. */
    public static void carryTag(ItemMeta from, ItemMeta to, NamespacedKey key) {
        String id = from.getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (id != null) {
            to.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
        }
    }

    /**
     * Carry the item's enchant state across a re-mint.
     *
     * <p>The RAW STRING moves -- deliberately not decoded and re-encoded, so a blob written by a
     * future build in a grammar this one cannot parse arrives byte for byte. Only readers parse.
     *
     * <p>The two keys move INDEPENDENTLY: state without the flag is an item enchanted by hand, the
     * flag without state is a roll that came up empty, and both are legal. {@code Keys}' own javadoc
     * spells out why this is NOT the two-halves-of-one-value discipline {@code classDamageBoost}
     * uses.
     *
     * <p><b>ONE EXCEPTION, 2026-12-19: A STRING THE CANDIDATE CAP CUTS IS WRITTEN CUT</b> (Ben: "Bottom one, no refund").
     * When the string is of THIS build's grammar version and holds a slot of more candidates than a column shows, the
     * re-mint writes its capped encoding ({@link #carriedEnchantData}), so the dropped candidate is really gone and does
     * not come back if a later build raises the cap. Every other string -- an unknown version above all -- still moves
     * raw, byte for byte, so the property above holds for every blob this build cannot read. (U6, the same day: and only
     * a CANONICAL string is rewritten, so the write differs from it by the cut alone; a string over the cap that is odd
     * in any other way moves raw too, and every read still caps it. {@code EnchantCodec.recapped} says how.)
     */
    public static void carryEnchants(ItemMeta from, ItemMeta to, Keys keys) {
        String data = from.getPersistentDataContainer().get(keys.enchantData, PersistentDataType.STRING);
        if (data != null) {
            to.getPersistentDataContainer().set(keys.enchantData, PersistentDataType.STRING, carriedEnchantData(data));
        }
        Byte rolled = from.getPersistentDataContainer().get(keys.enchantRolled, PersistentDataType.BYTE);
        if (rolled != null) {
            to.getPersistentDataContainer().set(keys.enchantRolled, PersistentDataType.BYTE, rolled);
        }
        // THE CONVERSION STEP (2026-12-20, EnchantConversion's ladder) rides with the enchants it describes. Absent stays
        // absent: a mint writes none, so an old item re-minted is still an old item and still converts once.
        Integer step = from.getPersistentDataContainer().get(keys.enchantStep, PersistentDataType.INTEGER);
        if (step != null) {
            to.getPersistentDataContainer().set(keys.enchantStep, PersistentDataType.INTEGER, step);
        }
    }

    /**
     * The enchant string a re-mint writes for {@code raw}: {@code raw} itself, unless {@code EnchantCodec.recapped} says
     * the candidate cap changes it, and then the capped encoding. Pure, so a test executes it; {@link #carryEnchants} is
     * its one caller.
     */
    public static String carriedEnchantData(String raw) {
        return io.github.butterflysmp.rpg.core.enchant.EnchantCodec.recapped(raw).orElse(raw);
    }

    /**
     * THE MAXIMUM A MINT WRITES (Ben, 2026-12-19: "We need to do a Durability Balance across all items"): the definition's
     * RARITY's number from {@code content/durability.yml} when the item is durable, else none. Durable, since 2026-12-20: it
     * is not unbreakable gear ({@link #unbreakable}) and its material has a vanilla maximum ({@code materialMaximum},
     * {@code Material.getMaxDurability()}); that leaves tools and the elytra. (Until 2026-12-20 a slingshot was durable
     * too, a stick durable because it was a slingshot.) Pure, so a test executes it over all shipped content
     * with each material's measured maximum ({@code ShippedDurability}); {@link #applyDurability} is its one caller.
     */
    public static java.util.OptionalInt maximumAtMint(GearDefinition definition, int materialMaximum, DurabilityTable table) {
        // UNBREAKABLE GEAR (update 6, Ben, 2026-12-20: "Make every weapon and armor item that uses durability unbreakable.
        // This does not include tools and the elytra"; shields: "Yes, unbreakable (Recommended)"): no maximum at all. So
        // every weapon, the slingshots included (until 2026-12-20 durable as slingshots), has none, and only tools and the
        // elytra carry their rarity's number.
        if (unbreakable(definition)) return java.util.OptionalInt.empty();
        if (!Durability.isDurable(materialMaximum)) return java.util.OptionalInt.empty();
        return java.util.OptionalInt.of(table.maximumOf(definition.rarity()));
    }

    /**
     * IS THIS GEAR UNBREAKABLE (core's {@code UnbreakableGear}, Ben, 2026-12-20): every weapon, every shield, every armour
     * piece worn by hits. Not a tool, not the elytra, not an accessory.
     */
    public static boolean unbreakable(GearDefinition definition) {
        return io.github.butterflysmp.rpg.core.weapon.UnbreakableGear.of(gearClassOf(definition),
                definition instanceof ArmorDefinition armor ? armor.wear() : null);
    }

    /**
     * MAKE THIS META UNBREAKABLE GEAR'S (U1, update 6): no maximum of its own and no damage, and, when its base material has
     * a maximum ({@code materialMaximum} above 0) and so would otherwise wear, the normal game's unbreakable flag, its
     * "Unbreakable" tooltip line hidden (SEAT PLACEHOLDER 2026-12-20: the tooltip simply has no durability line). A material
     * with no maximum (a stick, a blaze rod, a bone) gets no flag: nothing wears it. Idempotent, so the mint and step 2 of
     * the conversion ladder ({@code EnchantConversionItems.convertIfDue}) both call it.
     *
     * <p>READ, javap on the 26.3 server jar: {@code CraftMetaItem.setMaxDamage(null)} drops the item's OWN maximum only (the
     * material's default component stays), {@code resetDamage} drops its damage, and {@code applyToItem} writes the
     * {@code UNBREAKABLE} component when {@code isUnbreakable}. With it, {@code ItemStack.isDamageableItem} is false: no
     * wear from the normal game, no bar, no broken state.
     */
    public static void makeUnbreakable(ItemMeta meta, int materialMaximum) {
        if (meta instanceof Damageable damageable) {
            damageable.setMaxDamage(null);
            damageable.resetDamage();
        }
        boolean flag = Durability.isDurable(materialMaximum);
        meta.setUnbreakable(flag);
        if (flag) meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_UNBREAKABLE);
    }

    /**
     * Write the rarity's maximum onto a durable item's meta as ITS OWN max-damage component, then a damage of 0
     * ({@link #maximumAtMint}); a non-durable item is left as it is. Called by the four mints ({@code WeaponItems},
     * {@code ToolItems}, {@code ArmorItems}, {@code ShieldItems}) on the meta they are building, before the lore and before
     * a re-mint's carry, which reads this maximum as the fresh item's ({@link #carryWear}).
     *
     * <p>The maximum FIRST, as {@code SlingshotItems.applyDurability} did since W1 (2026-12-12), for its reason, READ in the
     * pinned server jar: {@code setDamage} checks the damage against a stored maximum. Every item's meta is a
     * {@code CraftMetaItem}, which IS {@code Damageable}; {@code setMaxDamage} refuses anything below 1, and the table's
     * least is 3. And READ (javap, the 26.3 server jar): vanilla's own {@code ItemStack.getMaxDamage} is
     * {@code getOrDefault(MAX_DAMAGE, 0)} on the stack's components, so the component written here is the maximum vanilla
     * itself wears and breaks the item at.
     */
    public static void applyDurability(ItemMeta meta, GearDefinition definition, Material material, DurabilityTable table) {
        applyDurability(meta, definition, material.getMaxDurability(), table);
    }

    /**
     * {@link #applyDurability(ItemMeta, GearDefinition, Material, DurabilityTable)} with the material's maximum already read
     * ({@code Material.getMaxDurability} needs a server), so a test drives it over a proxy meta. UNBREAKABLE GEAR (update 6)
     * is made so by {@link #makeUnbreakable}; every other durable item takes its rarity's maximum as before.
     */
    public static void applyDurability(ItemMeta meta, GearDefinition definition, int materialMaximum, DurabilityTable table) {
        if (unbreakable(definition)) {
            makeUnbreakable(meta, materialMaximum);
            return;
        }
        java.util.OptionalInt max = maximumAtMint(definition, materialMaximum, table);
        if (max.isEmpty() || !(meta instanceof Damageable damageable)) return;
        damageable.setMaxDamage(max.getAsInt());
        damageable.setDamage(0);
    }

    /**
     * Carry accumulated durability damage across a re-mint as THE SAME SHARE OF THE BAR (Ben, 2026-12-19, asked what
     * happens to the wear on gear players already hold when its maximum changes: "Keep the same share of the bar"), by
     * core's {@link Durability#rescale}: never a destroyed item, broken stays broken, unbroken never arrives broken.
     *
     * <p>Losing this would be a relog-to-repair exploit, since a re-mint happens on join and on
     * every {@code /rpg enchant} write.
     *
     * <p><b>Both maxima by {@link WeaponDurability#maximum}</b> (W3, 2026-12-12), each item's own component first and its
     * material's second: the OLD item's ({@code from}, {@code fromMaterial}), the FRESH item's ({@code to}, {@code
     * toMaterial}; its own is the rarity's, written by the mint before this runs). Once an item carries its rarity's
     * maximum the two are equal at every later re-mint and the carry is the identity on its wear. An old item with no
     * maximum (a stick slingshot minted before its durability existed) arrives unworn.
     *
     * <p><b>A material change moves too.</b> Until 2026-12-19 this copied the uses spent and clamped them to the fresh
     * maximum, so an iron sword 125 of 250 upgraded onto gold's 32 arrived broken-adjacent at 31. Since Ben's ruling it
     * keeps the same share whatever the maxima, which follows from his words: the share of the bar is what is kept.
     */
    public static void carryWear(ItemMeta from, Material fromMaterial, ItemMeta to, Material toMaterial) {
        if (!(from instanceof Damageable worn) || !(to instanceof Damageable fresh)) return;
        // UNBREAKABLE GEAR (update 6, 2026-12-20): the fresh item has no durability, so no wear is carried onto it. A worn
        // or broken sword re-minted arrives with no damage at all (U4's "a broken one works again").
        if (fresh.isUnbreakable()) return;
        java.util.OptionalInt newMax = WeaponDurability.maximum(
                fresh.hasMaxDamage() ? fresh.getMaxDamage() : null, () -> toMaterial.getMaxDurability());
        if (newMax.isEmpty()) return;   // no durability of its own or of its material -- nothing to carry
        java.util.OptionalInt oldMax = WeaponDurability.maximum(
                worn.hasMaxDamage() ? worn.getMaxDamage() : null, () -> fromMaterial.getMaxDurability());
        fresh.setDamage(Durability.rescale(worn.getDamage(), oldMax.orElse(0), newMax.getAsInt()));
    }

    /**
     * Re-mint any gear against its current definition, dispatched on the definition's own type.
     *
     * <p><b>An exhaustive switch over a sealed interface, with NO default arm -- and that is the
     * whole reason {@link GearDefinition} is sealed.</b> A fourth gear kind stops compiling here
     * until someone says how it re-mints, rather than falling through a catch-all that silently
     * returns the item unchanged. A caller that "just worked" for a new kind by leaving it alone
     * would be the quiet failure: the item keeps stale lore forever and nothing ever says so.
     *
     * <p>This replaces three separate dispatches that had each grown their own copy of the same
     * if-chain -- {@code RpgCommand.HeldGear.remint}, {@code EnchantMenu.PlacedGear.remint} and the
     * refresher -- which is the shape {@code NEXT.md} named when it said two aligned gear records
     * were "designing it from one and a half".
     */
    public static ItemStack remint(ItemStack item, GearDefinition definition, AdapterContext adapters) {
        return switch (definition) {
            case WeaponDefinition weapon -> WeaponItems.remint(item, weapon, adapters);
            case ShieldDefinition shield -> ShieldItems.remint(item, shield, adapters);
            case ArmorDefinition armor -> ArmorItems.remint(item, armor, adapters);
            case ToolDefinition tool -> ToolItems.remint(item, tool, adapters);
            case AccessoryDefinition accessory -> AccessoryItems.remint(item, accessory, adapters);
        };
    }

    /**
     * Re-render any gear's DISPLAY onto meta ALREADY BEING EDITED -- {@link #remint}'s in-place
     * sibling, dispatched the same way and for the same reason.
     *
     * <h2>*** THE DOOR WHOSE ABSENCE WAS A DOCUMENTED HAZARD FOR TWO SLICES ***</h2>
     *
     * {@code GearScoreDevCommand}'s javadoc states the rule this exists to make followable:
     * <b><i>"A per-item value that is RENDERED has to be re-rendered wherever it is WRITTEN."</i></b>
     * It then says why it could not follow it cheaply -- <i>"{@code refreshLore} directly would work
     * for weapons and silently skip armour and shields"</i> -- because {@code WeaponItems} was the
     * only kind with such a door. <b>That sentence described a hazard in PROSE; this switch makes it
     * a COMPILE ERROR.</b>
     *
     * <p><b>Why not {@link #remint} at the acquisition sites.</b> {@code remint} returns a FRESH
     * stack, so a caller holding an {@code ItemStack} it is about to put in an inventory cannot use
     * it without swapping the reference -- and one that forgets the swap gets a silent no-op.
     * {@code QuiverItems}' own note makes the same call one layer down: <i>refreshLore, NOT remint,
     * and the reason is correctness before cost.</i>
     *
     * <p><b>EXHAUSTIVE, LIKE {@code remint} ABOVE, AND THAT IS THE LOAD-BEARING PART.</b> A fifth
     * gear kind stops compiling here until someone says how it re-renders. A {@code default} arm
     * would let it fall through silently and keep stale lore forever -- which is precisely the
     * defect this door was added to fix, so reintroducing it in the fix would be the joke.
     *
     * <p>{@code ToolDefinition}'s arm renders nothing a tool's acquisition can change (tools are
     * unscoreable). It exists so the switch is exhaustive, not because a tool needs it.
     */
    public static void refreshLore(ItemMeta meta, GearDefinition definition, AdapterContext adapters) {
        switch (definition) {
            case WeaponDefinition weapon -> WeaponItems.refreshLore(meta, weapon, adapters);
            case ShieldDefinition shield -> ShieldItems.refreshLore(meta, shield, adapters);
            case ArmorDefinition armor -> ArmorItems.refreshLore(meta, armor, adapters);
            case ToolDefinition tool -> ToolItems.refreshLore(meta, tool, adapters);
            case AccessoryDefinition accessory -> AccessoryItems.refreshLore(meta, accessory, adapters);
        }
    }

    /**
     * Mint a fresh item from any gear definition, dispatched on the definition's own type.
     *
     * <p>{@link #remint}'s missing sibling, added when mint-on-craft needed a caller that holds a
     * {@code GearDefinition} and does not know which kind it is. Same exhaustive switch, same no
     * default arm, same reason: a fourth gear kind stops compiling here until someone says how it
     * mints.
     *
     * <p><b>This does NOT roll enchant candidates, and must not.</b> {@code remint} calls the same
     * per-kind bodies, so a roll placed anywhere below would fire on every join, every refresh and
     * every enchant-table click. Rolling is the ACQUISITION path's job -- see
     * {@link EnchantRollItems#rollOnAcquire}, whose javadoc records why the rule is about the call
     * site rather than about a flag. A caller minting for a player calls {@link #gearClassOf} and
     * rolls afterwards, exactly as {@code /rpg give} does.
     */
    public static ItemStack mint(GearDefinition definition, AdapterContext adapters) {
        return switch (definition) {
            case WeaponDefinition weapon -> WeaponItems.mint(weapon, adapters);
            case ShieldDefinition shield -> ShieldItems.mint(shield, adapters);
            case ArmorDefinition armor -> ArmorItems.mint(armor, adapters);
            case ToolDefinition tool -> ToolItems.mint(tool, adapters);
            case AccessoryDefinition accessory -> AccessoryItems.mint(accessory, adapters);
        };
    }

    /**
     * The enchant-roll class a definition draws its candidates from.
     *
     * <p>Extracted because this if-chain had FIVE copies coming -- {@code /rpg give}'s three arms,
     * the kit grant, and mint-on-craft -- which is precisely the shape {@link #remint} was created
     * to kill. Each copy independently decides that a shield draws {@code SHIELD} and a piece of
     * armor draws {@code ARMOR}, and a copy that got it wrong would roll Bulwark onto a helmet.
     *
     * <p><b>The payoff is the next slice.</b> Tools are a fourth arm of the sealed type, and this
     * switch stops the build until someone says what class a tool rolls on. Without it a crafted
     * pickaxe would silently never roll, nothing would be red, and -- because gear is never rolled
     * retroactively -- every pickaxe made before anyone noticed would be permanently unrollable.
     */
    public static GearClass gearClassOf(GearDefinition definition) {
        return switch (definition) {
            case WeaponDefinition weapon -> GearClass.of(weapon.weaponClass());
            case ShieldDefinition shield -> GearClass.SHIELD;
            case ArmorDefinition armor -> GearClass.ARMOR;
            case ToolDefinition tool -> GearClass.TOOL;
            case AccessoryDefinition accessory -> GearClass.ACCESSORY;
        };
    }

    /**
     * The SEVEN things a re-mint carries forward, in the order all three kinds carried them: the id
     * tag, then wear, then the enchant container, then the quiver, then the gear score, then the
     * trim, then a summon weapon's hidden id (summon copies, 2026-12-20; the count read FIVE beside a
     * list of six before it). Everything NOT copied here is DISPLAY and is rebuilt from current content.
     *
     * <p>(It said FOUR until the gear-score slice. <b>A line that carries a count is itself a line</b>
     * -- the count and the list move in the same edit or the file contradicts itself, which is this
     * project's own rule about self-describing text.)
     *
     * <p><b>This method is the whole carry.</b> Every re-mint in the plugin reaches it -- the join
     * refresh, {@code /rpg refresh}, {@code /rpg enchant} and every enchant-table click, through the
     * four per-kind {@code remint} bodies -- so a new piece of instance data is one line here and no
     * change anywhere else. It is equally the single place a new piece can be FORGOTTEN, and the
     * failure is silent: the value simply resets on the player's next login.
     *
     * <p>The quiver joined for that reason. Losing a magazine here would be a relog-to-refill
     * exploit, exactly as losing the enchant blob would be a relog-to-unlock one, and
     * {@link #carryWear} already records the same hazard for durability in the same words.
     *
     * <p><b>And the gear score joined for the same reason, with the quietest failure of the four.</b>
     * Losing it is a <b>relog-to-downgrade</b>: every scored item in the game reverts to
     * {@code GearScore.ABSENT} on the player's next login. Nothing throws, nothing is red, and the
     * reverted value is a LEGAL score -- so unlike a lost magazine (which reads as an unstamped
     * defect) or lost enchants (which a player notices immediately), this one looks exactly like
     * working code. It is the line most likely to be dropped by a future tidy-up and the hardest to
     * notice afterwards.
     */
    public static void carryInstanceData(ItemMeta from, ItemMeta to, NamespacedKey idKey,
                                         Keys keys, Material fromMaterial, Material material) {
        carryTag(from, to, idKey);
        carryWear(from, fromMaterial, to, material);
        carryEnchants(from, to, keys);
        QuiverItems.carry(from, to, keys);
        GearScoreItems.carry(from, to, keys);
        carryTrim(from, to);
        // SUMMON COPIES (2026-12-20): a summon weapon's hidden id. Lost here, a re-minted copy would own no summon and
        // could neither command nor dismiss the one it cast.
        io.github.butterflysmp.rpg.paper.summon.SummonItemIds.carry(from, to, keys);
    }

    /**
     * AN ARMOR TRIM (the seat's owed code, 2026-12-02): carried by every re-mint and by the upgrade, which both reach
     * {@link #carryInstanceData}. Before this a trim applied at a smithing table was dropped on his next join (the
     * refresh re-mints) and by a netherite upgrade (it re-mints the result through the same carry).
     *
     * <p>READ, javap, the pinned paper-api 26.1.2.build.74: {@code ArmorMeta} has {@code hasTrim()}, {@code getTrim()}
     * and {@code setTrim(ArmorTrim)}; {@code ArmorTrim} is an immutable value (material and pattern, both final getters,
     * {@code equals} by value), so the same object is handed across. Only an armor meta on BOTH sides is touched; a
     * source with no trim leaves the destination as the mint made it (a mint sets none).
     */
    static void carryTrim(ItemMeta from, ItemMeta to) {
        if (from instanceof org.bukkit.inventory.meta.ArmorMeta a && a.hasTrim()
                && to instanceof org.bukkit.inventory.meta.ArmorMeta b) {
            b.setTrim(a.getTrim());
        }
    }
}
