package dev.farrecording.engine;

import dev.farrecording.FarRecordingMod;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Low-RAM disk-backed chunk cache engineered for PojavLauncher (Android).
 *
 * Key guarantees:
 *  - Only a tiny LRU window of compressed chunk blobs stays in heap memory.
 *  - Raw chunk packets are compressed at BEST_SPEED (level 1) on the background
 *    worker thread and spilled immediately to a single sequential .chunks.bin file.
 *  - Never marks a chunk coordinate as captured until real packet bytes are written.
 */
public final class ChunkDiskCache implements AutoCloseable {
    private static final int INDEX_CHUNK_HEADER = 12; // 4B chunkX + 4B chunkZ + 4B length

    private final Path cacheFile;
    private final RandomAccessFile diskStream;
    private final int compressionLevel;
    private final long maxDiskBytes;

    // Exact set of coordinates whose real chunk data was actually written to disk
    private final Set<Long> capturedChunkKeys = ConcurrentHashMap.newKeySet();
    // Chunk coordinate -> file offset inside diskStream
    private final Map<Long, Long> diskOffsets = new ConcurrentHashMap<>();
    // Bounded hot LRU cache keeping compressed bytes for rapid replay seek
    private final Map<Long, byte[]> hotCache;
    private final AtomicLong totalBytesWritten = new AtomicLong(0L);

    private final Deflater deflater;
    private final Inflater inflater;
    private final byte[] scratchBuffer = new byte[16384];

    public ChunkDiskCache(Path cacheFile, int maxHotEntries, int compressionLevel, long maxDiskMb) throws IOException {
        this.cacheFile = cacheFile;
        this.compressionLevel = Math.max(1, Math.min(6, compressionLevel));
        this.maxDiskBytes = maxDiskMb * 1024L * 1024L;
        Files.createDirectories(cacheFile.getParent());
        this.diskStream = new RandomAccessFile(cacheFile.toFile(), "rw");
        this.diskStream.setLength(0L);
        this.deflater = new Deflater(this.compressionLevel, false);
        this.inflater = new Inflater(false);
        this.hotCache = Collections.synchronizedMap(new LinkedHashMap<>(maxHotEntries, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Long, byte[]> eldest) {
                return size() > maxHotEntries;
            }
        });
    }

    public static long packKey(int chunkX, int chunkZ) {
        return (((long) chunkX) << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    public synchronized boolean storeChunk(int chunkX, int chunkZ, byte[] rawPayload) {
        if (rawPayload == null || rawPayload.length == 0) {
            return false;
        }
        if (totalBytesWritten.get() >= maxDiskBytes) {
            return false;
        }
        try {
            byte[] compressed = compress(rawPayload);
            long key = packKey(chunkX, chunkZ);
            long writeOffset = diskStream.length();
            diskStream.seek(writeOffset);
            diskStream.writeInt(chunkX);
            diskStream.writeInt(chunkZ);
            diskStream.writeInt(compressed.length);
            diskStream.write(compressed);

            long added = INDEX_CHUNK_HEADER + compressed.length;
            totalBytesWritten.addAndGet(added);
            diskOffsets.put(key, writeOffset);
            capturedChunkKeys.add(key);
            hotCache.put(key, compressed);
            return true;
        } catch (IOException e) {
            FarRecordingMod.LOGGER.warn("Disk cache write failed for chunk ({}, {})", chunkX, chunkZ, e);
            return false;
        }
    }

    public synchronized byte[] readChunkDecompressed(int chunkX, int chunkZ) {
        long key = packKey(chunkX, chunkZ);
        byte[] compressed = hotCache.get(key);
        if (compressed == null) {
            Long offset = diskOffsets.get(key);
            if (offset == null) {
                return null;
            }
            try {
                diskStream.seek(offset + 8L); // skip chunkX, chunkZ
                int length = diskStream.readInt();
                compressed = new byte[length];
                diskStream.readFully(compressed);
                hotCache.put(key, compressed);
            } catch (IOException e) {
                FarRecordingMod.LOGGER.warn("Disk cache read failed for chunk ({}, {})", chunkX, chunkZ, e);
                return null;
            }
        }
        return decompress(compressed);
    }

    public boolean hasCaptured(int chunkX, int chunkZ) {
        return capturedChunkKeys.contains(packKey(chunkX, chunkZ));
    }

    public int getCapturedChunkCount() {
        return capturedChunkKeys.size();
    }

    /**
     * Returns the furthest Chebyshev chunk radius from the player that actually has
     * captured chunk data on disk. Never fabricates chunks beyond real data.
     */
    public int getMaxCapturedRadiusAround(int centerChunkX, int centerChunkZ) {
        int maxRadius = 0;
        for (long key : capturedChunkKeys) {
            int cx = (int) (key >> 32);
            int cz = (int) key;
            int dist = Math.max(Math.abs(cx - centerChunkX), Math.abs(cz - centerChunkZ));
            if (dist > maxRadius) {
                maxRadius = dist;
            }
        }
        return maxRadius;
    }

    public long getDiskBytesUsed() {
        return totalBytesWritten.get();
    }

    public byte[] compress(byte[] input) {
        deflater.reset();
        deflater.setInput(input);
        deflater.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(128, input.length / 2));
        while (!deflater.finished()) {
            int count = deflater.deflate(scratchBuffer);
            if (count > 0) {
                out.write(scratchBuffer, 0, count);
            }
        }
        return out.toByteArray();
    }

    public byte[] decompress(byte[] compressed) {
        inflater.reset();
        inflater.setInput(compressed);
        ByteArrayOutputStream out = new ByteArrayOutputStream(compressed.length * 2);
        try {
            while (!inflater.finished()) {
                int count = inflater.inflate(scratchBuffer);
                if (count > 0) {
                    out.write(scratchBuffer, 0, count);
                } else if (inflater.needsInput() || inflater.needsDictionary()) {
                    break;
                }
            }
        } catch (DataFormatException e) {
            FarRecordingMod.LOGGER.warn("Corrupt compressed chunk payload skipped", e);
            return null;
        }
        return out.toByteArray();
    }

    @Override
    public synchronized void close() {
        deflater.end();
        inflater.end();
        hotCache.clear();
        diskOffsets.clear();
        try {
            diskStream.close();
        } catch (IOException ignored) {
        }
        try {
            Files.deleteIfExists(cacheFile);
        } catch (IOException ignored) {
        }
    }
}
