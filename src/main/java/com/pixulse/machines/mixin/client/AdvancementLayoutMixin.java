package com.pixulse.machines.mixin.client;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.client.gui.IndustryTreeLayout;
import moddedmite.rustedironcore.api.advancement.Advancement;
import moddedmite.rustedironcore.internal.client.advancement.AdvancementLayout;
import moddedmite.rustedironcore.internal.client.advancement.AdvancementNode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

// RIC 1.6.2 has no public layout hook. Its leaf-based spacing can put every
// child of a large root outside the initial viewport, even at minimum zoom.
@Mixin(value = AdvancementLayout.class, remap = false)
abstract class AdvancementLayoutMixin {
    @Inject(method = "build", at = @At("RETURN"), require = 0)
    private void mate$compactTree(Advancement root, CallbackInfoReturnable<Map<String, AdvancementNode>> cir) {
        if (MachinesAreTooEasy.NAMESPACE.equals(root.id().getResourceDomain())) {
            IndustryTreeLayout.arrange(root, cir.getReturnValue());
        }
    }
}
