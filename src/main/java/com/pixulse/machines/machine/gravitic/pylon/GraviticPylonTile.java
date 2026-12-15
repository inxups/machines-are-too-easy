package com.pixulse.machines.machine.gravitic.pylon;

import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.register.MATEBlocks;
import com.pixulse.machines.register.MATEItems;
import moddedmite.rustedironcore.api.energy.RustedEnergyProvider;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockHandle;
import moddedmite.rustedironcore.api.multiblock.MultiblockListener;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EntityItem;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.EnumParticle;
import net.minecraft.IInventory;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.Packet;
import net.minecraft.Packet132TileEntityData;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.Set;
import java.util.UUID;
import com.pixulse.machines.machine.gravitic.GraviticLinkCardItem;
import com.pixulse.machines.machine.gravitic.GraviticLinkRegistry;
import com.pixulse.machines.machine.gravitic.GraviticTier;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserTile;

public final class GraviticPylonTile extends TileEntity implements IInventory, RustedEnergyProvider, MultiblockListener {
    public static final int ENERGY_CAPACITY = 2_048;
    public static final int MAX_RECEIVE = 128;

    public static final int STATUS_NATIVE = 0;
    public static final int STATUS_LINKED_T2 = 1;
    public static final int STATUS_LINKED_T3 = 2;
    public static final int STATUS_CARD_OFFLINE = 3;
    public static final int STATUS_QUOTA_FULL = 4;

    private final SimpleRustedEnergyStorage energy =
            new SimpleRustedEnergyStorage(ENERGY_CAPACITY, MAX_RECEIVE, MAX_RECEIVE, 0, this::markChanged);
    private final RustedEnergyStorage insertOnly = new SimpleRustedEnergyStorage(ENERGY_CAPACITY, MAX_RECEIVE, 0) {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            if (!formed || isInvalid() || worldObj == null || worldObj.isRemote) {
                return 0;
            }
            return GraviticPylonTile.this.energy.receiveEnergy(maxReceive, simulate);
        }

