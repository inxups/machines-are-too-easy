package com.pixulse.machines.machine.assembler;

import com.pixulse.machines.fluid.FluidBuckets;
import com.pixulse.machines.fluid.FluidTank;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.pipe.PipeFluidProvider;
import com.pixulse.machines.recipe.AssemblerRecipe;
import com.pixulse.machines.recipe.AssemblerRecipeRegistry;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.energy.RustedEnergyProvider;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockHandle;
import moddedmite.rustedironcore.api.multiblock.MultiblockListener;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import net.minecraft.Block;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EntityItem;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.ISidedInventory;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;
import net.minecraft.Packet;
import net.minecraft.Packet132TileEntityData;
import net.minecraft.ResourceLocation;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

public class AssemblerTile extends TileEntity implements MultiblockListener, ISidedInventory, RustedEnergyProvider, PipeFluidProvider {
    public static final int INPUT_SLOT_COUNT = 9;
    public static final int SLOT_INPUT_0 = 0;
    public static final int SLOT_INPUT_1 = 1;
    public static final int SLOT_INPUT_2 = 2;
    public static final int SLOT_INPUT_3 = 3;
    public static final int SLOT_INPUT_4 = 4;
    public static final int SLOT_INPUT_5 = 5;
    public static final int SLOT_INPUT_6 = 6;
    public static final int SLOT_INPUT_7 = 7;
    public static final int SLOT_INPUT_8 = 8;
    public static final int SLOT_INPUT_LAST = SLOT_INPUT_0 + INPUT_SLOT_COUNT - 1;
    public static final int SLOT_FLUID_IN = 9;
    public static final int SLOT_FLUID_OUT = 10;
    public static final int SLOT_OUTPUT = 11;
    public static final int INVENTORY_SIZE = 12;

    public static final int FLUID_CAPACITY = 4000;
    public static final int ENERGY_CAPACITY = 10_000;
    public static final int MAX_ENERGY_INPUT = 32;
    private static final int DEFAULT_PROGRESS_TOTAL = 200;
    private static final int SLOT_LAYOUT_3X3 = 2;
    private static final String INJECTING_SYNC_KEY = "InjectingFluidVisual";

    private static final int[] SLOTS_TOP = {
            SLOT_INPUT_0, SLOT_INPUT_1, SLOT_INPUT_2,
            SLOT_INPUT_3, SLOT_INPUT_4, SLOT_INPUT_5,
            SLOT_INPUT_6, SLOT_INPUT_7, SLOT_INPUT_8
    };
    private static final int[] SLOTS_SIDES = {
            SLOT_INPUT_0, SLOT_INPUT_1, SLOT_INPUT_2,
            SLOT_INPUT_3, SLOT_INPUT_4, SLOT_INPUT_5,
            SLOT_INPUT_6, SLOT_INPUT_7, SLOT_INPUT_8,
            SLOT_FLUID_IN
    };
    private static final int[] SLOTS_BOTTOM = {SLOT_FLUID_OUT, SLOT_OUTPUT};

    private final ItemStack[] items = new ItemStack[INVENTORY_SIZE];
    private final FluidTank fluidTank;
    private final ResourceLocation structureId;
    private final Supplier<MultiblockPattern> pattern;
    private final Supplier<Block> controller;
    private final String machineName;
    private final List<AssemblerRecipe> recipes;
    private final SimpleRustedEnergyStorage energyBuffer =
            new SimpleRustedEnergyStorage(ENERGY_CAPACITY, MAX_ENERGY_INPUT, 0, 0, this::markDirty);
    private final RustedEnergyStorage energyInput = new SimpleRustedEnergyStorage(ENERGY_CAPACITY, MAX_ENERGY_INPUT, 0) {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            if (!formed || isInvalid() || worldObj == null || worldObj.isRemote) {
                return 0;
            }
            return energyBuffer.receiveEnergy(maxReceive, simulate);
        }

