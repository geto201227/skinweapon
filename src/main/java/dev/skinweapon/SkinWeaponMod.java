package dev.skinweapon;

import net.minecraft.resources.Identifier;

/** Мод только клиентский: ничего не регистрирует в реестрах, поэтому не мешает заходить на серверы. */
public final class SkinWeaponMod {
    public static final String MOD_ID = "skinweapon";

    private SkinWeaponMod() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
