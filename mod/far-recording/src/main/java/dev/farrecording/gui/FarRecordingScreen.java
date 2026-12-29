package dev.farrecording.gui;

import dev.farrecording.FarRecordingMod;
import dev.farrecording.config.FarRecordingConfig;
import dev.farrecording.engine.FarRecordingManager;
import dev.farrecording.engine.ReplayPlaybackController;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Exact 1:1 visual recreation of the Far Recording GUI reference design
 * built strictly with Minecraft 26.2's native Screen & GuiGraphicsExtractor API.
 *
 * Includes all 11 interactive components:
 *   1. Far Recording ON/OFF toggle
 *   2. Recording Distance selector (2-32 chunks)
 *   3. Gameplay Render Distance selector (2-32 chunks)
 *   4. Auto Record toggle
 *   5. About Far Recording panel
 *   6. Recording Status readout
 *   7. Recorded Chunks counter (respects real captured data & server limits)
 *   8. Storage Used counter
 *   9. Start / Stop Recording button
 *  10. Open Replays button
 *  11. Delete Replay button (with inline confirmation overlay)
 */
public final class FarRecordingScreen extends Screen {
    private static final Identifier HEADER_ART =
            Identifier.fromNamespaceAndPath(FarRecordingMod.MOD_ID, "textures/gui/header_art.png");

    private final FarRecordingConfig config;
    private final FarRecordingManager manager;
    private final ReplayPlaybackController replayController;

    private int panelX, panelY, panelW, panelH;
    private boolean confirmDeleteOpen = false;
    private String toastMessage = null;
    private long toastExpireMs = 0L;

    public FarRecordingScreen(
            FarRecordingConfig config,
            FarRecordingManager manager,
            ReplayPlaybackController replayController
    ) {
        super(Component.translatable("screen.farrecording.title"));
        this.config = config;
        this.manager = manager;
        this.replayController = replayController;
    }

