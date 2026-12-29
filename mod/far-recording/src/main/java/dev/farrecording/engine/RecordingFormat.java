package dev.farrecording.engine;

import java.util.zip.CRC32;

/**
 * Binary container specification for .frr (Far Recording Replay) files.
 *
 * File Layout:
 *   [Header: 32 bytes]
 *     - 4B Magic: 0x46525231 ("FRR1")
 *     - 2B Format Version (1)
 *     - 2B Flags (bit 0 = zlib compressed payload)
 *     - 8B Start Epoch Millis
 *     - 2B Recorded Distance Chunks (2..32)
 *     - 2B Gameplay Render Distance Chunks (2..32)
 *     - 2B Server View Distance Limit (observed)
 *     - 10B Reserved / Zero-padded
 *
 *   [Repeating Frame Stream]
 *     - 1B Frame Type
 *     - 4B Tick Offset (relative to recording start)
 *     - 4B Payload Length (bytes)
 *     - NB Payload Bytes (zlib BEST_SPEED compressed for chunk frames)
 *     - 4B CRC32 Checksum
 */
public final class RecordingFormat {
    public static final int MAGIC = 0x46525231; // "FRR1"
    public static final short FORMAT_VERSION = 1;
    public static final short FLAG_ZLIB_COMPRESSED = 1;
    public static final int HEADER_SIZE = 32;

    // Frame types (player perspective + world deltas only; no free-camera tracks)
    public static final byte FRAME_CHUNK_COLUMN = 0x01;
    public static final byte FRAME_BLOCK_UPDATE = 0x02;
    public static final byte FRAME_SECTION_UPDATE = 0x03;
    public static final byte FRAME_PLAYER_POSE = 0x04;
    public static final byte FRAME_ENTITY_SPAWN = 0x05;
    public static final byte FRAME_ENTITY_MOVE = 0x06;
    public static final byte FRAME_ENTITY_REMOVE = 0x07;
    public static final byte FRAME_TIME_SYNC = 0x08;
    public static final byte FRAME_DIMENSION_INFO = 0x09;
    public static final byte FRAME_END_MARKER = 0x7F;

    private RecordingFormat() {}

    public static int computeCrc32(byte[] data, int offset, int length) {
        CRC32 crc = new CRC32();
        crc.update(data, offset, length);
        return (int) crc.getValue();
    }
}