        @Override
        public int getEnergyStored() {
            return formed ? GraviticPylonTile.this.energy.getEnergyStored() : 0;
        }
    };

    private ItemStack cardSlot;
    private MultiblockHandle<GraviticPylonTile> handle;
    private boolean formed;
    private boolean formationRequested;
    private int retryTicks;
    private int linkPollTicks;
    private int clientShape = -1;
    private double clientAnimPhase;
    private double prevClientAnimPhase;

    private UUID boundLinkId;
    private int linkStatus = STATUS_NATIVE;
    private int activeTier = GraviticTier.TIER_1;
    private boolean upkeepStarved;

    private BlockPos claimedWell;
    private boolean hasTarget;
    private double targetX;
    private double targetY;
    private double targetZ;
    private boolean runningBeam;

    private int txDim;
    private int txX;
    private int txY;
    private int txZ;
    private int txBoundCount;

    public void interact(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canAccess(player)) {
            return;
        }
        if (!formed) {
            ChatMessageComponent problem = checkStructure();
            if (problem != null) {
                serverPlayer.sendChatToPlayer(problem);
                return;
            }
        }
        openGui(player);
    }

    public boolean openGui(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canUseGui(player)) {
            return false;
        }
        MATENetwork.openGraviticPylon(serverPlayer, this);
        return true;
    }

    public boolean canUseGui(EntityPlayer player) {
        return formed && canAccess(player);
    }

    private boolean canAccess(EntityPlayer player) {
        return !isInvalid() && player.worldObj == worldObj && isUseableByPlayer(player)
                && player.canPlayerEdit(xCoord, yCoord, zCoord, player.getHeldItemStack());
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) {
            return;
        }
        if (worldObj.isRemote) {
            int shape = worldObj.getBlockMetadata(xCoord, yCoord, zCoord) & GraviticPylonStructure.FORMED;
            if (shape != clientShape) {
                clientShape = shape;
                refreshClientModel();
            }
            tickClientEffects();
            return;
        }
        if (!formed && formationRequested && retryTicks-- <= 0) {
            checkStructure();
        }
        if (formed) {
            if (linkPollTicks-- <= 0) {
                linkPollTicks = 20;
                updateCrossDimLink();
            }
            validateClaimedWell();
            updateVisualMetadata();
        } else {
            releaseClaim();
            releaseCrossDimLink();
        }
    }

    private void updateCrossDimLink() {
        int prevStatus = linkStatus;
        int prevTier = activeTier;
        int prevBound = txBoundCount;
        GraviticLinkRegistry registry = GraviticLinkRegistry.get(worldObj);
        if (registry == null) {
            return;
        }
        GraviticLinkRegistry.PylonRef selfRef = new GraviticLinkRegistry.PylonRef(
                worldObj.provider.dimensionId, xCoord, yCoord, zCoord);
        if (cardSlot == null || cardSlot.getItem() != MATEItems.graviticLinkCard
                || !GraviticLinkCardItem.isBound(cardSlot)) {
            releaseCrossDimLink();
            activeTier = GraviticTier.TIER_1;
            linkStatus = STATUS_NATIVE;
            txDim = txX = txY = txZ = txBoundCount = 0;
        } else {
            UUID cardId = GraviticLinkCardItem.readLinkId(cardSlot);
            if (boundLinkId != null && !boundLinkId.equals(cardId)) {
                registry.unbindPylon(boundLinkId, selfRef);
                boundLinkId = null;
            }
            GraviticLinkRegistry.BindStatus status = registry.bindPylon(cardId, selfRef);
            if (status == GraviticLinkRegistry.BindStatus.SUCCESS) {
                GraviticLinkRegistry.TransmitterRecord rec = registry.findRecord(cardId);
                if (rec != null && rec.active() && rec.tier() >= GraviticTier.TIER_2) {
                    boundLinkId = cardId;
                    activeTier = rec.tier();
                    linkStatus = activeTier == GraviticTier.TIER_3 ? STATUS_LINKED_T3 : STATUS_LINKED_T2;
                    txDim = rec.dimensionId();
                    txX = rec.x();
                    txY = rec.y();
                    txZ = rec.z();
                    txBoundCount = rec.boundCount();
                } else {
                    activeTier = GraviticTier.TIER_1;
                    linkStatus = STATUS_CARD_OFFLINE;
                }
            } else if (status == GraviticLinkRegistry.BindStatus.LIMIT_REACHED) {
                activeTier = GraviticTier.TIER_1;
                linkStatus = STATUS_QUOTA_FULL;
                GraviticLinkRegistry.TransmitterRecord rec = registry.findRecord(cardId);
                if (rec != null) {
                    txDim = rec.dimensionId();
                    txX = rec.x();
                    txY = rec.y();
                    txZ = rec.z();
                    txBoundCount = rec.boundCount();
                }
            } else {
                activeTier = GraviticTier.TIER_1;
                linkStatus = STATUS_CARD_OFFLINE;
                txDim = GraviticLinkCardItem.readDimension(cardSlot);
                txX = GraviticLinkCardItem.readX(cardSlot);
                txY = GraviticLinkCardItem.readY(cardSlot);
                txZ = GraviticLinkCardItem.readZ(cardSlot);
                txBoundCount = 0;
            }
        }
        if (prevStatus != linkStatus || prevTier != activeTier || prevBound != txBoundCount) {
            syncToClients();
        }
    }

    private void releaseCrossDimLink() {
        if (boundLinkId != null && worldObj != null && !worldObj.isRemote) {
            GraviticLinkRegistry registry = GraviticLinkRegistry.get(worldObj);
            if (registry != null) {
                registry.unbindPylon(boundLinkId, new GraviticLinkRegistry.PylonRef(
                        worldObj.provider.dimensionId, xCoord, yCoord, zCoord));
            }
        }
        boundLinkId = null;
        upkeepStarved = false;
    }

    private void validateClaimedWell() {
        if (claimedWell == null) {
            if (hasTarget || runningBeam) {
                hasTarget = false;
                runningBeam = false;
                syncToClients();
            }
            return;
        }
        if (!worldObj.blockExists(claimedWell.x(), claimedWell.y(), claimedWell.z())
                || !(worldObj.getBlockTileEntity(claimedWell.x(), claimedWell.y(), claimedWell.z()) instanceof GraviticCollapserTile well)
                || well.isInvalid() || !well.isFormed()) {
            releaseClaim();
        }
    }

    public boolean claimBy(BlockPos wellPos, double tx, double ty, double tz, boolean activeBeam) {
        if (!formed || isInvalid() || worldObj == null || worldObj.isRemote) {
            return false;
        }
        if (claimedWell != null && !claimedWell.equals(wellPos)) {
            if (worldObj.blockExists(claimedWell.x(), claimedWell.y(), claimedWell.z())
                    && worldObj.getBlockTileEntity(claimedWell.x(), claimedWell.y(), claimedWell.z()) instanceof GraviticCollapserTile other
                    && !other.isInvalid() && other.isFormed()) {
                return false;
            }
        }
        boolean changed = claimedWell == null || !claimedWell.equals(wellPos)
                || !hasTarget || runningBeam != activeBeam
                || Math.abs(targetX - tx) > 0.01D || Math.abs(targetY - ty) > 0.01D || Math.abs(targetZ - tz) > 0.01D;
        claimedWell = wellPos;
        hasTarget = true;
        targetX = tx;
        targetY = ty;
        targetZ = tz;
        runningBeam = activeBeam;
        if (changed) {
            syncToClients();
        }
        return true;
    }

    public void releaseFrom(BlockPos wellPos) {
        if (claimedWell != null && claimedWell.equals(wellPos)) {
            releaseClaim();
        }
    }

    private void releaseClaim() {
        if (claimedWell != null || hasTarget || runningBeam) {
            claimedWell = null;
            hasTarget = false;
            runningBeam = false;
            upkeepStarved = false;
            syncToClients();
        }
    }

    public int payUpkeepAndGetTier(SimpleRustedEnergyStorage wellPool, boolean activeProcessing) {
        if (!formed || isInvalid()) {
            return GraviticTier.NONE;
        }
        int baseTier = activeTier;
        if (!activeProcessing || baseTier <= GraviticTier.TIER_1) {
            if (upkeepStarved) {
                upkeepStarved = false;
                syncToClients();
            }
            return baseTier;
        }
        int upkeep = GraviticTier.upkeepPerPylon(baseTier);
        int availPylon = energy.getEnergyStored();
        int availWell = wellPool == null ? 0 : wellPool.getEnergyStored();
        if (availPylon + availWell < upkeep) {
            if (!upkeepStarved) {
                upkeepStarved = true;
                syncToClients();
            }
            return GraviticTier.TIER_1;
        }
        int fromPylon = energy.extractEnergy(upkeep, false);
        int remainder = upkeep - fromPylon;
        if (remainder > 0 && wellPool != null) {
            wellPool.extractEnergy(remainder, false);
        }
        if (upkeepStarved) {
            upkeepStarved = false;
            syncToClients();
        }
        return baseTier;
    }

    public int extractBeamEnergy(int maxAmount) {
        if (!formed || isInvalid() || maxAmount <= 0) {
            return 0;
        }
        return energy.extractEnergy(Math.min(MAX_RECEIVE, maxAmount), false);
    }

    public double visualPhase(float partialTick) {
        return prevClientAnimPhase + (clientAnimPhase - prevClientAnimPhase) * (double) partialTick;
    }

    private void tickClientEffects() {
        prevClientAnimPhase = clientAnimPhase;
        if (!formed || !hasTarget) {
            return;
        }
        boolean activeNow = runningBeam || (worldObj.getBlockMetadata(xCoord, yCoord, zCoord) & GraviticPylonStructure.RUNNING) != 0;
        clientAnimPhase += activeNow ? 0.85D : 0.24D;
        long period = runningBeam ? 2L : 5L;
        if ((worldObj.getTotalWorldTime() + xCoord + zCoord) % period != 0) {
            return;
        }
        double sx = xCoord + 0.5D;
        double sy = yCoord + 4.5D;
        double sz = zCoord + 0.5D;
        if (worldObj.getClosestPlayer(sx, sy, sz, 32.0D, true) == null) {
            return;
        }
        int tier = effectiveTier();
        EnumParticle portal = switch (tier) {
            case GraviticTier.TIER_2 -> EnumParticle.portal_underworld;
            case GraviticTier.TIER_3 -> EnumParticle.portal_nether;
            default -> EnumParticle.runegate;
        };
        double theta = worldObj.rand.nextDouble() * Math.PI * 2.0D;
        double radius = 0.55D + worldObj.rand.nextDouble() * 0.40D;
        worldObj.spawnParticle(portal, sx, sy, sz,
                Math.cos(theta) * radius, (worldObj.rand.nextDouble() - 0.5D) * 0.6D, Math.sin(theta) * radius);

        if (runningBeam && worldObj.rand.nextInt(3) == 0) {
            double t = 0.15D + worldObj.rand.nextDouble() * 0.70D;
            double dx = targetX - sx;
            double dy = targetY - sy;
            double dz = targetZ - sz;
            EnumParticle spark = switch (tier) {
                case GraviticTier.TIER_2 -> EnumParticle.witchMagic;
                case GraviticTier.TIER_3 -> EnumParticle.flame;
                default -> EnumParticle.magicCrit;
            };
            worldObj.spawnParticle(spark, sx + dx * t, sy + dy * t, sz + dz * t,
                    dx * 0.03D, dy * 0.03D, dz * 0.03D);
        }
    }

    public int effectiveTier() {
        return upkeepStarved ? GraviticTier.TIER_1 : activeTier;
    }

    public boolean isFormed() {
        return formed;
    }

    public boolean hasTarget() {
        return hasTarget;
    }

    public boolean isRunningBeam() {
        return runningBeam;
    }

    public double targetX() {
        return targetX;
    }

    public double targetY() {
        return targetY;
    }

    public double targetZ() {
        return targetZ;
    }

    public int linkStatus() {
        return linkStatus;
    }

    public boolean isUpkeepStarved() {
        return upkeepStarved;
    }

    public int txDim() {
        return txDim;
    }

    public int txX() {
        return txX;
    }

    public int txY() {
        return txY;
    }

    public int txZ() {
        return txZ;
    }

    public int txBoundCount() {
        return txBoundCount;
    }

    public RustedEnergyStorage energyBuffer() {
        return energy;
    }

    public void dropInventory() {
        releaseCrossDimLink();
        if (worldObj != null && !worldObj.isRemote && cardSlot != null && cardSlot.stackSize > 0) {
            worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D, cardSlot.copy()));
            cardSlot = null;
        }
    }

    private ChatMessageComponent checkStructure() {
        var match = GraviticPylonStructure.pattern().matchHorizontal(worldObj, xCoord, yCoord, zCoord);
        if (!match.isSuccess()) {
            var failure = match.failure();
            if (!failure.unloadedChunk() || failure.worldPos().y() >= 256 || failure.worldPos().y() < 0) {
                disassemble();
            } else {
                retryTicks = 10;
            }
            var pos = failure.worldPos();
            if (pos.y() < 0 || pos.y() >= 256) {
                return ChatMessageComponent.createFromTranslationWithSubstitutions("mate.gravitic.height_limit", pos.y());
            }
            if (failure.unloadedChunk()) {
                return ChatMessageComponent.createFromTranslationWithSubstitutions(
                        "mate.gravitic.unloaded", pos.x(), pos.y(), pos.z());
            }
            var message = ChatMessageComponent.createFromTranslationWithSubstitutions(
                    "mate.gravitic.mismatch", pos.x(), pos.y(), pos.z());
            message.addKey("mate.gravitic.part." + failure.expected());
            return message;
        }

        for (BlockPos pos : match.positions()) {
            for (var other : MultiblockTracker.findAt(worldObj, pos)) {
                if (other.owner() != this) {
                    disassemble();
                    return ChatMessageComponent.createFromTranslationKey("mate.gravitic.overlap");
                }
            }
        }

        boolean newlyFormed = !formed;
        formed = true;
        setFormationRequested(true);
        retryTicks = 0;
        if (handle == null || !handle.isRegistered()) {
            handle = MultiblockTracker.register(worldObj, this, GraviticPylonStructure.ID, match, this);
        } else if (!handle.positions().equals(match.positions())) {
            handle.updatePositions(match.positions());
        }
        updateVisualMetadata();
        if (newlyFormed) {
            updateCrossDimLink();
            syncToClients();
        }
        return null;
    }

    private void disassemble() {
        setFormationRequested(false);
        retryTicks = 0;
        untrack();
        releaseClaim();
        releaseCrossDimLink();
        updateVisualMetadata();
    }

    private void suspend() {
        untrack();
        updateVisualMetadata();
    }

    private void untrack() {
        formed = false;
        if (handle != null) {
            handle.unregister();
            handle = null;
        }
    }

    @Override
    public void onBlockChanged(MultiblockHandle<?> structure, World world, BlockPos pos,
                               int oldId, int oldMeta, int newId, int newMeta) {
        if (!world.isRemote && oldId != newId) {
            formed = false;
        }
    }

    @Override
    public void onDirty(MultiblockHandle<?> structure, World world, Set<BlockPos> changed) {
        if (!world.isRemote && formationRequested && !formed && !isInvalid()) {
            checkStructure();
        }
    }

    @Override
    public void onChunkLoaded(MultiblockHandle<?> structure, World world, int chunkX, int chunkZ) {
        if (!world.isRemote && formationRequested) {
            checkStructure();
        }
    }

    @Override
    public void onChunkUnloaded(MultiblockHandle<?> structure, World world, int chunkX, int chunkZ) {
        if (chunkX == (xCoord >> 4) && chunkZ == (zCoord >> 4)) {
            untrack();
        } else {
            suspend();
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

    private void updateVisualMetadata() {
        if (worldObj == null || worldObj.getBlockId(xCoord, yCoord, zCoord) != MATEBlocks.graviticPylonController.blockID) {
            return;
        }
        int old = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int next = (formed ? GraviticPylonStructure.FORMED : 0) | (runningBeam ? GraviticPylonStructure.RUNNING : 0);
        if (old != next) {
            boolean formChanged = ((old ^ next) & GraviticPylonStructure.FORMED) != 0;
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, formChanged ? 3 : 2);
        }
    }

    private void refreshClientModel() {
        if (worldObj != null) {
            worldObj.markBlockRangeForRenderUpdate(xCoord - 1, yCoord - 1, zCoord - 1, xCoord + 1, yCoord + 5, zCoord + 1);
        }
    }

    private void setFormationRequested(boolean value) {
        if (formationRequested != value) {
            formationRequested = value;
            markChanged();
        }
    }

    private void markChanged() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
    }

    private void syncToClients() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    private final RustedEnergyStorage ratedInput =
            new com.pixulse.machines.machine.energy.VoltageInput(insertOnly, 8192);

    @Override
    public RustedEnergyStorage getEnergyStorage(EnumFace face) {
        return face == null || isInvalid() || !hasFormedPorts() ? null : ratedInput;
    }

    private boolean hasFormedPorts() {
        if (worldObj == null) {
            return false;
        }
        return worldObj.isRemote
                ? (worldObj.getBlockMetadata(xCoord, yCoord, zCoord) & GraviticPylonStructure.FORMED) != 0
                : formed;
    }

    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot == 0 ? cardSlot : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (slot != 0 || cardSlot == null || amount <= 0) {
            return null;
        }
        ItemStack taken = cardSlot;
        cardSlot = null;
        onInventoryChanged();
        return taken;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemStack stack = cardSlot;
        cardSlot = null;
        return stack;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot != 0) {
            return;
        }
        cardSlot = stack;
        if (stack != null && stack.stackSize > 1) {
            stack.stackSize = 1;
        }
        onInventoryChanged();
    }

    @Override
    public void onInventoryChanged() {
        super.onInventoryChanged();
        if (worldObj != null && !worldObj.isRemote && formed) {
            updateCrossDimLink();
        }
    }

    @Override
    public String getUnlocalizedInvName() {
        return "container.gravitic_pylon";
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj != null && worldObj.getBlockTileEntity(xCoord, yCoord, zCoord) == this
                && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 100.0D;
    }

    @Override
    public void openChest() {
    }

    @Override
    public void closeChest() {
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot == 0 && stack != null && stack.getItem() == MATEItems.graviticLinkCard;
    }

    @Override
    public void destroyInventory() {
        cardSlot = null;
    }

    @Override
    public double getMaxRenderDistanceSquared() {
        return 16384.0D;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        tag.setBoolean("SyncFormed", formed);
        tag.setBoolean("SyncRunning", runningBeam);
        tag.setInteger("SyncTier", effectiveTier());
        tag.setInteger("SyncStatus", linkStatus);
        tag.setBoolean("SyncStarved", upkeepStarved);
        tag.setBoolean("SyncTarget", hasTarget);
        tag.setDouble("TargetX", targetX);
        tag.setDouble("TargetY", targetY);
        tag.setDouble("TargetZ", targetZ);
        tag.setInteger("TxDim", txDim);
        tag.setInteger("TxX", txX);
        tag.setInteger("TxY", txY);
        tag.setInteger("TxZ", txZ);
        tag.setInteger("TxBound", txBoundCount);
        return new Packet132TileEntityData(xCoord, yCoord, zCoord, Handlers.TileEntityData.getType(this), tag);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        energy.readFromNBT(tag);
        formationRequested = tag.getBoolean("FormationRequested");
        cardSlot = tag.hasKey("Card") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Card")) : null;
        if (tag.hasKey("SyncFormed")) {
            formed = tag.getBoolean("SyncFormed");
            runningBeam = tag.getBoolean("SyncRunning");
            activeTier = Math.max(GraviticTier.TIER_1, tag.getInteger("SyncTier"));
            linkStatus = tag.getInteger("SyncStatus");
            upkeepStarved = tag.getBoolean("SyncStarved");
            hasTarget = tag.getBoolean("SyncTarget");
            targetX = tag.getDouble("TargetX");
            targetY = tag.getDouble("TargetY");
            targetZ = tag.getDouble("TargetZ");
            txDim = tag.getInteger("TxDim");
            txX = tag.getInteger("TxX");
            txY = tag.getInteger("TxY");
            txZ = tag.getInteger("TxZ");
            txBoundCount = tag.getInteger("TxBound");
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        energy.writeToNBT(tag);
        tag.setBoolean("FormationRequested", formationRequested);
        if (cardSlot != null) {
            NBTTagCompound cTag = new NBTTagCompound();
            cardSlot.writeToNBT(cTag);
            tag.setCompoundTag("Card", cTag);
        }
    }
}
