package dev.skinweapon.client;

import java.util.LinkedHashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;
import dev.skinweapon.SkinWeaponMod;
import dev.skinweapon.WeaponSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Кэш текстур в памяти. Обращаться только из потока рендера. */
final class SkinTextures {
    private static final int LIMIT = 512;
    private static final LinkedHashMap<WeaponSkin, Identifier> CACHE = new LinkedHashMap<>(16, 0.75f, true);
    private static int counter;

    private SkinTextures() {}

    static Identifier get(WeaponSkin skin) {
        Identifier id = CACHE.get(skin);
        if (id != null) return id;

        int n = skin.size();
        NativeImage image = new NativeImage(n, n, false);
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) image.setPixel(x, y, skin.pixel(x, y));
        }
        id = SkinWeaponMod.id("dynamic/" + counter++);
        String label = id.toString();
        DynamicTexture texture = new DynamicTexture(() -> label, image);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        CACHE.put(skin, id);

        if (CACHE.size() > LIMIT) {
            var eldest = CACHE.entrySet().iterator();
            Map.Entry<WeaponSkin, Identifier> entry = eldest.next();
            Minecraft.getInstance().getTextureManager().release(entry.getValue());
            eldest.remove();
        }
        return id;
    }

    static void clear() {
        CACHE.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        CACHE.clear();
    }
}
