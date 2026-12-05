package com.beigu.yunbeiuc.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import dev.architectury.platform.Platform;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class EditorModeSettings {

    private static final String FILE_NAME = "yunbeiuc_editor_mode.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public enum Mode {
        SIMPLE("simple"),
        COMPLEX("complex");

        public final String key;

        Mode(String key) {
            this.key = key;
        }
    }

    private static Mode mode = null;
    private static boolean loaded = false;

    private EditorModeSettings() {}

    public static Mode getMode() {
        if (!loaded) {
            loaded = true;
            loadFromFile();
        }
        return mode;
    }

    public static void setMode(Mode value) {
        mode = value;
        loaded = true;
        saveToFile();
    }

    private static void loadFromFile() {
        try {
            Path path = configPath();
            if (path == null || !Files.exists(path)) return;
            JsonObject obj = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), JsonObject.class);
            if (obj == null || !obj.has("editorMode")) return;
            String key = obj.get("editorMode").getAsString();
            for (Mode m : Mode.values()) {
                if (m.key.equals(key)) {
                    mode = m;
                    return;
                }
            }
        } catch (Exception | LinkageError ignored) {
        }
    }

    private static void saveToFile() {
        try {
            Path path = configPath();
            if (path == null) return;
            Files.createDirectories(path.getParent());
            JsonObject obj = new JsonObject();
            obj.addProperty("editorMode", mode == null ? "" : mode.key);
            Files.writeString(path, GSON.toJson(obj), StandardCharsets.UTF_8);
        } catch (Exception | LinkageError ignored) {
        }
    }

    private static Path configPath() {
        try {
            Path gameFolder = Platform.getGameFolder();
            return gameFolder == null ? null : gameFolder.resolve("config").resolve(FILE_NAME);
        } catch (Exception | LinkageError e) {
            return null;
        }
    }
}
