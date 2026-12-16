package com.pixulse.machines.machine.gravitic.collapser;

import com.pixulse.machines.machine.ActivityLog;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.recipe.AlloyIngredient;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockHandle;
import moddedmite.rustedironcore.api.multiblock.MultiblockListener;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.AxisAlignedBB;
import net.minecraft.Block;
import net.minecraft.ChatMessageComponent;
import net.minecraft.Entity;
import net.minecraft.EntityItem;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumParticle;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.Packet;
import net.minecraft.Packet132TileEntityData;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import com.pixulse.machines.machine.gravitic.GraviticRecipe;
import com.pixulse.machines.machine.gravitic.GraviticRecipeRegistry;
import com.pixulse.machines.machine.gravitic.GraviticTier;
import com.pixulse.machines.machine.gravitic.hatch.GraviticEnergyHatchTile;
import com.pixulse.machines.machine.gravitic.hatch.GraviticFluidHatchTile;
import com.pixulse.machines.machine.gravitic.hatch.GraviticItemHatchTile;
import com.pixulse.machines.machine.gravitic.pylon.GraviticPylonTile;

public final class GraviticCollapserTile extends TileEntity implements MultiblockListener {
    private final ActivityLog activities = new ActivityLog(this);
    public static final int ENERGY_CAPACITY = 2_000_000;
    public static final int MAX_PYLONS = 8;
    public static final int MIN_CYCLE_TICKS = 120;
    private static final int RESONANCE_DECAY_PER_TICK = 1000;
    private static final double MIN_RADIUS = 4.0D;
    private static final double MAX_RADIUS = 7.5D;
    private static final int MIN_DY = -1;
    private static final int MAX_DY = 2;

    private final SimpleRustedEnergyStorage energy =
            new SimpleRustedEnergyStorage(ENERGY_CAPACITY, 32_768, 32_768, 0, this::markChanged);

    private MultiblockHandle<GraviticCollapserTile> handle;
    private boolean formed;
    private boolean formationRequested;
    private int retryTicks;
    private int clientShape = -1;

    private final List<BlockPos> energyHatchPositions = new ArrayList<>();
    private final List<BlockPos> itemHatchPositions = new ArrayList<>();
    private final List<BlockPos> fluidHatchPositions = new ArrayList<>();
    private final List<BlockPos> linkedPylonPositions = new ArrayList<>();
    private final int[] pylonSyncTiers = new int[MAX_PYLONS];
    private final int[] pylonSyncAngles = new int[MAX_PYLONS];

    private int activeTier = GraviticTier.NONE;
    private int linkedCount;
    private int blockedPylons;
    private boolean symmetric;
    private boolean triRealmConvergence;

    private String activeRecipeId;
    private int progressEnergy;
    private int targetEnergy;
    private int resonanceEnergy;
    private int resonanceCap;
    private int implosionFlashTicks;
    private int implosionCount;
    private int lastIncomingRate;
    private boolean running;

    private boolean clientVfxInit;
    private int clientSeenImplosions;
    private int clientShockwaveTicks;
    private int clientHumTicks;
    private double clientAnimPhase;
    private double prevClientAnimPhase;
    private float clientVisualCharge;
    private float prevClientVisualCharge;

    private int clientSyncTicks;
    private int lastSyncedCharge = -1;
    private int lastSyncedResonance = -1;
    private int lastSyncedFluid = -1;
    private boolean lastSyncedRunning;
    private int lastSyncedTier = -1;
    private int lastSyncedLinked = -1;
    private int lastSyncedBlocked = -1;
    private boolean lastSyncedSym;
    private boolean lastSyncedConv;
    private boolean lastSyncedImploding;

    public void interact(EntityPlayer player) {
        interactAndOpen(player);
    }

