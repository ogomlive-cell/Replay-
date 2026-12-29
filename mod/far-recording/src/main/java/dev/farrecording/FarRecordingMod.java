package dev.farrecording;

import com.mojang.blaze3d.platform.InputConstants;
import dev.farrecording.config.FarRecordingConfig;
import dev.farrecording.engine.FarRecordingManager;
import dev.farrecording.engine.ReplayPlaybackController;
import dev.farrecording.gui.FarRecordingScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Far Recording — Minecraft 26.2 Fabric client entrypoint.
 * Built for PojavLauncher and low-end Android devices.
 */
public final class FarRecordingMod implements ClientModInitializer {
    public static final String MOD_ID = "farrecording";
    public static final String MOD_NAME = "Far Recording";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final KeyMapping.Category KEY_CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "controls"));

    public static KeyMapping openMenuKey;

    private static FarRecordingConfig config;
    private static FarRecordingManager recordingManager;
    private static ReplayPlaybackController replayController;

    @Override
    public void onInitializeClient() {
        config = FarRecordingConfig.load();
        recordingManager = new FarRecordingManager(config);
        replayController = new ReplayPlaybackController(config, recordingManager.getReplaysDir());

        // Register configurable keybind (default: F) in Minecraft Controls
        openMenuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.farrecording.open_menu",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F,
                KEY_CATEGORY
        ));

        // Handle keybind press during gameplay
        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);

        // Handle world join/leave lifecycle (auto-record & safe flush)
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (config.enabled && config.autoRecord && !replayController.isPlaying()) {
                client.execute(() -> {
                    if (!recordingManager.isRecording()) {
                        recordingManager.startRecording(client);
                    }
                });
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (recordingManager.isRecording()) {
                recordingManager.stopRecording("Disconnected from world");
            }
            if (replayController.isPlaying()) {
                replayController.stopPlayback(client);
            }
        });

        // Guarantee safe disk flush on exit or Android app shutdown
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            recordingManager.shutdown();
            replayController.shutdown();
            config.save();
        });

        LOGGER.info("[Far Recording] Initialized for Minecraft 26.2 (PojavLauncher low-RAM profile)");
    }

    private void onClientTick(Minecraft client) {
        if (client.player == null) {
            while (openMenuKey.consumeClick()) {
                // Drain queued presses while outside a world
            }
            return;
        }

        while (openMenuKey.consumeClick()) {
            if (client.gui.screen() instanceof FarRecordingScreen) {
                client.gui.setScreen(null);
            } else if (client.gui.screen() == null) {
                client.gui.setScreen(new FarRecordingScreen(config, recordingManager, replayController));
            }
        }

        if (recordingManager.isRecording()) {
            recordingManager.tickPlayerSample(client);
        } else if (replayController.isPlaying()) {
            replayController.tickPlayback(client);
        }
    }

    public static FarRecordingConfig getConfig() {
        return config;
    }

    public static FarRecordingManager getRecordingManager() {
        return recordingManager;
    }

    public static ReplayPlaybackController getReplayController() {
        return replayController;
    }
}
