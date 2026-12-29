package dev.farrecording.mixin;

import dev.farrecording.FarRecordingMod;
import dev.farrecording.engine.ReplayPlaybackController;
import net.minecraft.client.multiplayer.ClientChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Expands client chunk cache radius during replay reconstruction so replays
 * display up to the recorded chunk distance (e.g. 32 chunks), while keeping
 * active gameplay heap footprint tightly bounded during recording.
 */
@Mixin(ClientChunkCache.class)
public abstract class ClientChunkCacheMixin {

    @ModifyVariable(method = "updateViewRadius", at = @At("HEAD"), argsOnly = true)
    private int farrecording$adjustChunkCacheRadius(int requestedRadius) {
        ReplayPlaybackController replay = FarRecordingMod.getReplayController();
        if (replay != null && replay.isPlaying()) {
            int replayDist = replay.getReplayRenderDistanceOverride();
            if (replayDist >= 2) {
                return Math.max(requestedRadius, Math.min(32, replayDist));
            }
        }
        return requestedRadius;
    }
}
