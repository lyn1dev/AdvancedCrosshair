package advancedcrosshair.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Mod settings, persisted to {@code config/advancedcrosshair.json}.
 *
 * <p>Read and written through Gson's tree API rather than reflective binding, so
 * a hand-edited file that is missing keys, carries extra keys, or holds a
 * nonsense value falls back to the default for that one key instead of
 * discarding the whole config.
 *
 * <p>This class deliberately touches no Minecraft classes, so it is byte for
 * byte identical on every version branch.
 */
public final class AdvancedCrosshairConfig {

    public static final int DEFAULT_NORMAL_HIT_COLOR = 0xFFFF3333;
    public static final int DEFAULT_CRITICAL_HIT_COLOR = 0xFF0080FF;
    public static final int DEFAULT_IDLE_COLOR = 0xFFFFFFFF;

    public static final float MIN_SCALE = 0.5F;
    public static final float MAX_SCALE = 5.0F;
    public static final float DEFAULT_SCALE = 1.0F;
    public static final float DEFAULT_OPACITY = 1.0F;

    private static final String FILE_NAME = "advancedcrosshair.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static AdvancedCrosshairConfig instance;

    /** Master switch. When off the mod does nothing and the HUD is pure vanilla. */
    public boolean modEnabled = true;

    public boolean normalHitEnabled = true;
    public int normalHitColor = DEFAULT_NORMAL_HIT_COLOR;

    public boolean criticalHitEnabled = true;
    public int criticalHitColor = DEFAULT_CRITICAL_HIT_COLOR;

    /**
     * When true the idle crosshair is drawn the vanilla way, inverting whatever
     * is behind it. When false it is drawn solid in {@link #idleColor}.
     */
    public boolean blendWithBackground = true;
    public int idleColor = DEFAULT_IDLE_COLOR;

    /** 1.0 is the vanilla size. Always clamped to [MIN_SCALE, MAX_SCALE]. */
    public float crosshairScale = DEFAULT_SCALE;

    /** When true the normal crosshair is drawn even while the F3 debug screen is open. */
    public boolean showWithDebugHud = false;

    /** Draw the debug screen's three-dimensional crosshair even with F3 closed. */
    public boolean alwaysUseDebugCrosshair = false;

    /** Never draw the crosshair itself. The attack indicator is unaffected. */
    public boolean hideCrosshair = false;
    /** Hide the crosshair while an inventory, chest or other container screen is open. */
    public boolean hideInContainers = false;
    /** Draw the crosshair in third person too, where vanilla hides it. */
    public boolean showInThirdPerson = false;
    /** Always draw the crosshair in spectator mode, not only when aimed at something usable. */
    public boolean alwaysShowInSpectator = false;

    /** 1.0 is fully opaque. Always clamped to [0, 1]. */
    public float crosshairOpacity = DEFAULT_OPACITY;

    /**
     * When true the attack indicator is drawn the vanilla way, inverting whatever
     * is behind it. When false it is drawn solid white.
     */
    public boolean indicatorBlendWithBackground = true;
    /** 1.0 is fully opaque. Always clamped to [0, 1]. */
    public float indicatorOpacity = DEFAULT_OPACITY;

    private AdvancedCrosshairConfig() {
    }

