package dev.skinweapon.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.skinweapon.Payloads;
import dev.skinweapon.SkinWeaponMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class SkinWeaponClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SpecialModelRenderers.ID_MAPPER.put(SkinWeaponMod.id("pixel_skin"), PixelSkinRenderer.Unbaked.MAP_CODEC);

        KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.skinweapon.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.consumeClick()) {
                if (client.player != null && client.gui.screen() == null) {
                    client.gui.setScreen(new WorkshopScreen());
                }
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(Payloads.Result.TYPE, (payload, context) ->
                context.player().sendOverlayMessage(Component.literal(payload.message())));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(SkinTextures::clear));
    }
}
