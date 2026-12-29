package dev.farrecording.gui;

import dev.farrecording.config.FarRecordingConfig;
import dev.farrecording.engine.FarRecordingManager;
import dev.farrecording.engine.ReplayMetadata;
import dev.farrecording.engine.ReplayPlaybackController;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Matching dark-purple Saved Replays browser screen.
 * Allows launching player-perspective replay playback at the recorded chunk distance
 * (with Iris shader compatibility) or deleting stored .frr archives.
 */
public final class ReplayListScreen extends Screen {
    private final Screen parent;
    private final FarRecordingConfig config;
    private final FarRecordingManager manager;
    private final ReplayPlaybackController replayController;

    private List<ReplayMetadata> replays;
    private int selectedIndex = 0;
    private int panelX, panelY, panelW, panelH;

    public ReplayListScreen(
            Screen parent,
            FarRecordingConfig config,
            FarRecordingManager manager,
            ReplayPlaybackController replayController
    ) {
        super(Component.translatable("screen.farrecording.replays"));
        this.parent = parent;
        this.config = config;
        this.manager = manager;
        this.replayController = replayController;
        this.replays = manager.listReplays();
    }

    @Override
    protected void init() {
        super.init();
        this.panelW = Math.min(440, this.width - 32);
        this.panelH = Math.min(250, this.height - 32);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0x66080410);
        NeonDrawHelper.drawNeonBox(g, panelX, panelY, panelW, panelH,
                NeonDrawHelper.PANEL_BG, NeonDrawHelper.BORDER_OUTER, NeonDrawHelper.BORDER_OUTER_GLOW);

        g.text(this.font, Component.literal("Saved Replays"), panelX + 16, panelY + 14, NeonDrawHelper.TITLE_PURPLE, true);
        g.text(this.font, Component.literal(replays.size() + " archive(s)"),
                panelX + panelW - 76, panelY + 14, NeonDrawHelper.TEXT_MUTED, false);
        g.fill(panelX + 1, panelY + 32, panelX + panelW - 1, panelY + 33, NeonDrawHelper.BORDER_OUTER);

        int listTop = panelY + 42;
        int rowH = 32;
        if (replays.isEmpty()) {
            g.centeredText(this.font,
                    Component.literal("No replays recorded yet. Press Start Recording in the main menu."),
                    panelX + panelW / 2, panelY + panelH / 2 - 4, NeonDrawHelper.TEXT_MUTED);
        } else {
            for (int i = 0; i < Math.min(5, replays.size()); i++) {
                ReplayMetadata meta = replays.get(i);
                int ry = listTop + i * (rowH + 4);
                boolean selected = i == selectedIndex;
                NeonDrawHelper.drawNeonBox(
                        g, panelX + 12, ry, panelW - 24, rowH,
                        selected ? NeonDrawHelper.ROW_BG_HOVER : NeonDrawHelper.ROW_BG,
                        selected ? NeonDrawHelper.BORDER_BRIGHT : NeonDrawHelper.BORDER_SUBTLE,
                        selected ? NeonDrawHelper.BORDER_OUTER_GLOW : 0
                );
                g.text(this.font, Component.literal(meta.displayName), panelX + 20, ry + 6, NeonDrawHelper.TEXT_WHITE, false);
                String info = meta.worldName + " \u2022 " + meta.recordedDistanceChunks + "ch \u2022 " + meta.getFormattedDuration() + " \u2022 " + meta.getFormattedSize();
                g.text(this.font, Component.literal(info), panelX + 20, ry + 18, NeonDrawHelper.TEXT_MUTED, false);
            }
        }

        int btmY = panelY + panelH - 36;
        NeonDrawHelper.drawNeonBox(g, panelX + 12, btmY, 110, 24, NeonDrawHelper.ACCENT_VIOLET, NeonDrawHelper.BORDER_BRIGHT, 0);
        g.centeredText(this.font, Component.literal("Play Replay"), panelX + 67, btmY + 8, NeonDrawHelper.TEXT_WHITE);

        NeonDrawHelper.drawNeonBox(g, panelX + 128, btmY, 110, 24, NeonDrawHelper.ROW_BG, NeonDrawHelper.BORDER_SUBTLE, 0);
        g.centeredText(this.font, Component.literal("Delete"), panelX + 183, btmY + 8, NeonDrawHelper.TEXT_WHITE);

        NeonDrawHelper.drawNeonBox(g, panelX + panelW - 96, btmY, 84, 24, NeonDrawHelper.INPUT_BG, NeonDrawHelper.BORDER_SUBTLE, 0);
        g.centeredText(this.font, Component.literal("Back"), panelX + panelW - 54, btmY + 8, NeonDrawHelper.TEXT_MUTED);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        double mouseX = event.x();
        double mouseY = event.y();

        int listTop = panelY + 42;
        int rowH = 32;
        for (int i = 0; i < Math.min(5, replays.size()); i++) {
            int ry = listTop + i * (rowH + 4);
            if (mouseX >= panelX + 12 && mouseX <= panelX + panelW - 12 && mouseY >= ry && mouseY <= ry + rowH) {
                selectedIndex = i;
                return true;
            }
        }

        int btmY = panelY + panelH - 36;
        if (mouseX >= panelX + 12 && mouseX <= panelX + 122 && mouseY >= btmY && mouseY <= btmY + 24) {
            if (!replays.isEmpty() && this.minecraft != null) {
                replayController.startPlayback(this.minecraft, replays.get(selectedIndex));
                this.minecraft.gui.setScreen(null);
            }
            return true;
        }
        if (mouseX >= panelX + 128 && mouseX <= panelX + 238 && mouseY >= btmY && mouseY <= btmY + 24) {
            if (!replays.isEmpty()) {
                manager.deleteReplay(replays.get(selectedIndex));
                replays = manager.listReplays();
                selectedIndex = Math.max(0, Math.min(selectedIndex, replays.size() - 1));
            }
            return true;
        }
        if (mouseX >= panelX + panelW - 96 && mouseX <= panelX + panelW - 12 && mouseY >= btmY && mouseY <= btmY + 24) {
            onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(parent);
        }
    }
}
