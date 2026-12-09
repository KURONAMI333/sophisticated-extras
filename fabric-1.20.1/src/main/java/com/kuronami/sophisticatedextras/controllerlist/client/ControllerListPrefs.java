package com.kuronami.sophisticatedextras.controllerlist.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kuronami.sophisticatedextras.Constants;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * 並べ替えの種類と向き（クライアント側で覚える）。次に開いた時も同じ並びになる。
 */
public final class ControllerListPrefs {

    public enum SortType {
        COUNT,
        NAME,
        MOD
    }

    private static SortType sortType = SortType.COUNT;
    private static boolean ascending;
    private static boolean loaded;

    private ControllerListPrefs() {
    }

    public static SortType sortType() {
        load();
        return sortType;
    }

    public static boolean ascending() {
        load();
        return ascending;
    }

    public static void cycleSortType() {
        load();
        SortType[] values = SortType.values();
        sortType = values[(sortType.ordinal() + 1) % values.length];
        save();
    }

    public static void toggleDirection() {
        load();
        ascending = !ascending;
        save();
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        Path path = prefsPath();
        if (path == null || Files.notExists(path)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(path)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            if (json.has("sortType")) {
                try {
                    sortType = SortType.valueOf(json.get("sortType").getAsString().toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ignored) {
                    sortType = SortType.COUNT;
                }
            }
            if (json.has("ascending")) {
                ascending = json.get("ascending").getAsBoolean();
            }
        } catch (IOException | RuntimeException e) {
            Constants.LOG.warn("Failed to read controller list preferences", e);
        }
    }

    private static void save() {
        Path path = prefsPath();
        if (path == null) {
            return;
        }
        JsonObject json = new JsonObject();
        json.addProperty("sortType", sortType.name());
        json.addProperty("ascending", ascending);
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                new GsonBuilder().setPrettyPrinting().create().toJson(json, writer);
            }
        } catch (IOException e) {
            Constants.LOG.warn("Failed to write controller list preferences", e);
        }
    }

    private static Path prefsPath() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.gameDirectory == null) {
            return null;
        }
        return minecraft.gameDirectory.toPath().resolve("config").resolve("sophisticatedextras-controller-list.json");
    }
}
