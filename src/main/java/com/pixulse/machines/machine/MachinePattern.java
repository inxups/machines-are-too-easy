package com.pixulse.machines.machine;

import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockMatcher;
import moddedmite.rustedironcore.api.multiblock.MatchContext;
import moddedmite.rustedironcore.api.multiblock.MultiblockPattern;
import moddedmite.rustedironcore.api.multiblock.Multiblocks;
import net.minecraft.Block;
import net.minecraft.ResourceLocation;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import com.pixulse.machines.machine.fluidtank.FluidTankTile;

/**
 * Register machine structures here so matching, material lists and projections share one definition.
 * RIC exposes registered patterns but cannot recover block examples from arbitrary matcher predicates.
 */
public final class MachinePattern {
    public record Layout(ResourceLocation id, char anchor, List<List<String>> layers,
                         Map<Character, Block> parts, Map<Character, String> hints, boolean uniformFrames) {
        public Layout {
            layers = layers.stream().map(List::copyOf).toList();
            parts = Map.copyOf(parts);
            hints = Map.copyOf(hints);
            if (!parts.containsKey(anchor) || !parts.keySet().containsAll(hints.keySet())) {
                throw new IllegalArgumentException("Missing controller or hinted block in " + id);
            }
        }

        public Block controller() {
            return parts.get(anchor);
        }

        public boolean isFrame(char symbol) {
            return uniformFrames && symbol == 'F';
        }
    }

    private static final Map<ResourceLocation, Layout> LAYOUTS = new LinkedHashMap<>();

    public static List<Layout> registered() {
        return List.copyOf(LAYOUTS.values());
    }

    private final ResourceLocation id;
    private final char anchor;
    private final List<List<String>> layers;
    private final MultiblockPattern.Builder builder = MultiblockPattern.builder();
    private final Map<Character, Block> parts = new HashMap<>();
    private final Map<Character, String> hints = new HashMap<>();
    private boolean uniformFrames;

    private MachinePattern(ResourceLocation id, List<List<String>> layers, char anchor) {
        this.id = id;
        this.anchor = anchor;
        this.layers = layers;
        builder.anchor(anchor).where('.', BlockMatcher.air().described("air"));
    }

    public static MachinePattern of(ResourceLocation id, List<List<String>> layers, char anchor) {
        return new MachinePattern(id, layers, anchor);
    }

    public MachinePattern block(char symbol, Block block) {
        return where(symbol, block, BlockMatcher.blockId(block.blockID));
    }

    public MachinePattern block(char symbol, Block block, String description) {
        return where(symbol, block, BlockMatcher.blockId(block.blockID).described(description));
    }

    public MachinePattern where(char symbol, Block example, BlockMatcher matcher) {
        if (symbol == '.' || symbol == ' ' || parts.putIfAbsent(symbol, example) != null) {
            throw new IllegalArgumentException("Reserved or duplicate symbol '" + symbol + "' in " + id);
        }
        builder.where(symbol, matcher);
        return this;
    }

    public MachinePattern frames() {
        uniformFrames = true;
        return where('F', MATEBlocks.basicMachineStructure, MachineFrames.uniformMatcher());
    }

    public MachinePattern tank(char symbol, String description) {
        return tank(symbol, MATEBlocks.kineticMithrilFluidTank, description);
    }

    public MachinePattern tank(char symbol, Block tank, String description) {
        return where(symbol, tank, BlockMatcher.blockId(tank.blockID)
                .and(BlockMatcher.tileEntity(FluidTankTile.class)).described(description));
    }

    public MachinePattern hint(char symbol, String key) {
        hints.put(symbol, key);
        return this;
    }

    public MachinePattern whereContext(Predicate<MatchContext> check, String description) {
        builder.whereContext(check, description);
        return this;
    }

    public MultiblockPattern register() {
        Layout layout = new Layout(id, anchor, layers, parts, hints, uniformFrames);
        for (List<String> layer : layout.layers()) {
            builder.layer(layer.toArray(String[]::new));
        }
        MultiblockPattern pattern = Multiblocks.registerPattern(id, builder.build());
        LAYOUTS.put(id, layout);
        return pattern;
    }
}
