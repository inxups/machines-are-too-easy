package com.pixulse.machines.network;

import moddedmite.rustedironcore.network.Packet;
import moddedmite.rustedironcore.network.PacketByteBuf;
import net.minecraft.EntityPlayer;
import net.minecraft.ResourceLocation;

public final class S2COpenBasicAlloyFurnace implements Packet {
    public static final ResourceLocation CHANNEL = new ResourceLocation("mate", "open_gui");

    private final int windowId;
    private final int x;
    private final int y;
    private final int z;

    public S2COpenBasicAlloyFurnace(int windowId, int x, int y, int z) {
        this.windowId = windowId;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public S2COpenBasicAlloyFurnace(PacketByteBuf buf) {
        this(buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeInt(windowId);
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
    }

    @Override
    public void apply(EntityPlayer player) {
        MATENetwork.handleOpenBasicAlloyFurnace(player, windowId, x, y, z);
    }

    @Override
    public ResourceLocation getChannel() {
        return CHANNEL;
    }
}
