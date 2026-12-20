package com.astrazenit.noelytralimit.network;

import com.astrazenit.noelytralimit.NoElytraLimit;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Evento S2C de sonic boom / flyby supersónico.
 * Incluye posición de emisión, velocidad de la fuente, retardo y pitch Doppler ya calculados por el servidor.
 */
public record SupersonicEventPayload(
        byte type,
        double x, double y, double z,
        double vx, double vy, double vz,
        float delaySeconds,
        float pitch,
        float volume
) implements CustomPayload {
    public static final byte TYPE_SONIC_BOOM = 0;
    public static final byte TYPE_FLYBY = 1;

    public static final CustomPayload.Id<SupersonicEventPayload> ID =
            new CustomPayload.Id<>(Identifier.of(NoElytraLimit.MOD_ID, "supersonic_event"));

    public static final PacketCodec<RegistryByteBuf, SupersonicEventPayload> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeByte(value.type);
                buf.writeDouble(value.x);
                buf.writeDouble(value.y);
                buf.writeDouble(value.z);
                buf.writeDouble(value.vx);
                buf.writeDouble(value.vy);
                buf.writeDouble(value.vz);
                buf.writeFloat(value.delaySeconds);
                buf.writeFloat(value.pitch);
                buf.writeFloat(value.volume);
            },
            buf -> new SupersonicEventPayload(
                    buf.readByte(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat()
            )
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
