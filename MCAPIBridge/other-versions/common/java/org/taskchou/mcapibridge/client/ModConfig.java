package org.taskchou.mcapibridge.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class ModConfig {

    private static final Path CONFIG_PATH = Paths.get("config", "mcapibridge.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ModConfig INSTANCE;
    private transient boolean preserveFile;

    public float customAudioVolume = 1.0f;
    public float audioSyncOffset = 0.0f;

    public static ModConfig get() {
        if (INSTANCE == null) {
            INSTANCE = load();
        }
        return INSTANCE;
    }

    public static ModConfig load() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                if (Files.size(CONFIG_PATH) > 65536) throw new IOException("Audio configuration too large");
                String json = new String(Files.readAllBytes(CONFIG_PATH), java.nio.charset.StandardCharsets.UTF_8);
                ModConfig config = GSON.fromJson(json, ModConfig.class);
                if (config != null) {
                    config.customAudioVolume = Float.isFinite(config.customAudioVolume)
                            ? Math.max(0f, Math.min(1f, config.customAudioVolume)) : 1f;
                    config.audioSyncOffset = Float.isFinite(config.audioSyncOffset)
                            ? Math.max(-5f, Math.min(5f, config.audioSyncOffset)) : 0f;
                    INSTANCE = config;
                    return config;
                }
                throw new IOException("Empty audio configuration");
            }
        } catch (Exception e) {
            // Keep the original file available for manual recovery.
            System.err.println("[MCAPIBridge] Invalid audio settings. Using defaults for this session.");
            INSTANCE = new ModConfig();
            INSTANCE.preserveFile = true;
            return INSTANCE;
        }
        INSTANCE = new ModConfig();
        INSTANCE.save();
        return INSTANCE;
    }

    public void save() {
        if (preserveFile) return;
        try {
            var directory = CONFIG_PATH.getParent();
            Files.createDirectories(directory);
            String json = GSON.toJson(this);
            var staged = Files.createTempFile(directory, "mcapibridge-", ".tmp");
            try {
                Files.write(staged, json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                try {
                    Files.move(staged, CONFIG_PATH, java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                    Files.move(staged, CONFIG_PATH, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(staged);
            }
        } catch (IOException e) {
            System.out.println("[MCAPIBridge] Failed to save config: " + e.getMessage());
        }
    }

    public void setCustomAudioVolume(float volume) {
        this.customAudioVolume = Float.isFinite(volume) ? Math.max(0f, Math.min(1f, volume)) : 1f;
        save();
    }
}
