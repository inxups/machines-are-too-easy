package com.pixulse.machines.machine.solidfuelgenerator;

import com.pixulse.machines.machine.ActivityLog;

import com.pixulse.machines.pipe.PipeNetworks;
import com.pixulse.machines.network.MATENetwork;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockHandle;
import moddedmite.rustedironcore.api.multiblock.MultiblockListener;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EntityItem;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.InventoryBasic;
import net.minecraft.Item;
import net.minecraft.ItemBucket;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;
import com.pixulse.machines.machine.refinedoilgenerator.RefinedOilGeneratorTile;

public class SolidFuelGeneratorTile extends TileEntity implements MultiblockListener {
    protected final ActivityLog activities = new ActivityLog(this);
    private static final int OUTPUT_PER_TICK = 64;
    private static final int ENERGY_BUFFER_CAPACITY = 40_000;
    private static final int ENERGY_PER_HEAT_LEVEL = 16;
    private static final int LEGACY_HEAT_LEVEL = 2;
    private static final int FURNACE_TICKS_PER_GENERATING_TICK = 4;
    static final int FUEL_CAPACITY = 64;

    private final int outputLimit;
    protected final SimpleRustedEnergyStorage buffer;
    private final RustedEnergyStorage output;

    public SolidFuelGeneratorTile() {
        this(OUTPUT_PER_TICK);
    }

    protected SolidFuelGeneratorTile(int outputLimit) {
        this.outputLimit = outputLimit;
        this.buffer =
                new SimpleRustedEnergyStorage(ENERGY_BUFFER_CAPACITY, 0, outputLimit, 0, this::markDirty);
        this.output = new SimpleRustedEnergyStorage(
                buffer.getMaxEnergyStored(), 0, outputLimit) {
            @Override
            public int getEnergyStored() {
                return formed ? buffer.getEnergyStored() : 0;
            }

            @Override
            public int extractEnergy(int amount, boolean simulate) {
                if (!formed || isInvalid() || worldObj == null || worldObj.isRemote) {
                    return 0;
                }
                long tick = worldObj.getTotalWorldTime();
                int remaining = lastOutputTick == tick ? outputLimit - outputThisTick : outputLimit;
                int extracted = buffer.extractEnergy(Math.min(amount, remaining), simulate);
                if (!simulate && extracted > 0) {
                    outputThisTick = outputLimit - remaining + extracted;
                    lastOutputTick = tick;
                }
                return extracted;
            }
        };
    }

    private MultiblockHandle<SolidFuelGeneratorTile> handle;
    private boolean requestedFormation;
    private boolean formed;
    private final Deque<ItemStack> fuels = new ArrayDeque<>();
    private final InventoryBasic fuelInput = new InventoryBasic("container.solid_fuel_generator", false, 1) {
        @Override
        public void onInventoryChanged() {
            super.onInventoryChanged();
            markDirty();
        }
    };
    private int fuelCount;
    private int burnTicks;
    private int burnHeatLevel;
    private boolean generating;
    private int retryTicks;
    private long lastOutputTick = Long.MIN_VALUE;
    private int outputThisTick;
    private int clientShape;

    static boolean isSolidFuel(ItemStack stack) {
        return fuelTicks(stack) > 0;
    }

