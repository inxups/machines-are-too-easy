package com.pixulse.machines.block;

import com.pixulse.machines.machine.assembler.AssemblerStructure;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.BlockConstants;
import net.minecraft.BlockContainer;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumDirection;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.function.Supplier;

public final class AssemblerControllerBlock extends BlockContainer {
    private final boolean electrical;
    private final Supplier<? extends AssemblerTile> createTile;

    public AssemblerControllerBlock(int id) {
        this(id, AssemblerTile::new);
    }

    public AssemblerControllerBlock(int id, Supplier<? extends AssemblerTile> createTile) {
        this(id, createTile, false);
    }

    public AssemblerControllerBlock(int id, Supplier<? extends AssemblerTile> createTile, boolean electrical) {
        super(id, Material.iron, new BlockConstants());
        this.electrical = electrical;
        this.createTile = createTile;
        setHardness(2.5F);
        setResistance(8.0F);
        setStepSound(soundMetalFootstep);
    }

    public AssemblerControllerBlock protectStorage() {
        setResistance(6000.0F);
        return this;
    }

    @Override
    public TileEntity createNewTileEntity(World world) {
        return createTile.get();
    }

    @Override
    public boolean hidesAdjacentSide(IBlockAccess access, int x, int y, int z, Block adjacent, int side) {
        return (access.getBlockMetadata(x, y, z) & AssemblerStructure.FORMED) == 0
                && super.hidesAdjacentSide(access, x, y, z, adjacent, side);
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
        return AssemblerStructure.front(metadata).getNormal();
    }

    @Override
    public boolean isValidMetadata(int metadata) {
        return metadata >= 0 && metadata < 16;
    }

    @Override
    public int getBlockSubtypeUnchecked(int metadata) {
        return 0;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && player.canPlayerEdit(x, y, z, player.getHeldItemStack())
                && world.getBlockTileEntity(x, y, z) instanceof AssemblerTile assembler) {
            assembler.interact(player);
        }
        return true;
    }

    @Override
    public boolean hasComparatorInputOverride() { return electrical || super.hasComparatorInputOverride(); }

    @Override
    public int getComparatorInputOverride(World world, int x, int y, int z, int side) {
        if (world.getBlockTileEntity(x, y, z) instanceof AssemblerTile tile && tile.powerUnit() != null)
            return tile.comparator();
        return super.getComparatorInputOverride(world, x, y, z, side);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, int oldId, int oldMetadata) {
        if (world.getBlockId(x, y, z) == oldId) {
            return;
        }
        if (!world.isRemote && world.getBlockTileEntity(x, y, z) instanceof AssemblerTile assembler) {
            assembler.dropInventory();
        }
        super.breakBlock(world, x, y, z, oldId, oldMetadata);
    }
}
