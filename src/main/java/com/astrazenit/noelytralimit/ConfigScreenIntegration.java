package com.astrazenit.noelytralimit;

import com.astrazenit.noelytralimit.client.ServerConfigClient;
import com.astrazenit.noelytralimit.client.gui.TrailColorEntry;
import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Pantalla de configuración (Cloth Config) expuesta mediante el punto de extensión
 * {@link IConfigScreenFactory} de NeoForge (sustituye al ModMenuApi de Fabric).
 */
public class ConfigScreenIntegration implements IConfigScreenFactory {
    private static Component optionLabel(String key, boolean serverLocked) {
        Component base = Component.translatable(key);
        if (!serverLocked) {
            return base;
        }
        return Component.translatable("no-elytra-limit.option.server_suffix", base);
    }

    private static Component tooltip(String key, boolean serverLocked) {
        if (serverLocked) {
            return Component.translatable("no-elytra-limit.tooltip.server_managed");
        }
        return Component.translatable(key);
    }

    @Override
    public Screen createScreen(ModContainer container, Screen parent) {
        {
            boolean serverLocked = ServerConfigClient.isActive();

            ConfigBuilder builder = ConfigBuilder.create()
                    .setParentScreen(parent)
                    .setTitle(Component.literal("No Elytra Limit"));

            ConfigCategory general = builder.getOrCreateCategory(
                    Component.translatable("no-elytra-limit.category.general"));
            ConfigEntryBuilder entryBuilder = builder.entryBuilder();

            AbstractConfigListEntry<?> maxSpeedEntry = entryBuilder.startDoubleField(
                            optionLabel("no-elytra-limit.option.max_speed", serverLocked),
                            NoElytraLimit.MAX_SPEED)
                    .setDefaultValue(300.0)
                    .setMin(0.0)
                    .setTooltip(tooltip("no-elytra-limit.tooltip.max_speed", serverLocked))
                    .setSaveConsumer(value -> NoElytraLimit.MAX_SPEED = value)
                    .build();
            if (serverLocked) {
                maxSpeedEntry.setEditable(false);
            }
            general.addEntry(maxSpeedEntry);

            AbstractConfigListEntry<?> rocketEntry = entryBuilder.startDoubleField(
                            optionLabel("no-elytra-limit.option.rocket_multiplier", serverLocked),
                            NoElytraLimit.ROCKET_MULTIPLIER)
                    .setDefaultValue(1.5)
                    .setMin(1.1)
                    .setTooltip(tooltip("no-elytra-limit.tooltip.rocket_multiplier", serverLocked))
                    .setSaveConsumer(value -> NoElytraLimit.ROCKET_MULTIPLIER = value)
                    .build();
            if (serverLocked) {
                rocketEntry.setEditable(false);
            }
            general.addEntry(rocketEntry);

            AbstractConfigListEntry<?> trailsEnabledEntry = entryBuilder.startBooleanToggle(
                            optionLabel("no-elytra-limit.option.trails_enabled", serverLocked),
                            NoElytraLimit.TRAILS_ENABLED)
                    .setDefaultValue(true)
                    .setTooltip(tooltip("no-elytra-limit.tooltip.trails_enabled", serverLocked))
                    .setSaveConsumer(TrailConfig::setTrailsEnabled)
                    .build();
            if (serverLocked) {
                trailsEnabledEntry.setEditable(false);
            }
            general.addEntry(trailsEnabledEntry);

            TrailColorSelection currentSelection = new TrailColorSelection(
                    NoElytraLimit.TRAIL_COLOR_MODE,
                    NoElytraLimit.TRAIL_COLOR,
                    NoElytraLimit.TRAIL_GRADIENT_COLORS
            );
            general.addEntry(new TrailColorEntry(
                    Component.translatable("no-elytra-limit.option.trail_color"),
                    currentSelection,
                    TrailColorSelection.defaultSelection(),
                    TrailConfig::setTrailColorSelection,
                    Component.translatable("no-elytra-limit.tooltip.trail_color")
            ));

            AbstractConfigListEntry<?> trailDurationEntry = entryBuilder.startDoubleField(
                            optionLabel("no-elytra-limit.option.trail_duration", serverLocked),
                            NoElytraLimit.TRAIL_DURATION)
                    .setDefaultValue(TrailConfig.DEFAULT_TRAIL_DURATION)
                    .setMin(-1.0)
                    .setTooltip(tooltip("no-elytra-limit.tooltip.trail_duration", serverLocked))
                    .setSaveConsumer(TrailConfig::setTrailDuration)
                    .build();
            if (serverLocked) {
                trailDurationEntry.setEditable(false);
            }
            general.addEntry(trailDurationEntry);

            general.addEntry(entryBuilder.startEnumSelector(
                            Component.translatable("no-elytra-limit.option.trail_style"),
                            TrailStyle.class,
                            NoElytraLimit.TRAIL_STYLE)
                    .setDefaultValue(TrailStyle.SOLID)
                    .setEnumNameProvider(value -> ((TrailStyle) value).getDisplayText())
                    .setTooltip(Component.translatable("no-elytra-limit.tooltip.trail_style"))
                    .setSaveConsumer(TrailConfig::setTrailStyle)
                    .build());

            general.addEntry(entryBuilder.startDoubleField(
                            Component.translatable("no-elytra-limit.option.others_trail_duration"),
                            NoElytraLimit.OTHERS_TRAIL_DURATION)
                    .setDefaultValue(TrailConfig.DEFAULT_OTHERS_TRAIL_DURATION)
                    .setMin(0.1)
                    .setMax(30.0)
                    .setTooltip(Component.translatable("no-elytra-limit.tooltip.others_trail_duration"))
                    .setSaveConsumer(TrailConfig::setOthersTrailDuration)
                    .build());

            ConfigCategory sonic = builder.getOrCreateCategory(
                    Component.translatable("no-elytra-limit.category.sonic"));

            AbstractConfigListEntry<?> sonicBoomEntry = entryBuilder.startBooleanToggle(
                            optionLabel("no-elytra-limit.option.sonic_boom_enabled", serverLocked),
                            NoElytraLimit.SONIC_BOOM_ENABLED)
                    .setDefaultValue(true)
                    .setTooltip(tooltip("no-elytra-limit.tooltip.sonic_boom_enabled", serverLocked))
                    .setSaveConsumer(TrailConfig::setSonicBoomEnabled)
                    .build();
            if (serverLocked) {
                sonicBoomEntry.setEditable(false);
            }
            sonic.addEntry(sonicBoomEntry);

            sonic.addEntry(entryBuilder.startDoubleField(
                            Component.translatable("no-elytra-limit.option.sonic_speed"),
                            NoElytraLimit.SONIC_SPEED)
                    .setDefaultValue(TrailConfig.DEFAULT_SONIC_SPEED)
                    .setMin(1.0)
                    .setTooltip(Component.translatable("no-elytra-limit.tooltip.sonic_speed"))
                    .setSaveConsumer(TrailConfig::setSonicSpeed)
                    .build());

            sonic.addEntry(entryBuilder.startDoubleField(
                            Component.translatable("no-elytra-limit.option.sonic_boom_cooldown"),
                            NoElytraLimit.SONIC_BOOM_COOLDOWN)
                    .setDefaultValue(TrailConfig.DEFAULT_SONIC_BOOM_COOLDOWN)
                    .setMin(0.0)
                    .setTooltip(Component.translatable("no-elytra-limit.tooltip.sonic_boom_cooldown"))
                    .setSaveConsumer(TrailConfig::setSonicBoomCooldown)
                    .build());

            sonic.addEntry(entryBuilder.startDoubleField(
                            Component.translatable("no-elytra-limit.option.sonic_boom_radius"),
                            NoElytraLimit.SONIC_BOOM_RADIUS)
                    .setDefaultValue(TrailConfig.DEFAULT_SONIC_BOOM_RADIUS)
                    .setMin(8.0)
                    .setTooltip(Component.translatable("no-elytra-limit.tooltip.sonic_boom_radius"))
                    .setSaveConsumer(TrailConfig::setSonicBoomRadius)
                    .build());

            AbstractConfigListEntry<?> speedAudioEntry = entryBuilder.startBooleanToggle(
                            optionLabel("no-elytra-limit.option.speed_audio_enabled", serverLocked),
                            NoElytraLimit.SPEED_AUDIO_ENABLED)
                    .setDefaultValue(true)
                    .setTooltip(tooltip("no-elytra-limit.tooltip.speed_audio_enabled", serverLocked))
                    .setSaveConsumer(TrailConfig::setSpeedAudioEnabled)
                    .build();
            if (serverLocked) {
                speedAudioEntry.setEditable(false);
            }
            sonic.addEntry(speedAudioEntry);

            sonic.addEntry(entryBuilder.startDoubleField(
                            Component.translatable("no-elytra-limit.option.speed_audio_volume"),
                            NoElytraLimit.SPEED_AUDIO_VOLUME)
                    .setDefaultValue(TrailConfig.DEFAULT_SPEED_AUDIO_VOLUME)
                    .setMin(0.0)
                    .setMax(2.0)
                    .setTooltip(Component.translatable("no-elytra-limit.tooltip.speed_audio_volume"))
                    .setSaveConsumer(TrailConfig::setSpeedAudioVolume)
                    .build());

            sonic.addEntry(entryBuilder.startDoubleField(
                            Component.translatable("no-elytra-limit.option.sound_speed"),
                            NoElytraLimit.SOUND_SPEED_MPS)
                    .setDefaultValue(TrailConfig.DEFAULT_SOUND_SPEED)
                    .setMin(10.0)
                    .setTooltip(Component.translatable("no-elytra-limit.tooltip.sound_speed"))
                    .setSaveConsumer(TrailConfig::setSoundSpeed)
                    .build());

            AbstractConfigListEntry<?> dopplerEntry = entryBuilder.startBooleanToggle(
                            optionLabel("no-elytra-limit.option.doppler_enabled", serverLocked),
                            NoElytraLimit.DOPPLER_ENABLED)
                    .setDefaultValue(true)
                    .setTooltip(tooltip("no-elytra-limit.tooltip.doppler_enabled", serverLocked))
                    .setSaveConsumer(TrailConfig::setDopplerEnabled)
                    .build();
            if (serverLocked) {
                dopplerEntry.setEditable(false);
            }
            sonic.addEntry(dopplerEntry);

            sonic.addEntry(entryBuilder.startDoubleField(
                            Component.translatable("no-elytra-limit.option.flyby_radius"),
                            NoElytraLimit.FLYBY_RADIUS)
                    .setDefaultValue(TrailConfig.DEFAULT_FLYBY_RADIUS)
                    .setMin(2.0)
                    .setMax(10.0)
                    .setTooltip(Component.translatable("no-elytra-limit.tooltip.flyby_radius"))
                    .setSaveConsumer(TrailConfig::setFlybyRadius)
                    .build());

            return builder.build();
        }
    }
}
