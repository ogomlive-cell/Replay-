package dev.farrecording.mixin;

import dev.farrecording.FarRecordingMod;
import dev.farrecording.engine.FarRecordingManager;
import dev.farrecording.engine.RecordingFormat;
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
        FriendlyByteBuf readBuf = packet.getChunkData().getReadBuffer();
        int payloadLen = readBuf.readableBytes();
        byte[] bytes = new byte[8 + payloadLen];
        int cx = packet.getX();
        int cz = packet.getZ();
        bytes[0] = (byte) (cx >>> 24);
        bytes[1] = (byte) (cx >>> 16);
        bytes[2] = (byte) (cx >>> 8);
        bytes[3] = (byte) cx;
        bytes[4] = (byte) (cz >>> 24);
        bytes[5] = (byte) (cz >>> 16);
        bytes[6] = (byte) (cz >>> 8);
        bytes[7] = (byte) cz;
        readBuf.getBytes(readBuf.readerIndex(), bytes, 8, payloadLen);
        mgr.onChunkPacketReceived(cx, cz, bytes);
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
        mgr.onTimeSyncReceived(packet.gameTime(), packet.clockUpdates().size());
    }
}
