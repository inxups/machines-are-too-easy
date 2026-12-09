package com.pixulse.machines.network;

import com.pixulse.machines.machine.BasicAlloyFurnaceContainer;
import com.pixulse.machines.machine.BasicAlloyFurnaceTile;
import moddedmite.rustedironcore.network.Network;
import moddedmite.rustedironcore.network.PacketReader;
import net.minecraft.EntityPlayer;
import net.minecraft.ServerPlayer;

public final class MATENetwork {
    private static ClientGuiOpener clientGuiOpener;

    private MATENetwork() {
    }

    @FunctionalInterface
    public interface ClientGuiOpener {
        void openBasicAlloyFurnace(EntityPlayer player, int windowId, int x, int y, int z);
    }

    public static void registerClient(ClientGuiOpener opener) {
        clientGuiOpener = opener;
        PacketReader.registerClientPacketReader(S2COpenBasicAlloyFurnace.CHANNEL, S2COpenBasicAlloyFurnace::new);
    }

    public static void openBasicAlloyFurnace(ServerPlayer player, BasicAlloyFurnaceTile tile) {
        int windowId = Network.nextWindowId(player);
        Network.sendToClient(player, new S2COpenBasicAlloyFurnace(windowId, tile.xCoord, tile.yCoord, tile.zCoord));
        player.openContainer = new BasicAlloyFurnaceContainer(player, tile);
        player.openContainer.windowId = windowId;
        player.openContainer.addCraftingToCrafters(player);
    }

    static void handleOpenBasicAlloyFurnace(EntityPlayer player, int windowId, int x, int y, int z) {
        if (clientGuiOpener != null && player != null) {
            clientGuiOpener.openBasicAlloyFurnace(player, windowId, x, y, z);
        }
    }
}
