package com.pixulse.machines.block;

import com.pixulse.machines.machine.windmillrotor.WindmillRotorTile;
import com.pixulse.machines.network.MATENetwork;
import com.pixulse.machines.register.MATEItems;
import com.pixulse.machines.register.MATEMaterials;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.BlockConstants;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumDirection;
import net.minecraft.EnumFace;
import net.minecraft.ItemStack;
import net.minecraft.ServerPlayer;
import net.minecraft.TileEntity;
import net.minecraft.World;

public final class WindmillRotorBlock extends MachineBlock {
    public WindmillRotorBlock(int id) {
        super(id, MATEMaterials.STEEL, new BlockConstants());
        setHardness(2.0F);
        setResistance(6.0F);
        setStepSound(soundMetalFootstep);
    }

    public static EnumFace front(int metadata) {
        return StructureRotation.values()[metadata & 3].rotate(EnumFace.NORTH);
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return new WindmillRotorTile();
    }

    @Override
    public int getMetadataForPlacement(World world, int x, int y, int z, ItemStack stack, Entity placer,
                                       EnumFace face, float hitX, float hitY, float hitZ) {
        EnumFace facing = placer == null ? EnumFace.NORTH
                : EnumFace.valueOf(placer.getDirectionFromYaw().name()).getOpposite();
        return StructureRotation.fromHorizontalFace(facing).ordinal();
    }

    @Override
    public EnumDirection getDirectionFacing(int metadata) {
        return front(metadata).getNormal();
    }

    @Override
    public boolean isValidMetadata(int metadata) {
        return metadata >= 0 && metadata < 4;
    }

    @Override
    public int getBlockSubtypeUnchecked(int metadata) {
        return 0;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItemStack();
        if (face != front(world.getBlockMetadata(x, y, z))
                || held != null && (held.getItem() != MATEItems.woolSail || held.stackSize <= 0)) {
            return false;
        }
        if (!world.isRemote && player.canPlayerEdit(x, y, z, held)
                && world.getBlockTileEntity(x, y, z) instanceof WindmillRotorTile rotor) {
            if (held != null) {
                if (rotor.installSail() && !player.capabilities.isCreativeMode) {
                    held.stackSize--;
                    if (held.stackSize == 0) {
                        player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                    }
                }
            } else if (player.isSneaking() && rotor.removeSail()) {
                player.inventory.addItemStackToInventoryOrDropIt(new ItemStack(MATEItems.woolSail));
            } else if (!player.isSneaking() && player instanceof ServerPlayer serverPlayer) {
                MATENetwork.openWindmill(serverPlayer, rotor);
            }
        }
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, int oldId, int oldMetadata) {
        if (world.getBlockId(x, y, z) == oldId) {
            return;
        }
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof WindmillRotorTile rotor) {
            rotor.dropSails();
        }
        super.breakBlock(world, x, y, z, oldId, oldMetadata);
    }
}
