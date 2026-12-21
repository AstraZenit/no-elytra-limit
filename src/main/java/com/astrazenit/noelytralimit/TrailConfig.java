package com.astrazenit.noelytralimit;

import com.astrazenit.noelytralimit.client.ServerConfigClient;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * Persistencia de la configuración del mod en un archivo .properties
 * dentro de la carpeta config de Fabric.
 */
public final class TrailConfig {
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("no-elytra-limit.properties");

    private static final String TRAIL_COLOR_KEY = "trailColor";
    private static final String TRAIL_DURATION_KEY = "trailDuration";
    private static final String TRAIL_STYLE_KEY = "trailStyle";
    private static final String TRAIL_COLOR_MODE_KEY = "trailColorMode";
    private static final String TRAIL_GRADIENT_COLORS_KEY = "trailGradientColors";
    private static final String LEGACY_TRAIL_RAINBOW_KEY = "trailRainbow";
    private static final String OTHERS_TRAIL_DURATION_KEY = "othersTrailDuration";
    private static final String TRAIL_ENABLED_KEY = "trailsEnabled";
    private static final String SONIC_BOOM_ENABLED_KEY = "sonicBoomEnabled";
    private static final String SONIC_SPEED_KEY = "sonicSpeed";
    private static final String SONIC_BOOM_COOLDOWN_KEY = "sonicBoomCooldown";
    private static final String SONIC_BOOM_RADIUS_KEY = "sonicBoomRadius";
    private static final String SPEED_AUDIO_ENABLED_KEY = "speedAudioEnabled";
    private static final String SPEED_AUDIO_VOLUME_KEY = "speedAudioVolume";
    private static final String SOUND_SPEED_KEY = "soundSpeed";
    private static final String DOPPLER_ENABLED_KEY = "dopplerEnabled";
    private static final String FLYBY_RADIUS_KEY = "flybyRadius";

    public static final double DEFAULT_TRAIL_DURATION = 1.5;
    public static final double DEFAULT_OTHERS_TRAIL_DURATION = 1.5;
    public static final double DEFAULT_SONIC_SPEED = 35.0;
    public static final double DEFAULT_SONIC_BOOM_COOLDOWN = 4.0;
    public static final double DEFAULT_SONIC_BOOM_RADIUS = 96.0;
    public static final double DEFAULT_SPEED_AUDIO_VOLUME = 1.0;
    public static final double DEFAULT_SOUND_SPEED = 343.0;
    public static final double DEFAULT_FLYBY_RADIUS = 10.0;

