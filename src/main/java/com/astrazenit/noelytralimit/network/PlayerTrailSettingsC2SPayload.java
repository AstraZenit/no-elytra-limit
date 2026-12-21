package com.astrazenit.noelytralimit.network;

import com.astrazenit.noelytralimit.NoElytraLimit;
import com.astrazenit.noelytralimit.TrailColorSelection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * El cliente envía su configuración de color (modo, color fijo, degradado) y estilo de estela
 * al servidor para que los demás jugadores lo vean.
 */
public record PlayerTrailSettingsC2SPayload(int color, byte style, byte colorMode, int[] gradientColors) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PlayerTrailSettingsC2SPayload> ID =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(NoElytraLimit.MOD_ID, "trail_settings_c2s"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerTrailSettingsC2SPayload> CODEC = StreamCodec.of(
            (buf, value) -> {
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
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
