package dev.skinweapon.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.skinweapon.WeaponSkin;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Скины хранятся в config/skinweapon.txt. Ключ: id предмета или группа. */
public final class SkinStore {
    private static final Map<String, WeaponSkin> SKINS = new LinkedHashMap<>();
    /** Скин для превью в меню. */
    public static WeaponSkin preview;

    private SkinStore() {}

    static String itemKey(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** Группа оружия или null, если это не оружие. */
    static String groupKey(ItemStack stack) {
        if (stack.is(ItemTags.SWORDS)) return "group/sword";
        if (stack.is(ItemTags.AXES)) return "group/axe";
        if (stack.is(Items.BOW)) return "group/bow";
        if (stack.is(Items.CROSSBOW)) return "group/crossbow";
        if (stack.is(Items.TRIDENT)) return "group/trident";
        if (stack.is(Items.MACE)) return "group/mace";
        return null;
    }

    public static WeaponSkin find(ItemStack stack) {
        if (preview != null) return preview;
        if (stack.isEmpty() || SKINS.isEmpty()) return null;
        String group = groupKey(stack);
        if (group == null) return null;
        WeaponSkin own = SKINS.get(itemKey(stack));
        return own != null ? own : SKINS.get(group);
    }

    static void put(String key, WeaponSkin skin) {
        SKINS.put(key, skin);
        save();
    }

    static void remove(ItemStack stack) {
        SKINS.remove(itemKey(stack));
        String group = groupKey(stack);
        if (group != null) SKINS.remove(group);
        save();
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("skinweapon.txt");
    }

    static void load() {
        try {
            if (!Files.exists(file())) return;
            for (String line : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
                int eq = line.indexOf('=');
                if (eq < 0) continue;
                try {
                    SKINS.put(line.substring(0, eq),
                            new WeaponSkin(Base64.getDecoder().decode(line.substring(eq + 1))));
                } catch (IllegalArgumentException ignored) {
                    // повреждённую строку пропускаем
                }
            }
        } catch (IOException e) {
            System.err.println("[skinweapon] " + e);
        }
    }

    private static void save() {
        List<String> lines = new ArrayList<>();
        SKINS.forEach((key, skin) -> lines.add(key + "=" + Base64.getEncoder().encodeToString(skin.bytes())));
        try {
            Files.write(file(), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[skinweapon] " + e);
        }
    }
}
