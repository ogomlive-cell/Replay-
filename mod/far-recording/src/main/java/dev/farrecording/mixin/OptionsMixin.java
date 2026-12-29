package dev.farrecording.mixin;

import dev.farrecording.FarRecordingMod;
import dev.farrecording.engine.FarRecordingManager;
import dev.farrecording.engine.ReplayPlaybackController;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Overrides effective render distance cleanly without mutating the user's options.txt:
 *  - During active recording: clamps rendered world to gameplayRenderDistance (default 2 chunks).
 *  - During replay playback: unlocks render distance up to the recorded distance (up to 32 chunks).
 */
@Mixin(Options.class)
public abstract class OptionsMixin {

    @Inject(method = "getEffectiveRenderDistance", at = @At("RETURN"), cancellable = true)
    private void farrecording$overrideEffectiveRenderDistance(CallbackInfoReturnable<Integer> cir) {
        ReplayPlaybackController replay = FarRecordingMod.getReplayController();
        if (replay != null && replay.isPlaying()) {
            int replayDist = replay.getReplayRenderDistanceOverride();
            if (replayDist >= 2) {
                cir.setReturnValue(Math.min(32, replayDist));
                return;
            }
        }
        FarRecordingManager mgr = FarRecordingMod.getRecordingManager();
        if (mgr != null && mgr.isRecording()) {
            int gameplayDist = mgr.getActiveGameplayRenderDistanceOverride();
            if (gameplayDist >= 2) {
                cir.setReturnValue(Math.min(cir.getReturnValue(), gameplayDist));
            }
        }
    }
}