        @Override
        public int getEnergyStored() {
            return formed ? energyBuffer.getEnergyStored() : 0;
        }
    };

    private MultiblockHandle<AssemblerTile> handle;
    private boolean requestedFormation;
    private boolean formed;
    private boolean running;
    private boolean injectingFluid;
    private boolean insufficientEnergy;
    private int progress;
    private int progressTotal = DEFAULT_PROGRESS_TOTAL;
    private int activeEnergyPerTick;
    private int retryTicks;
    private int clientShape;

    public AssemblerTile() {
        this(AssemblerStructure.ID, AssemblerStructure::pattern, () -> MATEBlocks.assemblerController,
                "assembler", AssemblerRecipeRegistry.recipes(), null);
    }

    protected AssemblerTile(ResourceLocation structureId, Supplier<MultiblockPattern> pattern,
                             Supplier<Block> controller, String machineName, List<AssemblerRecipe> recipes,
                             MATEFluid acceptedFluid) {
        this.structureId = structureId;
        this.pattern = pattern;
        this.controller = controller;
        this.machineName = machineName;
        this.recipes = recipes;
        this.fluidTank = new FluidTank(FLUID_CAPACITY, this::markDirty, acceptedFluid);
    }

    protected boolean isKnownIngredient(ItemStack stack) {
        return AssemblerRecipeRegistry.isKnownIngredient(recipes, stack);
    }

    protected final boolean hasFormedPorts() {
        return formed && !isInvalid();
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
        MATENetwork.openAssembler(serverPlayer, this);
        return true;
    }

    public boolean canUseGui(EntityPlayer player) {
        return formed && !isInvalid() && worldObj != null && player.worldObj == worldObj
                && worldObj.getBlockTileEntity(xCoord, yCoord, zCoord) == this
                && getDistanceFrom(player.posX, player.posY, player.posZ) <= 64.0D
                && player.canPlayerEdit(xCoord, yCoord, zCoord, player.getHeldItemStack());
    }

    public RustedEnergyStorage energyBuffer() {
        return energyBuffer;
    }

    @Override
    public FluidTank getPipeTank(EnumFace side, boolean extract) {
        return side == null || !hasFormedPorts() ? null : fluidTank;
    }

    public FluidTank fluidTank() {
        return fluidTank;
    }

    public int progress() {
        return progress;
    }

    public int progressTotal() {
        return progressTotal;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isInjectingFluid() {
        return injectingFluid;
    }

    public boolean isInsufficientEnergy() {
        return insufficientEnergy;
    }

    public int activeEnergyPerTick() {
        return activeEnergyPerTick;
    }

    @Override
    public RustedEnergyStorage getEnergyStorage(EnumFace face) {
        return face == null || !hasFormedPorts() ? null : energyInput;
    }

    public static RustedEnergyStorage findFrameEnergyStorage(World world, int x, int y, int z, Block block,
                                                              int metadata, TileEntity tile, EnumFace side) {
        if (world.isRemote || side == null) {
            return null;
        }
        BlockPos controllerPos = AssemblerStructure.findFormedController(world, x, y, z);
        if (controllerPos == null) {
            return null;
        }
        if (world.getBlockTileEntity(controllerPos.x(), controllerPos.y(), controllerPos.z()) instanceof AssemblerTile owner
                && owner.formed && !owner.isInvalid()) {
            return owner.energyInput;
        }
        return null;
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) {
            return;
        }
        if (worldObj.isRemote) {
            int metadata = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
            int shape = metadata & (AssemblerStructure.FORMED | 3);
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

        if (!formed) {
            running = false;
            insufficientEnergy = false;
            activeEnergyPerTick = 0;
            if (progress != 0) {
                progress = 0;
                markDirty();
            }
            setVisualState(false, false);
            return;
        }

        boolean dirty = processFluidSlots();

        ItemStack[] inputSlots = Arrays.copyOfRange(items, SLOT_INPUT_0, SLOT_INPUT_0 + INPUT_SLOT_COUNT);
        AssemblerRecipeRegistry.MatchResult match = AssemblerRecipeRegistry.findMatch(
                recipes, inputSlots, fluidTank.getFluid(), fluidTank.getAmount());

        boolean usesFluid = false;
        if (match != null && canInsertIntoSlot(SLOT_OUTPUT, match.recipe().outputCopy())) {
            AssemblerRecipe recipe = match.recipe();
            int nextTotal = Math.max(1, recipe.durationTicks());
            if (progressTotal != nextTotal) {
                progressTotal = nextTotal;
                if (progress > progressTotal) {
                    progress = 0;
                }
                dirty = true;
            }
            activeEnergyPerTick = recipe.energyPerTick();
            int cost = recipe.energyPerTick();
            if (cost == 0 || energyBuffer.extractEnergyInternal(cost, true) >= cost) {
                if (cost > 0) {
                    energyBuffer.extractEnergyInternal(cost, false);
                }
                running = true;
                usesFluid = recipe.fluidAmount() > 0;
                insufficientEnergy = false;
                progress++;
                dirty = true;
                if (progress >= progressTotal) {
                    progress = 0;
                    assemble(match);
                }
            } else {
                running = false;
                insufficientEnergy = true;
            }
        } else {
            running = false;
            insufficientEnergy = false;
            activeEnergyPerTick = 0;
            if (progress != 0) {
                progress = 0;
                dirty = true;
            }
        }

        setVisualState(running, usesFluid);
        if (dirty) {
            onInventoryChanged();
        }
    }

    private boolean processFluidSlots() {
        ItemStack in = items[SLOT_FLUID_IN];
        if (in == null || in.stackSize <= 0) {
            return false;
        }
        MATEFluid bucketFluid = FluidBuckets.getFluid(in);
        if (bucketFluid != null) {
            if (fluidTank.fill(bucketFluid, FluidBuckets.BUCKET_VOLUME, true) < FluidBuckets.BUCKET_VOLUME) {
                return false;
            }
            ItemStack empty = FluidBuckets.drainBucket(in);
            if (empty == null || !canInsertIntoSlot(SLOT_FLUID_OUT, empty)) {
                return false;
            }
            fluidTank.fill(bucketFluid, FluidBuckets.BUCKET_VOLUME, false);
            consumeFluidInput(1);
            insertIntoSlot(SLOT_FLUID_OUT, empty);
            return true;
        }

        if (FluidBuckets.isEmptyBucket(in) && !fluidTank.isEmpty()
                && fluidTank.getAmount() >= FluidBuckets.BUCKET_VOLUME) {
            ItemStack filled = FluidBuckets.fillBucket(in, fluidTank.getFluid());
            if (filled == null || !canInsertIntoSlot(SLOT_FLUID_OUT, filled)) {
                return false;
            }
            fluidTank.drain(FluidBuckets.BUCKET_VOLUME, false);
            consumeFluidInput(1);
            insertIntoSlot(SLOT_FLUID_OUT, filled);
            return true;
        }
        return false;
    }

    private void consumeFluidInput(int amount) {
        if (items[SLOT_FLUID_IN] == null) {
            return;
        }
        items[SLOT_FLUID_IN].stackSize -= amount;
        if (items[SLOT_FLUID_IN].stackSize <= 0) {
            items[SLOT_FLUID_IN] = null;
        }
    }

    private void assemble(AssemblerRecipeRegistry.MatchResult match) {
        int[] consumeCounts = match.consumeCounts();
        for (int slot = SLOT_INPUT_0; slot <= SLOT_INPUT_LAST; slot++) {
            int consume = consumeCounts[slot];
            if (consume <= 0 || items[slot] == null) {
                continue;
            }
            items[slot].stackSize -= consume;
            if (items[slot].stackSize <= 0) {
                items[slot] = null;
            }
        }
        AssemblerRecipe recipe = match.recipe();
        if (recipe.fluidInput() != null && recipe.fluidAmount() > 0) {
            fluidTank.drain(recipe.fluidInput(), recipe.fluidAmount(), false);
        }
        insertIntoSlot(SLOT_OUTPUT, recipe.outputCopy());
    }

    private boolean canInsertIntoSlot(int slot, ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) {
            return false;
        }
        ItemStack existing = items[slot];
        if (existing == null) {
            return stack.stackSize <= getInventoryStackLimit() && stack.stackSize <= stack.getMaxStackSize();
        }
        if (existing.itemID != stack.itemID || existing.getItemSubtype() != stack.getItemSubtype()
                || !ItemStack.areItemStackTagsEqual(existing, stack)) {
            return false;
        }
        int combined = existing.stackSize + stack.stackSize;
        return combined <= getInventoryStackLimit() && combined <= existing.getMaxStackSize();
    }

    private void insertIntoSlot(int slot, ItemStack stack) {
        if (items[slot] == null) {
            items[slot] = stack;
        } else {
            items[slot].stackSize += stack.stackSize;
        }
    }

    private void checkStructure(EntityPlayer player) {
        var match = pattern.get().match(worldObj, xCoord, yCoord, zCoord,
                AssemblerStructure.front(worldObj.getBlockMetadata(xCoord, yCoord, zCoord)));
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
                            "mate." + machineName + ".mismatch", pos.x(), pos.y(), pos.z());
                    message.addKey("mate." + machineName + ".part." + failure.expected());
                    if (player instanceof ServerPlayer serverPlayer) {
                        serverPlayer.sendChatToPlayer(message);
                    }
                }
            }
            return;
        }

        for (BlockPos pos : match.positions()) {
            for (var other : MultiblockTracker.findAt(worldObj, pos)) {
                if (other.owner() != this) {
                    disassemble();
                    if (player != null) {
                        tell(player, "overlap");
                    }
                    return;
                }
            }
        }
        if (handle == null || !handle.isRegistered()) {
            handle = MultiblockTracker.register(worldObj, this, structureId, match, this);
        } else if (!handle.positions().equals(match.positions())) {
            handle.updatePositions(match.positions());
        }
        boolean newlyFormed = !formed;
        requestedFormation = true;
        formed = true;
        markDirty();
        setVisualState(running, injectingFluid);
        if (newlyFormed) {
            notifyNeighborCables(match.positions());
        }
        if (player != null) {
            tell(player, "formed");
        }
    }

    private void notifyNeighborCables(Set<BlockPos> positions) {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        for (BlockPos pos : positions) {
            worldObj.notifyBlocksOfNeighborChange(pos.x(), pos.y(), pos.z(),
                    worldObj.getBlockId(pos.x(), pos.y(), pos.z()));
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
            setVisualState(false, false);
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
        boolean wasFormed = formed;
        Set<BlockPos> oldPositions = handle != null ? handle.positions() : Set.of();
        requestedFormation = false;
        formed = false;
        running = false;
        insufficientEnergy = false;
        activeEnergyPerTick = 0;
        untrack();
        markDirty();
        setVisualState(false, false);
        if (wasFormed && !oldPositions.isEmpty()) {
            notifyNeighborCables(oldPositions);
        }
    }

    private void untrack() {
        if (handle != null) {
            handle.unregister();
            handle = null;
        }
    }

    private void setVisualState(boolean isRunning, boolean isInjectingFluid) {
        if (worldObj == null || worldObj.getBlock(xCoord, yCoord, zCoord) != controller.get()) {
            return;
        }
        boolean injectionChanged = injectingFluid != isInjectingFluid;
        injectingFluid = isInjectingFluid;
        int old = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int next = (old & 3) | (formed ? AssemblerStructure.FORMED : 0)
                | (isRunning ? AssemblerStructure.RUNNING : 0);
        if (old != next) {
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, 2);
        } else if (injectionChanged) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    private void refreshClientModel() {
        worldObj.markBlockRangeForRenderUpdate(xCoord - 2, yCoord - 1, zCoord - 2,
                xCoord + 2, yCoord + 2, zCoord + 2);
    }

    private void markDirty() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
    }

    private void tell(EntityPlayer player, String key, Object... args) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                    "mate." + machineName + "." + key, args));
        }
    }

    public void dropInventory() {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        for (int i = 0; i < items.length; i++) {
            ItemStack stack = items[i];
            if (stack != null && stack.stackSize > 0) {
                worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D,
                        stack.copy()));
            }
            items[i] = null;
        }
    }

    @Override
    public int getSizeInventory() {
        return INVENTORY_SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < items.length ? items[slot] : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack stack = getStackInSlot(slot);
        if (stack == null || amount <= 0) {
            return null;
        }
        if (stack.stackSize <= amount) {
            items[slot] = null;
            onInventoryChanged();
            return stack;
        }
        ItemStack split = stack.splitStack(amount);
        if (stack.stackSize <= 0) {
            items[slot] = null;
        }
        onInventoryChanged();
        return split;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemStack stack = getStackInSlot(slot);
        items[slot] = null;
        return stack;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot < 0 || slot >= items.length) {
            return;
        }
        items[slot] = stack;
        if (stack != null && stack.stackSize > getInventoryStackLimit()) {
            stack.stackSize = getInventoryStackLimit();
        }
        onInventoryChanged();
    }

    @Override
    public String getUnlocalizedInvName() {
        return "container." + machineName;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return canUseGui(player);
    }

    @Override
    public void openChest() {
    }

    @Override
    public void closeChest() {
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot == SLOT_OUTPUT || slot == SLOT_FLUID_OUT) {
            return false;
        }
        if (slot == SLOT_FLUID_IN) {
            return FluidBuckets.isSupportedBucket(stack);
        }
        return slot >= SLOT_INPUT_0 && slot <= SLOT_INPUT_LAST;
    }

    @Override
    public void destroyInventory() {
        Arrays.fill(items, null);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        if (side == 0) {
            return SLOTS_BOTTOM;
        }
        return side == 1 ? SLOTS_TOP : SLOTS_SIDES;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return slot == SLOT_OUTPUT || slot == SLOT_FLUID_OUT;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setByte("SlotLayout", (byte) SLOT_LAYOUT_3X3);
        tag.setBoolean("FormationRequested", requestedFormation);
        NBTTagList list = new NBTTagList();
        for (int slot = 0; slot < items.length; slot++) {
            if (items[slot] == null) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("Slot", (byte) slot);
            items[slot].writeToNBT(entry);
            list.appendTag(entry);
        }
        tag.setTag("Items", list);
        tag.setInteger("Progress", progress);
        tag.setInteger("ProgressTotal", progressTotal);
        fluidTank.writeToNBT(tag);
        energyBuffer.writeToNBT(tag);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean(INJECTING_SYNC_KEY, injectingFluid);
        return new Packet132TileEntityData(xCoord, yCoord, zCoord, Handlers.TileEntityData.getType(this), tag);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        if (tag.hasKey(INJECTING_SYNC_KEY)) {
            injectingFluid = tag.getBoolean(INJECTING_SYNC_KEY);
            return;
        }
        super.readFromNBT(tag);
        requestedFormation = tag.getBoolean("FormationRequested");
        Arrays.fill(items, null);
        boolean legacyLayout = tag.getByte("SlotLayout") < SLOT_LAYOUT_3X3;
        NBTTagList list = tag.getTagList("Items");
        for (int i = 0; i < list.tagCount(); i++) {
            if (!(list.tagAt(i) instanceof NBTTagCompound entry)) {
                continue;
            }
            int slot = entry.getByte("Slot") & 255;
            ItemStack loaded = ItemStack.loadItemStackFromNBT(entry);
            if (legacyLayout) {
                switch (slot) {
                    case 0, 1, 2, 3 -> items[slot] = loaded;
                    case 4 -> items[SLOT_FLUID_IN] = loaded;
                    case 5 -> items[SLOT_FLUID_OUT] = loaded;
                    case 6 -> items[SLOT_OUTPUT] = loaded;
                    default -> {
                    }
                }
            } else if (slot >= 0 && slot < items.length) {
                items[slot] = loaded;
            }
        }
        progress = Math.max(0, tag.getInteger("Progress"));
        int loadedTotal = tag.getInteger("ProgressTotal");
        progressTotal = loadedTotal > 0 ? loadedTotal : DEFAULT_PROGRESS_TOTAL;
        fluidTank.readFromNBT(tag);
        energyBuffer.readFromNBT(tag);
    }
}
