package com.pixulse.machines.block;

import com.pixulse.machines.machine.refinedoilgenerator.RefinedOilGeneratorTile;
import com.pixulse.machines.fluid.FluidBuckets;
import com.pixulse.machines.fluid.FluidStorage;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.fluidtank.FluidTankTile;
import com.pixulse.machines.machine.refinery.RefineryTile;
import com.pixulse.machines.register.MATEMaterials;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import com.pixulse.machines.client.FluidSprites;
import com.pixulse.machines.register.MATEBlocks;
import net.minecraft.IconRegister;
import net.minecraft.BlockConstants;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ServerPlayer;
import net.minecraft.Material;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.ItemStack;
import net.minecraft.TileEntity;
import net.minecraft.World;

public final class FluidTankBlock extends MachineBlock {
    public FluidTankBlock(int id) {
        this(id, MATEMaterials.KINETIC_MITHRIL);
    }

    public FluidTankBlock(int id, Material material) {
        super(id, material, new BlockConstants().setNeverHidesAdjacentFaces());
        setHardness(3.5F);
        setResistance(10.0F);
        setLightOpacity(0);
        setStepSound(soundMetalFootstep);
    }

    @Override
    public void registerIcons(IconRegister atlas) {
        super.registerIcons(atlas);
        if (this == MATEBlocks.industrialTank) FluidSprites.register(atlas);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new FluidTankTile();
    }

    @Override
    public boolean isStandardFormCube(boolean[] cache, int metadata) {
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItemStack();
        if (held == null) {
            if (!player.canPlayerEdit(x, y, z, null)) {
                return false;
            }
            if (world.isRemote) {
                return true;
            }
            if (world.getBlockTileEntity(x, y, z) instanceof FluidTankTile tile) {
                var extractor = tile.formedExtractor();
                if (extractor != null) {
                    return extractor.openGui(player);
                }
                for (var structure : MultiblockTracker.findAt(world, x, y, z)) {
                    if (structure.owner() instanceof RefinedOilGeneratorTile generator && generator.openGui(player)) {
                        return true;
                    }
                    if (structure.owner() instanceof RefineryTile refinery && refinery.openGui(player)) {
                        return true;
                    }
                }
                if (player instanceof ServerPlayer server) {
                    var tank = tile.tank();
                    var message = ChatMessageComponent.createFromTranslationWithSubstitutions(
                            "mate.industrial.tank", tank.getAmount());
                    message.addKey(tank.isEmpty() ? "mate.industrial.empty" : tank.getFluid().translationKey());
                    server.sendChatToPlayer(message);
                    return true;
                }
            }
            return false;
        }
        if (!FluidBuckets.isSupportedBucket(held)) {
            return false;
        }
        if (!world.isRemote && player.canPlayerEdit(x, y, z, held)
                && world.getBlockTileEntity(x, y, z) instanceof FluidTankTile tile) {
            MATEFluid incoming = FluidBuckets.getFluid(held);
            if (incoming != null && !tile.acceptsPipeFluid(incoming)) return false;
            exchangeBucket(player, held, tile.storage(), !tile.isRefineryOutputTank());
        }
        return true;
    }

    private static void exchangeBucket(EntityPlayer player, ItemStack held, FluidStorage tank, boolean allowFill) {
        int volume = FluidBuckets.BUCKET_VOLUME;
        MATEFluid incoming = FluidBuckets.getFluid(held);
        ItemStack result;
        if (incoming != null) {
            if (!allowFill) {
                return;
            }
            result = FluidBuckets.drainBucket(held);
            if (result == null || tank.fill(incoming, volume, true) != volume) {
                return;
            }
            tank.fill(incoming, volume, false);
        } else {
            result = FluidBuckets.fillBucket(held, tank.getFluid());
            if (result == null || tank.drain(volume, true) != volume) {
                return;
            }
            tank.drain(volume, false);
        }

        int slot = player.inventory.currentItem;
        if (held.stackSize == 1) {
            player.inventory.setInventorySlotContents(slot, result);
        } else {
            ItemStack remaining = held.copy();
            remaining.stackSize--;
            player.inventory.setInventorySlotContents(slot, remaining);
            player.inventory.addItemStackToInventoryOrDropIt(result);
        }
    }
}
