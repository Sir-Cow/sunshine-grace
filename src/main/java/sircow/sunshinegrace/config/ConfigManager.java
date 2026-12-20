package sircow.sunshinegrace.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import sircow.sunshinegrace.Constants;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.logging.Level;

public final class ConfigManager {
    public static final double MINIMUM_Y_BOUND = -20000000.0D;
    public static final double MAXIMUM_Y_BOUND = 20000000.0D;

    private static final String SERVER_FILE_NAME = "sunshinegrace.json";

    private static ServerModConfig serverConfig = new ServerModConfig();

    private ConfigManager() {}

    public static void loadServer(Path configDirectory) {
        Path configFile = configDirectory.resolve(SERVER_FILE_NAME);

        try {
            Files.createDirectories(configDirectory);
        }
        catch (IOException exception) {
            Constants.LOG.log(Level.SEVERE, "Failed to create the config directory", exception);
            serverConfig = new ServerModConfig();
            return;
        }

        if (!Files.exists(configFile)) {
            serverConfig = new ServerModConfig();
            saveServer(configDirectory);
            return;
        }

        boolean missingKeys;

        try (Reader reader = Files.newBufferedReader(configFile, StandardCharsets.UTF_8)) {
            JsonElement element = new JsonParser().parse(reader);

            if (!element.isJsonObject()) throw new IOException("Config root is not a JSON object");

            JsonObject json = element.getAsJsonObject();
            serverConfig = fromJson(json, new ServerModConfig());
            JsonObject defaults = Constants.GSON.toJsonTree(new ServerModConfig()).getAsJsonObject();
            missingKeys = false;

            for (Map.Entry<String, JsonElement> entry : defaults.entrySet()) {
                if (!json.has(entry.getKey())) {
                    missingKeys = true;
                    break;
                }
            }
        }
        catch (Exception exception) {
            Constants.LOG.log(Level.SEVERE, "Failed to load " + configFile + ", using defaults", exception);
            serverConfig = new ServerModConfig();
            missingKeys = true;
        }

        if (missingKeys) saveServer(configDirectory);
    }

    public static void saveServer(Path configDirectory) {
        Path configFile = configDirectory.resolve(SERVER_FILE_NAME);
        JsonObject json = new JsonObject();

        json.addProperty("enableFirstJoinEffect", serverConfig.enableFirstJoinEffect);
        json.addProperty("enableAttackingMonsterRemovesEffect", serverConfig.enableAttackingMonsterRemovesEffect);
        json.addProperty("duration", serverConfig.duration);
        json.addProperty("minimumYValue", serverConfig.minimumYValue);

        write(configFile, json);
    }

    public static ServerModConfig getServer() {
        return serverConfig;
    }

    private static ServerModConfig fromJson(JsonObject json, ServerModConfig config) {
        config.enableFirstJoinEffect = getBoolean(json, "enableFirstJoinEffect", config.enableFirstJoinEffect);
        config.enableAttackingMonsterRemovesEffect = getBoolean(json, "enableAttackingMonsterRemovesEffect", config.enableAttackingMonsterRemovesEffect);
        config.duration = getInt(json, "duration", config.duration, 1, Integer.MAX_VALUE);
        config.minimumYValue = getDouble(json, "minimumYValue", config.minimumYValue, MINIMUM_Y_BOUND, MAXIMUM_Y_BOUND);

        return config;
    }

    private static void write(Path configFile, JsonObject json) {
        Path temporaryFile = configFile.resolveSibling(configFile.getFileName() + ".tmp");

        try {
            Files.createDirectories(configFile.getParent());

            try (Writer writer = Files.newBufferedWriter(temporaryFile, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                Constants.GSON.toJson(json, writer);
            }

            try {
                Files.move(temporaryFile, configFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            }
            catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryFile, configFile, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        catch (IOException exception) {
            Constants.LOG.log(Level.SEVERE, "Failed to save " + configFile, exception);
        }
    }

    private static boolean getBoolean(JsonObject json, String key, boolean defaultValue) {
        JsonElement element = json.get(key);

        if (element == null || !element.isJsonPrimitive()) return defaultValue;

        try {
            return element.getAsBoolean();
        }
        catch (RuntimeException exception) {
            return defaultValue;
        }
    }

    private static int getInt(JsonObject json, String key, int defaultValue, int minimum, int maximum) {
        JsonElement element = json.get(key);

        if (element == null || !element.isJsonPrimitive()) return defaultValue;

        try {
            return clamp(element.getAsInt(), minimum, maximum);
        }
        catch (RuntimeException exception) {
            return defaultValue;
        }
    }

    private static double getDouble(JsonObject json, String key, double defaultValue, double minimum, double maximum) {
        JsonElement element = json.get(key);

        if (element == null || !element.isJsonPrimitive()) return defaultValue;

        try {
            double value = element.getAsDouble();

            if (!Double.isFinite(value)) {
                return defaultValue;
            }

            return clamp(value, minimum, maximum);
        }
        catch (RuntimeException exception) {
            return defaultValue;
        }
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
