package com.astrazenit.noelytralimit;

import com.astrazenit.noelytralimit.network.SupersonicEventPayload;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameRules;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NoElytraLimit implements ModInitializer {
	public static final String MOD_ID = "no-elytra-limit";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final double GROWTH_RATE = 1.04;

	public static final SoundEvent SONIC_BOOM_SOUND = Registry.register(
			Registries.SOUND_EVENT,
			Identifier.of(MOD_ID, "sonic_boom"),
			SoundEvent.of(Identifier.of(MOD_ID, "sonic_boom"))
	);
	public static final SoundEvent FLYBY_SOUND = Registry.register(
			Registries.SOUND_EVENT,
			Identifier.of(MOD_ID, "flyby"),
			SoundEvent.of(Identifier.of(MOD_ID, "flyby"))
	);
	public static final SoundEvent SPEED_WIND_SOUND = Registry.register(
			Registries.SOUND_EVENT,
			Identifier.of(MOD_ID, "speed_wind"),
			SoundEvent.of(Identifier.of(MOD_ID, "speed_wind"))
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

		PayloadTypeRegistry.playS2C().register(SupersonicEventPayload.ID, SupersonicEventPayload.CODEC);
		PlayerTrailSettingsManager.register();
		ServerConfigManager.register();

		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			server = s;
			applyGameRule();
		});

		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			server = null;
			BoostState.clearAll();
			SpeedometerManager.clear();
			SupersonicManager.clear();
			PlayerTrailSettingsManager.clear();
			ServerConfigManager.clear();
		});

		ServerTickEvents.START_SERVER_TICK.register(s -> {
			for (ServerPlayerEntity player : s.getPlayerManager().getPlayerList()) {
				GlassBreakerManager.tick(player);
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(s -> {
			SupersonicManager.tick(s);
			for (ServerPlayerEntity player : s.getPlayerManager().getPlayerList()) {
				if (ENABLED) {
					BoostState.tickPlayer(player);
				}
				SpeedometerManager.tick(player);
			}
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(
					CommandManager.literal("elytralimit")
							.then(CommandManager.literal("on").executes(ctx -> {
								ENABLED = true;
								BoostState.clearAll();
								applyGameRule();
								ctx.getSource().sendFeedback(
										() -> Text.literal("NoElytraLimit: ENABLED"), true);
								return 1;
							}))
							.then(CommandManager.literal("off").executes(ctx -> {
								ENABLED = false;
								BoostState.clearAll();
								applyGameRule();
								ctx.getSource().sendFeedback(
										() -> Text.literal("NoElytraLimit: DISABLED"), true);
								return 1;
							}))
							.then(CommandManager.literal("speedo").executes(ctx -> {
								SpeedometerManager.ENABLED = !SpeedometerManager.ENABLED;
								ctx.getSource().sendFeedback(
										() -> Text.literal("Built-in Speedometer: " + (SpeedometerManager.ENABLED ? "§aON" : "§cOFF")), false);
								return 1;
							}))
							.then(CommandManager.literal("status").executes(ctx -> {
								String msg = "NoElytraLimit: " + (ENABLED ? "ON" : "OFF")
										+ " | MAX_SPEED=" + MAX_SPEED
										+ " | Multiplier=" + ROCKET_MULTIPLIER
										+ " | Speedo=" + (SpeedometerManager.ENABLED ? "ON" : "OFF");
								ctx.getSource().sendFeedback(() -> Text.literal(msg), false);
								return 1;
							}))
							.then(CommandManager.literal("speed")
									.then(CommandManager.argument("value", DoubleArgumentType.doubleArg(0.0))
											.executes(ctx -> {
												if (ServerConfigManager.isJsonManaged()) {
													ctx.getSource().sendError(Text.literal(
															"MAX_SPEED está gestionado por no-elytra-limit-server.json (valor: " + MAX_SPEED + " bps)"));
													return 0;
												}
												MAX_SPEED = DoubleArgumentType.getDouble(ctx, "value");
												ctx.getSource().sendFeedback(
														() -> Text.literal("MAX_SPEED = " + MAX_SPEED + " bps"), true);
												return 1;
											})))
							.then(CommandManager.literal("multiplier")
									.then(CommandManager.argument("value", DoubleArgumentType.doubleArg(1.1))
											.executes(ctx -> {
												if (ServerConfigManager.isJsonManaged()) {
													ctx.getSource().sendError(Text.literal(
															"ROCKET_MULTIPLIER está gestionado por no-elytra-limit-server.json (valor: " + ROCKET_MULTIPLIER + "x)"));
													return 0;
												}
												ROCKET_MULTIPLIER = DoubleArgumentType.getDouble(ctx, "value");
												ctx.getSource().sendFeedback(
														() -> Text.literal("ROCKET_MULTIPLIER = " + ROCKET_MULTIPLIER + "x"), true);
												return 1;
											})))
			);
		});
	}

	public static void applyGameRule() {
		if (server == null) return;
		// If the mod is ENABLED, disable the vanilla anti-cheat movement check.
		boolean disableCheck = ENABLED;
		server.getGameRules().get(GameRules.DISABLE_ELYTRA_MOVEMENT_CHECK).set(disableCheck, server);
	}
}