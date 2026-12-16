package com.pixulse.machines.register;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.block.AssemblerControllerBlock;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.recipe.AssemblerRecipe;
import huix.glacier.api.registry.MinecraftRegistry;
import moddedmite.rustedironcore.api.multiblock.BlockMatcher;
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
    ORE_WASHER("MC", "PM"),
    CENTRIFUGE("MC", "MM"),
    PICKLING_VAT("PC", "PP"),
    COKE_OVEN("HCH,BBB", "B1B,H2H", "H3H,BBB"),
    RETORT("HC,BB", "12,HH"),
    BLAST_FURNACE("MCM,MMM,MMM", "H1H,BBB,HHH", "HBH,B.B,HBH", "HHH,B2B,HHH"),
    CONVERTER("HCS,BHB", "HPH,B1B"),
    ALLOY_SMELTER("HCH,BBB", "M1M,HHH"),
    ROLLING_MILL("MCM", "MMM"),
    WIRE_MILL("MC", "MM"),
    STAMPING_PRESS("MCM", "MPM"),
    LATHE("MC", "MM"),
    MILLING_MACHINE("CM", "MM"),
    KILN("CH,BB", "H1,HH"),
    SINTERING_FURNACE("HC,BB", "HM,BB"),
    PUMPJACK("MC", "M1", "MM"),
    DESALTER("PC", "P1"),
    DISTILLATION_COLUMN("HCH,BBB", "P1P,HHH", "P2P,PPP", "P3P,PPP", "P4P,PPP", "P5P,PPP"),
    ELECTROLYZER("MCM,PPP", "P12,PMP"),
    REACTOR("CPS", "P1P"),
    OIL_PRESS("CM", "M1"),
    FERMENTER("CM", "12"),
    COMPRESSOR("CP", "1M"),
    GAS_GENERATOR("MC", "PM"),
    BOILER("CHS,BBB", "P1P,HHH"),
    STEAM_TURBINE("MCP", "PM1"),
    CONDENSER("PC", "1P"),
    PRECISION_LATHE("MCF", "FMF"),
    COIL_WINDER("MC", "FM"),
    PRECISION_ASSEMBLER("FCF,MMM", "MFM,FFF"),
    INDUCTION_FURNACE("CM,HM", "WB,BW"),
    HV_ELECTROLYZER("MCM,PPP", "MWM,1P2"),
    TUBE_FURNACE("HCH,BSB", "HBH,1H2"),
    ADSORBER("PCP,1M2", "PMP,PMP", "PMP,PMP"),
    SALT_CELL("MCMM,HPHP", "HMHM,P1PP"),
    ARC_FURNACE("HCH,BBB,H1H", "MHM,B.B,MHM", "HMH,WWW,HMH"),
    SYNTHESIS_TOWER("PCP,PS1", "PHP,P2P", "PPP,PHP", "PMP,PPP"),
    COLD_BOX("PCP,PSM", "MPM,P1P", "PMP,PMP"),
    AIR_COLUMN("PCP,PSP", "PPP,P1P", "PPP,PPP", "PPP,P2P", "PPP,PPP", "PMP,P3P"),
    VACUUM_COLUMN("HCH,BBB,PHP", "PPP,P.P,P1P", "PPP,P.P,PPP", "PPP,P.P,P2P", "PMP,PPP,PMP"),
    OLEFIN_COLUMN("PCP,PMP", "PPP,P1P", "PPP,P2P", "PPP,P3P", "PMP,P4P"),
    GASIFIER("HCH,BBB,H1H", "HBH,B.B,HBH", "PHP,BBB,PHP"),
    ZONE_REFINER("MCMM,HHHH", "FWWF,MFFM"),
    CIRCUIT_FAB("FCF,PPP", "MFM,FFF"),
    VACUUM_FURNACE("PCP,BBB,PHP", "HBH,B.B,HBH", "MPM,HHH,MPM"),
    PRECISION_WASHER("PCM,PSP", "MPM,PPP"),
    HEAT_TREATMENT_FURNACE("HCH,BBB,HMH", "HWH,B.B,HWH", "HHH,BMB,HHH"),
    CAPACITOR_BOX("C"),
    BATTERY_CABINET("C"),
    JUNCTION_BOX("C"),
    POWER_METER("C"),
    BRAKE_BOX("C"),
    BATTERY_STATION("MCM,AAA,IAI", "PPP,AAA,POP", "MOM,AAA,APA"),
    SWITCHBOARD("MCM,IMI", "OOO,OOO"),
    STEP_UP("C"),
    SUBSTATION("MMCMM,MWMWM,IMMMI", "PWWWP,MPMPM,PWWWP", "PWWWP,MPMPM,PWWWP", "MOOOM,MFFFM,MOOOM"),
    STORAGE_ARRAY("MMCMM,MAAAM,IAMAI", "PAAAP,AAAAA,PAAAP", "PAAAP,AAAAA,PAAAP", "MMOMM,MAAAM,MMOMM"),
    GAS_HOLDER("PPCPP,PMPMP,PPPPP,PMPMP,PPPPP", "PPPPP,P...P,P...P,P...P,PPPPP", "PPPPP,P...P,P...P,P...P,PPPPP", "PPPPP,P...P,P...P,P...P,PPPPP", "PPPPP,PMPMP,PPMPP,PMPMP,PPPPP"),
    GAS_TURBINE("MMCMM,PHHHP,P1MSP", "HHHHH,MW.WM,HHHHH", "MHHHM,HPPPH,MHHHM"),
    HEAT_RECOVERY("PCP,HHH,1PS", "HPH,P.P,HPH", "HPH,P.P,HPH", "HPH,P.P,HPH", "PPP,PHP,PPP"),
    COOLING_TOWER("PPCPP,PMPMP,PPPPP,PMPMP,PP1PP", "PPPPP,P...P,P...P,P...P,PPPPP", "PPPPP,P...P,P...P,P...P,PPPPP", "PPPPP,P...P,P...P,P...P,PPPPP", "PPPPP,P...P,P...P,P...P,PPPPP", "PPPPP,P...P,P...P,P...P,PPPPP", "PPPPP,PM.MP,P.M.P,PM.MP,PPPPP"),
    PRESSURE_BOILER("HCH,BBB,H1H", "HBH,B.B,HBH", "PPP,PWP,PPP", "PHP,HHH,PHP"),
    HP_TURBINE("MMCMM,PPPPP,MP1PM", "MWWWM,P...P,MWWWM", "MFFFM,PPPPP,MMMMM"),
    DIESEL_ENGINE("MCM,HHH,P1P", "MWM,PHP,MWM", "MFM,HHH,MPM"),
    FLARE_STACK("PCP,PMP,PPP", "PHP,H.H,PHP", "PHP,H.H,PHP", "PHP,H.H,PHP"),
    TREATMENT_PLANT("MCP,PSP,P1P", "PPP,PMP,PPP"),
    BULK_TANK("PCP,PPP,PPP", "PPP,P.P,PPP", "PPP,P.P,PPP", "PPP,P.P,PPP", "PPP,PMP,PPP"),
    FREIGHT_SILO("MCM,MMM,MMM", "MMM,M.M,MMM", "MMM,M.M,MMM", "MMM,MPM,MMM"),
    DISPATCH_PANEL("C"),
    HYDRO_STATION("MCM,MMM,MMM", "MWM,WWW,MWM", "OMO,MFM,MMM"),
    STEEL_CABINET("C"),
    BULK_BIN("MCM,MMM,MMM", "M.M,..M,MMM", "M.M,..M,MMM", "MMM,MMM,MMM"),
    RACK_WAREHOUSE("MMCMM,MMMMM,MMMMM,MMMMM,MMMMM", "M..MM,.....,....M,M....,M.M.M", "M..MM,.....,....M,M....,M.M.M", "MMMMM,MMMMM,MMMMM,MMMMM,MMMMM"),
    TOWER_SILO("MMCMM,MMMMM,MMMMM,MMMMM,MMMMM", "M..MM,.....,....M,M....,M.M.M", "M..MM,.....,....M,M....,M.M.M", "M..MM,.....,....M,M....,M.M.M", "M..MM,.....,....M,M....,M.M.M", "M..MM,.....,....M,M....,M.M.M", "M..MM,.....,....M,M....,M.M.M", "M..MM,.....,....M,M....,M.M.M", "MMMMM,MMMMM,MMMMM,MMMMM,MMMMM"),
    AUTO_WAREHOUSE("FFFCFFF,FFFFFFF,FFFFFFF,FFFFFFF,FFFFFFF", "F..F..F,.......,.......,F.....F,F.F..FF", "F..F..F,.......,.......,F.....F,F.F..FF", "F..F..F,.......,.......,F.....F,F.F..FF", "F..F..F,.......,.......,F.....F,F.F..FF", "FFFFFFF,FFFFFFF,FFFFFFF,FFFFFFF,FFFFFFF"),
    FREIGHT_STATION("MMCMM,MMMMM,MMMMM", "M..MM,.....,MM..M", "MMMMM,MMMMM,MMMMM"),
    CONTAINER_DEPOT("MMMCMMM,MMMMMMM,MMMMMMM", "M..M..M,.......,MM..M.M", "M..M..M,.......,MM..M.M", "MMMMMMM,MMMMMMM,MMMMMMM"),
    STOCK_CENTER("FFCFF,FFFFF,FFFFF,FFFFF,FFFFF", "F..FF,.....,....F,F....,F.F.F", "F..FF,.....,....F,F....,F.F.F", "FFFFF,FFFFF,FFFFF,FFFFF,FFFFF"),
    STOCK_TERMINAL("C"),
    STOCK_SENSOR("C"),
    TANK_FARM("PPPCPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP", "P..P..P,.......,.......,P.....P,.......,.......,P..P..P", "P..P..P,.......,.......,P.....P,.......,.......,P..P..P", "P..P..P,.......,.......,P.....P,.......,.......,P..P..P", "P..P..P,.......,.......,P.....P,.......,.......,P..P..P", "P..P..P,.......,.......,P.....P,.......,.......,P..P..P", "PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP"),
    GAS_SPHERE("PPPCPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP", "P..P..P,.......,.......,P.....P,.......,.......,P..P..P", "P..P..P,.......,.......,P.....P,.......,.......,P..P..P", "P..P..P,.......,.......,P.....P,.......,.......,P..P..P", "P..P..P,.......,.......,P.....P,.......,.......,P..P..P", "P..P..P,.......,.......,P.....P,.......,.......,P..P..P", "PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP,PPPPPPP"),
    CRYO_TANK("PPCPP,PPPPP,PPPPP,PPPPP,PPPPP", "P..PP,.....,....P,P....,P.P.P", "P..PP,.....,....P,P....,P.P.P", "P..PP,.....,....P,P....,P.P.P", "P..PP,.....,....P,P....,P.P.P", "P..PP,.....,....P,P....,P.P.P", "PPPPP,PPPPP,PPPPP,PPPPP,PPPPP"),
    FLUID_STATION("PPCPP,PPPPP,PPPPP", "P..PP,.....,PP..P", "P..PP,.....,PP..P", "PPPPP,PPPPP,PPPPP");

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

    public int reach() { return Math.max(2,Math.max(layers.get(0).size()-1,layers.get(0).get(0).length()/2)); }
    public int height() { return layers.size(); }

    public Block controller;
    public MultiblockPattern pattern;

    IndustrialMachine(String... layers) {
        this.layers = Arrays.stream(layers).map(layer -> List.of(layer.split(","))).toList();
    }

    public BlockPos port(char symbol) {
        return ports.get(symbol);
    }

    public int inputLimit() {
        return switch (this) {
            case STOCK_CENTER, AUTO_WAREHOUSE, CONTAINER_DEPOT -> 256;
            case ARC_FURNACE -> 1024;
            case HV_ELECTROLYZER, SALT_CELL, VACUUM_FURNACE, ZONE_REFINER -> 512;
            case SYNTHESIS_TOWER, COLD_BOX -> 384;
            case AIR_COLUMN, VACUUM_COLUMN, OLEFIN_COLUMN, GASIFIER, CIRCUIT_FAB, TUBE_FURNACE -> 256;
            default -> AssemblerTile.MAX_ENERGY_INPUT;
        };
    }

    public boolean vessel() { return this == GAS_HOLDER || this == BULK_TANK || ordinal() >= TANK_FARM.ordinal(); }

    public boolean warehouse() { return ordinal() >= STEEL_CABINET.ordinal() && ordinal() < TANK_FARM.ordinal(); }

    public boolean electrical() {
        return ordinal() >= CAPACITOR_BOX.ordinal() && ordinal() <= GAS_HOLDER.ordinal()
                || ordinal() >= STEEL_CABINET.ordinal() || this == HYDRO_STATION || this == BULK_TANK || this == FREIGHT_SILO || this == DISPATCH_PANEL;
    }
    public int supplyVoltage() {
        return switch (this) {
            case ARC_FURNACE -> 2048;
            case ZONE_REFINER, CIRCUIT_FAB, VACUUM_FURNACE, SALT_CELL -> 512;
            case STOCK_CENTER, STOCK_TERMINAL, AUTO_WAREHOUSE, CONTAINER_DEPOT -> 512;
            case TOWER_SILO, FREIGHT_STATION, CRYO_TANK -> 128;
            case STEP_UP -> 128;
            default -> 32;
        };
    }

    public boolean waterCooled() {
        return this == ARC_FURNACE || this == VACUUM_FURNACE || this == GAS_TURBINE;
    }

    public boolean compact() { return electrical() && layers.size() == 1; }

    public boolean generator() {
        return this == HP_TURBINE || this == DIESEL_ENGINE || this == GAS_TURBINE || this == GAS_GENERATOR || this == STEAM_TURBINE;
    }

    static void register(MinecraftRegistry registry, CreativeTabs tab) {
        // Register power blocks after all existing controllers to preserve old saves.
        Map<Character, Block> parts = new HashMap<>(Map.of(
                'M', MECHANICAL_FRAME.block, 'H', THERMAL_FRAME.block,
                'F', PRECISION_FRAME.block, 'P', PRESSURE_FRAME.block,
                'B', MATEBlocks.refractoryBricks, 'W', MATEBlocks.electromagneticCoil));
        RustedEnergy.SIDED.registerForBlocks((world, x, y, z, block, meta, tile, side) -> {
            if (world.isRemote) return null;
            for (var handle : MultiblockTracker.findAt(world, x, y, z)) {
                if (handle.owner() instanceof AssemblerTile owner && owner.industrial()) {
                    return owner.partPower(x, y, z, side);
                }
            }
            return null;
        }, MECHANICAL_FRAME.block, CONDUCTIVE_FRAME.block, THERMAL_FRAME.block,
                CHEMICAL_FRAME.block, PRECISION_FRAME.block, PRESSURE_FRAME.block);
        for (var machine : values()) {
            // The bus predates these two controllers. Preserve its numeric block ID.
            // Preserve the high voltage bus ID from worlds predating factory extensions.
            if (machine == STEEL_CABINET) MATEBlocks.registerConveyor(registry, tab);
            if (machine == PRESSURE_BOILER) MATEBlocks.registerHighVoltage(registry, tab);
            if (machine == PRECISION_WASHER) MATEBlocks.registerBus(registry, tab);
            if (machine == CAPACITOR_BOX) {
                IndustrialPart.register(registry, tab, true);
                parts.put('I', GRID_IN.block);
                parts.put('O', GRID_OUT.block);
                parts.put('A', BATTERY_MODULE.block);
                RustedEnergy.SIDED.registerForBlocks((world, x, y, z, block, meta, tile, side) -> {
                    if (world.isRemote) return null;
                    for (var handle : MultiblockTracker.findAt(world, x, y, z))
                        if (handle.owner() instanceof AssemblerTile owner) return owner.partPower(x, y, z, side);
                    return null;
                }, GRID_IN.block, GRID_OUT.block);
            }
            machine.controller = MATEBlocks.registerBlock(registry, tab, machine.key,
                    new AssemblerControllerBlock(IdUtil.getNextBlockID(), () -> new AssemblerTile(machine), machine.electrical()));
            if (machine.warehouse() || machine.vessel()) ((AssemblerControllerBlock)machine.controller).protectStorage();
            machine.registerPattern(parts);
        }
        // Formed legacy structures hide their old frame models at the same offsets.
        for (var part : IndustrialPart.values()) {
            if (part.current() != part) PARTS.put(part.block, PARTS.get(part.current().block));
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
                Block legacy = IndustrialPart.legacyFrame(block);
                if (legacy == null) plan.block(c, block, "frame_" + c);
                else plan.where(c, block, BlockMatcher.blocks(block, legacy).described("frame_" + c));
            }
        });
        pattern = plan.register();
    }
}
