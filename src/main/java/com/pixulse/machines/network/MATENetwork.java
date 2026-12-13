package com.pixulse.machines.network;

import com.pixulse.machines.gravitic.GraviticCollapserContainer;
import com.pixulse.machines.gravitic.GraviticCollapserTile;
import com.pixulse.machines.gravitic.GraviticPylonContainer;
import com.pixulse.machines.gravitic.GraviticPylonTile;
import com.pixulse.machines.gravitic.GraviticTransmitterContainer;
import com.pixulse.machines.gravitic.GraviticTransmitterTile;
import com.pixulse.machines.machine.AssemblerContainer;
import com.pixulse.machines.machine.AssemblerTile;
import com.pixulse.machines.machine.BasicAlloyFurnaceContainer;
import com.pixulse.machines.machine.BasicAlloyFurnaceTile;
import com.pixulse.machines.machine.CrusherContainer;
import com.pixulse.machines.machine.CrusherTile;
import com.pixulse.machines.machine.ExtractorContainer;
import com.pixulse.machines.machine.ExtractorTile;
import com.pixulse.machines.machine.ProcessingStationContainer;
import com.pixulse.machines.machine.ProcessingStationTile;
import com.pixulse.machines.machine.RefineryContainer;
import com.pixulse.machines.machine.RefineryTile;
import com.pixulse.machines.machine.SolidFuelGeneratorContainer;
import com.pixulse.machines.machine.SolidFuelGeneratorTile;
import com.pixulse.machines.machine.WindmillRotorContainer;
import com.pixulse.machines.machine.WindmillRotorTile;
import com.pixulse.machines.machine.WaterWheelTile;
import com.pixulse.machines.machine.KineticFlywheelContainer;
import com.pixulse.machines.machine.KineticFlywheelTile;
import com.pixulse.machines.pipe.PipePortSync;
import moddedmite.rustedironcore.network.Network;
import moddedmite.rustedironcore.network.PacketReader;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.ServerPlayer;

public final class MATENetwork {
    private static ClientGuiOpener clientGuiOpener;

    private MATENetwork() {
    }

    @FunctionalInterface
    public interface ClientGuiOpener {
        void openMachineGui(EntityPlayer player, int guiId, int windowId, int x, int y, int z);
    }

    public static void registerClient(ClientGuiOpener opener) {
        clientGuiOpener = opener;
        PacketReader.registerClientPacketReader(S2COpenMachineGui.CHANNEL, S2COpenMachineGui::new);
        PipePortSync.registerClient();
    }

    public static void openBasicAlloyFurnace(ServerPlayer player, BasicAlloyFurnaceTile tile) {
        openMachineContainer(player, S2COpenMachineGui.GUI_BASIC_ALLOY_FURNACE,
                tile.xCoord, tile.yCoord, tile.zCoord, new BasicAlloyFurnaceContainer(player, tile));
    }

    public static void openProcessingStation(ServerPlayer player, ProcessingStationTile tile) {
        openMachineContainer(player, S2COpenMachineGui.GUI_PROCESSING_STATION,
                tile.xCoord, tile.yCoord, tile.zCoord, new ProcessingStationContainer(player, tile));
    }

    public static void openSolidFuelGenerator(ServerPlayer player, SolidFuelGeneratorTile tile) {
        openMachineContainer(player, S2COpenMachineGui.GUI_SOLID_FUEL_GENERATOR,
                tile.xCoord, tile.yCoord, tile.zCoord, new SolidFuelGeneratorContainer(player, tile));
    }

    public static void openAssembler(ServerPlayer player, AssemblerTile tile) {
        openMachineContainer(player, S2COpenMachineGui.GUI_ASSEMBLER,
                tile.xCoord, tile.yCoord, tile.zCoord, new AssemblerContainer(player, tile));
    }

    public static void openExtractor(ServerPlayer player, ExtractorTile tile) {
        openMachineContainer(player, S2COpenMachineGui.GUI_EXTRACTOR,
                tile.xCoord, tile.yCoord, tile.zCoord, new ExtractorContainer(player, tile));
    }

    public static void openCrusher(ServerPlayer player, CrusherTile tile) {
        openMachineContainer(player, S2COpenMachineGui.GUI_CRUSHER,
                tile.xCoord, tile.yCoord, tile.zCoord, new CrusherContainer(player, tile));
    }

    public static void openRefinery(ServerPlayer player, RefineryTile tile) {
        openMachineContainer(player, S2COpenMachineGui.GUI_REFINERY,
                tile.xCoord, tile.yCoord, tile.zCoord, new RefineryContainer(player, tile));
    }

    public static void openWindmill(ServerPlayer player, WindmillRotorTile tile) {
        WindmillRotorContainer container = new WindmillRotorContainer(player, tile);
        if (container.canInteractWith(player)) {
            openMachineContainer(player, S2COpenMachineGui.GUI_WINDMILL,
                    tile.xCoord, tile.yCoord, tile.zCoord, container);
        }
    }

    public static void openKineticFlywheel(ServerPlayer player, KineticFlywheelTile tile) {
        KineticFlywheelContainer container = new KineticFlywheelContainer(player, tile);
        if (container.canInteractWith(player)) {
            openMachineContainer(player, S2COpenMachineGui.GUI_KINETIC_FLYWHEEL,
                    tile.xCoord, tile.yCoord, tile.zCoord, container);
        }
    }

    public static void openWaterWheel(ServerPlayer player, WaterWheelTile tile) {
        WindmillRotorContainer container = new WindmillRotorContainer(player, tile);
        if (container.canInteractWith(player)) {
            openMachineContainer(player, S2COpenMachineGui.GUI_WATER_WHEEL,
                    tile.xCoord, tile.yCoord, tile.zCoord, container);
        }
    }

    public static void openGraviticCollapser(ServerPlayer player, GraviticCollapserTile tile) {
        openMachineContainer(player, S2COpenMachineGui.GUI_GRAVITIC_COLLAPSER,
                tile.xCoord, tile.yCoord, tile.zCoord, new GraviticCollapserContainer(player, tile));
    }

    public static void openGraviticPylon(ServerPlayer player, GraviticPylonTile tile) {
        openMachineContainer(player, S2COpenMachineGui.GUI_GRAVITIC_PYLON,
                tile.xCoord, tile.yCoord, tile.zCoord, new GraviticPylonContainer(player, tile));
    }

    public static void openGraviticTransmitter(ServerPlayer player, GraviticTransmitterTile tile) {
        openMachineContainer(player, S2COpenMachineGui.GUI_GRAVITIC_TRANSMITTER,
                tile.xCoord, tile.yCoord, tile.zCoord, new GraviticTransmitterContainer(player, tile));
    }

    private static void openMachineContainer(ServerPlayer player, int guiId, int x, int y, int z, Container container) {
        int windowId = Network.nextWindowId(player);
        Network.sendToClient(player, new S2COpenMachineGui(guiId, windowId, x, y, z));
        player.openContainer = container;
        player.openContainer.windowId = windowId;
        player.openContainer.addCraftingToCrafters(player);
    }

    static void handleOpenMachineGui(EntityPlayer player, int guiId, int windowId, int x, int y, int z) {
        if (clientGuiOpener != null && player != null) {
            clientGuiOpener.openMachineGui(player, guiId, windowId, x, y, z);
        }
    }
}
