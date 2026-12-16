package com.pixulse.machines.mixin.client;

import com.pixulse.machines.client.WelcomeNotice;
import net.minecraft.EntityClientPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts client-only welcome notice commands locally before they are sent to the server.
 * RIC 1.6.2 provides server-side Handlers.Command and ChatClickAction.RUN_COMMAND,
 * but has no client-side command or outgoing chat hook, so a small client mixin covers this gap.
 */
@Mixin(EntityClientPlayerMP.class)
public abstract class WelcomeNoticeChatMixin {
    @Inject(method = "sendChatMessage(Ljava/lang/String;Z)V", at = @At("HEAD"), cancellable = true)
    private void mate$interceptWelcomeNoticeCommand(String message, boolean permissionOverride, CallbackInfo ci) {
        if (WelcomeNotice.handleClientCommand((EntityClientPlayerMP) (Object) this, message)) {
            ci.cancel();
        }
    }
}
