package com.pixulse.machines.machine.gravitic.transmitter;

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
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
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

public final class GraviticTransmitterTile extends TileEntity implements IInventory, RustedEnergyProvider, MultiblockListener {
    public static final int ENERGY_CAPACITY = 240_000;
    public static final int MAX_RECEIVE = 2048;

    private final SimpleRustedEnergyStorage energy =
            new SimpleRustedEnergyStorage(ENERGY_CAPACITY, MAX_RECEIVE, MAX_RECEIVE, 0, this::markChanged);
    private final RustedEnergyStorage insertOnly = new SimpleRustedEnergyStorage(ENERGY_CAPACITY, MAX_RECEIVE, 0) {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            if (!formed || isInvalid() || worldObj == null || worldObj.isRemote) {
                return 0;
            }
            return GraviticTransmitterTile.this.energy.receiveEnergy(maxReceive, simulate);
        }

        @Override
        public int getEnergyStored() {
            return formed ? GraviticTransmitterTile.this.energy.getEnergyStored() : 0;
        }
    };

    // Ignition spends the stored charge in one operation. MAX_RECEIVE limits the cable only.
    private boolean payIgnition(int cost) {
        return cost > 0 && energy.extractEnergyInternal(cost, true) == cost
                && energy.extractEnergyInternal(cost, false) == cost;
    }

    private ItemStack cardSlot;
    private MultiblockHandle<GraviticTransmitterTile> handle;
    private boolean formed;
    private boolean formationRequested;
    private int retryTicks;
    private int verifyPollTicks;
    private int clientShape = -1;

    private int detectedTier;
    private boolean headroomOk;
    private int anchoredTier;
    private UUID currentLinkId;
    private int boundPylons;

    private boolean clientVfxInit;
    private boolean clientWasAnchored;
    private int clientIgnitionTicks;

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
        ItemStack held = player.getHeldItemStack();
        if (player.isSneaking() && held != null && held.getItem() == MATEItems.graviticLinkCard) {
            if (bindCard(held)) {
                serverPlayer.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(
                        "mate.transmitter.card_bound", GraviticTier.roman(anchoredTier)));
            } else {
                serverPlayer.sendChatToPlayer(ChatMessageComponent.createFromTranslationKey("mate.transmitter.not_anchored"));
            }
            return;
        }
        openGui(player);
    }

    public boolean openGui(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canUseGui(player)) {
            return false;
        }
        MATENetwork.openGraviticTransmitter(serverPlayer, this);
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
            int shape = worldObj.getBlockMetadata(xCoord, yCoord, zCoord)
                    & (GraviticTransmitterStructure.FORMED | GraviticTransmitterStructure.FACING_MASK);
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
        if (!formed) {
            updateVisualState(false);
            return;
        }

        StructureRotation rotation = GraviticTransmitterStructure.rotation(worldObj.getBlockMetadata(xCoord, yCoord, zCoord));
        BlockPos anchorPos = GraviticTransmitterStructure.geologyAnchorPos(xCoord, yCoord, zCoord, rotation);
        int geoTier = GraviticTier.detectGeologicalTier(worldObj, anchorPos.x(), anchorPos.y(), anchorPos.z());
        boolean clearTop = GraviticTransmitterStructure.checkRiftHeadroom(worldObj, xCoord, yCoord, zCoord, rotation);

        boolean envChanged = geoTier != detectedTier || clearTop != headroomOk;
        detectedTier = geoTier;
        headroomOk = clearTop;

        if (geoTier < GraviticTier.TIER_2 || !clearTop) {
            if (anchoredTier > 0 || currentLinkId != null) {
                revokeLink();
            }
            updateVisualState(false);
            if (envChanged) {
                syncToClients();
            }
            return;
        }

        GraviticLinkRegistry registry = GraviticLinkRegistry.get(worldObj);
        if (registry == null) {
            return;
        }
        GraviticLinkRegistry.TransmitterRecord record = currentLinkId != null
                ? registry.findRecord(currentLinkId)
                : registry.findByPos(worldObj.provider.dimensionId, xCoord, yCoord, zCoord);

        if (record == null || !record.anchored() || !record.active() || record.tier() != geoTier) {
            if (record != null) {
                registry.revokeAt(worldObj.provider.dimensionId, xCoord, yCoord, zCoord);
            }
            currentLinkId = null;
            anchoredTier = 0;
            boundPylons = 0;
            int cost = GraviticTier.ignitionCost(geoTier);
            if (payIgnition(cost)) {
                record = registry.anchorTransmitter(worldObj, xCoord, yCoord, zCoord, geoTier);
                if (record != null) {
                    currentLinkId = record.linkId();
                    anchoredTier = geoTier;
                    boundPylons = record.boundCount();
                    bindCard(cardSlot);
                    BlockPos center = GraviticTransmitterStructure.centerPos(xCoord, yCoord, zCoord, rotation);
                    worldObj.playSoundEffect(center.x() + 0.5D, yCoord + 4.5D, center.z() + 0.5D,
                            "ambient.weather.thunder", 0.85F, 1.25F);
                    worldObj.playSoundEffect(center.x() + 0.5D, yCoord + 4.5D, center.z() + 0.5D,
                            "imported.portal.runegate", 1.0F, 0.85F);
                    syncToClients();
                }
            } else if (envChanged) {
                syncToClients();
            }
            updateVisualState(anchoredTier >= GraviticTier.TIER_2);
            return;
        }

        currentLinkId = record.linkId();
        anchoredTier = record.tier();
        int oldBound = boundPylons;
        boundPylons = record.boundCount();
        if (verifyPollTicks-- <= 0) {
            verifyPollTicks = 20;
            registry.verifyLive(currentLinkId, worldObj.provider.dimensionId, xCoord, yCoord, zCoord,
                    geoTier, true, worldObj.getTotalWorldTime());
        }
        bindCard(cardSlot);
        updateVisualState(true);
        if (envChanged || oldBound != boundPylons) {
            syncToClients();
        }
    }

    public boolean bindCard(ItemStack stack) {
        if (worldObj == null || worldObj.isRemote || !formed || anchoredTier < GraviticTier.TIER_2 || currentLinkId == null) {
            return false;
        }
        if (stack == null || stack.getItem() != MATEItems.graviticLinkCard) {
            return false;
        }
        GraviticLinkRegistry registry = GraviticLinkRegistry.get(worldObj);
        if (registry == null) {
            return false;
        }
        GraviticLinkRegistry.TransmitterRecord record = registry.findRecord(currentLinkId);
        if (record == null || !record.active()) {
            return false;
        }
        UUID existing = GraviticLinkCardItem.readLinkId(stack);
        if (!currentLinkId.equals(existing)) {
            GraviticLinkCardItem.writeBinding(stack, record, worldObj.getTotalWorldTime());
            markChanged();
        }
        return true;
    }

    public void resetLink() {
        revokeLink();
        updateVisualState(false);
        syncToClients();
    }

    public void revokeLink() {
        if (worldObj != null && !worldObj.isRemote) {
            GraviticLinkRegistry registry = GraviticLinkRegistry.get(worldObj);
            if (registry != null) {
                registry.revokeAt(worldObj.provider.dimensionId, xCoord, yCoord, zCoord);
            }
        }
        currentLinkId = null;
        anchoredTier = 0;
        boundPylons = 0;
        markChanged();
    }

    private ChatMessageComponent checkStructure() {
        var match = GraviticTransmitterStructure.pattern().match(worldObj, xCoord, yCoord, zCoord,
                GraviticTransmitterStructure.front(worldObj.getBlockMetadata(xCoord, yCoord, zCoord)));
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

        StructureRotation rotation = GraviticTransmitterStructure.rotation(worldObj.getBlockMetadata(xCoord, yCoord, zCoord));
        BlockPos anchorPos = GraviticTransmitterStructure.geologyAnchorPos(xCoord, yCoord, zCoord, rotation);
        int geoTier = GraviticTier.detectGeologicalTier(worldObj, anchorPos.x(), anchorPos.y(), anchorPos.z());
        if (geoTier < GraviticTier.TIER_2) {
            disassemble();
            return ChatMessageComponent.createFromTranslationKey("mate.transmitter.bad_geology");
        }
        if (!GraviticTransmitterStructure.checkRiftHeadroom(worldObj, xCoord, yCoord, zCoord, rotation)) {
            disassemble();
            return ChatMessageComponent.createFromTranslationKey("mate.transmitter.blocked_rift");
        }

        boolean newlyFormed = !formed;
        formed = true;
        detectedTier = geoTier;
        headroomOk = true;
        setFormationRequested(true);
        retryTicks = 0;
        if (handle == null || !handle.isRegistered()) {
            handle = MultiblockTracker.register(worldObj, this, GraviticTransmitterStructure.ID, match, this);
        } else if (!handle.positions().equals(match.positions())) {
            handle.updatePositions(match.positions());
        }
        updateVisualState(anchoredTier >= GraviticTier.TIER_2);
        if (newlyFormed) {
            syncToClients();
        }
        return null;
    }

    private void disassemble() {
        setFormationRequested(false);
        retryTicks = 0;
        untrack();
        revokeLink();
        updateVisualState(false);
    }

    private void suspendLocalOnly() {
        untrack();
        updateVisualState(false);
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
        if (world.isRemote) {
            return;
        }
        if (oldId != newId || (pos.x() == xCoord && pos.y() == yCoord && pos.z() == zCoord
                && (oldMeta & GraviticTransmitterStructure.FACING_MASK) != (newMeta & GraviticTransmitterStructure.FACING_MASK))) {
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
            suspendLocalOnly();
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

    private void updateVisualState(boolean running) {
        if (worldObj == null || worldObj.getBlockId(xCoord, yCoord, zCoord) != MATEBlocks.graviticTransmitter.blockID) {
            return;
        }
        int old = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int next = (old & GraviticTransmitterStructure.FACING_MASK)
                | (formed ? GraviticTransmitterStructure.FORMED : 0)
                | (running ? GraviticTransmitterStructure.RUNNING : 0);
        if (old != next) {
            boolean formChanged = ((old ^ next) & GraviticTransmitterStructure.FORMED) != 0;
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, formChanged ? 3 : 2);
        }
    }

    private void refreshClientModel() {
        if (worldObj != null) {
            worldObj.markBlockRangeForRenderUpdate(xCoord - 3, yCoord - 1, zCoord - 3, xCoord + 3, yCoord + 7, zCoord + 3);
        }
    }

    public boolean isFormed() {
        return formed;
    }

    public int detectedTier() {
        return detectedTier;
    }

    public int anchoredTier() {
        return anchoredTier;
    }

    public float ignitionProgress(float partialTick) {
        if (clientIgnitionTicks <= 0) {
            return -1.0F;
        }
        float prog = (20.0F - (clientIgnitionTicks - partialTick)) / 20.0F;
        return Math.max(0.0F, Math.min(1.0F, prog));
    }

    private void tickClientEffects() {
        boolean anchored = isAnchored();
        if (!clientVfxInit) {
            clientVfxInit = true;
            clientWasAnchored = anchored;
        }
        if (clientIgnitionTicks > 0) {
            clientIgnitionTicks--;
        }
        if (!formed) {
            clientWasAnchored = anchored;
            return;
        }
        StructureRotation rotation = GraviticTransmitterStructure.rotation(worldObj.getBlockMetadata(xCoord, yCoord, zCoord));
        BlockPos center = GraviticTransmitterStructure.centerPos(xCoord, yCoord, zCoord, rotation);
        double cx = center.x() + 0.5D;
        double cy = yCoord + 4.95D;
        double cz = center.z() + 0.5D;
        boolean nearPlayer = worldObj.getClosestPlayer(cx, cy, cz, 32.0D, true) != null;

        if (!clientWasAnchored && anchored) {
            clientIgnitionTicks = 20;
            if (nearPlayer) {
                EnumParticle tierBurst = anchoredTier == GraviticTier.TIER_3
                        ? EnumParticle.flame
                        : EnumParticle.witchMagic;
                for (int i = 0; i < 14; i++) {
                    double theta = (Math.PI * 2.0D * i) / 14.0D;
                    double speed = 0.20D + worldObj.rand.nextDouble() * 0.12D;
                    worldObj.spawnParticle(i % 2 == 0 ? EnumParticle.fireworkSpark : tierBurst,
                            cx, cy, cz, Math.cos(theta) * speed, 0.08D, Math.sin(theta) * speed);
                }
            }
        }
        clientWasAnchored = anchored;

        if (anchored && nearPlayer && (worldObj.getTotalWorldTime() + xCoord + zCoord) % 2 == 0) {
            EnumParticle riftParticle = anchoredTier == GraviticTier.TIER_3
                    ? EnumParticle.portal_nether
                    : EnumParticle.portal_underworld;
            double theta = worldObj.rand.nextDouble() * Math.PI * 2.0D;
            double radius = 0.7D + worldObj.rand.nextDouble() * 0.5D;
            worldObj.spawnParticle(riftParticle, cx, cy, cz,
                    Math.cos(theta) * radius, 0.4D + worldObj.rand.nextDouble() * 0.8D, Math.sin(theta) * radius);
            if (anchoredTier == GraviticTier.TIER_3 && worldObj.rand.nextInt(3) == 0) {
                worldObj.spawnParticle(EnumParticle.flame, cx, cy, cz,
                        (worldObj.rand.nextDouble() - 0.5D) * 0.06D, 0.06D,
                        (worldObj.rand.nextDouble() - 0.5D) * 0.06D);
            }
            worldObj.spawnParticle(EnumParticle.enchantmenttable,
                    cx + (worldObj.rand.nextDouble() - 0.5D) * 0.6D,
                    cy + 0.2D,
                    cz + (worldObj.rand.nextDouble() - 0.5D) * 0.6D,
                    0.0D, 0.08D, 0.0D);
        }
    }

    public boolean isAnchored() {
        return anchoredTier >= GraviticTier.TIER_2 && currentLinkId != null;
    }

    public boolean isHeadroomOk() {
        return headroomOk;
    }

    public int boundPylons() {
        return boundPylons;
    }

    public RustedEnergyStorage energyBuffer() {
        return energy;
    }

    public void dropInventory() {
        revokeLink();
        if (worldObj != null && !worldObj.isRemote && cardSlot != null && cardSlot.stackSize > 0) {
            worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D, cardSlot.copy()));
            cardSlot = null;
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
                ? (worldObj.getBlockMetadata(xCoord, yCoord, zCoord) & GraviticTransmitterStructure.FORMED) != 0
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
    public String getUnlocalizedInvName() {
        return "container.gravitic_transmitter";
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
        tag.setInteger("SyncDetectedTier", detectedTier);
        tag.setBoolean("SyncHeadroom", headroomOk);
        tag.setInteger("SyncBound", boundPylons);
        return new Packet132TileEntityData(xCoord, yCoord, zCoord, Handlers.TileEntityData.getType(this), tag);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        energy.readFromNBT(tag);
        formationRequested = tag.getBoolean("FormationRequested");
        anchoredTier = tag.getInteger("AnchoredTier");
        long most = tag.getLong("LinkMost");
        long least = tag.getLong("LinkLeast");
        currentLinkId = (most == 0L && least == 0L) ? null : new UUID(most, least);
        cardSlot = tag.hasKey("Card") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Card")) : null;
        if (tag.hasKey("SyncFormed")) {
            formed = tag.getBoolean("SyncFormed");
            detectedTier = tag.getInteger("SyncDetectedTier");
            headroomOk = tag.getBoolean("SyncHeadroom");
            boundPylons = tag.getInteger("SyncBound");
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        energy.writeToNBT(tag);
        tag.setBoolean("FormationRequested", formationRequested);
        tag.setInteger("AnchoredTier", anchoredTier);
        if (currentLinkId != null) {
            tag.setLong("LinkMost", currentLinkId.getMostSignificantBits());
            tag.setLong("LinkLeast", currentLinkId.getLeastSignificantBits());
        }
        if (cardSlot != null) {
            NBTTagCompound cTag = new NBTTagCompound();
            cardSlot.writeToNBT(cTag);
            tag.setCompoundTag("Card", cTag);
        }
    }
}
