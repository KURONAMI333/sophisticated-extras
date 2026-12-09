package com.kuronami.sophisticatedextras.platform;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kuronami.sophisticatedextras.Constants;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Fabric 側の設定。Forge 系の config API を持たないため、config フォルダの JSON を直接読む。
 * 書式は NeoForge 側の設定名に合わせる。
 */
public final class FabricConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "sophisticatedextras.json";
    private static final String AUTO_DISPLAY_ENABLED = "autoDisplayEnabled";
    private static final String MAGNET_RANGE_ENABLED = "magnetRangeEnabled";
    private static final String FILTER_FACES_ENABLED = "filterFacesEnabled";
    private static final String CHEST_AUTO_MERGE = "chestAutoMerge";
    private static final String CONTROLLER_LIST_ENABLED = "controllerListEnabled";

    private static Boolean autoDisplayEnabled;
    private static Boolean magnetRangeEnabled;
    private static Boolean filterFacesEnabled;
    private static Boolean chestAutoMerge;
    private static Boolean controllerListEnabled;

    private FabricConfig() {
    }

    public static synchronized boolean autoDisplayEnabled() {
        if (autoDisplayEnabled == null) {
            load();
        }
        return autoDisplayEnabled;
    }

    public static synchronized boolean magnetRangeEnabled() {
        if (magnetRangeEnabled == null) {
            load();
        }
        return magnetRangeEnabled;
    }

    public static synchronized boolean filterFacesEnabled() {
        if (filterFacesEnabled == null) {
            load();
        }
        return filterFacesEnabled;
    }

    public static synchronized boolean chestAutoMerge() {
        if (chestAutoMerge == null) {
            load();
        }
        return chestAutoMerge;
    }

    public static synchronized boolean controllerListEnabled() {
        if (controllerListEnabled == null) {
            load();
        }
        return controllerListEnabled;
    }

    private static void load() {
        JsonObject json = read();
        autoDisplayEnabled = value(json, AUTO_DISPLAY_ENABLED);
        magnetRangeEnabled = value(json, MAGNET_RANGE_ENABLED);
        filterFacesEnabled = value(json, FILTER_FACES_ENABLED);
        chestAutoMerge = value(json, CHEST_AUTO_MERGE);
        controllerListEnabled = value(json, CONTROLLER_LIST_ENABLED);
    }

    private static boolean value(JsonObject json, String key) {
        if (json == null) {
            return true;
        }
        JsonElement value = json.get(key);
        if (value == null) {
            return true;
        }
        try {
            return value.getAsBoolean();
        } catch (RuntimeException e) {
            Constants.LOG.warn("Config value {} is not a boolean; using the default true.", key);
            return true;
        }
    }

    private static JsonObject read() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        if (Files.notExists(path)) {
            writeDefault(path);
            return null;
        }
        try (Reader reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            Constants.LOG.warn("Failed to read the config at {}, using defaults.", path, e);
            return null;
        }
    }

    private static void writeDefault(Path path) {
        JsonObject json = new JsonObject();
        json.addProperty(AUTO_DISPLAY_ENABLED, true);
        json.addProperty(MAGNET_RANGE_ENABLED, true);
        json.addProperty(FILTER_FACES_ENABLED, true);
        json.addProperty(CHEST_AUTO_MERGE, true);
        json.addProperty(CONTROLLER_LIST_ENABLED, true);
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(json, writer);
            }
        } catch (IOException e) {
            Constants.LOG.warn("Failed to write the default config at {}.", path, e);
        }
    }
}
