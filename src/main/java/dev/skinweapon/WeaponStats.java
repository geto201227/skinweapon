package dev.skinweapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record WeaponStats(float damage, float speed) {
    public static final Codec<WeaponStats> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("damage").forGetter(WeaponStats::damage),
            Codec.FLOAT.fieldOf("speed").forGetter(WeaponStats::speed)
    ).apply(i, WeaponStats::new));

    public static final StreamCodec<ByteBuf, WeaponStats> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, WeaponStats::damage,
            ByteBufCodecs.FLOAT, WeaponStats::speed,
            WeaponStats::new);
}