    private static int fuelTicks(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) {
            return 0;
        }
        Item item = stack.getItem();
        if (item == null || (item instanceof ItemBucket bucket && bucket.getContents() == Material.lava)) {
            return 0;
        }
        int burnTime = getItemBurnTime(stack);
        return burnTime > 0 ? Math.max(1, burnTime / FURNACE_TICKS_PER_GENERATING_TICK) : 0;
    }

    private static int getItemBurnTime(ItemStack stack) {
        return stack == null ? 0 : stack.getItem().getBurnTime(stack);
    }

    private static int getItemHeatLevel(ItemStack stack) {
        return stack == null ? 0 : stack.getItem().getHeatLevel(stack);
    }

    public void interact(EntityPlayer player) {
        if (!formed) {
            checkStructure(player);
        }
        openGui(player);
    }

    public boolean openGui(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canUseGui(player)) {
            return false;
        }
        MATENetwork.openSolidFuelGenerator(serverPlayer, this);
        activities.inspect(serverPlayer);
        return true;
    }

    InventoryBasic fuelInput() {
        return fuelInput;
    }

    int fuelInputLimit() {
        return FUEL_CAPACITY - fuelCount;
    }

    boolean hasFuel() {
        return burnTicks > 0 || fuelCount > 0 || fuelInput.getStackInSlot(0) != null;
    }

    boolean isGenerating() {
        return generating;
    }

    RustedEnergyStorage energyBuffer() {
        return buffer;
    }

    boolean canUseGui(EntityPlayer player) {
        return formed && !isInvalid() && worldObj != null && player.worldObj == worldObj
                && worldObj.getBlockTileEntity(xCoord, yCoord, zCoord) == this
                && getDistanceFrom(player.posX, player.posY, player.posZ) <= 64.0D
                && player.canPlayerEdit(xCoord, yCoord, zCoord, player.getHeldItemStack());
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) {
            return;
        }
        if (worldObj.isRemote) {
            int metadata = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
            int shape = metadata & (SolidFuelGeneratorStructure.FORMED | 3);
            if (clientShape != shape) {
                clientShape = shape;
                refreshClientModel();
            }
            return;
        }
        if (!formed && requestedFormation && retryTicks-- <= 0) {
            retryTicks = 20;
            checkStructure(null);
        }
        generating = false;
        if (!formed) {
            setVisualState(false);
            return;
        }

        int space = buffer.getMaxEnergyStored() - buffer.getEnergyStored();
        generating = generate(space);
        var rotation = SolidFuelGeneratorStructure.rotation(worldObj.getBlockMetadata(xCoord, yCoord, zCoord));
        var offset = rotation.rotate(SolidFuelGeneratorStructure.OUTLET);
        var outlet = new BlockPos(xCoord + offset.x(), yCoord, zCoord + offset.z());
        EnumFace outputSide = rotation.rotate(EnumFace.SOUTH);
        if (!output.isEmpty() && !PipeNetworks.managesEnergy(worldObj, outlet.offset(outputSide))) {
            RustedEnergy.pushToSide(worldObj, outlet.x(), outlet.y(), outlet.z(), outputSide, output, outputLimit);
        }
        // Discharging stored energy does not drive the oil engine.
        setVisualState(generating || (!(this instanceof RefinedOilGeneratorTile)
                && lastOutputTick == worldObj.getTotalWorldTime()));
    }

    protected boolean generate(int space) {
        if (burnTicks == 0) {
            startNextFuel(space);
        }
        if (burnTicks > 0 && burnHeatLevel <= space / ENERGY_PER_HEAT_LEVEL) {
            burnTicks--;
            boolean generated = buffer.receiveEnergyInternal(ENERGY_PER_HEAT_LEVEL * burnHeatLevel, false) > 0;
            if (!generated) {
                markDirty();
            }
            return generated;
        }
        return false;
    }

    private void checkStructure(EntityPlayer player) {
        boolean oil = this instanceof RefinedOilGeneratorTile;
        var pattern = oil ? SolidFuelGeneratorStructure.oilPattern() : SolidFuelGeneratorStructure.pattern();
        var match = pattern.match(worldObj, xCoord, yCoord, zCoord,
                SolidFuelGeneratorStructure.front(worldObj.getBlockMetadata(xCoord, yCoord, zCoord)));
        if (!match.isSuccess()) {
            var failure = match.failure();
            if (!failure.unloadedChunk() || failure.worldPos().y() >= 256 || failure.worldPos().y() < 0) {
                disassemble();
            }
            if (player != null) {
                var pos = failure.worldPos();
                if (pos.y() < 0 || pos.y() >= 256) {
                    tell(player, "height_limit", pos.y());
                } else if (failure.unloadedChunk()) {
                    tell(player, "unloaded", pos.x(), pos.y(), pos.z());
                } else {
                    var message = ChatMessageComponent.createFromTranslationWithSubstitutions(
                            "mate.generator.mismatch", pos.x(), pos.y(), pos.z());
                    message.addKey("mate.generator.part." + failure.expected());
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.sendChatToPlayer(message);
                    }
                }
            }
            return;
        }

        for (BlockPos pos : match.positions()) {
            for (var other : MultiblockTracker.findAt(worldObj, pos)) {
                if (other.owner() != this
                        && (!(other.owner() instanceof SolidFuelGeneratorTile generator) || generator.requestedFormation)) {
                    disassemble();
                    if (player != null) {
                        tell(player, "overlap");
                    }
                    return;
                }
            }
        }
        if (handle == null || !handle.isRegistered()) {
            handle = MultiblockTracker.register(worldObj, this, oil ? SolidFuelGeneratorStructure.OIL_ID : SolidFuelGeneratorStructure.ID, match, this);
        } else if (!handle.positions().equals(match.positions())) {
            handle.updatePositions(match.positions());
        }
        requestedFormation = true;
        formed = true;
        markDirty();
        setVisualState(false);
        if (player != null) {
            tell(player, oil ? "oil_formed" : "formed");
        }
    }

    @Override
    public void onBlockChanged(MultiblockHandle<?> structure, World world, BlockPos pos,
                               int oldBlockId, int oldMeta, int newBlockId, int newMeta) {
        if (oldBlockId != newBlockId || (pos.x() == xCoord && pos.y() == yCoord && pos.z() == zCoord
                && (oldMeta & 3) != (newMeta & 3))) {
            formed = false;
        }
    }

    @Override
    public void onDirty(MultiblockHandle<?> structure, World world, Set<BlockPos> changedPositions) {
        if (requestedFormation && !formed && !isInvalid()) {
            checkStructure(null);
        }
    }

    @Override
    public void onChunkUnloaded(MultiblockHandle<?> structure, World world, int chunkX, int chunkZ) {
        formed = false;
        if (chunkX == xCoord >> 4 && chunkZ == zCoord >> 4) {
            untrack();
        } else {
            setVisualState(false);
        }
    }

    @Override
    public void invalidate() {
        if (worldObj != null && worldObj.isRemote) {
            refreshClientModel();
        }
        untrack();
        super.invalidate();
    }

    private void disassemble() {
        requestedFormation = false;
        formed = false;
        untrack();
        markDirty();
        setVisualState(false);
    }

    private void untrack() {
        if (handle != null) {
            handle.unregister();
            handle = null;
        }
    }

    private void setVisualState(boolean running) {
        if (!SolidFuelGeneratorStructure.isController(worldObj.getBlockId(xCoord, yCoord, zCoord))) {
            return;
        }
        int old = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int next = (old & 3) | (formed ? SolidFuelGeneratorStructure.FORMED : 0)
                | (running ? SolidFuelGeneratorStructure.RUNNING : 0);
        if (old != next) {
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, 2);
        }
    }

    public static RustedEnergyStorage findOutletStorage(World world, int x, int y, int z, Block block,
                                                        int metadata, TileEntity tile, EnumFace side) {
        if (world.isRemote || side == null || side.isTopOrBottom()) {
            return null;
        }
        var rotation = StructureRotation.fromHorizontalFace(side.getOpposite());
        var offset = rotation.rotate(SolidFuelGeneratorStructure.OUTLET);
        int cx = x - offset.x(), cz = z - offset.z();
        if (!world.blockExists(cx, y, cz) || !SolidFuelGeneratorStructure.isController(world.getBlockId(cx, y, cz))
                || !(world.getBlockTileEntity(cx, y, cz) instanceof SolidFuelGeneratorTile owner)
                || !owner.formed || owner.isInvalid()
                || SolidFuelGeneratorStructure.rotation(world.getBlockMetadata(cx, y, cz)) != rotation) {
            return null;
        }
        return owner.output;
    }

    private void refreshClientModel() {
        worldObj.markBlockRangeForRenderUpdate(xCoord - 3, yCoord - 1, zCoord - 3,
                xCoord + 3, yCoord + 2, zCoord + 3);
    }

    private void startNextFuel(int space) {
        while (!fuels.isEmpty()) {
            ItemStack next = fuels.getFirst();
            int ticks = fuelTicks(next);
            if (ticks > 0) {
                if (!beginBurn(next, ticks, space)) {
                    return;
                }
                fuelCount--;
                if (--next.stackSize == 0) {
                    fuels.removeFirst();
                }
                returnFuelContainer(next);
                return;
            }
            fuelCount -= next.stackSize;
            dropFuelStack(fuels.removeFirst());
            markDirty();
        }
        ItemStack input = fuelInput.getStackInSlot(0);
        if (input == null) {
            return;
        }
        int ticks = fuelTicks(input);
        if (ticks == 0) {
            dropFuelStack(fuelInput.getStackInSlotOnClosing(0));
            markDirty();
        } else if (beginBurn(input, ticks, space)) {
            fuelInput.decrStackSize(0, 1);
            returnFuelContainer(input);
        }
    }

    private boolean beginBurn(ItemStack fuel, int ticks, int space) {
        int heatLevel = Math.max(0, getItemHeatLevel(fuel));
        if (heatLevel > space / ENERGY_PER_HEAT_LEVEL) {
            return false;
        }
        burnHeatLevel = heatLevel;
        burnTicks = ticks;
        return true;
    }

    private void returnFuelContainer(ItemStack fuel) {
        Item container = fuel.getItem().getContainerItem();
        if (container != null) {
            dropFuelStack(new ItemStack(container));
        }
    }

    public void dropFuel() {
        while (!fuels.isEmpty()) {
            dropFuelStack(fuels.removeFirst());
        }
        fuelCount = 0;
        ItemStack input = fuelInput.getStackInSlotOnClosing(0);
        if (input != null) {
            dropFuelStack(input);
        }
    }

    private void dropFuelStack(ItemStack stack) {
        worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + .5, yCoord + .5, zCoord + .5, stack));
    }

    private void markDirty() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
    }

    private static void tell(EntityPlayer player, String key, Object... args) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                    "mate.generator." + key, args));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        activities.save(tag);
        tag.setBoolean("FormationRequested", requestedFormation);
        NBTTagList list = new NBTTagList();
        for (ItemStack stack : fuels) {
            list.appendTag(stack.writeToNBT(new NBTTagCompound()));
        }
        tag.setTag("Fuels", list);
        ItemStack input = fuelInput.getStackInSlot(0);
        if (input != null) {
            tag.setTag("FuelInput", input.writeToNBT(new NBTTagCompound()));
        }
        tag.setInteger("BurnTicks", burnTicks);
        if (burnTicks > 0) {
            tag.setInteger("BurnHeatLevel", burnHeatLevel);
        }
        buffer.writeToNBT(tag);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        activities.load(tag);
        requestedFormation = tag.getBoolean("FormationRequested");
        fuels.clear();
        fuelCount = 0;
        if (tag.hasKey("Fuels")) {
            NBTTagList list = tag.getTagList("Fuels");
            for (int i = 0; i < list.tagCount() && fuelCount < FUEL_CAPACITY; i++) {
                if (!(list.tagAt(i) instanceof NBTTagCompound entry)) {
                    continue;
                }
                ItemStack stack = ItemStack.loadItemStackFromNBT(entry);
                if (stack != null && stack.stackSize > 0) {
                    stack.stackSize = Math.min(stack.stackSize, FUEL_CAPACITY - fuelCount);
                    fuels.addLast(stack);
                    fuelCount += stack.stackSize;
                }
            }
        } else {
            int coal = Math.min(FUEL_CAPACITY, tag.getInteger("Coal"));
            while (coal > 0) {
                int count = Math.min(coal, Item.coal.getItemStackLimit(0, 0));
                fuels.addLast(new ItemStack(Item.coal, count, 0));
                fuelCount += count;
                coal -= count;
            }
        }
        ItemStack input = tag.hasKey("FuelInput") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("FuelInput")) : null;
        if (input != null) {
            input.stackSize = Math.min(input.stackSize, fuelInputLimit());
        }
        fuelInput.setInventorySlotContents(0, input != null && input.stackSize > 0 ? input : null);
        burnTicks = Math.max(0, tag.getInteger("BurnTicks"));
        burnHeatLevel = tag.hasKey("BurnHeatLevel") ? Math.max(0, tag.getInteger("BurnHeatLevel")) : LEGACY_HEAT_LEVEL;
        buffer.readFromNBT(tag);
    }
}
