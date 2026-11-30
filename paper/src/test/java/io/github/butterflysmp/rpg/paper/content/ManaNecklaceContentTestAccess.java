package io.github.butterflysmp.rpg.paper.content;

import io.github.butterflysmp.rpg.core.weapon.AccessoryDefinition;

import java.util.ArrayList;
import java.util.List;

/** The shipped enchants and accessories, as {@code ManaNecklaceContentTest} loads them, for tests in other packages. */
public final class ManaNecklaceContentTestAccess {

    private ManaNecklaceContentTestAccess() {}

    public static EnchantRegistry shippedEnchants() {
        return ManaNecklaceContentTest.shippedEnchants();
    }

    public static AccessoryDefinition shippedAccessory(String id) {
        List<String> warnings = new ArrayList<>();
        AccessoryDefinition d = ManaNecklaceContentTest.shippedAccessories(warnings).find(id)
                .orElseThrow(() -> new AssertionError(id + " did not load: " + warnings));
        if (!warnings.isEmpty()) throw new AssertionError("a shipped accessory warned: " + warnings);
        return d;
    }
}
