package com.pixulse.machines.network;

import moddedmite.rustedironcore.network.Packet;
import moddedmite.rustedironcore.network.PacketByteBuf;
import net.minecraft.EntityPlayer;
import net.minecraft.ResourceLocation;

public final class S2COpenMachineGui implements Packet {
    public static final ResourceLocation CHANNEL = new ResourceLocation("mate", "open_gui");
    public static final int GUI_BASIC_ALLOY_FURNACE = 0;
    public static final int GUI_PROCESSING_STATION = 1;
    public static final int GUI_SOLID_FUEL_GENERATOR = 2;
    public static final int GUI_ASSEMBLER = 3;
    public static final int GUI_EXTRACTOR = 4;
    public static final int GUI_CRUSHER = 5;
    public static final int GUI_REFINERY = 6;
    public static final int GUI_WINDMILL = 7;
    public static final int GUI_WATER_WHEEL = 8;
    public static final int GUI_GRAVITIC_COLLAPSER = 9;
    public static final int GUI_GRAVITIC_PYLON = 10;
    public static final int GUI_GRAVITIC_TRANSMITTER = 11;
    public static final int GUI_KINETIC_FLYWHEEL = 12;

    // Six consecutive GUI ids encode the selected pipe face.
    public static final int GUI_FILTER = 13;
    public static final int GUI_POWER = 19;

    private final int guiId;
    private final int windowId;
    private final int x;
    private final int y;
    private final int z;

    public S2COpenMachineGui(int guiId, int windowId, int x, int y, int z) {
        this.guiId = guiId;
        this.windowId = windowId;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public S2COpenMachineGui(PacketByteBuf buf) {
        this(buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeInt(guiId);
        buf.writeInt(windowId);
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
    }

    @Override
    public void apply(EntityPlayer player) {
        MATENetwork.handleOpenMachineGui(player, guiId, windowId, x, y, z);
    }

    @Override
    public ResourceLocation getChannel() {
        return CHANNEL;
    }
}
