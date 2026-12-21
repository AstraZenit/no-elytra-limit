package com.astrazenit.noelytralimit;

import com.astrazenit.noelytralimit.network.ServerConfigS2CPayload;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configuración autoritativa del servidor en config/no-elytra-limit-server.json.
 * Si el archivo no existe se crea con los valores por defecto.
 * Si existe pero la estructura/tipos/valores no son válidos, se reemplaza por los defaults.
 * Si es válido (aunque esté editado) no se modifica.
 */
public final class ServerConfigManager {
    public record ServerConfig(
            double maxSpeed,
            double rocketMultiplier,
            double trailDuration,
            boolean trailsEnabled,
            boolean sonicBoomEnabled,
            boolean dopplerEnabled,
            boolean speedAudioEnabled
    ) {
    }

    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("no-elytra-limit-server.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static ServerConfig current = defaults();
    private static boolean loaded = false;
    private static boolean usingJson = false;

    private ServerConfigManager() {
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ServerConfigS2CPayload.ID, ServerConfigS2CPayload.CODEC);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (server.isDedicated()) {
                // Servidor dedicado: el JSON es la fuente autoritativa.
                load();
                applyToServer();
                usingJson = true;
            } else {
                // Singleplayer / LAN (servidor integrado): la config local del host manda.
                usingJson = false;
                loaded = true;
                current = readCurrentConfig();
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> clear());

        ServerTickEvents.END_SERVER_TICK.register(ServerConfigManager::tick);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (loaded) {
                sendToPlayer(handler.player);
            }
        });
    }

    private static ServerConfig readCurrentConfig() {
        return new ServerConfig(
                NoElytraLimit.MAX_SPEED,
                NoElytraLimit.ROCKET_MULTIPLIER,
                NoElytraLimit.TRAIL_DURATION,
                NoElytraLimit.TRAILS_ENABLED,
                NoElytraLimit.SONIC_BOOM_ENABLED,
                NoElytraLimit.DOPPLER_ENABLED,
                NoElytraLimit.SPEED_AUDIO_ENABLED
        );
    }

    private static void tick(MinecraftServer server) {
        if (!loaded || usingJson) {
            return;
        }
        // Host de singleplayer/LAN: si cambia su configuración local, difundirla a los clientes.
        ServerConfig next = readCurrentConfig();
        if (!next.equals(current)) {
            current = next;
            broadcastToAll(server);
        }
    }

    private static void broadcastToAll(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            sendToPlayer(player);
        }
    }

    public static ServerConfig defaults() {
        return new ServerConfig(300.0, 1.5, TrailConfig.DEFAULT_TRAIL_DURATION, true, true, true, true);
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            current = defaults();
            writeDefaultFile();
            loaded = true;
            return;
        }

        JsonElement parsed;
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
            parsed = JsonParser.parseReader(reader);
        } catch (Exception e) {
            NoElytraLimit.LOGGER.warn("Configuración de servidor inválida (no se pudo leer el JSON): {}. Se restauran valores por defecto.", e.getMessage());
            current = defaults();
            writeDefaultFile();
            loaded = true;
            return;
        }

        ServerConfig validated = validate(parsed);
        if (validated == null) {
            NoElytraLimit.LOGGER.warn("Configuración de servidor inválida en {}. Se restauran valores y estructura por defecto.", CONFIG_PATH);
            current = defaults();
            writeDefaultFile();
        } else {
            current = validated;
        }
        loaded = true;
    }

    private static ServerConfig validate(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return null;
        }
        JsonObject obj = element.getAsJsonObject();

        Double maxSpeed = readDouble(obj, "maxSpeed");
        Double rocketMultiplier = readDouble(obj, "rocketMultiplier");
        Double trailDuration = readDouble(obj, "trailDuration");
        Boolean trailsEnabledRaw = obj.has("trailsEnabled") ? readBoolean(obj, "trailsEnabled") : Boolean.TRUE;
        Boolean sonicBoomEnabled = readBoolean(obj, "sonicBoomEnabled");
        Boolean dopplerEnabled = readBoolean(obj, "dopplerEnabled");
        Boolean speedAudioEnabled = readBoolean(obj, "speedAudioEnabled");

        if (maxSpeed == null || rocketMultiplier == null || trailDuration == null
                || trailsEnabledRaw == null || sonicBoomEnabled == null || dopplerEnabled == null || speedAudioEnabled == null) {
            return null;
        }

        if (!Double.isFinite(maxSpeed) || maxSpeed < 0.0) {
            return null;
        }
        if (!Double.isFinite(rocketMultiplier) || rocketMultiplier < 1.1) {
            return null;
        }
        if (!Double.isFinite(trailDuration) || (trailDuration < 0.0 && trailDuration != -1.0)
                || (trailDuration >= 0.0 && trailDuration < 0.1)) {
            return null;
        }

        return new ServerConfig(maxSpeed, rocketMultiplier, trailDuration,
                trailsEnabledRaw, sonicBoomEnabled, dopplerEnabled, speedAudioEnabled);
    }

    private static Double readDouble(JsonObject obj, String key) {
        JsonElement element = obj.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return null;
        }
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (!primitive.isNumber()) {
            return null;
        }
        try {
            return primitive.getAsDouble();
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Boolean readBoolean(JsonObject obj, String key) {
        JsonElement element = obj.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return null;
        }
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (!primitive.isBoolean()) {
            return null;
        }
        return primitive.getAsBoolean();
    }

    private static void writeDefaultFile() {
        JsonObject obj = new JsonObject();
        ServerConfig d = defaults();
        obj.addProperty("maxSpeed", d.maxSpeed());
        obj.addProperty("rocketMultiplier", d.rocketMultiplier());
        obj.addProperty("trailDuration", d.trailDuration());
        obj.addProperty("trailsEnabled", d.trailsEnabled());
        obj.addProperty("sonicBoomEnabled", d.sonicBoomEnabled());
        obj.addProperty("dopplerEnabled", d.dopplerEnabled());
        obj.addProperty("speedAudioEnabled", d.speedAudioEnabled());

        try {
            Path parent = CONFIG_PATH.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
                GSON.toJson(obj, writer);
            }
        } catch (IOException e) {
            NoElytraLimit.LOGGER.warn("No se pudo escribir la configuración de servidor por defecto: {}", e.getMessage());
        }
    }

    private static void applyToServer() {
        NoElytraLimit.MAX_SPEED = current.maxSpeed();
        NoElytraLimit.ROCKET_MULTIPLIER = current.rocketMultiplier();
        NoElytraLimit.TRAIL_DURATION = current.trailDuration();
        NoElytraLimit.TRAILS_ENABLED = current.trailsEnabled();
        NoElytraLimit.SONIC_BOOM_ENABLED = current.sonicBoomEnabled();
        NoElytraLimit.DOPPLER_ENABLED = current.dopplerEnabled();
        NoElytraLimit.SPEED_AUDIO_ENABLED = current.speedAudioEnabled();
    }

    public static void sendToPlayer(ServerPlayerEntity player) {
        if (player == null || !loaded || !ServerPlayNetworking.canSend(player, ServerConfigS2CPayload.ID)) {
            return;
        }
        ServerPlayNetworking.send(player, new ServerConfigS2CPayload(
                current.maxSpeed(),
                current.rocketMultiplier(),
                current.trailDuration(),
                current.trailsEnabled(),
                current.sonicBoomEnabled(),
                current.dopplerEnabled(),
                current.speedAudioEnabled()
        ));
    }

    public static boolean isLoaded() {
        return loaded;
    }

    /**
     * true solo cuando el servidor es dedicado y la configuración viene del JSON.
     * En singleplayer/LAN el host usa su configuración local y no queda bloqueado.
     */
    public static boolean isJsonManaged() {
        return loaded && usingJson;
    }

    public static ServerConfig getCurrent() {
        return current;
    }

    public static void clear() {
        loaded = false;
        usingJson = false;
        current = defaults();
    }
}
