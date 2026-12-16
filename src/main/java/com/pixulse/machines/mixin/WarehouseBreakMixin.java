package com.pixulse.machines.mixin;

import com.pixulse.machines.machine.assembler.AssemblerTile;
import net.minecraft.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// RIC multiblock callbacks observe changes after removal. Reject before harvesting instead.
@Mixin(ItemInWorldManager.class)
public abstract class WarehouseBreakMixin {
    @Shadow public World theWorld;
    @Shadow public ServerPlayer thisPlayerMP;
    @Inject(method = "tryHarvestBlock", at = @At("HEAD"), cancellable = true)
    private void mate$requireEmpty(int x, int y, int z, CallbackInfoReturnable<Boolean> result) {
        if (theWorld.getBlock(x, y, z) instanceof com.pixulse.machines.block.AssemblerControllerBlock
                && theWorld.getBlockTileEntity(x, y, z) instanceof AssemblerTile a && a.hasStoredGoods()) {
            thisPlayerMP.sendChatToPlayer(ChatMessageComponent.createFromTranslationKey("mate.stock.emptyFirst"));
            result.setReturnValue(false);
        }
    }
}
