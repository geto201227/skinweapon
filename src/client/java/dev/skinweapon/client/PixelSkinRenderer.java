package dev.skinweapon.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import dev.skinweapon.Presets;
import dev.skinweapon.SkinWeaponMod;
import dev.skinweapon.WeaponSkin;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Рисует скин как «выдавленный» предмет толщиной 1/16 блока, как ванильные мечи. */
final class PixelSkinRenderer implements SpecialModelRenderer<WeaponSkin> {
    private static final float BACK = 7.5f / 16, FRONT = 8.5f / 16;
    private static final WeaponSkin FALLBACK = WeaponSkin.of(Presets.create(0));

    private record Vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {}

    private final Map<WeaponSkin, List<Vertex>> meshes = new LinkedHashMap<>(16, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<WeaponSkin, List<Vertex>> eldest) {
            return size() > 256;
        }
    };

    @Override
    public WeaponSkin extractArgument(ItemStack stack) {
        WeaponSkin skin = SkinStore.find(stack);
        return skin != null ? skin : FALLBACK;
    }

    @Override
    public void submit(WeaponSkin skin, PoseStack poseStack, SubmitNodeCollector collector,
                       int light, int overlay, boolean hasFoil, int outlineColor) {
        WeaponSkin actual = skin == null ? FALLBACK : skin;
        List<Vertex> mesh = meshes.computeIfAbsent(actual, PixelSkinRenderer::build);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(SkinTextures.get(actual)),
                (pose, buffer) -> {
                    for (Vertex v : mesh) {
                        buffer.addVertex(pose, v.x(), v.y(), v.z())
                                .setColor(0xFFFFFFFF)
                                .setUv(v.u(), v.v())
                                .setOverlay(overlay)
                                .setLight(light)
                                .setNormal(pose, v.nx(), v.ny(), v.nz());
                    }
                });
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        for (int i = 0; i < 8; i++) {
            output.accept(new Vector3f((i & 1), (i >> 1) & 1, (i & 4) == 0 ? BACK : FRONT));
        }
    }

    private static List<Vertex> build(WeaponSkin skin) {
        List<Vertex> out = new ArrayList<>();
        // лицевая и обратная стороны: прозрачное отсекает cutout
        quad(out, 0, 0, 1,
                0, 1, FRONT, 0, 0,   0, 0, FRONT, 0, 1,   1, 0, FRONT, 1, 1,   1, 1, FRONT, 1, 0);
        quad(out, 0, 0, -1,
                1, 1, BACK, 1, 0,    1, 0, BACK, 1, 1,    0, 0, BACK, 0, 1,    0, 1, BACK, 0, 0);

        int n = skin.size();
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (!solid(skin, x, y)) continue;
                float x0 = (float) x / n, x1 = (float) (x + 1) / n;
                float y0 = 1 - (float) (y + 1) / n, y1 = 1 - (float) y / n;
                float u = (x + 0.5f) / n, v = (y + 0.5f) / n; // боковая грань берёт цвет своего пикселя
                if (!solid(skin, x - 1, y)) quad(out, -1, 0, 0,
                        x0, y1, BACK, u, v,  x0, y0, BACK, u, v,  x0, y0, FRONT, u, v,  x0, y1, FRONT, u, v);
                if (!solid(skin, x + 1, y)) quad(out, 1, 0, 0,
                        x1, y1, FRONT, u, v, x1, y0, FRONT, u, v, x1, y0, BACK, u, v,   x1, y1, BACK, u, v);
                if (!solid(skin, x, y - 1)) quad(out, 0, 1, 0,
                        x0, y1, BACK, u, v,  x0, y1, FRONT, u, v, x1, y1, FRONT, u, v,  x1, y1, BACK, u, v);
                if (!solid(skin, x, y + 1)) quad(out, 0, -1, 0,
                        x0, y0, FRONT, u, v, x0, y0, BACK, u, v,  x1, y0, BACK, u, v,   x1, y0, FRONT, u, v);
            }
        }
        return out;
    }

    private static boolean solid(WeaponSkin skin, int x, int y) {
        int n = skin.size();
        return x >= 0 && y >= 0 && x < n && y < n && (skin.pixel(x, y) >>> 24) != 0;
    }

    /** 4 вершины по 5 чисел: x, y, z, u, v. */
    private static void quad(List<Vertex> out, float nx, float ny, float nz, float... d) {
        for (int i = 0; i < 20; i += 5) {
            out.add(new Vertex(d[i], d[i + 1], d[i + 2], d[i + 3], d[i + 4], nx, ny, nz));
        }
    }

    record Unbaked() implements SpecialModelRenderer.Unbaked<WeaponSkin> {
        static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

        @Override public MapCodec<Unbaked> type() { return MAP_CODEC; }

        @Override public SpecialModelRenderer<WeaponSkin> bake(SpecialModelRenderer.BakingContext context) {
            return new PixelSkinRenderer();
        }
    }
}
