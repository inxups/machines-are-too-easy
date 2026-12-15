package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.block.AssemblerControllerBlock;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.recipe.AssemblerRecipe;
import huix.glacier.api.registry.MinecraftRegistry;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.MultiblockTracker;
import moddedmite.rustedironcore.api.energy.RustedEnergy;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import net.minecraft.Block;
import net.minecraft.CreativeTabs;
import net.minecraft.ResourceLocation;
import net.xiaoyu233.fml.reload.utils.IdUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.pixulse.machines.register.IndustrialPart.*;

/** Bottom to top, north to south. S is the second feed, 1..5 are dedicated product tanks. */
public enum IndustrialMachine {
    ORE_WASHER("MC", "AM"),
    CENTRIFUGE("MC", "EM"),
    PICKLING_VAT("AC", "AA"),
    COKE_OVEN("HCH,BBB", "B1B,H2H", "H3H,BBB"),
    RETORT("HC,BB", "12,HH"),
    BLAST_FURNACE("MCM,MMM,MMM", "H1H,BBB,HHH", "HBH,B.B,HBH", "HHH,B2B,HHH"),
    CONVERTER("HCS,BHB", "HPH,B1B"),
    ALLOY_SMELTER("HCH,BBB", "E1E,HHH"),
    ROLLING_MILL("MCM", "MMM"),
    WIRE_MILL("MC", "ME"),
    STAMPING_PRESS("MCM", "MPM"),
    LATHE("MC", "MM"),
    MILLING_MACHINE("CM", "EM"),
    KILN("CH,BB", "H1,HH"),
    SINTERING_FURNACE("HC,BB", "HE,BB"),
    PUMPJACK("MC", "M1", "MM"),
    DESALTER("AC", "A1"),
    DISTILLATION_COLUMN("HCH,BBB", "A1A,HHH", "A2A,AAA", "A3A,AAA", "A4A,AAA", "A5A,AAA"),
    ELECTROLYZER("ECE,AAA", "A12,AEA"),
    REACTOR("CAS", "A1A"),
    OIL_PRESS("CM", "M1"),
    FERMENTER("CM", "12"),
    COMPRESSOR("CP", "1M"),
    GAS_GENERATOR("EC", "PE"),
    BOILER("CHS,BBB", "P1P,HHH"),
    STEAM_TURBINE("ECP", "PM1"),
    CONDENSER("AC", "1A"),
    PRECISION_LATHE("MCF", "FEF"),
    COIL_WINDER("EC", "FM"),
    PRECISION_ASSEMBLER("FCF,MMM", "EFE,FFF"),
    INDUCTION_FURNACE("CE,HE", "WB,BW");

    public final String key = name().toLowerCase(Locale.ROOT);
    public final ResourceLocation id = new ResourceLocation(MachinesAreTooEasy.NAMESPACE, key);
    public final List<AssemblerRecipe> recipes = new ArrayList<>();
    private final List<List<String>> layers;
    private final Map<Character, BlockPos> ports = new HashMap<>();
    // Several structures can use the same material at the same relative position.
    // Group them so a chunk rebuild reads each possible controller position only once.
    private static final Map<Block, Map<BlockPos, List<IndustrialMachine>>> PARTS = new HashMap<>();

    public static Map<BlockPos, List<IndustrialMachine>> candidates(Block block) {
        return PARTS.getOrDefault(block, Map.of());
    }

    public int height() { return layers.size(); }

    public Block controller;
    public MultiblockPattern pattern;

    IndustrialMachine(String... layers) {
        this.layers = Arrays.stream(layers).map(layer -> List.of(layer.split(","))).toList();
    }

    public BlockPos port(char symbol) {
        return ports.get(symbol);
    }

    public boolean generator() {
        return this == GAS_GENERATOR || this == STEAM_TURBINE;
    }

    static void register(MinecraftRegistry registry, CreativeTabs tab) {
        Map<Character, Block> parts = Map.of(
                'M', MECHANICAL_FRAME.block, 'E', CONDUCTIVE_FRAME.block, 'H', THERMAL_FRAME.block,
                'A', CHEMICAL_FRAME.block, 'F', PRECISION_FRAME.block, 'P', PRESSURE_FRAME.block,
                'B', MATEBlocks.refractoryBricks, 'W', MATEBlocks.electromagneticCoil);
        RustedEnergy.SIDED.registerForBlocks((world, x, y, z, block, meta, tile, side) -> {
            if (world.isRemote) return null;
            for (var handle : MultiblockTracker.findAt(world, x, y, z)) {
                if (handle.owner() instanceof AssemblerTile owner && owner.industrial()) {
                    return owner.getEnergyStorage(side);
                }
            }
            return null;
        }, MECHANICAL_FRAME.block, CONDUCTIVE_FRAME.block, THERMAL_FRAME.block,
                CHEMICAL_FRAME.block, PRECISION_FRAME.block, PRESSURE_FRAME.block);
        for (var machine : values()) {
            machine.controller = MATEBlocks.registerBlock(registry, tab, machine.key,
                    new AssemblerControllerBlock(IdUtil.getNextBlockID(), () -> new AssemblerTile(machine)));
            machine.registerPattern(parts);
        }
    }

    private void registerPattern(Map<Character, Block> parts) {
        MachinePattern plan = MachinePattern.of(id, layers, 'C').block('C', controller, "controller");
        int anchor = layers.get(0).get(0).indexOf('C');
        if (anchor < 0) throw new IllegalStateException(key);
        for (int y = 0; y < layers.size(); y++) {
            var layer = layers.get(y);
            for (int z = 0; z < layer.size(); z++) {
                String row = layer.get(z);
                for (int x = 0; x < row.length(); x++) {
                    char c = row.charAt(x);
                    boolean tank = c == 'S' || Character.isDigit(c);
                    Block part = tank ? MATEBlocks.industrialTank : parts.get(c);
                    if (part != null) {
                        PARTS.computeIfAbsent(part, ignored -> new HashMap<>())
                                .computeIfAbsent(new BlockPos(x - anchor, y, z), ignored -> new ArrayList<>()).add(this);
                    }
                    if (tank) {
                        if (ports.put(c, new BlockPos(x - anchor, y, z)) != null) {
                            throw new IllegalStateException("Duplicate port " + c + " in " + key);
                        }
                        plan.tank(c, MATEBlocks.industrialTank, c == 'S' ? "secondary" : "product");
                        plan.hint(c, c == 'S' ? "mate.emi.secondary" : "mate.emi.tank_" + c);
                    }
                }
            }
        }
        parts.forEach((c, block) -> {
            if (layers.stream().flatMap(List::stream).anyMatch(row -> row.indexOf(c) >= 0)) {
                plan.block(c, block, "frame_" + c);
            }
        });
        pattern = plan.register();
    }
}
