package com.astrazenit.noelytralimit;

import com.astrazenit.noelytralimit.network.PlayerTrailSettingsC2SPayload;
import com.astrazenit.noelytralimit.network.PlayerTrailSettingsS2CPayload;
import com.astrazenit.noelytralimit.network.ServerConfigS2CPayload;
import com.astrazenit.noelytralimit.network.SupersonicEventPayload;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.GameRules;
import com.astrazenit.noelytralimit.client.ServerConfigClient;
import com.astrazenit.noelytralimit.client.SupersonicClientManager;
import com.astrazenit.noelytralimit.client.TrailSettingsClient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(NoElytraLimit.MODID)
public class NoElytraLimit {
    /** Namespace de recursos (Identifier, assets/no-elytra-limit, ids de sonido). */
    public static final String MOD_ID = "no-elytra-limit";
    /** Mod id válido para NeoForge (no admite guiones). */
    public static final String MODID = "no_elytra_limit";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final double GROWTH_RATE = 1.04;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> SONIC_BOOM_SOUND = SOUND_EVENTS.register(
            "sonic_boom",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MOD_ID, "sonic_boom"))
    );
    public static final DeferredHolder<SoundEvent, SoundEvent> FLYBY_SOUND = SOUND_EVENTS.register(
            "flyby",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MOD_ID, "flyby"))
    );
    public static final DeferredHolder<SoundEvent, SoundEvent> SPEED_WIND_SOUND = SOUND_EVENTS.register(
            "speed_wind",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MOD_ID, "speed_wind"))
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

    public NoElytraLimit(IEventBus modBus) {
        TrailConfig.load();

        SOUND_EVENTS.register(modBus);
        modBus.addListener(NoElytraLimit::registerPayloads);

        PlayerTrailSettingsManager.register();
        ServerConfigManager.register();

        NeoForge.EVENT_BUS.addListener(NoElytraLimit::onServerStarted);
        NeoForge.EVENT_BUS.addListener(NoElytraLimit::onServerStopped);
        NeoForge.EVENT_BUS.addListener(NoElytraLimit::onServerTickPre);
        NeoForge.EVENT_BUS.addListener(NoElytraLimit::onServerTickPost);
        NeoForge.EVENT_BUS.addListener(NoElytraLimit::onRegisterCommands);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        // Canal opcional: los clientes sin el mod no son desconectados y solo se envia si hasChannel() es true.
        PayloadRegistrar registrar = event.registrar("1").optional();
        // En 1.21.1 no existe RegisterClientPayloadHandlersEvent: los handlers S2C se
        // pasan al registrar. Solo se ejecutan en el cliente (clase @Mod dist=CLIENT).
        registrar.playToClient(SupersonicEventPayload.ID, SupersonicEventPayload.CODEC,
                (payload, context) -> SupersonicClientManager.handlePayload(payload));
        registrar.playToClient(PlayerTrailSettingsS2CPayload.ID, PlayerTrailSettingsS2CPayload.CODEC,
                (payload, context) -> TrailSettingsClient.handleS2C(payload));
        registrar.playToClient(ServerConfigS2CPayload.ID, ServerConfigS2CPayload.CODEC,
                (payload, context) -> ServerConfigClient.handleS2C(payload));
        registrar.playToServer(PlayerTrailSettingsC2SPayload.ID, PlayerTrailSettingsC2SPayload.CODEC,
                PlayerTrailSettingsManager::handleTrailSettingsC2S);
    }

    private static void onServerStarted(ServerStartedEvent event) {
        server = event.getServer();
        applyGameRule();
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        server = null;
        BoostState.clearAll();
        SpeedometerManager.clear();
        SupersonicManager.clear();
        PlayerTrailSettingsManager.clear();
        ServerConfigManager.clear();
    }

    private static void onServerTickPre(ServerTickEvent.Pre event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            GlassBreakerManager.tick(player);
        }
    }

    private static void onServerTickPost(ServerTickEvent.Post event) {
        MinecraftServer minecraftServer = event.getServer();
        SupersonicManager.tick(minecraftServer);
        for (ServerPlayer player : minecraftServer.getPlayerList().getPlayers()) {
            if (ENABLED) {
                BoostState.tickPlayer(player);
            }
            SpeedometerManager.tick(player); // Update the speedometer every tick
        }
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        // Command registration /elytralimit
        event.getDispatcher().register(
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
        );
    }

    public static void applyGameRule() {
        if (server == null) return;
        // En 1.21.1 la regla es "disableElytraMovementCheck": true = desactiva el check.
        // Con el mod activo (ENABLED=true) queremos desactivar el check anticheat.
        server.getGameRules().getRule(GameRules.RULE_DISABLE_ELYTRA_MOVEMENT_CHECK).set(ENABLED, server);
    }
}
