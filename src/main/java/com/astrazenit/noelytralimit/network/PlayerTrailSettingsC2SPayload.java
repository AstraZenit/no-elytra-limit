package com.astrazenit.noelytralimit.network;

import com.astrazenit.noelytralimit.NoElytraLimit;
import com.astrazenit.noelytralimit.TrailColorSelection;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * El cliente envía su configuración de color (modo, color fijo, degradado) y estilo de estela
 * al servidor para que los demás jugadores lo vean.
 */
public record PlayerTrailSettingsC2SPayload(int color, byte style, byte colorMode, int[] gradientColors) implements CustomPayload {
    public static final CustomPayload.Id<PlayerTrailSettingsC2SPayload> ID =
            new CustomPayload.Id<>(Identifier.of(NoElytraLimit.MOD_ID, "trail_settings_c2s"));

    public static final PacketCodec<RegistryByteBuf, PlayerTrailSettingsC2SPayload> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeInt(value.color);
                buf.writeByte(value.style);
                buf.writeByte(value.colorMode);
                int[] colors = TrailColorSelection.normalizeGradientColors(value.gradientColors);
                buf.writeVarInt(colors.length);
                for (int c : colors) {
                    buf.writeInt(c);
                }
            },
            buf -> {
                int color = buf.readInt();
                byte style = buf.readByte();
                byte colorMode = buf.readByte();
                int length = Math.min(buf.readVarInt(), TrailColorSelection.MAX_GRADIENT_COLORS);
                int[] colors = new int[Math.max(0, length)];
                for (int i = 0; i < colors.length; i++) {
                    colors[i] = buf.readInt();
                }
                return new PlayerTrailSettingsC2SPayload(color, style, colorMode,
                        TrailColorSelection.normalizeGradientColors(colors));
            }
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
