package com.pixulse.machines.block;

import com.pixulse.machines.machine.assembler.AssemblerStructure;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelStructure;
import com.pixulse.machines.machine.MachineFrames;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorStructure;
import com.pixulse.machines.pipe.PipeFluidProvider;
import com.pixulse.machines.pipe.PipeNetworks;
import com.pixulse.machines.pipe.PipeSettings;
import com.pixulse.machines.register.MATEBlocks;
import com.pixulse.machines.register.MATEItems;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import net.minecraft.AxisAlignedBB;
import net.minecraft.Block;
import net.minecraft.BlockConstants;
import net.minecraft.Entity;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.IInventory;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.ServerPlayer;
import net.minecraft.World;

import java.util.Locale;

public final class PipeBlock extends Block {
    public enum Connection {
        NONE, PIPE, PORT, EXTRACT, INSERT;

        private final String modelProperty = name().toLowerCase(Locale.ROOT);

        public String modelProperty() {
            return modelProperty;
        }

        private boolean hasCollar() {
            return this == PORT || this == EXTRACT || this == INSERT;
        }
    }

    public enum Medium {
        ITEM(4, 16), FLUID(50, 200), ENERGY(16, 64);

        private final int brassRate;
        private final int mithrilRate;

        Medium(int brassRate, int mithrilRate) {
            this.brassRate = brassRate;
            this.mithrilRate = mithrilRate;
        }
    }

    private static final EnumFace[] FACES = EnumFace.values();
    private static final float CORE_MIN = 5.0f / 16.0f;
    private static final float CORE_MAX = 1.0f - CORE_MIN;
    private static final double COLLAR_MIN = 4.0 / 16.0;
    private static final double COLLAR_MAX = 1.0 - COLLAR_MIN;
    private static final double COLLAR_DEPTH = 2.0 / 16.0;

    private final Medium medium;
    private final boolean mithril;

    public PipeBlock(int id, Medium medium, boolean mithril) {
        super(id, Material.hardened_clay, new BlockConstants().setNeverHidesAdjacentFaces());
        this.medium = medium;
        this.mithril = mithril;
        setHardness(0.8F);
        setResistance(2.0F);
        setStepSound(soundStoneFootstep);
        setMaxStackSize(16);
    }

    public Medium medium() {
        return medium;
    }

    public boolean mithril() {
        return mithril;
    }

    public int transferLimit() {
        return mithril ? medium.mithrilRate : medium.brassRate;
    }

    public String registryName() {
        return (mithril ? "kinetic_mithril_" : "brass_") + medium.name().toLowerCase(Locale.ROOT) + "_pipe";
    }

    @Override
    public boolean isStandardFormCube(boolean[] isStandardFormCube, int metadata) {
        return false;
    }

    public Connection connection(IBlockAccess world, int x, int y, int z, EnumFace side) {
        int nx = side.getNeighborX(x), ny = side.getNeighborY(y), nz = side.getNeighborZ(z);
        Block neighbor = world.getBlock(nx, ny, nz);
        if (neighbor == null) {
            return Connection.NONE;
        }
        World level = world.getWorld();
        PipeSettings.Mode mode = PipeNetworks.portMode(level, x, y, z, side);
        if (mode == PipeSettings.Mode.DISCONNECTED) {
            return Connection.NONE;
        }
        if (neighbor == this) {
            return PipeNetworks.portMode(level, nx, ny, nz, side.getOpposite()) == PipeSettings.Mode.DISCONNECTED
                    ? Connection.NONE : Connection.PIPE;
        }
        if (!hasEndpoint(world, nx, ny, nz, neighbor, side)) {
            return Connection.NONE;
        }
        return switch (mode) {
            case EXTRACT -> Connection.EXTRACT;
            case INSERT -> Connection.INSERT;
            case UNSET -> Connection.PORT;
            case DISCONNECTED -> Connection.NONE;
        };
    }

    public boolean hasEndpoint(IBlockAccess world, int x, int y, int z, Block neighbor, EnumFace side) {
        if (neighbor == null || neighbor instanceof PipeBlock) {
            return false;
        }
        return switch (medium) {
            case ITEM -> neighbor.hasTileEntity() && world.getBlockTileEntity(x, y, z) instanceof IInventory;
            case FLUID -> neighbor.hasTileEntity() && world.getBlockTileEntity(x, y, z) instanceof PipeFluidProvider;
            case ENERGY -> hasEnergyEndpoint(world, x, y, z, neighbor, side);
        };
    }

