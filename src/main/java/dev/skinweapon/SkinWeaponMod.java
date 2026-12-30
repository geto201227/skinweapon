package dev.skinweapon;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public class SkinWeaponMod implements ModInitializer {
    public static final String MOD_ID = "skinweapon";

    public static final DataComponentType<WeaponSkin> SKIN = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, id("skin"),
            DataComponentType.<WeaponSkin>builder()
                    .persistent(WeaponSkin.CODEC)
                    .networkSynchronized(WeaponSkin.STREAM_CODEC)
                    .build());

    public static final DataComponentType<WeaponStats> STATS = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, id("stats"),
            DataComponentType.<WeaponStats>builder()
                    .persistent(WeaponStats.CODEC)
                    .networkSynchronized(WeaponStats.STREAM_CODEC)
                    .build());

    private static final ResourceKey<Item> CUSTOM_KEY =
            ResourceKey.create(Registries.ITEM, id("custom_weapon"));
    public static final Item CUSTOM_WEAPON = Registry.register(BuiltInRegistries.ITEM, CUSTOM_KEY,
            new Item(new Item.Properties().stacksTo(1).setId(CUSTOM_KEY)));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(Payloads.Create.TYPE, Payloads.Create.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payloads.Result.TYPE, Payloads.Result.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Create.TYPE, (payload, context) -> {
            String result = handle(context.player(), payload);
            ServerPlayNetworking.send(context.player(), new Payloads.Result(result));
        });
    }

    /** Всё, что пришло от клиента, проверяется здесь. */
    private static String handle(ServerPlayer player, Payloads.Create data) {
        WeaponBase[] bases = WeaponBase.values();
        if (!player.isAlive() || player.isSpectator()) return "Сейчас это недоступно";
        if (data.base() < 0 || data.base() >= bases.length) return "Неизвестная основа";
        if (!WeaponSkin.isValidLength(data.pixels().length)) return "Неверный размер холста";
        WeaponSkin skin = new WeaponSkin(data.pixels());
        String name = data.name().strip();

        if (data.toHand()) {
            ItemStack held = player.getMainHandItem();
            if (!isWeapon(held)) return "Возьмите оружие в основную руку";
            decorate(held, skin, name);
            return "Скин применён";
        }

        // выдача предметов только в творческом режиме, иначе это чит
        if (!player.hasInfiniteMaterials()) return "Выдача доступна только в творческом режиме";

        WeaponBase base = bases[data.base()];
        ItemStack stack = new ItemStack(switch (base) {
            case SWORD -> Items.IRON_SWORD;
            case AXE -> Items.IRON_AXE;
            case CROSSBOW -> Items.CROSSBOW;
            case CUSTOM -> CUSTOM_WEAPON;
        });
        decorate(stack, skin, name);
        if (base == WeaponBase.CUSTOM) {
            applyStats(stack, new WeaponStats(
                    clamp(data.damage(), 1, 20), clamp(data.speed(), 0.5f, 4)));
        }
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        return "Оружие выдано";
    }

    private static boolean isWeapon(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)
                || stack.is(Items.CROSSBOW) || stack.is(Items.BOW) || stack.is(Items.TRIDENT)
                || stack.is(Items.MACE) || stack.is(CUSTOM_WEAPON));
    }

    public static void decorate(ItemStack stack, WeaponSkin skin, String name) {
        stack.set(SKIN, skin);
        stack.set(DataComponents.ITEM_MODEL, id("skinned"));
        if (!name.isEmpty()) stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
    }

    private static float clamp(float value, float min, float max) {
        return Float.isFinite(value) ? Math.max(min, Math.min(max, value)) : min;
    }

    private static void applyStats(ItemStack stack, WeaponStats stats) {
        stack.set(STATS, stats);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                        stats.damage() - 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                        stats.speed() - 4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build());
    }
}
