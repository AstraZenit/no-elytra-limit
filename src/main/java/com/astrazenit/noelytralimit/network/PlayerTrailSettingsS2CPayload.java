package com.astrazenit.noelytralimit.network;

import com.astrazenit.noelytralimit.NoElytraLimit;
import com.astrazenit.noelytralimit.TrailColorSelection;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.UUID;

/**
 * El servidor difunde a todos la configuración de color y estilo de estela de un jugador.
 */
public record PlayerTrailSettingsS2CPayload(UUID playerUuid, int color, byte style, byte colorMode, int[] gradientColors) implements CustomPayload {
    public static final CustomPayload.Id<PlayerTrailSettingsS2CPayload> ID =
            new CustomPayload.Id<>(Identifier.of(NoElytraLimit.MOD_ID, "trail_settings_s2c"));

    public static final PacketCodec<RegistryByteBuf, PlayerTrailSettingsS2CPayload> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeUuid(value.playerUuid);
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
                UUID uuid = buf.readUuid();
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
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