    public boolean interactAndOpen(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        if (!canAccess(player)) {
            MachinesAreTooEasy.LOGGER.warn(
                    "GraviticCollapser interact denied at ({},{},{}): invalid={}, worldMatch={}, tileMatch={}, distSq={}, canEdit={}",
                    xCoord, yCoord, zCoord, isInvalid(), player.worldObj == worldObj,
                    worldObj != null && worldObj.getBlockTileEntity(xCoord, yCoord, zCoord) == this,
                    player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D),
                    player.canPlayerEdit(xCoord, yCoord, zCoord, player.getHeldItemStack()));
            return false;
        }
        if (!formed) {
            ChatMessageComponent problem = checkStructure();
            if (problem != null) {
                serverPlayer.sendChatToPlayer(problem);
                return false;
            }
        }
        return openGui(player);
    }

    public boolean openGui(EntityPlayer player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !canUseGui(player)) {
            return false;
        }
        MATENetwork.openGraviticCollapser(serverPlayer, this);
        if (formed && worldObj.getDimensionId() == 0) {
            activities.record("well");
            if (activeTier >= GraviticTier.TIER_1) {
                activities.record("eight");
                if (symmetric) activities.record("symmetric");
            }
            activities.inspect(serverPlayer);
        }
        return true;
    }

    public boolean canUseGui(EntityPlayer player) {
        return formed && canAccess(player);
    }

    private boolean canAccess(EntityPlayer player) {
        return !isInvalid() && worldObj != null && player.worldObj == worldObj
                && worldObj.getBlockTileEntity(xCoord, yCoord, zCoord) == this
                && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 144.0D
                && player.canPlayerEdit(xCoord, yCoord, zCoord, player.getHeldItemStack());
    }

    @Override
    public void updateEntity() {
        if (worldObj == null) {
            return;
        }
        if (worldObj.isRemote) {
            int shape = worldObj.getBlockMetadata(xCoord, yCoord, zCoord)
                    & (GraviticCollapserStructure.FORMED | GraviticCollapserStructure.FACING_MASK);
            if (shape != clientShape) {
                clientShape = shape;
                refreshClientModel();
            }
            if (implosionFlashTicks > 0) {
                implosionFlashTicks--;
            }
            tickClientEffects();
            return;
        }

        if (!formed && formationRequested && retryTicks-- <= 0) {
            checkStructure();
        }
        if (!formed) {
            releaseAllPylons();
            running = false;
            activeTier = GraviticTier.NONE;
            linkedCount = 0;
            if (!formationRequested || retryTicks <= 0) {
                updateVisualMetadata(false);
            }
            return;
        }

        if ((worldObj.getTotalWorldTime() + xCoord + zCoord) % 20 == 0) {
            scanAndClaimPylons();
        }

        int incoming = drainEnergyFromHatches();
        boolean activeProcessing = stepCollapser(incoming);
        pullCavityEntities(activeProcessing);

        running = activeProcessing;
        updateVisualMetadata(activeProcessing);

        if (implosionFlashTicks > 0) {
            implosionFlashTicks--;
        }

        int fluidNow = totalFluidAmount();
        int chargeNow = chargePermille();
        int resNow = resonancePermille();
        boolean implodingNow = isImplodingVisual();
        boolean structuralFlip = running != lastSyncedRunning || activeTier != lastSyncedTier
                || linkedCount != lastSyncedLinked || blockedPylons != lastSyncedBlocked
                || symmetric != lastSyncedSym || triRealmConvergence != lastSyncedConv
                || implodingNow != lastSyncedImploding || fluidNow != lastSyncedFluid;
        boolean progressChanged = chargeNow != lastSyncedCharge || resNow != lastSyncedResonance;
        if (structuralFlip || (progressChanged && ++clientSyncTicks >= 5)) {
            clientSyncTicks = 0;
            lastSyncedCharge = chargeNow;
            lastSyncedResonance = resNow;
            lastSyncedFluid = fluidNow;
            lastSyncedRunning = running;
            lastSyncedTier = activeTier;
            lastSyncedLinked = linkedCount;
            lastSyncedBlocked = blockedPylons;
            lastSyncedSym = symmetric;
            lastSyncedConv = triRealmConvergence;
            lastSyncedImploding = implodingNow;
            syncToClients();
        }
    }

    private int drainEnergyFromHatches() {
        int total = 0;
        for (BlockPos pos : energyHatchPositions) {
            if (!worldObj.blockExists(pos.x(), pos.y(), pos.z())) {
                continue;
            }
            if (worldObj.getBlockTileEntity(pos.x(), pos.y(), pos.z()) instanceof GraviticEnergyHatchTile hatch) {
                int space = Math.max(0, energy.getMaxEnergyStored() - energy.getEnergyStored());
                if (space <= 0) {
                    break;
                }
                int gained = hatch.drainBuffer(Math.min(space, GraviticEnergyHatchTile.MAX_RECEIVE));
                if (gained > 0) {
                    energy.receiveEnergy(gained, false);
                    total += gained;
                }
            }
        }
        return total;
    }

    private boolean stepCollapser(int hatchIncoming) {
        List<GraviticPylonTile> pylons = resolveClaimedPylons();
        if (pylons.size() != linkedPylonPositions.size()) {
            scanAndClaimPylons();
            pylons = resolveClaimedPylons();
        }

        List<GraviticItemHatchTile> itemHatches = resolveItemHatches();
        List<GraviticFluidHatchTile> fluidHatches = resolveFluidHatches();

        int potentialTier = computeArrayTier(pylons, false);
        double fluidMultiplier = triRealmConvergence ? 0.85D : (symmetric ? 1.0D : 1.2D);
        double energyCostMultiplier = symmetric ? 1.0D : 1.2D;
        double speedMultiplier = triRealmConvergence ? 1.2D : 1.0D;

        List<ItemStack> inputSlots = collectInputStacks(itemHatches);
        MATEFluid fluid = firstFluid(fluidHatches);
        int fluidAmount = fluid == null ? 0 : sumFluid(fluidHatches, fluid);

        GraviticRecipeRegistry.MatchResult match = potentialTier >= GraviticTier.TIER_1
                ? GraviticRecipeRegistry.findMatch(inputSlots, fluid, fluidAmount, potentialTier, fluidMultiplier)
                : null;

        boolean canRun = match != null && canInsertOutputs(itemHatches, match.recipe().outputCopies());

        // Only deduct cross-dimensional upkeep while actively operating a recipe.
        int verifiedTier = computeArrayTier(pylons, canRun);

        int pylonIncoming = 0;
        for (GraviticPylonTile pylon : pylons) {
            int space = Math.max(0, energy.getMaxEnergyStored() - energy.getEnergyStored());
            if (space <= 0) {
                break;
            }
            int beam = pylon.extractBeamEnergy(space);
            if (beam > 0) {
                energy.receiveEnergy(beam, false);
                pylonIncoming += beam;
            }
        }
        lastIncomingRate = hatchIncoming + pylonIncoming;

        if (!canRun || verifiedTier < match.recipe().minTier()) {
            if (match == null || !match.recipe().id().equals(activeRecipeId)) {
                progressEnergy = 0;
                activeRecipeId = null;
                targetEnergy = 0;
            }
            decayResonance();
            refreshPylonBeams(pylons, false);
            return false;
        }

        GraviticRecipe recipe = match.recipe();
        int adjustedTotal = Math.max(1, (int) Math.round(recipe.totalEnergy() * energyCostMultiplier));
        if (!recipe.id().equals(activeRecipeId)) {
            activeRecipeId = recipe.id();
            targetEnergy = adjustedTotal;
            int carryover = resonanceEnergy > 0 ? Math.min(resonanceEnergy, (int) (adjustedTotal * 0.25D)) : 0;
            progressEnergy = carryover;
            resonanceEnergy = 0;
            resonanceCap = (int) (adjustedTotal * 0.25D);
        } else {
            targetEnergy = adjustedTotal;
        }

        refreshPylonBeams(pylons, true);

        int remaining = Math.max(0, targetEnergy - progressEnergy);
        if (remaining > 0) {
            int maxPerTick = Math.max(1, (int) Math.ceil((targetEnergy / (double) MIN_CYCLE_TICKS) * speedMultiplier));
            if (!investEnergy(Math.min(remaining, maxPerTick))) {
                decayResonance();
                return false;
            }
        }

        if (progressEnergy >= targetEnergy) {
            completeImplosion(recipe, match.consumeCounts(), itemHatches, fluidHatches, fluidMultiplier);
        }
        return true;
    }

    private boolean investEnergy(int requested) {
        int paid = energy.extractEnergyInternal(requested, false);
        progressEnergy += paid;
        return paid > 0;
    }

    private void completeImplosion(GraviticRecipe recipe, int[] consumeCounts,
                                   List<GraviticItemHatchTile> itemHatches,
                                   List<GraviticFluidHatchTile> fluidHatches,
                                   double fluidMultiplier) {
        consumeInputs(itemHatches, consumeCounts);
        int fluidCost = GraviticRecipeRegistry.adjustedFluidAmount(recipe, fluidMultiplier);
        if (recipe.fluidInput() != null && fluidCost > 0) {
            drainFluid(fluidHatches, recipe.fluidInput(), fluidCost);
        }
        insertOutputs(itemHatches, recipe.outputCopies());
        if (worldObj.getDimensionId() == 0) {
            if (recipe.id().equals("gravitic_link_card")) activities.record("frequency");
            if (recipe.id().equals("gravitic_transmitter")) activities.record("transmitter");
        }

        int completedTarget = targetEnergy;
        progressEnergy = 0;
        activeRecipeId = null;
        targetEnergy = 0;
        resonanceCap = Math.max(1, (int) (completedTarget * 0.25D));
        resonanceEnergy = resonanceCap;
        implosionFlashTicks = 8;
        implosionCount++;

        double[] center = singularityCenter();
        worldObj.playSoundEffect(center[0], center[1], center[2], "random.explode", 0.85F, 0.55F);
        worldObj.playSoundEffect(center[0], center[1], center[2], "mob.endermen.portal", 0.85F, 0.65F);
        markChanged();
        syncToClients();
    }

    private void decayResonance() {
        if (resonanceEnergy > 0) {
            resonanceEnergy = Math.max(0, resonanceEnergy - RESONANCE_DECAY_PER_TICK);
        }
    }

    private void pullCavityEntities(boolean activeProcessing) {
        if (!activeProcessing) {
            return;
        }
        double[] center = singularityCenter();
        AxisAlignedBB box = AxisAlignedBB.getAABBPool().getAABB(
                center[0] - 2.0D, center[1] - 2.0D, center[2] - 2.0D,
                center[0] + 2.0D, center[1] + 2.0D, center[2] + 2.0D);
        List<?> entities = worldObj.getEntitiesWithinAABB(Entity.class, box);
        for (Object obj : entities) {
            if (!(obj instanceof Entity entity)) {
                continue;
            }
            if (entity instanceof EntityPlayer player && player.capabilities.isFlying) {
                continue;
            }
            double dx = center[0] - entity.posX;
            double dy = center[1] - (entity.posY + entity.height * 0.5D);
            double dz = center[2] - entity.posZ;
            entity.motionX += dx * 0.025D;
            entity.motionY += dy * 0.025D + 0.04D;
            entity.motionZ += dz * 0.025D;
            entity.fallDistance = 0.0F;
            if (entity instanceof EntityItem) {
                double horiz = Math.hypot(dx, dz);
                if (horiz > 0.15D) {
                    entity.motionX += (-dz / horiz) * 0.025D;
                    entity.motionZ += (dx / horiz) * 0.025D;
                }
                entity.motionX *= 0.85D;
                entity.motionZ *= 0.85D;
            }
        }
    }

    private void scanAndClaimPylons() {
        if (worldObj == null || worldObj.isRemote || !formed) {
            return;
        }
        double[] center = singularityCenter();
        int minX = (int) Math.floor(center[0] - MAX_RADIUS - 1);
        int maxX = (int) Math.ceil(center[0] + MAX_RADIUS + 1);
        int minZ = (int) Math.floor(center[2] - MAX_RADIUS - 1);
        int maxZ = (int) Math.ceil(center[2] + MAX_RADIUS + 1);
        int minY = Math.max(0, yCoord + MIN_DY);
        int maxY = Math.min(250, yCoord + MAX_DY);

        List<PylonCandidate> candidates = new ArrayList<>();
        int blocked = 0;

        for (int py = minY; py <= maxY; py++) {
            for (int px = minX; px <= maxX; px++) {
                for (int pz = minZ; pz <= maxZ; pz++) {
                    if (!worldObj.blockExists(px, py, pz)
                            || worldObj.getBlockId(px, py, pz) != MATEBlocks.graviticPylonController.blockID) {
                        continue;
                    }
                    double dx = (px + 0.5D) - center[0];
                    double dz = (pz + 0.5D) - center[2];
                    double dist = Math.hypot(dx, dz);
                    if (dist < MIN_RADIUS || dist > MAX_RADIUS) {
                        continue;
                    }
                    if (!(worldObj.getBlockTileEntity(px, py, pz) instanceof GraviticPylonTile pylon)
                            || pylon.isInvalid() || !pylon.isFormed()) {
                        continue;
                    }
                    if (!hasLineOfSight(px, py, pz, center[0], center[1], center[2])) {
                        blocked++;
                        continue;
                    }
                    candidates.add(new PylonCandidate(new BlockPos(px, py, pz), pylon, dist, dx, dz));
                }
            }
        }

        candidates.sort((a, b) -> Double.compare(a.dist, b.dist));

        List<BlockPos> nextLinked = new ArrayList<>();
        BlockPos selfPos = new BlockPos(xCoord, yCoord, zCoord);
        for (PylonCandidate candidate : candidates) {
            if (nextLinked.size() >= MAX_PYLONS) {
                break;
            }
            if (candidate.pylon.claimBy(selfPos, center[0], center[1], center[2], running)) {
                nextLinked.add(candidate.pos);
            }
        }

        for (BlockPos oldPos : linkedPylonPositions) {
            if (!nextLinked.contains(oldPos) && worldObj.blockExists(oldPos.x(), oldPos.y(), oldPos.z())
                    && worldObj.getBlockTileEntity(oldPos.x(), oldPos.y(), oldPos.z()) instanceof GraviticPylonTile oldPylon) {
                oldPylon.releaseFrom(selfPos);
            }
        }

        linkedPylonPositions.clear();
        linkedPylonPositions.addAll(nextLinked);
        blockedPylons = blocked;
        linkedCount = linkedPylonPositions.size();
        computeArrayTier(resolveClaimedPylons(), false);
    }

    private void refreshPylonBeams(List<GraviticPylonTile> pylons, boolean activeBeam) {
        double[] center = singularityCenter();
        BlockPos selfPos = new BlockPos(xCoord, yCoord, zCoord);
        for (GraviticPylonTile pylon : pylons) {
            pylon.claimBy(selfPos, center[0], center[1], center[2], activeBeam);
        }
    }

    private int computeArrayTier(List<GraviticPylonTile> pylons, boolean chargeUpkeep) {
        double[] center = singularityCenter();
        int count = pylons.size();
        linkedCount = count;

        int[] tiers = new int[count];
        double[] dxs = new double[count];
        double[] dzs = new double[count];
        int[] dys = new int[count];

        int t2Count = 0;
        int t3Count = 0;
        for (int i = 0; i < count; i++) {
            GraviticPylonTile pylon = pylons.get(i);
            int t = chargeUpkeep ? pylon.payUpkeepAndGetTier(energy, true) : pylon.effectiveTier();
            tiers[i] = t;
            dxs[i] = (pylon.xCoord + 0.5D) - center[0];
            dzs[i] = (pylon.zCoord + 0.5D) - center[2];
            dys[i] = pylon.yCoord - yCoord;
            if (t == GraviticTier.TIER_2) {
                t2Count++;
            } else if (t == GraviticTier.TIER_3) {
                t3Count++;
            }
            if (i < MAX_PYLONS) {
                pylonSyncTiers[i] = t;
                int angleDeg = (int) Math.round(Math.toDegrees(Math.atan2(dzs[i], dxs[i])));
                pylonSyncAngles[i] = ((angleDeg % 360) + 360) % 360;
            }
        }
        for (int i = count; i < MAX_PYLONS; i++) {
            pylonSyncTiers[i] = 0;
            pylonSyncAngles[i] = 0;
        }

        boolean sym = count == MAX_PYLONS;
        if (sym) {
            boolean[] matched = new boolean[count];
            for (int i = 0; i < count; i++) {
                if (matched[i]) {
                    continue;
                }
                int partner = -1;
                for (int j = i + 1; j < count; j++) {
                    if (matched[j]) {
                        continue;
                    }
                    if (Math.abs(dxs[i] + dxs[j]) <= 0.55D
                            && Math.abs(dzs[i] + dzs[j]) <= 0.55D
                            && Math.abs(dys[i] - dys[j]) <= 1
                            && tiers[i] == tiers[j]) {
                        partner = j;
                        break;
                    }
                }
                if (partner < 0) {
                    sym = false;
                    break;
                }
                matched[i] = true;
                matched[partner] = true;
            }
        }
        symmetric = sym;
        triRealmConvergence = sym && t2Count == 4 && t3Count == 4;

        if (count < MAX_PYLONS) {
            activeTier = GraviticTier.NONE;
        } else if (t3Count >= 4) {
            activeTier = GraviticTier.TIER_3;
        } else if (t2Count + t3Count >= 4) {
            activeTier = GraviticTier.TIER_2;
        } else {
            activeTier = GraviticTier.TIER_1;
        }
        return activeTier;
    }

    private boolean hasLineOfSight(int px, int py, int pz, double sx, double sy, double sz) {
        double startX = px + 0.5D;
        double startY = py + 4.5D;
        double startZ = pz + 0.5D;
        double vx = sx - startX;
        double vy = sy - startY;
        double vz = sz - startZ;
        double dist = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (dist <= 0.1D) {
            return false;
        }
        Set<BlockPos> selfPositions = handle != null ? handle.positions() : Set.of();
        int steps = Math.max(4, (int) Math.ceil(dist * 4.0D));
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            double len = t * dist;
            if (len < 0.70D || dist - len < 0.70D) {
                continue;
            }
            int bx = (int) Math.floor(startX + vx * t);
            int by = (int) Math.floor(startY + vy * t);
            int bz = (int) Math.floor(startZ + vz * t);
            if ((bx == px && by == py + 4 && bz == pz) || selfPositions.contains(new BlockPos(bx, by, bz))) {
                continue;
            }
            if (by < 0 || by >= 256 || !worldObj.blockExists(bx, by, bz)) {
                return false;
            }
            int blockId = worldObj.getBlockId(bx, by, bz);
            if (blockId <= 0 || blockId >= Block.blocksList.length) {
                continue;
            }
            Block block = Block.blocksList[blockId];
            if (block == null) {
                continue;
            }
            if (block == MATEBlocks.graviticCasing
                    || block == MATEBlocks.graviticCoil
                    || block == MATEBlocks.graviticFocalPole
                    || block == MATEBlocks.graviticPylonController
                    || block == MATEBlocks.graviticCollapserController
                    || block.isSolidOpaqueStandardFormCube(worldObj, bx, by, bz)
                    || Block.isNormalCube(blockId)) {
                return false;
            }
        }
        return true;
    }

    private List<GraviticPylonTile> resolveClaimedPylons() {
        List<GraviticPylonTile> list = new ArrayList<>();
        for (BlockPos pos : linkedPylonPositions) {
            if (!worldObj.blockExists(pos.x(), pos.y(), pos.z())) {
                continue;
            }
            if (worldObj.getBlockTileEntity(pos.x(), pos.y(), pos.z()) instanceof GraviticPylonTile pylon
                    && !pylon.isInvalid() && pylon.isFormed()) {
                list.add(pylon);
            }
        }
        return list;
    }

    private List<GraviticItemHatchTile> resolveItemHatches() {
        List<GraviticItemHatchTile> list = new ArrayList<>();
        for (BlockPos pos : itemHatchPositions) {
            if (worldObj.blockExists(pos.x(), pos.y(), pos.z())
                    && worldObj.getBlockTileEntity(pos.x(), pos.y(), pos.z()) instanceof GraviticItemHatchTile hatch
                    && !hatch.isInvalid()) {
                list.add(hatch);
            }
        }
        return list;
    }

    private List<GraviticFluidHatchTile> resolveFluidHatches() {
        List<GraviticFluidHatchTile> list = new ArrayList<>();
        for (BlockPos pos : fluidHatchPositions) {
            if (worldObj.blockExists(pos.x(), pos.y(), pos.z())
                    && worldObj.getBlockTileEntity(pos.x(), pos.y(), pos.z()) instanceof GraviticFluidHatchTile hatch
                    && !hatch.isInvalid()) {
                list.add(hatch);
            }
        }
        return list;
    }

    public GraviticItemHatchTile primaryItemHatch() {
        if (worldObj == null) {
            return null;
        }
        int meta = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        StructureRotation rot = GraviticCollapserStructure.rotation(meta);
        for (BlockPos offset : GraviticCollapserStructure.RING_OFFSETS) {
            BlockPos delta = rot.rotate(offset);
            int wx = xCoord + delta.x();
            int wy = yCoord + delta.y();
            int wz = zCoord + delta.z();
            if (worldObj.blockExists(wx, wy, wz)
                    && worldObj.getBlockTileEntity(wx, wy, wz) instanceof GraviticItemHatchTile hatch
                    && !hatch.isInvalid()) {
                return hatch;
            }
        }
        return null;
    }

    public boolean acceptsDampingFluid(MATEFluid fluid) {
        if (fluid == null) {
            return false;
        }
        for (GraviticFluidHatchTile hatch : resolveFluidHatches()) {
            if (!hatch.tank().isEmpty() && hatch.tank().getFluid() != fluid) {
                return false;
            }
        }
        return true;
    }

    public MATEFluid activeDampingFluid() {
        if (worldObj == null || worldObj.isRemote) {
            return null;
        }
        return firstFluid(resolveFluidHatches());
    }

    public int totalFluidAmount() {
        if (worldObj == null || worldObj.isRemote) {
            return 0;
        }
        List<GraviticFluidHatchTile> hatches = resolveFluidHatches();
        MATEFluid fluid = firstFluid(hatches);
        return fluid == null ? 0 : sumFluid(hatches, fluid);
    }

    public int totalFluidCapacity() {
        if (worldObj == null || worldObj.isRemote) {
            return 0;
        }
        int cap = 0;
        for (GraviticFluidHatchTile hatch : resolveFluidHatches()) {
            cap += hatch.tank().getCapacity();
        }
        return cap;
    }

    private static MATEFluid firstFluid(List<GraviticFluidHatchTile> hatches) {
        for (GraviticFluidHatchTile hatch : hatches) {
            if (!hatch.tank().isEmpty()) {
                return hatch.tank().getFluid();
            }
        }
        return null;
    }

    private static int sumFluid(List<GraviticFluidHatchTile> hatches, MATEFluid fluid) {
        int sum = 0;
        for (GraviticFluidHatchTile hatch : hatches) {
            if (hatch.tank().getFluid() == fluid) {
                sum += hatch.tank().getAmount();
            }
        }
        return sum;
    }

    private static void drainFluid(List<GraviticFluidHatchTile> hatches, MATEFluid fluid, int amount) {
        int remaining = amount;
        for (GraviticFluidHatchTile hatch : hatches) {
            if (remaining <= 0) {
                break;
            }
            if (hatch.tank().getFluid() == fluid) {
                remaining -= hatch.tank().drain(remaining, false);
            }
        }
    }

    private static List<ItemStack> collectInputStacks(List<GraviticItemHatchTile> hatches) {
        List<ItemStack> slots = new ArrayList<>(hatches.size() * GraviticItemHatchTile.INPUT_SLOTS);
        for (GraviticItemHatchTile hatch : hatches) {
            for (int i = 0; i < GraviticItemHatchTile.INPUT_SLOTS; i++) {
                slots.add(hatch.getStackInSlot(i));
            }
        }
        return slots;
    }

    private static void consumeInputs(List<GraviticItemHatchTile> hatches, int[] consumeCounts) {
        int index = 0;
        for (GraviticItemHatchTile hatch : hatches) {
            for (int i = 0; i < GraviticItemHatchTile.INPUT_SLOTS; i++) {
                if (index < consumeCounts.length && consumeCounts[index] > 0) {
                    hatch.decrStackSize(i, consumeCounts[index]);
                }
                index++;
            }
        }
    }

    private static boolean canInsertOutputs(List<GraviticItemHatchTile> hatches, List<ItemStack> outputs) {
        if (hatches.isEmpty()) {
            return false;
        }
        for (ItemStack out : outputs) {
            boolean fit = false;
            for (GraviticItemHatchTile hatch : hatches) {
                if (hatch.canInsertOutput(out)) {
                    fit = true;
                    break;
                }
            }
            if (!fit) {
                return false;
            }
        }
        return true;
    }

    private static void insertOutputs(List<GraviticItemHatchTile> hatches, List<ItemStack> outputs) {
        for (ItemStack out : outputs) {
            ItemStack remaining = out;
            for (GraviticItemHatchTile hatch : hatches) {
                remaining = hatch.insertOutput(remaining);
                if (remaining == null) {
                    break;
                }
            }
        }
    }

    public double[] singularityCenter() {
        int meta = worldObj == null ? 0 : worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        return GraviticCollapserStructure.singularityCenter(xCoord, yCoord, zCoord,
                GraviticCollapserStructure.rotation(meta));
    }

    private ChatMessageComponent checkStructure() {
        var match = GraviticCollapserStructure.pattern().match(worldObj, xCoord, yCoord, zCoord,
                GraviticCollapserStructure.front(worldObj.getBlockMetadata(xCoord, yCoord, zCoord)));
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
            String expected = failure.expected();
            if ("energy_hatch_count".equals(expected) || "item_hatch_count".equals(expected)
                    || "fluid_hatch_count".equals(expected)) {
                return ChatMessageComponent.createFromTranslationKey("mate.gravitic." + expected);
            }
            var message = ChatMessageComponent.createFromTranslationWithSubstitutions(
                    "mate.gravitic.mismatch", pos.x(), pos.y(), pos.z());
            message.addKey("mate.gravitic.part." + expected);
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

        energyHatchPositions.clear();
        energyHatchPositions.addAll(match.context().getPositions(GraviticCollapserStructure.KEY_ENERGY_HATCHES));
        itemHatchPositions.clear();
        itemHatchPositions.addAll(match.context().getPositions(GraviticCollapserStructure.KEY_ITEM_HATCHES));
        fluidHatchPositions.clear();
        fluidHatchPositions.addAll(match.context().getPositions(GraviticCollapserStructure.KEY_FLUID_HATCHES));

        formed = true;
        setFormationRequested(true);
        retryTicks = 0;
        if (handle == null || !handle.isRegistered()) {
            handle = MultiblockTracker.register(worldObj, this, GraviticCollapserStructure.ID, match, this);
        } else if (!handle.positions().equals(match.positions())) {
            handle.updatePositions(match.positions());
        }
        scanAndClaimPylons();
        updateVisualMetadata(running);
        syncToClients();
        return null;
    }

    public void disassemble() {
        setFormationRequested(false);
        retryTicks = 0;
        untrack();
        releaseAllPylons();
        progressEnergy = 0;
        activeRecipeId = null;
        targetEnergy = 0;
        resonanceEnergy = 0;
        running = false;
        activeTier = GraviticTier.NONE;
        updateVisualMetadata(false);
    }

    private void suspend() {
        untrack();
        releaseAllPylons();
        running = false;
        updateVisualMetadata(false);
    }

    private void untrack() {
        formed = false;
        energyHatchPositions.clear();
        itemHatchPositions.clear();
        fluidHatchPositions.clear();
        if (handle != null) {
            handle.unregister();
            handle = null;
        }
    }

    private void releaseAllPylons() {
        if (worldObj != null && !worldObj.isRemote && !linkedPylonPositions.isEmpty()) {
            BlockPos selfPos = new BlockPos(xCoord, yCoord, zCoord);
            for (BlockPos pos : linkedPylonPositions) {
                if (worldObj.blockExists(pos.x(), pos.y(), pos.z())
                        && worldObj.getBlockTileEntity(pos.x(), pos.y(), pos.z()) instanceof GraviticPylonTile pylon) {
                    pylon.releaseFrom(selfPos);
                }
            }
        }
        linkedPylonPositions.clear();
        linkedCount = 0;
    }

    @Override
    public void onBlockChanged(MultiblockHandle<?> structure, World world, BlockPos pos,
                               int oldId, int oldMeta, int newId, int newMeta) {
        if (world.isRemote) {
            return;
        }
        if (oldId != newId || (pos.x() == xCoord && pos.y() == yCoord && pos.z() == zCoord
                && (oldMeta & GraviticCollapserStructure.FACING_MASK) != (newMeta & GraviticCollapserStructure.FACING_MASK))) {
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
        releaseAllPylons();
        untrack();
        super.invalidate();
    }

    private void updateVisualMetadata(boolean isRunning) {
        if (worldObj == null || worldObj.getBlockId(xCoord, yCoord, zCoord) != MATEBlocks.graviticCollapserController.blockID) {
            return;
        }
        int old = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        int next = (old & GraviticCollapserStructure.FACING_MASK)
                | (formed ? GraviticCollapserStructure.FORMED : 0)
                | (isRunning ? GraviticCollapserStructure.RUNNING : 0);
        if (old != next) {
            boolean formChanged = ((old ^ next) & GraviticCollapserStructure.FORMED) != 0;
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, next, formChanged ? 3 : 2);
        }
    }

    private void refreshClientModel() {
        if (worldObj != null) {
            worldObj.markBlockRangeForRenderUpdate(xCoord - 5, yCoord - 1, zCoord - 5, xCoord + 5, yCoord + 6, zCoord + 5);
        }
    }

    public boolean isFormed() {
        return formed;
    }

    public boolean isRunning() {
        return running;
    }

    public int activeTier() {
        return activeTier;
    }

    public int linkedCount() {
        return linkedCount;
    }

    public int blockedPylons() {
        return blockedPylons;
    }

    public boolean isSymmetric() {
        return symmetric;
    }

    public boolean isTriRealmConvergence() {
        return triRealmConvergence;
    }

    public int progressEnergy() {
        return progressEnergy;
    }

    public int targetEnergy() {
        return targetEnergy;
    }

    public int chargePermille() {
        return targetEnergy <= 0 ? 0 : Math.min(1000, (int) (progressEnergy * 1000L / targetEnergy));
    }

    public int resonancePermille() {
        int cap = targetEnergy > 0 ? (int) (targetEnergy * 0.25D) : resonanceCap;
        return cap <= 0 ? 0 : Math.min(250, (int) (resonanceEnergy * 250L / cap));
    }

    public boolean isImplodingVisual() {
        return implosionFlashTicks > 0 || (running && chargePermille() >= 920);
    }

    public double visualPhase(float partialTick) {
        return prevClientAnimPhase + (clientAnimPhase - prevClientAnimPhase) * (double) partialTick;
    }

    public float visualCharge(float partialTick) {
        return prevClientVisualCharge + (clientVisualCharge - prevClientVisualCharge) * partialTick;
    }

    public float shockwaveProgress(float partialTick) {
        if (clientShockwaveTicks <= 0) {
            return -1.0F;
        }
        float prog = (48.0F - (clientShockwaveTicks - partialTick)) / 48.0F;
        return Math.max(0.0F, Math.min(1.0F, prog));
    }

    private void tickClientEffects() {
        prevClientAnimPhase = clientAnimPhase;
        prevClientVisualCharge = clientVisualCharge;
        if (formed) {
            boolean isRunningNow = running || (worldObj.getBlockMetadata(xCoord, yCoord, zCoord) & GraviticCollapserStructure.RUNNING) != 0;
            float targetCharge = isRunningNow ? (chargePermille() / 1000.0F) : 0.0F;
            if (targetCharge < clientVisualCharge - 0.5F) {
                // Reset immediately after implosion completion so next cycle starts cleanly
                clientVisualCharge = targetCharge;
                prevClientVisualCharge = targetCharge;
            } else {
                clientVisualCharge += (targetCharge - clientVisualCharge) * 0.24F;
            }
            double rate = isRunningNow
                    ? (0.50D + 0.70D * clientVisualCharge)
                    : (linkedCount >= MAX_PYLONS ? 0.22D : 0.0D);
            if (isImplodingVisual()) {
                rate = 1.35D;
            }
            clientAnimPhase += rate;
        }
        if (!clientVfxInit) {
            clientVfxInit = true;
            clientSeenImplosions = implosionCount;
        }
        if (clientShockwaveTicks > 0) {
            clientShockwaveTicks--;
        }
        if (!formed) {
            clientSeenImplosions = implosionCount;
            return;
        }
        double[] center = singularityCenter();
        boolean nearPlayer = worldObj.getClosestPlayer(center[0], center[1], center[2], 36.0D, true) != null;

        if (implosionCount != clientSeenImplosions) {
            clientSeenImplosions = implosionCount;
            if (implosionFlashTicks > 0) {
                clientShockwaveTicks = 48;
                if (nearPlayer) {
                    spawnImplosionBurst(center[0], center[1], center[2]);
                }
            }
        }
        if (!nearPlayer) {
            return;
        }

        if (running) {
            int portalCount = chargePermille() >= 600 ? 4 : 3;
            for (int i = 0; i < portalCount; i++) {
                EnumParticle portal = pickPortalParticle(i);
                double theta = worldObj.rand.nextDouble() * Math.PI * 2.0D;
                double phi = (worldObj.rand.nextDouble() - 0.5D) * 2.2D;
                double radius = 2.2D + worldObj.rand.nextDouble() * 1.4D;
                double ox = Math.cos(theta) * Math.cos(phi) * radius;
                double oy = Math.sin(phi) * radius * 0.75D;
                double oz = Math.sin(theta) * Math.cos(phi) * radius;
                worldObj.spawnParticle(portal, center[0], center[1], center[2], ox, oy, oz);
            }
            if (chargePermille() >= 250) {
                EnumParticle spark = switch (activeTier) {
                    case GraviticTier.TIER_2 -> EnumParticle.witchMagic;
                    case GraviticTier.TIER_3 -> EnumParticle.flame;
                    default -> EnumParticle.magicCrit;
                };
                int sparkCount = chargePermille() >= 700 ? 2 : 1;
                for (int s = 0; s < sparkCount; s++) {
                    double angle = (worldObj.getTotalWorldTime() * 0.52D) + worldObj.rand.nextDouble() * Math.PI * 2.0D;
                    double r = 0.85D + worldObj.rand.nextDouble() * 0.85D;
                    double px = center[0] + Math.cos(angle) * r;
                    double py = center[1] + (worldObj.rand.nextDouble() - 0.5D) * 0.6D;
                    double pz = center[2] + Math.sin(angle) * r;
                    worldObj.spawnParticle(spark, px, py, pz,
                            -Math.sin(angle) * 0.11D, 0.03D, Math.cos(angle) * 0.11D);
                }
            }
            if (clientHumTicks-- <= 0) {
                clientHumTicks = 24;
                if (worldObj.getClosestPlayer(center[0], center[1], center[2], 28.0D, true) != null) {
                    float chargeRatio = chargePermille() / 1000.0F;
                    worldObj.playSound(center[0], center[1], center[2], "portal.portal",
                            0.26F + 0.28F * chargeRatio, 0.55F + 0.65F * chargeRatio, false);
                }
            }
        } else if (linkedCount >= MAX_PYLONS && (worldObj.getTotalWorldTime() + xCoord + zCoord) % 6 == 0) {
            EnumParticle portal = pickPortalParticle(0);
            double theta = worldObj.rand.nextDouble() * Math.PI * 2.0D;
            double radius = 1.6D + worldObj.rand.nextDouble() * 0.7D;
            double ox = Math.cos(theta) * radius;
            double oy = (worldObj.rand.nextDouble() - 0.5D) * 1.4D;
            double oz = Math.sin(theta) * radius;
            worldObj.spawnParticle(portal, center[0], center[1], center[2], ox, oy, oz);
        }
    }

    private EnumParticle pickPortalParticle(int salt) {
        if (triRealmConvergence) {
            int idx = (int) ((worldObj.getTotalWorldTime() + salt) % 3);
            return switch (idx) {
                case 0 -> EnumParticle.runegate;
                case 1 -> EnumParticle.portal_underworld;
                default -> EnumParticle.portal_nether;
            };
        }
        return switch (activeTier) {
            case GraviticTier.TIER_2 -> EnumParticle.portal_underworld;
            case GraviticTier.TIER_3 -> EnumParticle.portal_nether;
            default -> EnumParticle.runegate;
        };
    }

    private void spawnImplosionBurst(double cx, double cy, double cz) {
        EnumParticle accent = switch (activeTier) {
            case GraviticTier.TIER_2 -> EnumParticle.witchMagic;
            case GraviticTier.TIER_3 -> EnumParticle.flame;
            default -> EnumParticle.magicCrit;
        };
        for (int i = 0; i < 16; i++) {
            double theta = (Math.PI * 2.0D * i) / 16.0D;
            double vy = (worldObj.rand.nextDouble() - 0.5D) * 0.22D;
            double speed = 0.24D + worldObj.rand.nextDouble() * 0.14D;
            worldObj.spawnParticle(i % 2 == 0 ? EnumParticle.fireworkSpark : accent,
                    cx, cy, cz, Math.cos(theta) * speed, vy, Math.sin(theta) * speed);
        }
    }

    public int lastIncomingRate() {
        return lastIncomingRate;
    }

    public int pylonSyncTier(int index) {
        return index >= 0 && index < MAX_PYLONS ? pylonSyncTiers[index] : 0;
    }

    public int pylonSyncAngle(int index) {
        return index >= 0 && index < MAX_PYLONS ? pylonSyncAngles[index] : 0;
    }

    public RustedEnergyStorage energyBuffer() {
        return energy;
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

    @Override
    public double getMaxRenderDistanceSquared() {
        return 16384.0D;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        tag.setBoolean("SyncFormed", formed);
        tag.setBoolean("SyncRunning", running);
        tag.setInteger("SyncTier", activeTier);
        tag.setInteger("SyncLinked", linkedCount);
        tag.setInteger("SyncBlocked", blockedPylons);
        tag.setBoolean("SyncSym", symmetric);
        tag.setBoolean("SyncConv", triRealmConvergence);
        tag.setInteger("SyncFlash", implosionFlashTicks);
        tag.setInteger("SyncImplosions", implosionCount);
        tag.setInteger("SyncInRate", lastIncomingRate);
        tag.setIntArray("SyncPylonTiers", pylonSyncTiers);
        tag.setIntArray("SyncPylonAngles", pylonSyncAngles);
        return new Packet132TileEntityData(xCoord, yCoord, zCoord, Handlers.TileEntityData.getType(this), tag);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        activities.load(tag);
        energy.readFromNBT(tag);
        formationRequested = tag.getBoolean("FormationRequested");
        String loadedRecipe = tag.getString("ActiveRecipe");
        activeRecipeId = loadedRecipe == null || loadedRecipe.isEmpty() ? null : loadedRecipe;
        progressEnergy = Math.max(0, tag.getInteger("ProgressEnergy"));
        targetEnergy = Math.max(0, tag.getInteger("TargetEnergy"));
        resonanceEnergy = Math.max(0, tag.getInteger("ResonanceEnergy"));
        resonanceCap = Math.max(0, tag.getInteger("ResonanceCap"));
        if (tag.hasKey("SyncFormed")) {
            formed = tag.getBoolean("SyncFormed");
            running = tag.getBoolean("SyncRunning");
            activeTier = tag.getInteger("SyncTier");
            linkedCount = tag.getInteger("SyncLinked");
            blockedPylons = tag.getInteger("SyncBlocked");
            symmetric = tag.getBoolean("SyncSym");
            triRealmConvergence = tag.getBoolean("SyncConv");
            implosionFlashTicks = tag.getInteger("SyncFlash");
            if (tag.hasKey("SyncImplosions")) {
                implosionCount = tag.getInteger("SyncImplosions");
            }
            lastIncomingRate = tag.getInteger("SyncInRate");
            int[] pt = tag.getIntArray("SyncPylonTiers");
            int[] pa = tag.getIntArray("SyncPylonAngles");
            for (int i = 0; i < MAX_PYLONS; i++) {
                pylonSyncTiers[i] = pt != null && i < pt.length ? pt[i] : 0;
                pylonSyncAngles[i] = pa != null && i < pa.length ? pa[i] : 0;
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        activities.save(tag);
        energy.writeToNBT(tag);
        tag.setBoolean("FormationRequested", formationRequested);
        if (activeRecipeId != null && !activeRecipeId.isEmpty()) {
            tag.setString("ActiveRecipe", activeRecipeId);
        }
        tag.setInteger("ProgressEnergy", progressEnergy);
        tag.setInteger("TargetEnergy", targetEnergy);
        tag.setInteger("ResonanceEnergy", resonanceEnergy);
        tag.setInteger("ResonanceCap", resonanceCap);
    }

    private record PylonCandidate(BlockPos pos, GraviticPylonTile pylon, double dist, double dx, double dz) {
    }
}
