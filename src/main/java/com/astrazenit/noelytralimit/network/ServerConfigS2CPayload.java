package com.astrazenit.noelytralimit.network;

import com.astrazenit.noelytralimit.NoElytraLimit;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Configuración autoritativa del servidor enviada a los clientes al entrar.
 */
public record ServerConfigS2CPayload(
        double maxSpeed,
        double rocketMultiplier,
        double trailDuration,
        boolean trailsEnabled,
        boolean sonicBoomEnabled,
        boolean dopplerEnabled,
        boolean speedAudioEnabled
) implements CustomPayload {
    public static final CustomPayload.Id<ServerConfigS2CPayload> ID =
            new CustomPayload.Id<>(Identifier.of(NoElytraLimit.MOD_ID, "server_config"));

    public static final PacketCodec<RegistryByteBuf, ServerConfigS2CPayload> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeDouble(value.maxSpeed);
                buf.writeDouble(value.rocketMultiplier);
                buf.writeDouble(value.trailDuration);
                buf.writeBoolean(value.trailsEnabled);
                buf.writeBoolean(value.sonicBoomEnabled);
                buf.writeBoolean(value.dopplerEnabled);
                buf.writeBoolean(value.speedAudioEnabled);
            },
            buf -> new ServerConfigS2CPayload(
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean()
            )
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
