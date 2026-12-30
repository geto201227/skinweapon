package dev.skinweapon;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Payloads {
    private Payloads() {}

    /** Клиент -> сервер: создать оружие или нанести скин на предмет в руке. */
    public record Create(String name, int base, float damage, float speed, byte[] pixels, boolean toHand)
            implements CustomPacketPayload {
        public static final Type<Create> TYPE = new Type<>(SkinWeaponMod.id("create"));
        public static final StreamCodec<ByteBuf, Create> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(48), Create::name,
                ByteBufCodecs.VAR_INT, Create::base,
                ByteBufCodecs.FLOAT, Create::damage,
                ByteBufCodecs.FLOAT, Create::speed,
                ByteBufCodecs.byteArray(WeaponSkin.MAX_BYTES), Create::pixels,
                ByteBufCodecs.BOOL, Create::toHand,
                Create::new);

        @Override public Type<Create> type() { return TYPE; }
    }

    /** Сервер -> клиент: результат операции. */
    public record Result(String message) implements CustomPacketPayload {
        public static final Type<Result> TYPE = new Type<>(SkinWeaponMod.id("result"));
        public static final StreamCodec<ByteBuf, Result> CODEC =
                ByteBufCodecs.stringUtf8(128).map(Result::new, Result::message);

        @Override public Type<Result> type() { return TYPE; }
    }
}
