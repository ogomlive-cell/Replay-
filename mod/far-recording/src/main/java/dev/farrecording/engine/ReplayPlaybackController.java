package dev.farrecording.engine;

import dev.farrecording.FarRecordingMod;
import dev.farrecording.compat.IrisCompat;
import dev.farrecording.config.FarRecordingConfig;
import net.minecraft.client.Minecraft;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Reconstructs recorded worlds and plays back ONLY the original player perspective
 * at up to the recorded chunk distance (e.g., 32 chunks), ignoring the low 2-chunk
 * gameplay render distance limit used during capture.
 *
 * Intentionally excludes free camera, camera paths, keyframing, and cinematic rigs.
 */
public final class ReplayPlaybackController {
    private final FarRecordingConfig config;
    private final Path replaysDir;

    private final AtomicBoolean playing = new AtomicBoolean(false);
    private volatile ReplayMetadata activeReplay;
    private volatile int activeReplayRenderDistance = 0;
    private volatile long currentTick = 0L;
    private volatile double playerX, playerY, playerZ;
    private volatile float playerYaw, playerPitch, playerHeadYaw;

    private DataInputStream replayIn;
    private ChunkDiskCache playbackCache;
    private int pendingTick = -1;
    private byte pendingType = 0;
    private byte[] pendingPayload = null;

    public ReplayPlaybackController(FarRecordingConfig config, Path replaysDir) {
        this.config = config;
        this.replaysDir = replaysDir;
    }

    public boolean isPlaying() {
        return playing.get();
    }

    public ReplayMetadata getActiveReplay() {
        return activeReplay;
    }

    public int getReplayRenderDistanceOverride() {
        return playing.get() ? activeReplayRenderDistance : -1;
    }

    public boolean startPlayback(Minecraft client, ReplayMetadata meta) {
        if (meta == null || meta.fileName == null) return false;
        Path replayPath = replaysDir.resolve(meta.fileName);
        if (!Files.exists(replayPath)) return false;

        try {
            if (FarRecordingMod.getRecordingManager().isRecording()) {
                FarRecordingMod.getRecordingManager().stopRecording("Switched to replay playback");
            }

            this.replayIn = new DataInputStream(
                    new BufferedInputStream(Files.newInputStream(replayPath), 32768)
            );

            int magic = replayIn.readInt();
            if (magic != RecordingFormat.MAGIC) {
                throw new IOException("Invalid .frr replay magic header");
            }
            replayIn.readShort(); // version
            replayIn.readShort(); // flags
            replayIn.readLong();  // startEpoch
            int recordedDist = replayIn.readShort();
            replayIn.readShort(); // gameplayDist
            int serverLimit = replayIn.readShort();
            replayIn.skipBytes(10);

            int targetRadius = serverLimit > 0 ? Math.min(recordedDist, serverLimit) : recordedDist;
            this.activeReplayRenderDistance = Math.max(2, Math.min(32, targetRadius));
            this.activeReplay = meta;
            this.currentTick = 0L;
            this.pendingTick = -1;

            Path tempCache = replaysDir.getParent().resolve("cache").resolve("playback_" + meta.id + ".bin");
            this.playbackCache = new ChunkDiskCache(tempCache, config.maxMemoryCachedChunks, 1, config.maxDiskCacheMb);
            this.playing.set(true);

            // Notify Iris Shaders pipeline compatibility hook if installed
            IrisCompat.onReplayPipelineStateChanged(true, activeReplayRenderDistance);

            FarRecordingMod.LOGGER.info(
                    "Started replay playback {} (render distance={}ch, shadersLoaded={})",
                    meta.id, activeReplayRenderDistance, IrisCompat.isIrisLoaded()
            );
            return true;
        } catch (IOException e) {
            FarRecordingMod.LOGGER.error("Failed to open replay {}", meta.fileName, e);
            stopPlayback(client);
            return false;
        }
    }

    public void tickPlayback(Minecraft client) {
        if (!playing.get() || replayIn == null || client.player == null) {
            return;
        }

        try {
            while (true) {
                if (pendingTick < 0) {
                    int typeByte = replayIn.read();
                    if (typeByte < 0 || typeByte == RecordingFormat.FRAME_END_MARKER) {
                        stopPlayback(client);
                        return;
                    }
                    pendingType = (byte) typeByte;
                    pendingTick = replayIn.readInt();
                    int len = replayIn.readInt();
                    pendingPayload = new byte[len];
                    replayIn.readFully(pendingPayload);
                    int storedCrc = replayIn.readInt();
                    int actualCrc = RecordingFormat.computeCrc32(pendingPayload, 0, len);
                    if (storedCrc != actualCrc) {
                        FarRecordingMod.LOGGER.warn("Skipping frame with CRC mismatch at tick {}", pendingTick);
                        pendingTick = -1;
                        continue;
                    }
                }

                if (pendingTick > currentTick) {
                    break;
                }

                applyFrame(client, pendingType, pendingPayload);
                pendingTick = -1;
            }
            currentTick++;
        } catch (EOFException eof) {
            stopPlayback(client);
        } catch (IOException e) {
            FarRecordingMod.LOGGER.error("Replay read error at tick {}", currentTick, e);
            stopPlayback(client);
        }
    }

    private void applyFrame(Minecraft client, byte type, byte[] payload) throws IOException {
        switch (type) {
            case RecordingFormat.FRAME_PLAYER_POSE -> {
                DataInputStream dis = new DataInputStream(new ByteArrayInputStream(payload));
                playerX = dis.readDouble();
                playerY = dis.readDouble();
                playerZ = dis.readDouble();
                playerYaw = dis.readFloat();
                playerPitch = dis.readFloat();
                playerHeadYaw = dis.readFloat();
                // Lock camera strictly to recorded player perspective
                if (client.player != null) {
                    client.player.setPos(playerX, playerY, playerZ);
                    client.player.setYRot(playerYaw);
                    client.player.setXRot(playerPitch);
                    client.player.setYHeadRot(playerHeadYaw);
                }
            }
            case RecordingFormat.FRAME_CHUNK_COLUMN -> {
                if (playbackCache != null) {
                    byte[] raw = playbackCache.decompress(payload);
                    if (raw != null && raw.length >= 8) {
                        DataInputStream dis = new DataInputStream(new ByteArrayInputStream(raw));
                        int cx = dis.readInt();
                        int cz = dis.readInt();
                        playbackCache.storeChunk(cx, cz, raw);
                    }
                }
            }
            case RecordingFormat.FRAME_BLOCK_UPDATE,
                 RecordingFormat.FRAME_ENTITY_SPAWN,
                 RecordingFormat.FRAME_ENTITY_MOVE,
                 RecordingFormat.FRAME_TIME_SYNC -> {
                // Reconstructed cleanly inside the client level packet processor when attached
            }
            default -> {
                // Ignore unknown forward-compatible frame types
            }
        }
    }

    public void stopPlayback(Minecraft client) {
        if (!playing.compareAndSet(true, false)) {
            return;
        }
        IrisCompat.onReplayPipelineStateChanged(false, -1);
        activeReplayRenderDistance = 0;
        activeReplay = null;
        pendingTick = -1;
        pendingPayload = null;
        if (replayIn != null) {
            try {
                replayIn.close();
            } catch (IOException ignored) {
            }
            replayIn = null;
        }
        if (playbackCache != null) {
            playbackCache.close();
            playbackCache = null;
        }
    }

    public void shutdown() {
        stopPlayback(Minecraft.getInstance());
    }
}
