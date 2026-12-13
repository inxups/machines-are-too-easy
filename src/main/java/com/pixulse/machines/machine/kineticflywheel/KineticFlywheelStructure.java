package com.pixulse.machines.machine.kineticflywheel;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.EnumFace;
import net.minecraft.IBlockAccess;
import net.minecraft.ResourceLocation;
import net.minecraft.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.pixulse.machines.machine.MachinePattern;

public final class KineticFlywheelStructure {
    public static final ResourceLocation ID = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, "kinetic_flywheel");
    public static final int FORMED = 4;
    public static final BlockPos INLET = new BlockPos(0, 0, 2);
    public static final BlockPos OUTLET = new BlockPos(1, 0, 0);
    // Bottom to top, north to south. C is the front center of the base.
    public static final List<List<String>> LAYERS = List.of(
            List.of("BCO", "EAE", "BIB"),
            List.of("RRR", "RSR", "RRR"),
            List.of("B.B", "HAH", "B.B"));
    private static final List<StructureRotation> ROTATIONS = List.of(StructureRotation.values());
    private static final Map<Block, List<Offset>> OFFSETS = new HashMap<>();
    private record Offset(BlockPos delta, int metadata) {}
    static MultiblockPattern pattern;

    private KineticFlywheelStructure() {}

    public static Map<Character, Block> parts() {
        return Map.of('B', MATEBlocks.basicMachineStructure, 'C', MATEBlocks.kineticFlywheel,
                'O', MATEBlocks.powerOutlet, 'E', MATEBlocks.electromagneticCoil,
                'A', MATEBlocks.heavyBearing, 'I', MATEBlocks.powerInlet, 'R', MATEBlocks.steelFlyweight,
                'S', MATEBlocks.flywheelShaft, 'H', MATEBlocks.steelBeam);
    }

    public static void register() {
        Map<Character, Block> parts = parts();
        var builder = MachinePattern.of(ID, LAYERS, 'C');
        parts.forEach(builder::block);
        pattern = builder.hint('C', "mate.emi.multiblock.flywheel_assemble")
                .hint('R', "mate.emi.multiblock.flywheel_balance")
                .hint('I', "mate.emi.multiblock.flywheel_input")
                .hint('O', "mate.emi.multiblock.flywheel_output")
                .register();

        // Precompute only the possible controller positions for each rendered part.
        OFFSETS.clear();
        for (StructureRotation rotation : ROTATIONS) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) {
                    for (int x = 0; x < 3; x++) {
                        char symbol = LAYERS.get(y).get(z).charAt(x);
                        if (symbol == '.' || symbol == 'C') continue;
                        Offset offset = new Offset(rotation.rotate(x - 1, y, z), FORMED | rotation.ordinal());
                        OFFSETS.computeIfAbsent(parts.get(symbol), key -> new ArrayList<>()).add(offset);
                    }
                }
            }
        }
    }

    public static StructureRotation rotation(int meta) { return ROTATIONS.get(meta & 3); }
    public static EnumFace front(int meta) { return rotation(meta).rotate(EnumFace.NORTH); }

    public static int controllerMetadata(IBlockAccess view, int x, int y, int z, Block part) {
        if (view == null) return -1;
        var offsets = OFFSETS.get(part);
        if (offsets == null) return -1;
        for (Offset offset : offsets) {
            BlockPos d = offset.delta();
            int cx = x - d.x(), cy = y - d.y(), cz = z - d.z();
            if (cy < 0 || (view instanceof World world && !world.blockExists(cx, cy, cz))) continue;
            if (view.getBlockId(cx, cy, cz) == MATEBlocks.kineticFlywheel.blockID
                    && view.getBlockMetadata(cx, cy, cz) == offset.metadata()) return offset.metadata();
        }
        return -1;
    }
}
