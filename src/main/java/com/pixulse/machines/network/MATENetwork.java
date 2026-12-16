package com.pixulse.machines.network;

import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserContainer;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserTile;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonContainer;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonTile;
import com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterContainer;
import com.pixulse.machines.machine.gravitic.transmitter.GraviticTransmitterTile;
import com.pixulse.machines.machine.assembler.AssemblerContainer;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceContainer;
import com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceTile;
import com.pixulse.machines.machine.crusher.CrusherContainer;
import com.pixulse.machines.machine.crusher.CrusherTile;
import com.pixulse.machines.machine.extractor.ExtractorContainer;
import com.pixulse.machines.machine.extractor.ExtractorTile;
import com.pixulse.machines.machine.processingstation.ProcessingStationContainer;
import com.pixulse.machines.machine.processingstation.ProcessingStationTile;
import com.pixulse.machines.machine.refinery.RefineryContainer;
import com.pixulse.machines.machine.refinery.RefineryTile;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorContainer;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorTile;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorContainer;
import com.pixulse.machines.machine.windmillrotor.WindmillRotorTile;
import com.pixulse.machines.machine.waterwheel.WaterWheelTile;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelContainer;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelTile;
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
        com.pixulse.machines.machine.assembler.StockContainer.registerClient();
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

    public static void openFilter(ServerPlayer player, com.pixulse.machines.pipe.FilterContainer menu) {
        var pos = menu.position();
        openMachineContainer(player, S2COpenMachineGui.GUI_FILTER + menu.face().ordinal(),
                pos.x(), pos.y(), pos.z(), menu);
    }

    public static void openPower(ServerPlayer player, AssemblerTile tile) {
        openMachineContainer(player, S2COpenMachineGui.GUI_POWER, tile.xCoord, tile.yCoord, tile.zCoord,
                tile.warehouse() != null ? new com.pixulse.machines.machine.assembler.StockContainer(player,tile) :
                        new com.pixulse.machines.machine.energy.PowerContainer(player, tile));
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