    public static AdvancedCrosshairConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    private static AdvancedCrosshairConfig load() {
        AdvancedCrosshairConfig config = new AdvancedCrosshairConfig();
        Path file = path();
        if (!Files.isRegularFile(file)) {
            return config;
        }

        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) {
                return config;
            }
            root = parsed.getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            // Unreadable or malformed: run on defaults rather than break startup.
            return config;
        }

        config.modEnabled = bool(root, "modEnabled", config.modEnabled);
        config.crosshairScale = clampScale(number(root, "crosshairScale", config.crosshairScale));
        config.showWithDebugHud = bool(root, "showCrosshairWithDebugHud", config.showWithDebugHud);
        config.alwaysUseDebugCrosshair = bool(root, "alwaysUseDebugCrosshair", config.alwaysUseDebugCrosshair);
        config.crosshairOpacity = clampOpacity(number(root, "crosshairOpacity", config.crosshairOpacity));

        JsonObject visibility = object(root, "visibility");
        if (visibility != null) {
            config.hideCrosshair = bool(visibility, "hideCrosshair", config.hideCrosshair);
            config.hideInContainers = bool(visibility, "hideInContainers", config.hideInContainers);
            config.showInThirdPerson = bool(visibility, "showInThirdPerson", config.showInThirdPerson);
            config.alwaysShowInSpectator = bool(visibility, "alwaysShowInSpectator", config.alwaysShowInSpectator);
        }

        JsonObject indicator = object(root, "attackIndicator");
        if (indicator != null) {
            config.indicatorBlendWithBackground = bool(indicator, "blendWithBackground", config.indicatorBlendWithBackground);
            config.indicatorOpacity = clampOpacity(number(indicator, "opacity", config.indicatorOpacity));
        }

        JsonObject normal = object(root, "normalHit");
        if (normal != null) {
            config.normalHitEnabled = bool(normal, "enabled", config.normalHitEnabled);
            config.normalHitColor = color(normal, "color", config.normalHitColor);
        }

        JsonObject critical = object(root, "criticalHit");
        if (critical != null) {
            config.criticalHitEnabled = bool(critical, "enabled", config.criticalHitEnabled);
            config.criticalHitColor = color(critical, "color", config.criticalHitColor);
        }

        JsonObject idle = object(root, "idle");
        if (idle != null) {
            config.blendWithBackground = bool(idle, "blendWithBackground", config.blendWithBackground);
            config.idleColor = color(idle, "color", config.idleColor);
        }

        return config;
    }

    public void save() {
        crosshairScale = clampScale(crosshairScale);
        crosshairOpacity = clampOpacity(crosshairOpacity);
        indicatorOpacity = clampOpacity(indicatorOpacity);

        JsonObject root = new JsonObject();
        root.addProperty("modEnabled", modEnabled);

        JsonObject normal = new JsonObject();
        normal.addProperty("enabled", normalHitEnabled);
        normal.addProperty("color", toHex(normalHitColor));
        root.add("normalHit", normal);

        JsonObject critical = new JsonObject();
        critical.addProperty("enabled", criticalHitEnabled);
        critical.addProperty("color", toHex(criticalHitColor));
        root.add("criticalHit", critical);

        JsonObject idle = new JsonObject();
        idle.addProperty("blendWithBackground", blendWithBackground);
        idle.addProperty("color", toHex(idleColor));
        root.add("idle", idle);

        root.addProperty("crosshairScale", crosshairScale);
        root.addProperty("showCrosshairWithDebugHud", showWithDebugHud);
        root.addProperty("alwaysUseDebugCrosshair", alwaysUseDebugCrosshair);
        root.addProperty("crosshairOpacity", crosshairOpacity);

        JsonObject visibility = new JsonObject();
        visibility.addProperty("hideCrosshair", hideCrosshair);
        visibility.addProperty("hideInContainers", hideInContainers);
        visibility.addProperty("showInThirdPerson", showInThirdPerson);
        visibility.addProperty("alwaysShowInSpectator", alwaysShowInSpectator);
        root.add("visibility", visibility);

        JsonObject indicator = new JsonObject();
        indicator.addProperty("blendWithBackground", indicatorBlendWithBackground);
        indicator.addProperty("opacity", indicatorOpacity);
        root.add("attackIndicator", indicator);

        try {
            Path file = path();
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            // A failed write is not worth taking the game down for.
        }
    }

    public void resetToDefaults() {
        modEnabled = true;
        normalHitEnabled = true;
        normalHitColor = DEFAULT_NORMAL_HIT_COLOR;
        criticalHitEnabled = true;
        criticalHitColor = DEFAULT_CRITICAL_HIT_COLOR;
        blendWithBackground = true;
        idleColor = DEFAULT_IDLE_COLOR;
        crosshairScale = DEFAULT_SCALE;
        showWithDebugHud = false;
        alwaysUseDebugCrosshair = false;
        hideCrosshair = false;
        hideInContainers = false;
        showInThirdPerson = false;
        alwaysShowInSpectator = false;
        crosshairOpacity = DEFAULT_OPACITY;
        indicatorBlendWithBackground = true;
        indicatorOpacity = DEFAULT_OPACITY;
    }

    public static float clampScale(float value) {
        if (Float.isNaN(value)) {
            return DEFAULT_SCALE;
        }
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, value));
    }

    public static float clampOpacity(float value) {
        if (Float.isNaN(value)) {
            return DEFAULT_OPACITY;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    /** Formats as {@code #AARRGGBB}, the same form the config screen accepts back. */
    public static String toHex(int argb) {
        return String.format(Locale.ROOT, "#%08X", argb);
    }

    /**
     * Parses {@code RRGGBB} or {@code AARRGGBB}, with or without a leading '#'.
     * Six digits are treated as fully opaque. Returns null when the text cannot
     * be parsed, so callers can mark the field invalid instead of guessing.
     */
    public static Integer parseHex(String raw) {
        if (raw == null) {
            return null;
        }
        String text = raw.trim();
        if (text.startsWith("#")) {
            text = text.substring(1);
        }
        if (text.length() != 6 && text.length() != 8) {
            return null;
        }
        for (int i = 0; i < text.length(); i++) {
            if (Character.digit(text.charAt(i), 16) < 0) {
                return null;
            }
        }
        long value = Long.parseLong(text, 16);
        if (text.length() == 6) {
            value |= 0xFF000000L;
        }
        return (int) value;
    }

    private static boolean bool(JsonObject owner, String key, boolean fallback) {
        JsonElement e = owner.get(key);
        try {
            return e != null && e.isJsonPrimitive() ? e.getAsBoolean() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static float number(JsonObject owner, String key, float fallback) {
        JsonElement e = owner.get(key);
        try {
            return e != null && e.isJsonPrimitive() ? e.getAsFloat() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static int color(JsonObject owner, String key, int fallback) {
        JsonElement e = owner.get(key);
        if (e == null || !e.isJsonPrimitive()) {
            return fallback;
        }
        try {
            Integer parsed = parseHex(e.getAsString());
            return parsed != null ? parsed : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static JsonObject object(JsonObject owner, String key) {
        JsonElement e = owner.get(key);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
    }
}
