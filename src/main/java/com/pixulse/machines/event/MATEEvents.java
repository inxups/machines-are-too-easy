package com.pixulse.machines.event;

import com.google.common.eventbus.Subscribe;
import com.pixulse.machines.MachinesAreTooEasy;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.listener.IInitializationListener;
import net.minecraft.Minecraft;
import net.xiaoyu233.fml.reload.event.MITEEvents;
import net.xiaoyu233.fml.reload.event.SoundsRegisterEvent;

public class MATEEvents extends Handlers {
    @Subscribe
    public void onSoundsRegister(SoundsRegisterEvent event) {
    }

    public static void register() {
        MITEEvents.MITE_EVENT_BUS.register(new MATEEvents());

        Handlers.Initialization.register(new IInitializationListener() {
            @Override
            public void onClientStarted(Minecraft client) {

            }
        });
    }
}
