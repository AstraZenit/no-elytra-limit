package com.astrazenit.noelytralimit;

import com.astrazenit.noelytralimit.network.SupersonicEventPayload;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.gamerules.GameRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NoElytraLimit implements ModInitializer {
    public static final String MOD_ID = "no-elytra-limit";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final double GROWTH_RATE = 1.04;

    public static final SoundEvent SONIC_BOOM_SOUND = Registry.register(
            BuiltInRegistries.SOUND_EVENT,
            Identifier.fromNamespaceAndPath(MOD_ID, "sonic_boom"),
            SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(MOD_ID, "sonic_boom"))
    );
    public static final SoundEvent FLYBY_SOUND = Registry.register(
            BuiltInRegistries.SOUND_EVENT,
            Identifier.fromNamespaceAndPath(MOD_ID, "flyby"),
            SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(MOD_ID, "flyby"))
    );
    public static final SoundEvent SPEED_WIND_SOUND = Registry.register(
            BuiltInRegistries.SOUND_EVENT,
            Identifier.fromNamespaceAndPath(MOD_ID, "speed_wind"),
            SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(MOD_ID, "speed_wind"))
    );

    public static boolean ENABLED = true;
    public static double MAX_SPEED = 300.0;
    public static double ROCKET_MULTIPLIER = 1.5;

    public static int TRAIL_COLOR = 0x00FFFF;
    public static double TRAIL_DURATION = TrailConfig.DEFAULT_TRAIL_DURATION;
    public static double OTHERS_TRAIL_DURATION = TrailConfig.DEFAULT_OTHERS_TRAIL_DURATION;
    public static boolean TRAILS_ENABLED = true;
    public static TrailStyle TRAIL_STYLE = TrailStyle.SOLID;
    public static TrailColorMode TRAIL_COLOR_MODE = TrailColorMode.FIXED;
    public static int[] TRAIL_GRADIENT_COLORS = TrailColorSelection.defaultGradientColors();

    public static boolean SONIC_BOOM_ENABLED = true;
    public static double SONIC_SPEED = TrailConfig.DEFAULT_SONIC_SPEED;
    public static double SONIC_BOOM_COOLDOWN = TrailConfig.DEFAULT_SONIC_BOOM_COOLDOWN;
    public static double SONIC_BOOM_RADIUS = TrailConfig.DEFAULT_SONIC_BOOM_RADIUS;
    public static boolean SPEED_AUDIO_ENABLED = true;
    public static double SPEED_AUDIO_VOLUME = TrailConfig.DEFAULT_SPEED_AUDIO_VOLUME;
    public static double SOUND_SPEED_MPS = TrailConfig.DEFAULT_SOUND_SPEED;
    public static boolean DOPPLER_ENABLED = true;
    public static double FLYBY_RADIUS = TrailConfig.DEFAULT_FLYBY_RADIUS;

    private static MinecraftServer server;

    @Override
    public void onInitialize() {
        TrailConfig.load();

        PayloadTypeRegistry.clientboundPlay().register(SupersonicEventPayload.ID, SupersonicEventPayload.CODEC);
        PlayerTrailSettingsManager.register();
        ServerConfigManager.register();

        ServerLifecycleEvents.SERVER_STARTED.register(minecraftServer -> {
            server = minecraftServer;
            applyGameRule();
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(minecraftServer -> {
            server = null;
            BoostState.clearAll();
            SpeedometerManager.clear();
            SupersonicManager.clear();
            PlayerTrailSettingsManager.clear();
            ServerConfigManager.clear();
        });

        ServerTickEvents.START_SERVER_TICK.register(minecraftServer -> {
            for (ServerPlayer player : minecraftServer.getPlayerList().getPlayers()) {
                GlassBreakerManager.tick(player);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(minecraftServer -> {
            SupersonicManager.tick(minecraftServer);
            for (ServerPlayer player : minecraftServer.getPlayerList().getPlayers()) {
                if (ENABLED) {
                    BoostState.tickPlayer(player);
                }
                SpeedometerManager.tick(player); // Update the speedometer every tick
            }
        });

        // Command registration /elytralimit
        // Convertimos la lambda a expression-lambda y marcamos los parámetros no usados con prefijo _
        CommandRegistrationCallback.EVENT.register((dispatcher, _registryAccess, _environment) ->
                dispatcher.register(
                        Commands.literal("elytralimit")
                                .then(Commands.literal("on").executes(ctx -> {
                                    ENABLED = true;
                                    BoostState.clearAll();
                                    applyGameRule();
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("NoElytraLimit: ENABLED"), true);
                                    return 1;
                                }))
                                .then(Commands.literal("off").executes(ctx -> {
                                    ENABLED = false;
                                    BoostState.clearAll();
                                    applyGameRule();
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("NoElytraLimit: DISABLED"), true);
                                    return 1;
                                }))
                                .then(Commands.literal("speedo").executes(ctx -> {
                                    SpeedometerManager.ENABLED = !SpeedometerManager.ENABLED;
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("Built-in Speedometer: " + (SpeedometerManager.ENABLED ? "§aON" : "§cOFF")), false);
                                    return 1;
                                }))
                                .then(Commands.literal("status").executes(ctx -> {
                                    String msg = "NoElytraLimit: " + (ENABLED ? "ON" : "OFF")
                                            + " | MAX_SPEED=" + MAX_SPEED
                                            + " | Multiplier=" + ROCKET_MULTIPLIER
                                            + " | Speedo=" + (SpeedometerManager.ENABLED ? "ON" : "OFF");
                                    ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                                    return 1;
                                }))
                                .then(Commands.literal("speed")
                                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.0))
                                                .executes(ctx -> {
                                                    if (ServerConfigManager.isJsonManaged()) {
                                                        ctx.getSource().sendFailure(Component.literal(
                                                                "MAX_SPEED está gestionado por no-elytra-limit-server.json (valor: " + MAX_SPEED + " bps)"));
                                                        return 0;
                                                    }
                                                    MAX_SPEED = DoubleArgumentType.getDouble(ctx, "value");
                                                    ctx.getSource().sendSuccess(
                                                            () -> Component.literal("MAX_SPEED = " + MAX_SPEED + " bps"), true);
                                                    return 1;
                                                })))
                                .then(Commands.literal("multiplier")
                                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(1.1))
                                                .executes(ctx -> {
                                                    if (ServerConfigManager.isJsonManaged()) {
                                                        ctx.getSource().sendFailure(Component.literal(
                                                                "ROCKET_MULTIPLIER está gestionado por no-elytra-limit-server.json (valor: " + ROCKET_MULTIPLIER + "x)"));
                                                        return 0;
                                                    }
                                                    ROCKET_MULTIPLIER = DoubleArgumentType.getDouble(ctx, "value");
                                                    ctx.getSource().sendSuccess(
                                                            () -> Component.literal("ROCKET_MULTIPLIER = " + ROCKET_MULTIPLIER + "x"), true);
                                                    return 1;
                                                })))
                )
        );
    }

    public static void applyGameRule() {
        if (server == null) return;
        boolean antiCheat = !ENABLED;
        server.getGameRules().set(GameRules.ELYTRA_MOVEMENT_CHECK, antiCheat, server);
    }
}
