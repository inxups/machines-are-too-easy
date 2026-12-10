package com.pixulse.machines.mixin;

import com.pixulse.machines.pipe.PipeNetworks;
import net.minecraft.Chunk;
import net.minecraft.EntityTracker;
import net.minecraft.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityTracker.class)
public class PipeChunkTrackingMixin {
    // MITE starts tracking chunk entities after queuing the terrain and tile data for this player.
    @Inject(method = "func_85172_a", at = @At("TAIL"))
    private void mate$sendPipePorts(ServerPlayer player, Chunk chunk, CallbackInfo ci) {
        PipeNetworks.sendChunkPorts(player, chunk);
    }
}
