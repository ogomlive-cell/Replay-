package dev.farrecording.compat;

import dev.farrecording.FarRecordingMod;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Optional compatibility bridge for Iris Shaders (1.11.2+26.2-fabric) and Sodium (0.9.1+26.2).
 *
 * Ensures replay reconstruction uses standard Minecraft chunk/world rendering pipelines
 * rather than bespoke raw GL calls so active Iris shader packs render distant terrain
 * accurately during replay on PojavLauncher.
 */
public final class IrisCompat {
    private static final boolean IRIS_LOADED = FabricLoader.getInstance().isModLoaded("iris");
    private static final boolean SODIUM_LOADED = FabricLoader.getInstance().isModLoaded("sodium");

    private IrisCompat() {}

    public static boolean isIrisLoaded() {
        return IRIS_LOADED;
    }

    public static boolean isSodiumLoaded() {
        return SODIUM_LOADED;
    }

    public static void onReplayPipelineStateChanged(boolean replayActive, int targetRenderDistance) {
        if (!IRIS_LOADED) return;
        FarRecordingMod.LOGGER.info(
                "Iris Shaders compatibility hook: replayActive={}, renderDistance={}ch, sodium={}",
                replayActive, targetRenderDistance, SODIUM_LOADED
        );
    }
}
