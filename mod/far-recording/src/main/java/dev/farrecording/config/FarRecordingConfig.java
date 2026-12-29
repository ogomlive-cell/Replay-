package dev.farrecording.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.farrecording.FarRecordingMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Persistent configuration stored at config/farrecording.json.
 * Uses atomic temp-file replacement to prevent corruption on PojavLauncher.
 */
public final class FarRecordingConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("farrecording.json");

    public static final int MIN_DISTANCE = 2;
    public static final int MAX_DISTANCE = 32;

    /** Master toggle for Far Recording features. */
    public boolean enabled = true;

    /** Target distant chunk radius to capture (2..32). Capped by server view distance. */
    public int recordingDistance = 32;

    /** Local gameplay render distance enforced while actively recording (2..32). */
    public int gameplayRenderDistance = 2;

    /** Automatically start recording when joining a world or server. */
    public boolean autoRecord = false;

    /** Maximum in-memory chunk cache entries before eviction (low-RAM default for Android). */
    public int maxMemoryCachedChunks = 48;

    /** Hard ceiling for temporary disk cache size per session in MB. */
    public int maxDiskCacheMb = 512;

    /** Bounded background writer queue capacity to prevent heap spikes. */
    public int maxPendingWritePackets = 256;

    /** Zlib compression level (1 = BEST_SPEED for low-end mobile CPUs). */
    public int compressionLevel = 1;

    public void clamp() {
        recordingDistance = Math.max(MIN_DISTANCE, Math.min(MAX_DISTANCE, recordingDistance));
        gameplayRenderDistance = Math.max(MIN_DISTANCE, Math.min(MAX_DISTANCE, gameplayRenderDistance));
        maxMemoryCachedChunks = Math.max(16, Math.min(128, maxMemoryCachedChunks));
        maxDiskCacheMb = Math.max(64, Math.min(4096, maxDiskCacheMb));
        maxPendingWritePackets = Math.max(64, Math.min(1024, maxPendingWritePackets));
        compressionLevel = Math.max(1, Math.min(6, compressionLevel));
    }

    public static FarRecordingConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
                FarRecordingConfig loaded = GSON.fromJson(reader, FarRecordingConfig.class);
                if (loaded != null) {
                    loaded.clamp();
                    return loaded;
                }
            } catch (Exception e) {
                FarRecordingMod.LOGGER.warn("Failed to read farrecording.json, restoring defaults", e);
            }
        }
        FarRecordingConfig defaults = new FarRecordingConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        clamp();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Path temp = CONFIG_PATH.resolveSibling("farrecording.json.tmp");
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
            try {
                Files.move(temp, CONFIG_PATH,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, CONFIG_PATH, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            FarRecordingMod.LOGGER.error("Failed to save farrecording.json", e);
        }
    }
}
