package dev.farrecording.mixin;

import dev.farrecording.FarRecordingMod;
import dev.farrecording.engine.FarRecordingManager;
import dev.farrecording.engine.RecordingFormat;
import io.netty.buffer.Unpooled;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts genuine incoming world packets on the client listener so
 * distant chunk columns, block edits, time sync, entities, and server view-distance
 * limits are accurately recorded without loading extra chunks on the server or client.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    @Inject(method = "handleSetChunkCacheRadius", at = @At("HEAD"))
    private void farrecording$onServerViewDistance(ClientboundSetChunkCacheRadiusPacket packet, CallbackInfo ci) {
        FarRecordingManager mgr = FarRecordingMod.getRecordingManager();
        if (mgr != null) {
            mgr.setObservedServerViewDistance(packet.getRadius());
        }
    }

    @Inject(method = "handleLevelChunkWithLight", at = @At("HEAD"))
    private void farrecording$onChunkReceived(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
        FarRecordingManager mgr = FarRecordingMod.getRecordingManager();
        if (mgr == null || !mgr.isRecording()) return;

        // Serialize packet coordinates + chunk payload into compact buffer off-heap then hand to background queue
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(2048));
        try {
            buf.writeInt(packet.getX());
            buf.writeInt(packet.getZ());
            packet.getChunkData().write(buf);
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            mgr.onChunkPacketReceived(packet.getX(), packet.getZ(), bytes);
        } finally {
            buf.release();
        }
    }

    @Inject(method = "handleBlockUpdate", at = @At("HEAD"))
    private void farrecording$onBlockUpdate(ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
        FarRecordingManager mgr = FarRecordingMod.getRecordingManager();
        if (mgr == null || !mgr.isRecording()) return;
        mgr.onBlockUpdateReceived(packet.getPos(), Block.getId(packet.getBlockState()));
    }

    @Inject(method = "handleAddEntity", at = @At("HEAD"))
    private void farrecording$onAddEntity(ClientboundAddEntityPacket packet, CallbackInfo ci) {
        FarRecordingManager mgr = FarRecordingMod.getRecordingManager();
        if (mgr == null || !mgr.isRecording()) return;
        mgr.onEntitySnapshotReceived(
                packet.getId(),
                packet.getX(),
                packet.getY(),
                packet.getZ(),
                packet.getYRot(),
                packet.getXRot(),
                RecordingFormat.FRAME_ENTITY_SPAWN
        );
    }

    @Inject(method = "handleSetTime", at = @At("HEAD"))
    private void farrecording$onSetTime(ClientboundSetTimePacket packet, CallbackInfo ci) {
        FarRecordingManager mgr = FarRecordingMod.getRecordingManager();
        if (mgr == null || !mgr.isRecording()) return;
        mgr.onTimeSyncReceived(packet.gameTime(), packet.dayTime());
    }
}