    private TrailConfig() {
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            return;
        }

        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            NoElytraLimit.LOGGER.warn("No se pudo leer la configuración: {}", e.getMessage());
            return;
        }

        String colorValue = properties.getProperty(TRAIL_COLOR_KEY);
        if (colorValue != null) {
            try {
                String hex = colorValue.trim();
                if (hex.startsWith("#")) {
                    hex = hex.substring(1);
                }
                if (hex.startsWith("0x") || hex.startsWith("0X")) {
                    hex = hex.substring(2);
                }
                NoElytraLimit.TRAIL_COLOR = Integer.parseInt(hex, 16) & 0xFFFFFF;
            } catch (NumberFormatException e) {
                NoElytraLimit.LOGGER.warn("Color de estela inválido en la configuración: {}", colorValue);
            }
        }

        String durationValue = properties.getProperty(TRAIL_DURATION_KEY);
        if (durationValue != null) {
            try {
                NoElytraLimit.TRAIL_DURATION = normalizeDuration(Double.parseDouble(durationValue.trim()));
            } catch (NumberFormatException e) {
                NoElytraLimit.LOGGER.warn("Duración de estela inválida en la configuración: {}", durationValue);
            }
        }

        String styleValue = properties.getProperty(TRAIL_STYLE_KEY);
        if (styleValue != null) {
            try {
                NoElytraLimit.TRAIL_STYLE = TrailStyle.valueOf(styleValue.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                NoElytraLimit.LOGGER.warn("Estilo de estela inválido en la configuración: {}", styleValue);
            }
        }

        String modeValue = properties.getProperty(TRAIL_COLOR_MODE_KEY);
        if (modeValue != null) {
            try {
                NoElytraLimit.TRAIL_COLOR_MODE = TrailColorMode.valueOf(modeValue.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                NoElytraLimit.LOGGER.warn("Modo de color inválido en la configuración: {}", modeValue);
            }
        } else if (readBoolean(properties, LEGACY_TRAIL_RAINBOW_KEY, false)) {
            NoElytraLimit.TRAIL_COLOR_MODE = TrailColorMode.RAINBOW;
        }

        String gradientValue = properties.getProperty(TRAIL_GRADIENT_COLORS_KEY);
        if (gradientValue != null) {
            String[] parts = gradientValue.split(",");
            int[] colors = new int[parts.length];
            boolean valid = parts.length >= 2;
            for (int i = 0; i < parts.length && valid; i++) {
                try {
                    String hex = parts[i].trim();
                    if (hex.startsWith("#")) {
                        hex = hex.substring(1);
                    }
                    if (hex.startsWith("0x") || hex.startsWith("0X")) {
                        hex = hex.substring(2);
                    }
                    colors[i] = Integer.parseInt(hex, 16) & 0xFFFFFF;
                } catch (NumberFormatException e) {
                    valid = false;
                }
            }
            if (valid) {
                NoElytraLimit.TRAIL_GRADIENT_COLORS = TrailColorSelection.normalizeGradientColors(colors);
            } else {
                NoElytraLimit.LOGGER.warn("Degradado de colores inválido en la configuración: {}", gradientValue);
            }
        }

        NoElytraLimit.OTHERS_TRAIL_DURATION = normalizeOthersDuration(
                readDouble(properties, OTHERS_TRAIL_DURATION_KEY, NoElytraLimit.OTHERS_TRAIL_DURATION));
        NoElytraLimit.TRAILS_ENABLED = readBoolean(properties, TRAIL_ENABLED_KEY, NoElytraLimit.TRAILS_ENABLED);

        NoElytraLimit.SONIC_BOOM_ENABLED = readBoolean(properties, SONIC_BOOM_ENABLED_KEY, NoElytraLimit.SONIC_BOOM_ENABLED);
        NoElytraLimit.SONIC_SPEED = normalizeSonicSpeed(readDouble(properties, SONIC_SPEED_KEY, NoElytraLimit.SONIC_SPEED));
        NoElytraLimit.SONIC_BOOM_COOLDOWN = normalizeSonicCooldown(readDouble(properties, SONIC_BOOM_COOLDOWN_KEY, NoElytraLimit.SONIC_BOOM_COOLDOWN));
        NoElytraLimit.SONIC_BOOM_RADIUS = normalizeSonicRadius(readDouble(properties, SONIC_BOOM_RADIUS_KEY, NoElytraLimit.SONIC_BOOM_RADIUS));
        NoElytraLimit.SPEED_AUDIO_ENABLED = readBoolean(properties, SPEED_AUDIO_ENABLED_KEY, NoElytraLimit.SPEED_AUDIO_ENABLED);
        NoElytraLimit.SPEED_AUDIO_VOLUME = normalizeAudioVolume(readDouble(properties, SPEED_AUDIO_VOLUME_KEY, NoElytraLimit.SPEED_AUDIO_VOLUME));
        NoElytraLimit.SOUND_SPEED_MPS = normalizeSoundSpeed(readDouble(properties, SOUND_SPEED_KEY, NoElytraLimit.SOUND_SPEED_MPS));
        NoElytraLimit.DOPPLER_ENABLED = readBoolean(properties, DOPPLER_ENABLED_KEY, NoElytraLimit.DOPPLER_ENABLED);
        NoElytraLimit.FLYBY_RADIUS = normalizeFlybyRadius(readDouble(properties, FLYBY_RADIUS_KEY, NoElytraLimit.FLYBY_RADIUS));
    }

    public static void save() {
        double trailDuration = NoElytraLimit.TRAIL_DURATION;
        double othersTrailDuration = NoElytraLimit.OTHERS_TRAIL_DURATION;
        boolean trailsEnabled = NoElytraLimit.TRAILS_ENABLED;
        boolean sonicBoomEnabled = NoElytraLimit.SONIC_BOOM_ENABLED;
        boolean dopplerEnabled = NoElytraLimit.DOPPLER_ENABLED;
        boolean speedAudioEnabled = NoElytraLimit.SPEED_AUDIO_ENABLED;

        // Si hay una config de servidor activa, no sobrescribir los valores locales
        // del cliente con los valores impuestos por el servidor.
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT && ServerConfigClient.isActive()) {
            trailDuration = ServerConfigClient.localTrailDuration();
            othersTrailDuration = ServerConfigClient.localOthersTrailDuration();
            trailsEnabled = ServerConfigClient.localTrailsEnabled();
            sonicBoomEnabled = ServerConfigClient.localSonicBoomEnabled();
            dopplerEnabled = ServerConfigClient.localDopplerEnabled();
            speedAudioEnabled = ServerConfigClient.localSpeedAudioEnabled();
        }

        Properties properties = new Properties();
        properties.setProperty(TRAIL_COLOR_KEY, String.format("%06X", NoElytraLimit.TRAIL_COLOR & 0xFFFFFF));
        properties.setProperty(TRAIL_DURATION_KEY, Double.toString(trailDuration));
        properties.setProperty(TRAIL_STYLE_KEY, NoElytraLimit.TRAIL_STYLE.name());
        properties.setProperty(TRAIL_COLOR_MODE_KEY, NoElytraLimit.TRAIL_COLOR_MODE.name());
        properties.setProperty(TRAIL_GRADIENT_COLORS_KEY,
                gradientColorsToString(TrailColorSelection.normalizeGradientColors(NoElytraLimit.TRAIL_GRADIENT_COLORS)));
        properties.setProperty(OTHERS_TRAIL_DURATION_KEY, Double.toString(othersTrailDuration));
        properties.setProperty(TRAIL_ENABLED_KEY, Boolean.toString(trailsEnabled));
        properties.setProperty(SONIC_BOOM_ENABLED_KEY, Boolean.toString(sonicBoomEnabled));
        properties.setProperty(SONIC_SPEED_KEY, Double.toString(NoElytraLimit.SONIC_SPEED));
        properties.setProperty(SONIC_BOOM_COOLDOWN_KEY, Double.toString(NoElytraLimit.SONIC_BOOM_COOLDOWN));
        properties.setProperty(SONIC_BOOM_RADIUS_KEY, Double.toString(NoElytraLimit.SONIC_BOOM_RADIUS));
        properties.setProperty(SPEED_AUDIO_ENABLED_KEY, Boolean.toString(speedAudioEnabled));
        properties.setProperty(SPEED_AUDIO_VOLUME_KEY, Double.toString(NoElytraLimit.SPEED_AUDIO_VOLUME));
        properties.setProperty(SOUND_SPEED_KEY, Double.toString(NoElytraLimit.SOUND_SPEED_MPS));
        properties.setProperty(DOPPLER_ENABLED_KEY, Boolean.toString(dopplerEnabled));
        properties.setProperty(FLYBY_RADIUS_KEY, Double.toString(NoElytraLimit.FLYBY_RADIUS));

        try {
            Path parent = CONFIG_PATH.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
                properties.store(writer, "No Elytra Limit configuration");
            }
        } catch (IOException e) {
            NoElytraLimit.LOGGER.warn("No se pudo guardar la configuración: {}", e.getMessage());
        }
    }

    public static void setTrailColor(int color) {
        NoElytraLimit.TRAIL_COLOR = color & 0xFFFFFF;
        save();
    }

    public static void setTrailDuration(double seconds) {
        NoElytraLimit.TRAIL_DURATION = normalizeDuration(seconds);
        save();
    }

    public static void setTrailStyle(TrailStyle style) {
        NoElytraLimit.TRAIL_STYLE = style == null ? TrailStyle.SOLID : style;
        save();
    }

    public static void setTrailColorSelection(TrailColorSelection selection) {
        TrailColorSelection normalized = selection == null ? TrailColorSelection.defaultSelection() : selection;
        NoElytraLimit.TRAIL_COLOR_MODE = normalized.mode();
        NoElytraLimit.TRAIL_COLOR = normalized.color();
        NoElytraLimit.TRAIL_GRADIENT_COLORS = normalized.gradientColorsCopy();
        save();
    }

    private static String gradientColorsToString(int[] colors) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < colors.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(String.format("%06X", colors[i] & 0xFFFFFF));
        }
        return builder.toString();
    }

    public static void setOthersTrailDuration(double seconds) {
        double normalized = normalizeOthersDuration(seconds);
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT
                && ServerConfigClient.isActive()
                && ServerConfigClient.serverTrailDuration() >= 0.0) {
            normalized = Math.min(normalized, ServerConfigClient.serverTrailDuration());
        }
        NoElytraLimit.OTHERS_TRAIL_DURATION = normalized;
        save();
    }

    public static void setTrailsEnabled(boolean enabled) {
        NoElytraLimit.TRAILS_ENABLED = enabled;
        save();
    }

    public static void setSonicBoomEnabled(boolean enabled) {
        NoElytraLimit.SONIC_BOOM_ENABLED = enabled;
        save();
    }

    public static void setSonicSpeed(double speed) {
        NoElytraLimit.SONIC_SPEED = normalizeSonicSpeed(speed);
        save();
    }

    public static void setSonicBoomCooldown(double seconds) {
        NoElytraLimit.SONIC_BOOM_COOLDOWN = normalizeSonicCooldown(seconds);
        save();
    }

    public static void setSonicBoomRadius(double radius) {
        NoElytraLimit.SONIC_BOOM_RADIUS = normalizeSonicRadius(radius);
        save();
    }

    public static void setSpeedAudioEnabled(boolean enabled) {
        NoElytraLimit.SPEED_AUDIO_ENABLED = enabled;
        save();
    }

    public static void setSpeedAudioVolume(double volume) {
        NoElytraLimit.SPEED_AUDIO_VOLUME = normalizeAudioVolume(volume);
        save();
    }

    public static void setSoundSpeed(double speed) {
        NoElytraLimit.SOUND_SPEED_MPS = normalizeSoundSpeed(speed);
        save();
    }

    public static void setDopplerEnabled(boolean enabled) {
        NoElytraLimit.DOPPLER_ENABLED = enabled;
        save();
    }

    public static void setFlybyRadius(double radius) {
        NoElytraLimit.FLYBY_RADIUS = normalizeFlybyRadius(radius);
        save();
    }

    /**
     * Normaliza la duración: cualquier valor negativo significa duración infinita (-1);
     * los valores positivos tienen un mínimo de 0.1 segundos.
     */
    public static double normalizeDuration(double seconds) {
        if (!Double.isFinite(seconds)) {
            return DEFAULT_TRAIL_DURATION;
        }
        if (seconds < 0.0) {
            return -1.0;
        }
        return Math.max(0.1, seconds);
    }

    /**
     * Duración de las estelas de otros jugadores: siempre finita y acotada (0.1 s – 30 s)
     * para evitar que alguien con duración infinita llene el mundo de estela.
     */
    public static double normalizeOthersDuration(double seconds) {
        if (!Double.isFinite(seconds)) {
            return DEFAULT_OTHERS_TRAIL_DURATION;
        }
        return Math.max(0.1, Math.min(30.0, seconds));
    }

    public static double normalizeSonicSpeed(double value) {
        return Double.isFinite(value) ? Math.max(1.0, value) : DEFAULT_SONIC_SPEED;
    }

    public static double normalizeSonicCooldown(double value) {
        return Double.isFinite(value) ? Math.max(0.0, value) : DEFAULT_SONIC_BOOM_COOLDOWN;
    }

    public static double normalizeSonicRadius(double value) {
        return Double.isFinite(value) ? Math.max(8.0, value) : DEFAULT_SONIC_BOOM_RADIUS;
    }

    public static double normalizeAudioVolume(double value) {
        if (!Double.isFinite(value)) {
            return DEFAULT_SPEED_AUDIO_VOLUME;
        }
        return Math.max(0.0, Math.min(2.0, value));
    }

    public static double normalizeSoundSpeed(double value) {
        return Double.isFinite(value) ? Math.max(10.0, value) : DEFAULT_SOUND_SPEED;
    }

    public static double normalizeFlybyRadius(double value) {
        if (!Double.isFinite(value)) {
            return DEFAULT_FLYBY_RADIUS;
        }
        return Math.max(2.0, Math.min(10.0, value));
    }

    private static boolean readBoolean(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key);
        if (value == null) {
            return fallback;
        }
        return Boolean.parseBoolean(value.trim());
    }

    private static double readDouble(Properties properties, String key, double fallback) {
        String value = properties.getProperty(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            NoElytraLimit.LOGGER.warn("Valor numérico inválido para {} en la configuración: {}", key, value);
            return fallback;
        }
    }
}
