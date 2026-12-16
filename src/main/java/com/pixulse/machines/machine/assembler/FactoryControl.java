package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.register.MATEAdvancements;

import com.pixulse.machines.machine.fluidtank.FluidTankTile;
import com.pixulse.machines.pipe.PipeTransfer;
import net.minecraft.AxisAlignedBB;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EntityMinecartChest;
import net.minecraft.EnumFace;
import net.minecraft.IInventory;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

/** Server side only. A silo and a panel each own one comparator output. */
final class FactoryControl {
    private final AssemblerTile tile;
    private final boolean silo;
    private int mode, delay, output = -1;

    FactoryControl(AssemblerTile tile, boolean silo) {
        this.tile = tile;
        this.silo = silo;
    }

    int signal() { return Math.max(0, output); }

    void save(NBTTagCompound tag) {
        tag.setInteger("FactoryMode", mode);
        tag.setInteger("FactoryDelay", delay);
        tag.setInteger("FactorySignal", signal());
    }

    void load(NBTTagCompound tag) {
        mode = Math.floorMod(tag.getInteger("FactoryMode"), silo ? 3 : 7);
        delay = Math.max(0, Math.min(20, tag.getInteger("FactoryDelay")));
        output = Math.max(0, Math.min(15, tag.getInteger("FactorySignal")));
    }

    void interact(ServerPlayer player, boolean cycle) {
        if (cycle) {
            mode = (mode + 1) % (silo ? 3 : 7);
            delay = 0;
            set(0);
            tile.onInventoryChanged();
        }
        if (silo && !cycle) {
            player.displayGUIChest(tile.xCoord, tile.yCoord, tile.zCoord, tile);
            return;
        }
        message(player, (silo ? "rail." : "panel.") + mode);
        if (!silo) survey(player);
    }

    private static void message(ServerPlayer player, String key, Object... args) {
        player.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions("mate.factory." + key, args));
    }

    private int survey(ServerPlayer player) {
        int count = 0, faults = 0, working = 0, waiting = 0;
        // A 16-block radius intersects exactly three chunk columns per axis.
        var world = tile.getWorldObj();
        int cx = tile.xCoord >> 4, cz = tile.zCoord >> 4;
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                var chunk = world.getChunkIfItExists(x, z);
                if (chunk == null) continue;
                for (Object value : chunk.chunkTileEntityMap.values()) {
                    if (!(value instanceof AssemblerTile other) || other.isInvalid() || other.powerUnit() != null
                            || Math.abs(other.xCoord - tile.xCoord) > 16 || Math.abs(other.zCoord - tile.zCoord) > 16
                            || Math.abs(other.yCoord - tile.yCoord) > 16) continue;
                    count++;
                    String fault = other.fault();
                    if (other.isRunning()) working++;
                    if (fault == null) continue;
                    if (fault.equals("feed")) waiting++;
                    else faults++;
                    if (player != null && faults + waiting <= 6)
                        message(player, fault, other.xCoord, other.yCoord, other.zCoord, other.completed(),
                                other.control == null ? 0 : other.control.blockedPort);
                }
            }
        }
        if (player != null && count > 0) MATEAdvancements.activity(player, "scan");
        if (mode == 1 && waiting > 0) tile.recordActivity("waiting");
        if (player != null) message(player, "summary", count, working, faults, waiting, signal());
        return mode == 1 ? waiting : faults;
    }

    private void set(int value) {
        if (value == output) return;
        output = value;
        tile.onInventoryChanged();
        tile.getWorldObj().func_96440_m(tile.xCoord, tile.yCoord, tile.zCoord, tile.industrialMachine().controller.blockID);
    }

    private static int fullness(IInventory inventory) {
        double stacks = 0;
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null) stacks += (double) stack.stackSize / Math.min(stack.getMaxStackSize(), inventory.getInventoryStackLimit());
        }
        return stacks == 0 ? 0 : Math.min(15, 1 + (int)(14 * stacks / inventory.getSizeInventory()));
    }

    private int sensor(int x, int y, int z) {
        World world = tile.getWorldObj();
        if (!world.blockExists(x, y, z)) return 0;
        TileEntity te = world.getBlockTileEntity(x, y, z);
        if (te instanceof FluidTankTile tank)
            return tank.tank().getAmount() == 0 ? 0 : 1 + 14 * tank.tank().getAmount() / tank.tank().getCapacity();
        if (te instanceof AssemblerTile machine && machine.industrial() && (machine.industrialMachine().vessel() || machine.warehouse() != null))
            return machine.comparator();
        return te instanceof IInventory inventory ? fullness(inventory) : 0;
    }

    void tick() {
        World world = tile.getWorldObj();
        int x = tile.xCoord, y = tile.yCoord, z = tile.zCoord;
        long tick = world.getTotalWorldTime();
        if (silo) {
            if (tick % 10 != 0) return;
            if (mode != 0) {
                EnumFace face = AssemblerStructure.front(world.getBlockMetadata(x, y, z));
                int cx = face.getNeighborX(x), cz = face.getNeighborZ(z);
                if (world.blockExists(cx, y, cz)) {
                    var box = AxisAlignedBB.getBoundingBox(cx + .1, y, cz + .1, cx + .9, y + 1, cz + .9);
                    for (Object entity : world.getEntitiesWithinAABB(EntityMinecartChest.class, box)) {
                        if (entity instanceof EntityMinecartChest cart && !cart.isDead) {
                            PipeTransfer.freight(tile, cart, mode == 1);
                            break;
                        }
                    }
                }
            }
            set(fullness(tile));
        } else if (mode <= 1) {
            if (Math.floorMod(tick + x + z, 20) == 0) set(survey(null) > 0 ? 15 : 0);
        } else if (mode == 2) {
            if (tick % 5 == 0) {
                set(sensor(x, y - 1, z));
                if (signal() > 0) tile.recordActivity("level");
            }
        } else {
            var rotation = AssemblerStructure.rotation(world.getBlockMetadata(x, y, z));
            boolean a = powered(rotation.rotate(EnumFace.WEST));
            boolean b = powered(rotation.rotate(EnumFace.EAST));
            if (mode == 5) delay = a ? Math.min(20, delay + 1) : 0;
            boolean high = switch (mode) {
                case 3 -> a && b;
                case 4 -> a || b;
                case 5 -> delay == 20;
                default -> !b && (a || signal() > 0);
            };
            if (high && mode == 3) tile.recordActivity("and");
            if (high && mode == 4 && a != b) tile.recordActivity("or");
            if (high && mode == 5) tile.recordActivity("delay");
            if (mode == 6 && b && signal() > 0) tile.recordActivity("reset");
            set(high ? 15 : 0);
        }
    }

    private boolean powered(EnumFace face) {
        int x = face.getNeighborX(tile.xCoord), z = face.getNeighborZ(tile.zCoord);
        World world = tile.getWorldObj();
        return world.blockExists(x, tile.yCoord, z) && world.getIndirectPowerLevelTo(x, tile.yCoord, z, face.ordinal()) > 0;
    }
}