    private static boolean hasEnergyEndpoint(IBlockAccess world, int x, int y, int z, Block block, EnumFace side) {
        if (block instanceof AssemblerControllerBlock || com.pixulse.machines.register.IndustrialPart.isFrame(block)) return true;
        if (block == MATEBlocks.industrialLamp || block == MATEBlocks.industrialLampLit) {
            return true;
        }
        if (MachineFrames.isFrame(block)) {
            return AssemblerStructure.isPartOfFormedAssembler(world, x, y, z);
        }
        if (block == MATEBlocks.powerOutlet || block == MATEBlocks.powerInlet) {
            int meta = KineticFlywheelStructure.controllerMetadata(world, x, y, z, block);
            if (meta >= 0) {
                EnumFace front = KineticFlywheelStructure.front(meta);
                return side.getOpposite() == (block == MATEBlocks.powerInlet ? front.getOpposite() : front);
            }
            if (block == MATEBlocks.powerInlet) return false;
            int metadata = SolidFuelGeneratorStructure.outletFacing(world, x, y, z);
            return metadata >= 0 && SolidFuelGeneratorStructure.front(metadata) == side;
        }
        World level = world.getWorld();
        return level != null && RustedEnergy.SIDED.find(level, x, y, z, block, world.getBlockMetadata(x, y, z),
                block.hasTileEntity() ? world.getBlockTileEntity(x, y, z) : null, side.getOpposite()) != null;
    }

    @Override
    public Object getCollisionBounds(World world, int x, int y, int z, Entity entity) {
        double min = CORE_MIN, max = CORE_MAX;
        // MITE applies the block position when consuming a bounds array.
        AxisAlignedBB[] bounds = new AxisAlignedBB[1 + 2 * FACES.length];
        bounds[0] = AxisAlignedBB.getBoundingBoxFromPool(min, min, min, max, max, max);
        int next = 1;
        for (EnumFace face : FACES) {
            Connection connection = connection(world, x, y, z, face);
            if (connection != Connection.NONE) {
                bounds[next++] = AxisAlignedBB.getBoundingBoxFromPool(
                        face.isWest() ? 0 : min, face.isBottom() ? 0 : min, face.isNorth() ? 0 : min,
                        face.isEast() ? 1 : max, face.isTop() ? 1 : max, face.isSouth() ? 1 : max);
            }
            if (connection.hasCollar()) {
                bounds[next++] = AxisAlignedBB.getBoundingBoxFromPool(
                        face.isWest() ? 0 : face.isEast() ? 1 - COLLAR_DEPTH : COLLAR_MIN,
                        face.isBottom() ? 0 : face.isTop() ? 1 - COLLAR_DEPTH : COLLAR_MIN,
                        face.isNorth() ? 0 : face.isSouth() ? 1 - COLLAR_DEPTH : COLLAR_MIN,
                        face.isWest() ? COLLAR_DEPTH : face.isEast() ? 1 : COLLAR_MAX,
                        face.isBottom() ? COLLAR_DEPTH : face.isTop() ? 1 : COLLAR_MAX,
                        face.isNorth() ? COLLAR_DEPTH : face.isSouth() ? 1 : COLLAR_MAX);
            }
        }
        return bounds;
    }

    @Override
    public Object getRenderBounds(World world, int x, int y, int z, Entity entity) {
        return getCollisionBounds(world, x, y, z, entity);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        PipeNetworks.changed(world, new BlockPos(x, y, z));
        super.onBlockAdded(world, x, y, z);
    }

    @Override
    public boolean onNeighborBlockChange(World world, int x, int y, int z, int neighborId) {
        PipeNetworks.changed(world, new BlockPos(x, y, z));
        return super.onNeighborBlockChange(world, x, y, z, neighborId);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, int id, int metadata) {
        PipeNetworks.removed(world, new BlockPos(x, y, z));
        super.breakBlock(world, x, y, z, id, metadata);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    EnumFace face, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItemStack();
        if (held == null || held.getItem() != MATEItems.pipeWrench || !player.canPlayerEdit(x, y, z, held)) {
            return false;
        }
        if (!world.isRemote && player instanceof ServerPlayer) {
            EnumFace port = clickedPort(face, hitX, hitY, hitZ);
            PipeNetworks.useWrench(world, new BlockPos(x, y, z), this, port);
        }
        return true;
    }

    private static EnumFace clickedPort(EnumFace hitFace, float x, float y, float z) {
        float dx = Math.abs(x - 0.5f), dy = Math.abs(y - 0.5f), dz = Math.abs(z - 0.5f);
        if (Math.max(dx, Math.max(dy, dz)) <= CORE_MAX - 0.5f + 0.001f) {
            return hitFace;
        }
        // Clicking the side of an arm selects its axis, even when a machine covers its end.
        if (dx >= dy && dx >= dz) {
            return x < 0.5f ? EnumFace.WEST : EnumFace.EAST;
        }
        if (dy >= dz) {
            return y < 0.5f ? EnumFace.BOTTOM : EnumFace.TOP;
        }
        return z < 0.5f ? EnumFace.NORTH : EnumFace.SOUTH;
    }
}
