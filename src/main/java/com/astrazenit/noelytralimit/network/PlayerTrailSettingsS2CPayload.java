package com.astrazenit.noelytralimit.network;

import com.astrazenit.noelytralimit.NoElytraLimit;
import com.astrazenit.noelytralimit.TrailColorSelection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * El servidor difunde a todos la configuración de color y estilo de estela de un jugador.
 */
public record PlayerTrailSettingsS2CPayload(UUID playerUuid, int color, byte style, byte colorMode, int[] gradientColors) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PlayerTrailSettingsS2CPayload> ID =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(NoElytraLimit.MOD_ID, "trail_settings_s2c"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerTrailSettingsS2CPayload> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeUUID(value.playerUuid);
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
                UUID uuid = buf.readUUID();
                int color = buf.readInt();
                byte style = buf.readByte();
                byte colorMode = buf.readByte();
                int length = Math.min(buf.readVarInt(), TrailColorSelection.MAX_GRADIENT_COLORS);
                int[] colors = new int[Math.max(0, length)];
                for (int i = 0; i < colors.length; i++) {
                    colors[i] = buf.readInt();
                }
                return new PlayerTrailSettingsS2CPayload(uuid, color, style, colorMode,
                        TrailColorSelection.normalizeGradientColors(colors));
            }
    );

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
