package com.pixulse.machines.machine.waterwheel;

import com.pixulse.machines.block.WaterWheelBlock;
import com.pixulse.machines.pipe.PipeNetworks;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import moddedmite.rustedironcore.api.energy.RustedEnergyProvider;
import moddedmite.rustedironcore.api.energy.RustedEnergyStorage;
import moddedmite.rustedironcore.api.energy.SimpleRustedEnergyStorage;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import net.minecraft.Block;
import net.minecraft.EntityPlayer;
import net.minecraft.EntityItem;
import net.minecraft.EnumFace;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.Packet;
import net.minecraft.Packet132TileEntityData;
import net.minecraft.TileEntity;
import net.minecraft.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class WaterWheelTile extends TileEntity implements RustedEnergyProvider {
    private static final int MAX_WHEELS = 4;
    private static final int MAX_OUTPUT = WaterWheelStructure.capacity(WaterWheelStructure.MAX_RADIUS) * MAX_WHEELS;
    private int radius;
    private int power;
    private boolean blocked;
    private long spentTick = Long.MIN_VALUE;
    private int spent;
    private float angle;

    public int radius() { return radius; }
    public int generationRate() { return Math.abs(power); }
    public int capacity() { return WaterWheelStructure.capacity(radius); }
    public String state() { return blocked ? "blocked" : power == 0 ? "idle" : "rate"; }

    private float speed() {
        return radius == 0 ? 0 : 3.0F * power / capacity() / radius;
    }

    public float angle(float partialTick) {
        return angle + speed() * partialTick;
    }

    private EnumFace front() {
        return WaterWheelBlock.front(worldObj.getBlockMetadata(xCoord, yCoord, zCoord));
    }

    // Local right follows the renderer's quarter-turns.
    private BlockPos at(int u, int v) {
        EnumFace face = front();
        return new BlockPos(xCoord - u * face.getNeighborZ(0), yCoord + v, zCoord + u * face.getNeighborX(0));
    }

    private boolean loaded(BlockPos p) {
        return p.y() >= 0 && p.y() < 256 && worldObj.blockExists(p.x(), p.y(), p.z());
    }

    private int id(BlockPos p) {
        return loaded(p) ? worldObj.getBlockId(p.x(), p.y(), p.z()) : -1;
    }

    private record Part(BlockPos pos, int blockId) {}

    public void assemble(EntityPlayer player) {
        if (worldObj.isRemote || radius != 0) return;
        List<Part> parts = new ArrayList<>();
        for (int r = 1; r <= WaterWheelStructure.MAX_RADIUS; r++) {
            int expected = id(at(0, r));
            if (expected != MATEBlocks.wheelSpoke.blockID && expected != MATEBlocks.wheelPaddle.blockID) return;
            for (WaterWheelStructure.Ray ray : WaterWheelStructure.RAYS) {
                BlockPos p = at(ray.x() * r, ray.y() * r);
                if (id(p) != expected || !player.canPlayerEdit(p.x(), p.y(), p.z(), null)) return;
                parts.add(new Part(p, expected));
            }
            if (expected != MATEBlocks.wheelPaddle.blockID) continue;
            // Each removed block is now represented by the stored wheel size.
            List<Part> taken = new ArrayList<>();
            for (Part part : parts) {
                BlockPos p = part.pos();
                if (id(p) != part.blockId() || !worldObj.setBlockToAir(p.x(), p.y(), p.z())) {
                    for (Part old : taken) give(player, new ItemStack(old.blockId(), 1, 0));
                    return;
                }
                taken.add(part);
            }
            radius = r;
            sample();
            sync();
            return;
        }
    }

    private void give(EntityPlayer player, ItemStack stack) {
        if (player != null) player.inventory.addItemStackToInventoryOrDropIt(stack);
        else worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, stack));
    }

    public void dismantle(EntityPlayer player) {
        if (worldObj.isRemote || radius == 0) return;
        int spokes = (radius - 1) * WaterWheelStructure.RAYS.size();
        radius = power = 0;
        blocked = false;
        if (player != null) sync();
        give(player, new ItemStack(MATEBlocks.wheelPaddle, WaterWheelStructure.RAYS.size()));
        if (spokes > 0) give(player, new ItemStack(MATEBlocks.wheelSpoke, spokes));
    }

    private void sync() {
        worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    private void sample() {
        power = 0;
        blocked = true;
        double horizontalTorque = 0;
        double fallingTorque = 0;
        boolean submerged = true;
        EnumFace face = front();
        for (int u = -radius; u <= radius; u++) {
            for (int v = -radius; v <= radius; v++) {
                int distance = u * u + v * v;
                if (distance == 0 || distance > radius * radius + radius) continue;
                BlockPos p = at(u, v);
                int block = id(p);
                if (block == 0) {
                    submerged = false;
                    continue;
                }
                if (block != Block.waterMoving.blockID && block != Block.waterStill.blockID) return;
                if (distance <= radius * radius - radius) continue;
                int x = p.x(), y = p.y(), z = p.z();
                if (!worldObj.blockExists(x - 1, y, z - 1) || !worldObj.blockExists(x + 1, y, z + 1)
                        || !worldObj.blockExists(x - 1, y, z + 1) || !worldObj.blockExists(x + 1, y, z - 1)) return;
                if (worldObj.getBlockMetadata(x, y, z) >= 8) {
                    fallingTorque -= (double) u / radius;
                } else {
                    Vec3 flow = Vec3.createVectorHelper(0, 0, 0);
                    Block.waterMoving.velocityToAddToEntity(worldObj, x, y, z, null, flow);
                    double horizontal = flow.zCoord * face.getNeighborX(0) - flow.xCoord * face.getNeighborZ(0);
                    horizontalTorque -= horizontal * v / radius;
                }
            }
        }
        blocked = false;
        // A straight channel touches three cells along the bottom or side of each wheel.
        double torque = fraction(horizontalTorque) * 0.5 + fraction(fallingTorque);
        power = (int) Math.round(Math.max(-1, Math.min(1, torque)) * capacity() * (submerged ? 0.5 : 1));
    }

    private static double fraction(double torque) {
        return Math.max(-1, Math.min(1, torque / 3.0));
    }

    // Each hub accounts for its own spending even when the shaft changes in the same tick.
    private int draw(int request, boolean simulate) {
        if (request <= 0 || worldObj == null || worldObj.isRemote || isInvalid() || radius == 0) return 0;
        long tick = worldObj.getTotalWorldTime();
        int total = 0;
        WaterWheelTile wheel = this;
        EnumFace direction = front();
        for (int i = 0; i < MAX_WHEELS; i++) {
            int used = wheel.spentTick == tick ? wheel.spent : 0;
            int amount = Math.min(request - total, Math.max(0, wheel.generationRate() - used));
            if (!simulate) {
                wheel.spentTick = tick;
                wheel.spent = used + amount;
            }
            total += amount;
            if (total == request || i == MAX_WHEELS - 1) break;
            int x = direction.getNeighborX(wheel.xCoord), z = direction.getNeighborZ(wheel.zCoord);
            if (!worldObj.blockExists(x, yCoord, z)
                    || !(worldObj.getBlockTileEntity(x, yCoord, z) instanceof WaterWheelTile next)
                    || next.isInvalid() || next.radius == 0 || next.front() != direction) break;
            wheel = next;
        }
        return total;
    }

    private final RustedEnergyStorage output = new SimpleRustedEnergyStorage(MAX_OUTPUT, 0, MAX_OUTPUT) {
        @Override
        public int getEnergyStored() { return draw(MAX_OUTPUT, true); }

        @Override
        public int extractEnergy(int amount, boolean simulate) { return draw(amount, simulate); }
    };

    @Override
    public RustedEnergyStorage getEnergyStorage(EnumFace face) {
        return worldObj != null && !isInvalid() && face == front().getOpposite() ? output : null;
    }

    @Override
    public void updateEntity() {
        if (radius == 0 || worldObj == null || isInvalid()) return;
        if (worldObj.isRemote) {
            angle = (angle + speed()) % 360;
            return;
        }
        if ((worldObj.getTotalWorldTime() + xCoord + zCoord) % 5 == 0) {
            int old = power;
            boolean stopped = blocked;
            sample();
            if (power != old || blocked != stopped) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
        EnumFace side = front().getOpposite();
        BlockPos target = new BlockPos(xCoord, yCoord, zCoord).offset(side);
        if (!loaded(target) || id(target) == MATEBlocks.waterWheel.blockID
                || PipeNetworks.managesEnergy(worldObj, target)) return;
        int available = output.getEnergyStored();
        if (available > 0) RustedEnergy.pushToSide(worldObj, xCoord, yCoord, zCoord, side, output, available);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        radius = Math.max(0, Math.min(WaterWheelStructure.MAX_RADIUS, tag.getInteger("WheelRadius")));
        power = Math.max(-capacity(), Math.min(capacity(), tag.getInteger("WheelPower")));
        blocked = tag.getBoolean("WheelBlocked");
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("WheelRadius", radius);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        tag.setInteger("WheelPower", power);
        tag.setBoolean("WheelBlocked", blocked);
        return new Packet132TileEntityData(xCoord, yCoord, zCoord, Handlers.TileEntityData.getType(this), tag);
    }
}
