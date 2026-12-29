package dev.farrecording.engine;

/**
 * Lightweight sidecar metadata (.meta.json) paired with each .frr replay archive.
 * Enables instant listing in Open Replays without scanning large binary files.
 */
public final class ReplayMetadata {
    public String id;
    public String displayName;
    public String worldName;
    public String dimensionId;
    public long createdAtEpochMs;
    public long durationTicks;
    public int recordedDistanceChunks;
    public int gameplayRenderDistanceChunks;
    public int serverViewDistanceLimit;
    public int uniqueChunksCaptured;
    public int blockChangesRecorded;
    public int entityFramesRecorded;
    public long fileSizeBytes;
    public String fileName;
    public String minecraftVersion = "26.2";
    public boolean playerPerspectiveOnly = true;

    public String getFormattedSize() {
        double mb = fileSizeBytes / (1024.0 * 1024.0);
        if (mb < 0.05 && fileSizeBytes > 0) {
            return String.format("%.1f KB", fileSizeBytes / 1024.0);
        }
        return String.format("%.1f MB", mb);
    }

    public String getFormattedDuration() {
        long seconds = durationTicks / 20L;
        long mins = seconds / 60L;
        long secs = seconds % 60L;
        return String.format("%d:%02d", mins, secs);
    }
}
