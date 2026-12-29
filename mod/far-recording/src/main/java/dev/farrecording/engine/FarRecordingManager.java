package dev.farrecording.engine;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.farrecording.FarRecordingMod;
import dev.farrecording.config.FarRecordingConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Core recording engine for Far Recording (Minecraft 26.2).
 *
 * Design principles:
 *  - Player perspective ONLY (no free camera, camera paths, or keyframing).
 *  - Non-blocking background I/O thread with bounded queue so low-end Android
 *    devices never stall the main render thread or trigger OutOfMemoryError.
 *  - Strictly respects server view-distance limits; never displays chunks as
 *    recorded unless real packet bytes were received and written to disk.
 *  - Gameplay render distance stays low (default 2 chunks) while capturing up
 *    to 32 chunks of distant terrain sent by the server or local integrated world.
 */
public final class FarRecordingManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter NAME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").withZone(ZoneId.systemDefault());

    private final FarRecordingConfig config;
    private final Path replaysDir;
    private final Path cacheDir;

    private final AtomicBoolean recording = new AtomicBoolean(false);
    private final AtomicInteger observedServerViewDistance = new AtomicInteger(0);
    private final AtomicInteger capturedChunksInRadius = new AtomicInteger(0);
    private final AtomicInteger blockChangesRecorded = new AtomicInteger(0);
    private final AtomicInteger entityFramesRecorded = new AtomicInteger(0);
    private final AtomicLong storageBytesUsed = new AtomicLong(0L);
    private final AtomicLong startTick = new AtomicLong(0L);
    private final AtomicLong currentTickOffset = new AtomicLong(0L);

    private volatile String statusLabel = "Not Recording";
    private volatile int savedOriginalRenderDistance = -1;
    private volatile int activeCenterChunkX = 0;
    private volatile int activeCenterChunkZ = 0;

    private ChunkDiskCache diskCache;
    private DataOutputStream replayOut;
    private Path currentReplayPath;
    private Path currentMetaPath;
    private ReplayMetadata currentMeta;

    private BlockingQueue<QueuedFrame> writeQueue;
    private ExecutorService ioExecutor;
    private volatile boolean workerRunning = false;

    private record QueuedFrame(byte type, int tickOffset, int chunkX, int chunkZ, byte[] payload) {}

    public FarRecordingManager(FarRecordingConfig config) {
        this.config = config;
        Path gameDir = FabricLoader.getInstance().getGameDir();
        this.replaysDir = gameDir.resolve("farrecording").resolve("replays");
        this.cacheDir = gameDir.resolve("farrecording").resolve("cache");
        try {
            Files.createDirectories(replaysDir);
            Files.createDirectories(cacheDir);
        } catch (IOException e) {
            FarRecordingMod.LOGGER.error("Failed to create farrecording directories", e);
        }
    }

    public Path getReplaysDir() {
        return replaysDir;
    }

    public boolean isRecording() {
        return recording.get();
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public int getObservedServerViewDistance() {
        return observedServerViewDistance.get();
    }

    public void setObservedServerViewDistance(int radius) {
        int clamped = Math.max(0, Math.min(32, radius));
        observedServerViewDistance.set(clamped);
    }

    /**
     * Effective chunk recording cap considering both user setting and server view distance.
     */
    public int getEffectiveRecordingLimit() {
        int serverLimit = observedServerViewDistance.get();
        if (serverLimit > 0) {
            return Math.min(config.recordingDistance, serverLimit);
        }
        return config.recordingDistance;
    }

    public int getCapturedChunkRadius() {
        return capturedChunksInRadius.get();
    }

    public int getUniqueCapturedChunks() {
        return diskCache != null ? diskCache.getCapturedChunkCount() : 0;
    }

    public double getStorageUsedMb() {
        return storageBytesUsed.get() / (1024.0 * 1024.0);
    }

    public boolean startRecording(Minecraft client) {
        if (!config.enabled || recording.get() || client.player == null || client.level == null) {
            return false;
        }
        if (FarRecordingMod.getReplayController().isPlaying()) {
            statusLabel = "Stop Replay First";
            return false;
        }

        try {
            String stamp = NAME_FMT.format(Instant.now());
            String replayId = "fr_" + stamp;
            this.currentReplayPath = replaysDir.resolve(replayId + ".frr");
            this.currentMetaPath = replaysDir.resolve(replayId + ".meta.json");
            Path sessionCache = cacheDir.resolve(replayId + ".chunks.bin");

            this.diskCache = new ChunkDiskCache(
                    sessionCache,
                    config.maxMemoryCachedChunks,
                    config.compressionLevel,
                    config.maxDiskCacheMb
            );

            this.replayOut = new DataOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(currentReplayPath), 32768)
            );

            // Write 32-byte FRR1 binary header
            long startEpoch = System.currentTimeMillis();
            replayOut.writeInt(RecordingFormat.MAGIC);
            replayOut.writeShort(RecordingFormat.FORMAT_VERSION);
            replayOut.writeShort(RecordingFormat.FLAG_ZLIB_COMPRESSED);
            replayOut.writeLong(startEpoch);
            replayOut.writeShort((short) config.recordingDistance);
            replayOut.writeShort((short) config.gameplayRenderDistance);
            replayOut.writeShort((short) observedServerViewDistance.get());
            replayOut.write(new byte[10]); // reserved

            this.storageBytesUsed.set(RecordingFormat.HEADER_SIZE);
            this.capturedChunksInRadius.set(0);
            this.blockChangesRecorded.set(0);
            this.entityFramesRecorded.set(0);
            this.startTick.set(client.level.getGameTime());
            this.currentTickOffset.set(0L);

            LocalPlayer player = client.player;
            ChunkPos cp = player.chunkPosition();
            this.activeCenterChunkX = cp.x();
            this.activeCenterChunkZ = cp.z();

            String worldName = client.getCurrentServer() != null
                    ? client.getCurrentServer().name
                    : (client.getSingleplayerServer() != null
                        ? client.getSingleplayerServer().getWorldData().getLevelName()
                        : "Singleplayer World");

            this.currentMeta = new ReplayMetadata();
            currentMeta.id = replayId;
            currentMeta.displayName = "Recording " + stamp.replace('_', ' ');
            currentMeta.worldName = worldName;
            currentMeta.dimensionId = client.level.dimension().identifier().toString();
            currentMeta.createdAtEpochMs = startEpoch;
            currentMeta.recordedDistanceChunks = config.recordingDistance;
            currentMeta.gameplayRenderDistanceChunks = config.gameplayRenderDistance;
            currentMeta.serverViewDistanceLimit = observedServerViewDistance.get();
            currentMeta.fileName = currentReplayPath.getFileName().toString();
            currentMeta.playerPerspectiveOnly = true;

            // Remember player's original render distance so gameplay drops cleanly to 2 chunks
            savedOriginalRenderDistance = client.options.renderDistance().get();

            // Launch single bounded background I/O worker
            this.writeQueue = new ArrayBlockingQueue<>(config.maxPendingWritePackets);
            this.workerRunning = true;
            this.ioExecutor = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "frr-io-worker");
                t.setDaemon(true);
                t.setPriority(Thread.NORM_PRIORITY - 1);
                return t;
            });
            this.ioExecutor.submit(this::runIoWorker);

            this.recording.set(true);
            this.statusLabel = "Recording";

            // Emit initial dimension header frame
            byte[] dimBytes = currentMeta.dimensionId.getBytes(StandardCharsets.UTF_8);
            enqueueFrame(RecordingFormat.FRAME_DIMENSION_INFO, 0, cp.x(), cp.z(), dimBytes);

            FarRecordingMod.LOGGER.info(
                    "Started recording {} (target={}ch, gameplay={}ch, serverLimit={}ch)",
                    replayId, config.recordingDistance, config.gameplayRenderDistance, observedServerViewDistance.get()
            );
            return true;
        } catch (IOException e) {
            FarRecordingMod.LOGGER.error("Failed to start recording", e);
            statusLabel = "Write Error";
            cleanupResources();
            return false;
        }
    }

    public void stopRecording(String reason) {
        if (!recording.compareAndSet(true, false)) {
            return;
        }
        statusLabel = "Saving...";
        workerRunning = false;

        if (ioExecutor != null) {
            ioExecutor.shutdown();
            try {
                if (!ioExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                    ioExecutor.shutdownNow();
                }
            } catch (InterruptedException ignored) {
                ioExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
            ioExecutor = null;
        }

        // Write end marker & finalize file
        try {
            if (replayOut != null) {
                replayOut.writeByte(RecordingFormat.FRAME_END_MARKER);
                replayOut.writeInt((int) currentTickOffset.get());
                replayOut.writeInt(0);
                replayOut.writeInt(0);
                replayOut.flush();
                replayOut.close();
                replayOut = null;
            }
            if (currentMeta != null && currentMetaPath != null && currentReplayPath != null) {
                currentMeta.durationTicks = currentTickOffset.get();
                currentMeta.uniqueChunksCaptured = diskCache != null ? diskCache.getCapturedChunkCount() : 0;
                currentMeta.blockChangesRecorded = blockChangesRecorded.get();
                currentMeta.entityFramesRecorded = entityFramesRecorded.get();
                currentMeta.fileSizeBytes = Files.exists(currentReplayPath) ? Files.size(currentReplayPath) : 0L;
                currentMeta.serverViewDistanceLimit = observedServerViewDistance.get();
                try (Writer writer = Files.newBufferedWriter(currentMetaPath, StandardCharsets.UTF_8)) {
                    GSON.toJson(currentMeta, writer);
                }
            }
        } catch (IOException e) {
            FarRecordingMod.LOGGER.error("Error finalizing replay file", e);
        }

        cleanupResources();
        savedOriginalRenderDistance = -1;
        statusLabel = "Not Recording";
        FarRecordingMod.LOGGER.info("Stopped recording ({})", reason);
    }

    public void tickPlayerSample(Minecraft client) {
        if (!recording.get() || client.player == null || client.level == null) {
            return;
        }
        long offset = Math.max(0L, client.level.getGameTime() - startTick.get());
        currentTickOffset.set(offset);

        LocalPlayer p = client.player;
        ChunkPos cp = p.chunkPosition();
        activeCenterChunkX = cp.x();
        activeCenterChunkZ = cp.z();

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(40);
            DataOutputStream dos = new DataOutputStream(baos);
            dos.writeDouble(p.getX());
            dos.writeDouble(p.getY());
            dos.writeDouble(p.getZ());
            dos.writeFloat(p.getYRot());
            dos.writeFloat(p.getXRot());
            dos.writeFloat(p.getYHeadRot());
            dos.writeBoolean(p.onGround());
            dos.writeBoolean(p.isCrouching());
            enqueueFrame(RecordingFormat.FRAME_PLAYER_POSE, (int) offset, cp.x(), cp.z(), baos.toByteArray());
        } catch (IOException ignored) {
        }
    }

    /**
     * Called from ClientPacketListenerMixin when real chunk data arrives from the server.
     * Drops packets outside the player's configured recordingDistance to stay strictly within budget.
     */
    public void onChunkPacketReceived(int chunkX, int chunkZ, byte[] rawChunkData) {
        if (!recording.get() || rawChunkData == null || rawChunkData.length == 0) {
            return;
        }
        int dist = Math.max(Math.abs(chunkX - activeCenterChunkX), Math.abs(chunkZ - activeCenterChunkZ));
        if (dist > config.recordingDistance) {
            return;
        }
        enqueueFrame(RecordingFormat.FRAME_CHUNK_COLUMN, (int) currentTickOffset.get(), chunkX, chunkZ, rawChunkData);
    }

    public void onBlockUpdateReceived(BlockPos pos, int rawStateId) {
        if (!recording.get()) return;
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(16);
            DataOutputStream dos = new DataOutputStream(baos);
            dos.writeLong(pos.asLong());
            dos.writeInt(rawStateId);
            blockChangesRecorded.incrementAndGet();
            enqueueFrame(
                    RecordingFormat.FRAME_BLOCK_UPDATE,
                    (int) currentTickOffset.get(),
                    pos.getX() >> 4,
                    pos.getZ() >> 4,
                    baos.toByteArray()
            );
        } catch (IOException ignored) {
        }
    }

    public void onEntitySnapshotReceived(int entityId, double x, double y, double z, float yaw, float pitch, byte frameType) {
        if (!recording.get()) return;
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(36);
            DataOutputStream dos = new DataOutputStream(baos);
            dos.writeInt(entityId);
            dos.writeDouble(x);
            dos.writeDouble(y);
            dos.writeDouble(z);
            dos.writeFloat(yaw);
            dos.writeFloat(pitch);
            entityFramesRecorded.incrementAndGet();
            enqueueFrame(frameType, (int) currentTickOffset.get(), ((int) x) >> 4, ((int) z) >> 4, baos.toByteArray());
        } catch (IOException ignored) {
        }
    }

    public void onTimeSyncReceived(long gameTime, long dayTime) {
        if (!recording.get()) return;
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(16);
            DataOutputStream dos = new DataOutputStream(baos);
            dos.writeLong(gameTime);
            dos.writeLong(dayTime);
            enqueueFrame(RecordingFormat.FRAME_TIME_SYNC, (int) currentTickOffset.get(), 0, 0, baos.toByteArray());
        } catch (IOException ignored) {
        }
    }

    private void enqueueFrame(byte type, int tickOffset, int cx, int cz, byte[] payload) {
        BlockingQueue<QueuedFrame> q = writeQueue;
        if (q == null) return;
        // Non-blocking offer protects low-end Android render thread from ever stalling
        if (!q.offer(new QueuedFrame(type, tickOffset, cx, cz, payload))) {
            // Drop oldest transient pose frame if saturated rather than throwing or blocking
            if (type == RecordingFormat.FRAME_PLAYER_POSE || type == RecordingFormat.FRAME_ENTITY_MOVE) {
                q.poll();
                q.offer(new QueuedFrame(type, tickOffset, cx, cz, payload));
            }
        }
    }

    private void runIoWorker() {
        while (workerRunning || (writeQueue != null && !writeQueue.isEmpty())) {
            try {
                QueuedFrame frame = writeQueue.poll(100, TimeUnit.MILLISECONDS);
                if (frame == null) continue;
                writeFrameToDisk(frame);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void writeFrameToDisk(QueuedFrame frame) {
        if (replayOut == null || diskCache == null) return;
        try {
            byte[] payloadToWrite = frame.payload();
            if (frame.type() == RecordingFormat.FRAME_CHUNK_COLUMN) {
                // Persist compressed chunk to disk cache so we only count genuinely captured chunks
                if (!diskCache.storeChunk(frame.chunkX(), frame.chunkZ(), frame.payload())) {
                    return;
                }
                int radius = Math.min(
                        config.recordingDistance,
                        diskCache.getMaxCapturedRadiusAround(activeCenterChunkX, activeCenterChunkZ)
                );
                capturedChunksInRadius.set(radius);
                payloadToWrite = diskCache.compress(frame.payload());
            }

            int crc = RecordingFormat.computeCrc32(payloadToWrite, 0, payloadToWrite.length);
            replayOut.writeByte(frame.type());
            replayOut.writeInt(frame.tickOffset());
            replayOut.writeInt(payloadToWrite.length);
            replayOut.write(payloadToWrite);
            replayOut.writeInt(crc);

            storageBytesUsed.addAndGet(13L + payloadToWrite.length);
        } catch (IOException e) {
            FarRecordingMod.LOGGER.warn("Failed writing replay frame type {}", frame.type(), e);
        }
    }

    private void cleanupResources() {
        if (diskCache != null) {
            diskCache.close();
            diskCache = null;
        }
        writeQueue = null;
    }

    public int getActiveGameplayRenderDistanceOverride() {
        if (recording.get() && config.enabled) {
            return config.gameplayRenderDistance;
        }
        return -1;
    }

    public int getSavedOriginalRenderDistance() {
        return savedOriginalRenderDistance;
    }

    public List<ReplayMetadata> listReplays() {
        List<ReplayMetadata> results = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(replaysDir, "*.meta.json")) {
            for (Path metaFile : stream) {
                try (Reader reader = Files.newBufferedReader(metaFile, StandardCharsets.UTF_8)) {
                    ReplayMetadata meta = GSON.fromJson(reader, ReplayMetadata.class);
                    if (meta != null && meta.fileName != null && Files.exists(replaysDir.resolve(meta.fileName))) {
                        results.add(meta);
                    }
                } catch (Exception e) {
                    FarRecordingMod.LOGGER.warn("Skipping unreadable replay metadata: {}", metaFile, e);
                }
            }
        } catch (IOException e) {
            FarRecordingMod.LOGGER.error("Failed to enumerate replays directory", e);
        }
        results.sort(Comparator.comparingLong((ReplayMetadata m) -> m.createdAtEpochMs).reversed());
        return results;
    }

    public boolean deleteReplay(ReplayMetadata meta) {
        if (meta == null || meta.id == null) return false;
        try {
            boolean deleted = false;
            if (meta.fileName != null) {
                deleted = Files.deleteIfExists(replaysDir.resolve(meta.fileName));
            }
            Files.deleteIfExists(replaysDir.resolve(meta.id + ".meta.json"));
            return deleted;
        } catch (IOException e) {
            FarRecordingMod.LOGGER.error("Failed to delete replay {}", meta.id, e);
            return false;
        }
    }

    public boolean deleteLatestReplay() {
        List<ReplayMetadata> all = listReplays();
        return !all.isEmpty() && deleteReplay(all.get(0));
    }

    public void shutdown() {
        if (recording.get()) {
            stopRecording("Client shutdown");
        }
    }
}
