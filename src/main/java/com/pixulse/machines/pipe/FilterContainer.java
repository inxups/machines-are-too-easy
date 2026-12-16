package com.pixulse.machines.pipe;

import com.pixulse.machines.block.PipeBlock;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.register.MATEAdvancements;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import net.minecraft.Container;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.ICrafting;
import net.minecraft.ItemStack;
import net.minecraft.ServerPlayer;
import net.minecraft.Slot;

/** Inventory slots are samples only. No items are moved to or stored in a pipe. */
public final class FilterContainer extends Container {
    public static final int LESS = 120, MORE = 121, CLEAR = 122, PRIORITY = 123;
    private static final int[] ITEMS = {0, 1, 2, 4, 8, 16, 32, 64, 128, 256, 512, 1024, 4096, 16384, 65536, 262144, 1048576};
    private static final int[] FLUIDS = {0, 25, 50, 100, 125, 144, 200, 250, 288, 500, 576, 750,
            1000, 1008, 2000, 4000, 8000, 12000, 14000, 15000, 16000, 32000, 64000, 128000, 192000, 240000, 256000, 512000, 1024000, 2048000, 4096000};

    private final BlockPos pos;
    private final EnumFace face;
    private final PipeBlock pipe;
    private final PipeSettings settings;
    private final int[] values = new int[7];
    private PortFilter previous;
    private boolean wasExtract;

    public FilterContainer(EntityPlayer player, BlockPos pos, EnumFace face, PipeBlock pipe) {
        super(player);
        this.pos = pos;
        this.face = face;
        this.pipe = pipe;
        settings = world.isRemote ? null : PipeSettings.get(world);
        if (!liquid()) {
            for (int i = 0; i < 36; i++) {
                addSlotToContainer(new Slot(player.inventory, (i + 9) % 36, 8 + i % 9 * 18,
                        i < 27 ? 95 + i / 9 * 18 : 153));
            }
        }
    }

    public BlockPos position() { return pos; }
    public EnumFace face() { return face; }
    public boolean liquid() { return pipe.medium() == PipeBlock.Medium.FLUID; }
    public int stock() { return values[2] | values[5] << 16; }
    public int priority() { return values[6]; }
    public boolean extracting() { return values[3] != 0; }
    public MATEFluid fluid() { return MATEFluid.byOrdinal(values[4] - 1); }
    public ItemStack sample() { return values[0] == 0 ? null : new ItemStack(values[0], 1, values[1]); }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        if (world.isRemote) return true;
        var end = PipeNetworks.neighbor(pos, face);
        return player.worldObj == world && player.getDistanceSqToBlock(pos.x(), pos.y(), pos.z()) <= 64
                && PipeNetworks.loaded(world, pos) && PipeNetworks.block(world, pos) == pipe
                && player.canPlayerEdit(pos.x(), pos.y(), pos.z(), player.getHeldItemStack())
                && PipeNetworks.loaded(world, end)
                && pipe.hasEndpoint(world, end.x(), end.y(), end.z(), PipeNetworks.block(world, end), face);
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int action) {
        if (world.isRemote || player.openContainer != this || !canInteractWith(player)) return false;
        PortFilter old = settings.filter(pos, face);
        PortFilter next;
        if (action == PRIORITY) next = old.ranked((old.priority()+1)%5);
        else if (action == CLEAR) next = PortFilter.OPEN;
        else if (action == LESS || action == MORE) {
            if (old.item()==0 && old.fluid()==null) return false;
            int[] options = liquid() ? FLUIDS : ITEMS;
            int i = java.util.Arrays.binarySearch(options, old.stock());
            int stock = options[Math.floorMod(i + (action == MORE ? 1 : -1), options.length)];
            next = new PortFilter(old.item(), old.subtype(), old.fluid(), stock);
        } else if (liquid() && action >= 0 && MATEFluid.byOrdinal(action) != null) {
            next = new PortFilter(0, 0, MATEFluid.byOrdinal(action), old.stock());
        } else if (!liquid() && action >= 0 && action < 36) {
            ItemStack stack = getSlot(action).getStack();
            if (stack == null) return false;
            next = new PortFilter(stack.itemID, stack.getItemSubtype(), null, old.stock());
        } else return false;
        if (action != PRIORITY && action != CLEAR) next = next.ranked(old.priority());
        if (!next.equals(old)) {
            PipeNetworks.filter(world, pos, face, next);
            if (player instanceof ServerPlayer server && action != CLEAR) {
                boolean source = settings.mode(pos, face) == PipeSettings.Mode.EXTRACT;
                if (action == PRIORITY) {
                    if (!source) MATEAdvancements.logistics(server, "priority");
                } else if (action == LESS || action == MORE) {
                    if (next.stock() > 0) MATEAdvancements.logistics(server, source ? "reserve" : "limit");
                } else {
                    MATEAdvancements.logistics(server, liquid() ? "fluid_filter" : "item_filter");
                }
            }
        }
        return true;
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (settings == null || crafters.isEmpty()) return;
        var f = settings.filter(pos, face);
        boolean extract = settings.mode(pos, face) == PipeSettings.Mode.EXTRACT;
        if (f.equals(previous) && extract == wasExtract) return;
        previous = f;
        wasExtract = extract;
        for (Object viewer : crafters) if (viewer instanceof ICrafting c) {
            c.sendProgressBarUpdate(this, 6, f.priority());
            c.sendProgressBarUpdate(this, 0, f.item());
            c.sendProgressBarUpdate(this, 1, f.subtype());
            c.sendProgressBarUpdate(this, 2, f.stock() & 65535);
            c.sendProgressBarUpdate(this, 5, f.stock() >>> 16);
            c.sendProgressBarUpdate(this, 3, extract ? 1 : 0);
            c.sendProgressBarUpdate(this, 4, f.fluid() == null ? 0 : f.fluid().ordinal() + 1);
        }
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id >= 0 && id < values.length) values[id] = value & 65535;
    }
}
