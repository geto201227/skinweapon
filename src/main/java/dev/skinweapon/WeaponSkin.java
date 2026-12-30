package dev.skinweapon;

import java.nio.ByteBuffer;
import java.util.Arrays;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Неизменяемый скин: ARGB по 4 байта на пиксель, холст 16x16 или 32x32. */
public final class WeaponSkin {
    public static final int MAX_BYTES = 32 * 32 * 4;

    private final byte[] data;
    private final int hash;

    public WeaponSkin(byte[] bytes) {
        if (!isValidLength(bytes.length)) throw new IllegalArgumentException("Bad skin size: " + bytes.length);
        this.data = bytes.clone();
        // только полностью прозрачные или полностью непрозрачные пиксели
        for (int i = 0; i < data.length; i += 4) data[i] = (byte) ((data[i] & 0xFF) < 128 ? 0 : 255);
        this.hash = Arrays.hashCode(data);
    }

    public static boolean isValidLength(int length) {
        return length == 16 * 16 * 4 || length == MAX_BYTES;
    }

    public static WeaponSkin of(int[] argb) {
        ByteBuffer buf = ByteBuffer.allocate(argb.length * 4);
        for (int color : argb) buf.putInt(color);
        return new WeaponSkin(buf.array());
    }

    public int size() { return data.length == MAX_BYTES ? 32 : 16; }

    public int pixel(int x, int y) { return ByteBuffer.wrap(data).getInt((y * size() + x) * 4); }

    public byte[] bytes() { return data.clone(); }

    public static final Codec<WeaponSkin> CODEC = Codec.BYTE_BUFFER.comapFlatMap(buffer -> {
        byte[] bytes = new byte[buffer.remaining()];
        buffer.duplicate().get(bytes);
        return isValidLength(bytes.length)
                ? DataResult.success(new WeaponSkin(bytes))
                : DataResult.error(() -> "Bad skin size: " + bytes.length);
    }, skin -> ByteBuffer.wrap(skin.bytes()));

    public static final StreamCodec<ByteBuf, WeaponSkin> STREAM_CODEC =
            ByteBufCodecs.byteArray(MAX_BYTES).map(WeaponSkin::new, WeaponSkin::bytes);

    @Override public boolean equals(Object o) {
        return this == o || o instanceof WeaponSkin s && Arrays.equals(data, s.data);
    }

    @Override public int hashCode() { return hash; }
}
