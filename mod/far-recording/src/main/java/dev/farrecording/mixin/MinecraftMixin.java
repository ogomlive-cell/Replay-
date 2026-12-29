package dev.farrecording.mixin;

import dev.farrecording.FarRecordingMod;
import dev.farrecording.engine.FarRecordingManager;
import dev.farrecording.engine.ReplayPlaybackController;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Guarantees clean flush and finalization of .frr replay files on exit, crash,
 * or sudden Android process teardown via PojavLauncher.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Inject(method = "close", at = @At("HEAD"))
    private void farrecording$safeClose(CallbackInfo ci) {
        FarRecordingManager mgr = FarRecordingMod.getRecordingManager();
        if (mgr != null && mgr.isRecording()) {
            mgr.stopRecording("Minecraft closing");
        }
        ReplayPlaybackController replay = FarRecordingMod.getReplayController();
        if (replay != null && replay.isPlaying()) {
            replay.stopPlayback((Minecraft) (Object) this);
        }
    }
}