    @Override
    protected void init() {
        super.init();
        this.panelW = Math.min(460, this.width - 28);
        this.panelH = Math.min(266, this.height - 28);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        // Subtle darkened world backdrop so sunset/forest world shines through
        g.fill(0, 0, this.width, this.height, 0x55080410);

        // Main outer panel
        NeonDrawHelper.drawNeonBox(
                g, panelX, panelY, panelW, panelH,
                NeonDrawHelper.PANEL_BG,
                NeonDrawHelper.BORDER_OUTER,
                NeonDrawHelper.BORDER_OUTER_GLOW
        );

        // --- Header Zone ---
        int headerH = 54;
        g.fill(panelX + 2, panelY + 2, panelX + panelW - 2, panelY + headerH, NeonDrawHelper.HEADER_BG);

        // Anime girl & purple moon header art breaking out slightly above top edge
        int artW = 122;
        int artH = 68;
        int artX = panelX + panelW - artW - 22;
        int artY = panelY - 14;
        g.blit(RenderPipelines.GUI_TEXTURED, HEADER_ART, artX, artY, 0, 0, artW, artH, 352, 202);

        // Header divider line
        g.fill(panelX + 1, panelY + headerH, panelX + panelW - 1, panelY + headerH + 1, NeonDrawHelper.BORDER_OUTER);

        // Play icon box
        int iconBoxX = panelX + 14;
        int iconBoxY = panelY + 10;
        NeonDrawHelper.drawNeonBox(
                g, iconBoxX, iconBoxY, 34, 34,
                0xFF140924, NeonDrawHelper.BORDER_BRIGHT, NeonDrawHelper.BORDER_OUTER_GLOW
        );
        NeonDrawHelper.drawPlayTriangle(g, iconBoxX + 17, iconBoxY + 17, 7, NeonDrawHelper.TITLE_PURPLE);

        // Title & Subtitle
        g.drawString(this.font, Component.literal("Far Recording"), panelX + 58, panelY + 14, NeonDrawHelper.TITLE_PURPLE, true);
        g.drawString(this.font, Component.literal("Record your world with 32 chunks, even on low-end devices!"),
                panelX + 58, panelY + 30, NeonDrawHelper.TEXT_WHITE, false);

        // "Open with: [F]" indicator badge
        String keyLabel = FarRecordingMod.openMenuKey != null
                ? FarRecordingMod.openMenuKey.getTranslatedKeyMessage().getString().toUpperCase()
                : "F";
        int keyW = 76;
        int keyX = panelX + panelW - keyW - 12;
        int keyY = panelY + 14;
        NeonDrawHelper.drawNeonBox(g, keyX, keyY, keyW, 20, NeonDrawHelper.INPUT_BG, NeonDrawHelper.BORDER_OUTER, 0);
        g.drawString(this.font, Component.literal("Open with:"), keyX + 6, keyY + 6, NeonDrawHelper.TEXT_WHITE, false);
        NeonDrawHelper.drawNeonBox(g, keyX + 58, keyY + 3, 14, 14, 0xFF1F1135, NeonDrawHelper.BORDER_BRIGHT, 0);
        g.drawCenteredString(this.font, Component.literal(keyLabel), keyX + 65, keyY + 6, NeonDrawHelper.TEXT_WHITE);

        // --- Middle Content Split ---
        int contentTop = panelY + headerH + 8;
        int leftW = (int) (panelW * 0.635f);
        int rightX = panelX + 10 + leftW + 8;
        int rightW = panelW - 20 - leftW - 8;
        int rowH = 31;
        int rowGap = 5;

        // Row 1: Far Recording ON/OFF
        int r1Y = contentTop;
        NeonDrawHelper.drawNeonBox(g, panelX + 10, r1Y, leftW, rowH, NeonDrawHelper.ROW_BG, NeonDrawHelper.BORDER_SUBTLE, 0);
        NeonDrawHelper.drawGearIcon(g, panelX + 26, r1Y + 15, NeonDrawHelper.TITLE_PURPLE);
        g.drawString(this.font, Component.literal("Far Recording"), panelX + 42, r1Y + 11, NeonDrawHelper.TEXT_WHITE, false);
        NeonDrawHelper.drawSolidToggle(g, panelX + 10 + leftW - 50, r1Y + 6, 42, 19, config.enabled);
        g.drawString(this.font, Component.literal(config.enabled ? "ON" : "OFF"),
                panelX + 10 + leftW - (config.enabled ? 43 : 28), r1Y + 11,
                config.enabled ? NeonDrawHelper.TEXT_WHITE : NeonDrawHelper.TEXT_MUTED, false);

        // Row 2: Recording Distance
        int r2Y = r1Y + rowH + rowGap;
        NeonDrawHelper.drawNeonBox(g, panelX + 10, r2Y, leftW, rowH, NeonDrawHelper.ROW_BG, NeonDrawHelper.BORDER_SUBTLE, 0);
        NeonDrawHelper.drawCubeIcon(g, panelX + 26, r2Y + 15, NeonDrawHelper.TITLE_PURPLE);
        g.drawString(this.font, Component.literal("Recording Distance"), panelX + 42, r2Y + 6, NeonDrawHelper.TEXT_WHITE, false);
        g.drawString(this.font, Component.literal("Chunks to capture (max: 32)"), panelX + 42, r2Y + 18, NeonDrawHelper.TEXT_MUTED, false);
        drawStepper(g, panelX + 10 + leftW - 76, r2Y + 6, config.recordingDistance);

        // Row 3: Gameplay Render Distance
        int r3Y = r2Y + rowH + rowGap;
        NeonDrawHelper.drawNeonBox(g, panelX + 10, r3Y, leftW, rowH, NeonDrawHelper.ROW_BG, NeonDrawHelper.BORDER_SUBTLE, 0);
        NeonDrawHelper.drawLaptopIcon(g, panelX + 26, r3Y + 15, NeonDrawHelper.TITLE_PURPLE);
        g.drawString(this.font, Component.literal("Gameplay Render Distance"), panelX + 42, r3Y + 6, NeonDrawHelper.TEXT_WHITE, false);
        g.drawString(this.font, Component.literal("Chunks while recording"), panelX + 42, r3Y + 18, NeonDrawHelper.TEXT_MUTED, false);
        drawStepper(g, panelX + 10 + leftW - 76, r3Y + 6, config.gameplayRenderDistance);

        // Row 4: Auto Record
        int r4Y = r3Y + rowH + rowGap;
        NeonDrawHelper.drawNeonBox(g, panelX + 10, r4Y, leftW, rowH, NeonDrawHelper.ROW_BG, NeonDrawHelper.BORDER_SUBTLE, 0);
        NeonDrawHelper.drawGearIcon(g, panelX + 26, r4Y + 15, NeonDrawHelper.ACCENT_PURPLE);
        g.drawString(this.font, Component.literal("Auto Record"), panelX + 42, r4Y + 6, NeonDrawHelper.TEXT_WHITE, false);
        g.drawString(this.font, Component.literal("Start recording automatically"), panelX + 42, r4Y + 18, NeonDrawHelper.TEXT_MUTED, false);
        NeonDrawHelper.drawSolidToggle(g, panelX + 10 + leftW - 50, r4Y + 6, 42, 19, config.autoRecord);
        g.drawString(this.font, Component.literal(config.autoRecord ? "ON" : "OFF"),
                panelX + 10 + leftW - (config.autoRecord ? 43 : 28), r4Y + 11,
                config.autoRecord ? NeonDrawHelper.TEXT_WHITE : NeonDrawHelper.TEXT_MUTED, false);

        // Right Column: About Far Recording
        int aboutH = (rowH * 4) + (rowGap * 3);
        NeonDrawHelper.drawNeonBox(g, rightX, contentTop, rightW, aboutH,
                NeonDrawHelper.ABOUT_BG, NeonDrawHelper.BORDER_OUTER, NeonDrawHelper.BORDER_OUTER_GLOW);
        g.drawString(this.font, Component.literal("i  About Far Recording"), rightX + 10, contentTop + 10, NeonDrawHelper.TITLE_PURPLE, false);
        g.drawString(this.font, Component.literal("Play with low render distance"), rightX + 10, contentTop + 26, NeonDrawHelper.TEXT_WHITE, false);
        g.drawString(this.font, Component.literal("but record up to 32 chunks!"), rightX + 10, contentTop + 37, NeonDrawHelper.TEXT_WHITE, false);
        g.fill(rightX + 8, contentTop + 50, rightX + rightW - 8, contentTop + 51, NeonDrawHelper.BORDER_SUBTLE);

        String[] bullets = {
                "Gameplay: " + config.gameplayRenderDistance + " chunks",
                "Recording: " + config.recordingDistance + " chunks",
                "Replay: " + config.recordingDistance + " chunks",
                "Shaders supported"
        };
        for (int i = 0; i < bullets.length; i++) {
            int by = contentTop + 58 + i * 12;
            NeonDrawHelper.drawCheckmark(g, rightX + 10, by, NeonDrawHelper.ACCENT_PURPLE);
            g.drawString(this.font, Component.literal(bullets[i]), rightX + 22, by, NeonDrawHelper.TEXT_WHITE, false);
        }

        g.fill(rightX + 8, contentTop + 110, rightX + rightW - 8, contentTop + 111, NeonDrawHelper.BORDER_SUBTLE);
        g.drawString(this.font, Component.literal("Only your player perspective"), rightX + 10, contentTop + 116, NeonDrawHelper.TEXT_WHITE, false);
        g.drawString(this.font, Component.literal("is recorded."), rightX + 10, contentTop + 126, NeonDrawHelper.TEXT_WHITE, false);
        g.drawString(this.font, Component.literal("♥ Made for performance ♡"), rightX + 10, contentTop + 137, NeonDrawHelper.TITLE_PURPLE, false);

        // --- Bottom Status Strip ---
        int statusY = contentTop + aboutH + 7;
        int statusH = 34;
        int startBtnW = 112;
        int statusBoxW = panelW - 20 - startBtnW - 6;

        NeonDrawHelper.drawNeonBox(g, panelX + 10, statusY, statusBoxW, statusH,
                NeonDrawHelper.ROW_BG, NeonDrawHelper.BORDER_SUBTLE, 0);

        boolean active = manager.isRecording();
        int dotColor = active ? 0xFFE879F9 : NeonDrawHelper.TEXT_WHITE;
        g.fill(panelX + 20, statusY + 11, panelX + 32, statusY + 23, dotColor);
        g.drawString(this.font, Component.literal("Recording Status"), panelX + 40, statusY + 7, NeonDrawHelper.TEXT_MUTED, false);
        g.drawString(this.font, Component.literal(manager.getStatusLabel()), panelX + 40, statusY + 19,
                active ? NeonDrawHelper.TITLE_PURPLE : NeonDrawHelper.TEXT_WHITE, false);

        // Dividers
        int d1 = panelX + 10 + statusBoxW / 3 + 12;
        int d2 = d1 + statusBoxW / 3 - 4;
        g.fill(d1, statusY + 7, d1 + 1, statusY + statusH - 7, NeonDrawHelper.BORDER_SUBTLE);
        g.fill(d2, statusY + 7, d2 + 1, statusY + statusH - 7, NeonDrawHelper.BORDER_SUBTLE);

        // Recorded Chunks
        NeonDrawHelper.drawCubeIcon(g, d1 + 12, statusY + 17, NeonDrawHelper.TITLE_PURPLE);
        g.drawString(this.font, Component.literal("Recorded Chunks"), d1 + 24, statusY + 7, NeonDrawHelper.TEXT_MUTED, false);
        String chunkText = manager.getCapturedChunkRadius() + " / " + manager.getEffectiveRecordingLimit();
        g.drawString(this.font, Component.literal(chunkText), d1 + 24, statusY + 19, NeonDrawHelper.TEXT_WHITE, false);

        // Storage Used
        NeonDrawHelper.drawCylinderIcon(g, d2 + 12, statusY + 17, NeonDrawHelper.TITLE_PURPLE);
        g.drawString(this.font, Component.literal("Storage Used"), d2 + 24, statusY + 7, NeonDrawHelper.TEXT_MUTED, false);
        g.drawString(this.font, Component.literal(String.format("%.1f MB", manager.getStorageUsedMb())),
                d2 + 24, statusY + 19, NeonDrawHelper.TEXT_WHITE, false);

        // Start / Stop Recording CTA
        int btnX = panelX + 10 + statusBoxW + 6;
        NeonDrawHelper.drawNeonBox(g, btnX, statusY, startBtnW, statusH,
                active ? 0xFF9333EA : NeonDrawHelper.ACCENT_VIOLET,
                NeonDrawHelper.BORDER_BRIGHT, NeonDrawHelper.BORDER_OUTER_GLOW);
        g.drawCenteredString(this.font,
                Component.literal(active ? "■ Stop Recording" : "▶ Start Recording"),
                btnX + startBtnW / 2, statusY + 13, NeonDrawHelper.TEXT_WHITE);

        // --- Bottom Buttons Row ---
        int btmY = statusY + statusH + 6;
        int btmH = 26;
        int halfW = (panelW - 26) / 2;

        NeonDrawHelper.drawNeonBox(g, panelX + 10, btmY, halfW, btmH,
                NeonDrawHelper.ROW_BG, NeonDrawHelper.BORDER_SUBTLE, 0);
        NeonDrawHelper.drawFolderIcon(g, panelX + 10 + halfW / 2 - 42, btmY + 13, NeonDrawHelper.TEXT_WHITE);
        g.drawCenteredString(this.font, Component.literal("Open Replays"), panelX + 10 + halfW / 2 + 6, btmY + 9, NeonDrawHelper.TEXT_WHITE);

        int delX = panelX + 10 + halfW + 6;
        NeonDrawHelper.drawNeonBox(g, delX, btmY, halfW, btmH,
                NeonDrawHelper.ROW_BG, NeonDrawHelper.BORDER_SUBTLE, 0);
        NeonDrawHelper.drawTrashIcon(g, delX + halfW / 2 - 44, btmY + 13, NeonDrawHelper.TEXT_WHITE);
        g.drawCenteredString(this.font, Component.literal("Delete Replay"), delX + halfW / 2 + 6, btmY + 9, NeonDrawHelper.TEXT_WHITE);

        // Bottom hint line
        g.drawCenteredString(this.font,
                Component.literal("Press " + keyLabel + " to open this menu"),
                this.width / 2, panelY + panelH + 6, NeonDrawHelper.TITLE_PURPLE);

        // Toast notification
        if (toastMessage != null && System.currentTimeMillis() < toastExpireMs) {
            int tw = this.font.width(toastMessage) + 16;
            int tx = (this.width - tw) / 2;
            NeonDrawHelper.drawNeonBox(g, tx, panelY - 22, tw, 18, 0xEE1A0B30, NeonDrawHelper.BORDER_BRIGHT, 0);
            g.drawCenteredString(this.font, Component.literal(toastMessage), this.width / 2, panelY - 17, NeonDrawHelper.TEXT_WHITE);
        }

        // Inline delete confirmation dialog
        if (confirmDeleteOpen) {
            g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xAA07030F);
            int dw = 220, dh = 78;
            int dx = (this.width - dw) / 2;
            int dy = (this.height - dh) / 2;
            NeonDrawHelper.drawNeonBox(g, dx, dy, dw, dh, NeonDrawHelper.ABOUT_BG, NeonDrawHelper.BORDER_BRIGHT, NeonDrawHelper.BORDER_OUTER_GLOW);
            g.drawCenteredString(this.font, Component.literal("Delete latest replay?"), dx + dw / 2, dy + 16, NeonDrawHelper.TEXT_WHITE);
            NeonDrawHelper.drawNeonBox(g, dx + 20, dy + 42, 82, 22, 0xFF7E22CE, NeonDrawHelper.BORDER_BRIGHT, 0);
            g.drawCenteredString(this.font, Component.literal("Confirm"), dx + 61, dy + 49, NeonDrawHelper.TEXT_WHITE);
            NeonDrawHelper.drawNeonBox(g, dx + 118, dy + 42, 82, 22, NeonDrawHelper.INPUT_BG, NeonDrawHelper.BORDER_SUBTLE, 0);
            g.drawCenteredString(this.font, Component.literal("Cancel"), dx + 159, dy + 49, NeonDrawHelper.TEXT_MUTED);
        }
    }

    private void drawStepper(GuiGraphicsExtractor g, int x, int y, int value) {
        NeonDrawHelper.drawNeonBox(g, x, y, 18, 19, NeonDrawHelper.INPUT_BG, NeonDrawHelper.BORDER_SUBTLE, 0);
        NeonDrawHelper.drawArrowLeft(g, x + 9, y + 9, NeonDrawHelper.TEXT_WHITE);

        NeonDrawHelper.drawNeonBox(g, x + 21, y, 28, 19, NeonDrawHelper.INPUT_BG, NeonDrawHelper.BORDER_OUTER, 0);
        g.drawCenteredString(this.font, Component.literal(String.valueOf(value)), x + 35, y + 6, NeonDrawHelper.TEXT_WHITE);

        NeonDrawHelper.drawNeonBox(g, x + 52, y, 18, 19, NeonDrawHelper.INPUT_BG, NeonDrawHelper.BORDER_SUBTLE, 0);
        NeonDrawHelper.drawArrowRight(g, x + 61, y + 9, NeonDrawHelper.TEXT_WHITE);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        if (confirmDeleteOpen) {
            int dw = 220, dh = 78;
            int dx = (this.width - dw) / 2;
            int dy = (this.height - dh) / 2;
            if (inRect(mouseX, mouseY, dx + 20, dy + 42, 82, 22)) {
                boolean deleted = manager.deleteLatestReplay();
                confirmDeleteOpen = false;
                showToast(deleted ? "Replay deleted" : "No replay found to delete");
                return true;
            }
            if (inRect(mouseX, mouseY, dx + 118, dy + 42, 82, 22)) {
                confirmDeleteOpen = false;
                return true;
            }
            return true;
        }

        int headerH = 54;
        int contentTop = panelY + headerH + 8;
        int leftW = (int) (panelW * 0.635f);
        int rowH = 31, rowGap = 5;

        // 1. Far Recording ON/OFF toggle
        int r1Y = contentTop;
        if (inRect(mouseX, mouseY, panelX + 10 + leftW - 50, r1Y + 6, 42, 19)) {
            config.enabled = !config.enabled;
            if (!config.enabled && manager.isRecording()) {
                manager.stopRecording("Disabled in menu");
            }
            config.save();
            return true;
        }

        // 2. Recording Distance stepper
        int r2Y = r1Y + rowH + rowGap;
        int s2X = panelX + 10 + leftW - 76;
        if (inRect(mouseX, mouseY, s2X, r2Y + 6, 18, 19)) {
            config.recordingDistance = Math.max(FarRecordingConfig.MIN_DISTANCE, config.recordingDistance - 1);
            config.save();
            return true;
        }
        if (inRect(mouseX, mouseY, s2X + 52, r2Y + 6, 18, 19)) {
            config.recordingDistance = Math.min(FarRecordingConfig.MAX_DISTANCE, config.recordingDistance + 1);
            config.save();
            return true;
        }

        // 3. Gameplay Render Distance stepper
        int r3Y = r2Y + rowH + rowGap;
        int s3X = panelX + 10 + leftW - 76;
        if (inRect(mouseX, mouseY, s3X, r3Y + 6, 18, 19)) {
            config.gameplayRenderDistance = Math.max(FarRecordingConfig.MIN_DISTANCE, config.gameplayRenderDistance - 1);
            config.save();
            return true;
        }
        if (inRect(mouseX, mouseY, s3X + 52, r3Y + 6, 18, 19)) {
            config.gameplayRenderDistance = Math.min(FarRecordingConfig.MAX_DISTANCE, config.gameplayRenderDistance + 1);
            config.save();
            return true;
        }

        // 4. Auto Record toggle
        int r4Y = r3Y + rowH + rowGap;
        if (inRect(mouseX, mouseY, panelX + 10 + leftW - 50, r4Y + 6, 42, 19)) {
            config.autoRecord = !config.autoRecord;
            config.save();
            return true;
        }

        // 9. Start / Stop Recording button
        int aboutH = (rowH * 4) + (rowGap * 3);
        int statusY = contentTop + aboutH + 7;
        int statusH = 34;
        int startBtnW = 112;
        int statusBoxW = panelW - 20 - startBtnW - 6;
        int btnX = panelX + 10 + statusBoxW + 6;
        if (inRect(mouseX, mouseY, btnX, statusY, startBtnW, statusH)) {
            if (manager.isRecording()) {
                manager.stopRecording("Stopped by user");
                showToast("Replay saved");
            } else if (this.minecraft != null) {
                boolean started = manager.startRecording(this.minecraft);
                showToast(started ? "Recording started" : "Enable Far Recording first");
            }
            return true;
        }

        // 10. Open Replays button
        int btmY = statusY + statusH + 6;
        int btmH = 26;
        int halfW = (panelW - 26) / 2;
        if (inRect(mouseX, mouseY, panelX + 10, btmY, halfW, btmH)) {
            if (this.minecraft != null) {
                this.minecraft.setScreen(new ReplayListScreen(this, config, manager, replayController));
            }
            return true;
        }

        // 11. Delete Replay button
        int delX = panelX + 10 + halfW + 6;
        if (inRect(mouseX, mouseY, delX, btmY, halfW, btmH)) {
            confirmDeleteOpen = true;
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (confirmDeleteOpen) {
                confirmDeleteOpen = false;
                return true;
            }
            this.onClose();
            return true;
        }
        if (FarRecordingMod.openMenuKey != null && FarRecordingMod.openMenuKey.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void showToast(String msg) {
        this.toastMessage = msg;
        this.toastExpireMs = System.currentTimeMillis() + 2600L;
    }

    private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
