package com.pixulse.machines.mixin.client;

import com.pixulse.machines.MachinesAreTooEasy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "dev.emi.emi.api.stack.ItemEmiStack", remap = false)
abstract class EmiItemTooltipMixin {
    @ModifyArg(
            method = "getTooltip()Ljava/util/List;",
            at = @At(value = "INVOKE", target = "Lshims/java/net/minecraft/text/Text;literal(Ljava/lang/String;)"
                    + "Lshims/java/net/minecraft/text/MutableText;"),
            index = 0,
            require = 0
    )
    private String mate$displayModName(String name) {
        return MachinesAreTooEasy.NAMESPACE.equals(name) ? MachinesAreTooEasy.DISPLAY_NAME : name;
    }
}
