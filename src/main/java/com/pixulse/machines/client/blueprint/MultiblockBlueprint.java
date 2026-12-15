package com.pixulse.machines.client.blueprint;

import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserStructure;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.register.IndustrialPart;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public final class MultiblockBlueprint {
    public record Cell(
            int localX,
            int localY,
            int localZ,
            int layerIndex,
            int gridX,
            int gridY,
            char symbol,
            Block displayBlock,
            boolean controller,
            boolean frame,
            boolean airRequired,
            boolean flexibleRing
    ) {
    }

    private static final List<BlockPos> COLLAPSER_PYLON_OFFSETS = List.of(
            new BlockPos(5, 0, 2),
            new BlockPos(-5, 0, 2),
            new BlockPos(0, 0, 7),
            new BlockPos(0, 0, -3),
            new BlockPos(4, 0, 6),
            new BlockPos(-4, 0, 6),
            new BlockPos(4, 0, -2),
            new BlockPos(-4, 0, -2)
    );

    private final ResourceLocation structureId;
    private final String title;
    private final Block controller;
    private final int width;
    private final int height;
    private final int depth;
    private final int anchorX;
    private final int anchorY;
    private final int anchorZ;
    private final boolean hasFrames;
    private final boolean advancedFrame;
    private final boolean wheel;
    private final int wheelRadius;
    private final boolean graviticCollapser;
    private final boolean graviticPylon;
    private final boolean graviticTransmitter;
    private final List<Cell> cells;

    private MultiblockBlueprint(
            ResourceLocation structureId,
            String title,
            Block controller,
            int width,
            int height,
            int depth,
            int anchorX,
            int anchorY,
            int anchorZ,
            boolean hasFrames,
            boolean advancedFrame,
            boolean wheel,
            int wheelRadius,
            boolean graviticCollapser,
            boolean graviticPylon,
            boolean graviticTransmitter,
            List<Cell> cells
    ) {
        this.structureId = structureId;
        this.title = title;
        this.controller = controller;
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.anchorZ = anchorZ;
        this.hasFrames = hasFrames;
        this.advancedFrame = advancedFrame;
        this.wheel = wheel;
        this.wheelRadius = wheelRadius;
        this.graviticCollapser = graviticCollapser;
        this.graviticPylon = graviticPylon;
        this.graviticTransmitter = graviticTransmitter;
        this.cells = cells;
    }

    public static MultiblockBlueprint from(MachinePattern.Layout layout, String title, boolean advancedFrame) {
        ResourceLocation structureId = layout.id();
        Block controller = layout.controller();
        List<List<String>> layers = layout.layers();
        boolean hasFrames = layout.uniformFrames();
        int height = layers.size();
        int depth = layers.get(0).size();
        int width = layers.get(0).get(0).length();

        int foundAnchorX = 0;
        int foundAnchorY = 0;
        int foundAnchorZ = 0;
        boolean anchorFound = false;

        for (int y = 0; y < height && !anchorFound; y++) {
            List<String> layer = layers.get(y);
            for (int z = 0; z < depth && !anchorFound; z++) {
                String row = layer.get(z);
                for (int x = 0; x < width; x++) {
                    char symbol = row.charAt(x);
                    if (symbol == layout.anchor()) {
                        foundAnchorX = x;
                        foundAnchorY = y;
                        foundAnchorZ = z;
                        anchorFound = true;
                        break;
                    }
                }
            }
        }

        boolean isWheel = controller == MATEBlocks.waterWheel;
        int wheelRadius = isWheel ? height / 2 : 0;
        boolean isCollapser = controller == MATEBlocks.graviticCollapserController;
        boolean isPylon = controller == MATEBlocks.graviticPylonController;
        boolean isTransmitter = controller == MATEBlocks.graviticTransmitter;

        List<Cell> built = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            List<String> layer = layers.get(y);
            for (int z = 0; z < depth; z++) {
                String row = layer.get(z);
                for (int x = 0; x < width; x++) {
                    char symbol = row.charAt(x);
                    if (symbol == ' ') {
                        continue;
                    }
                    int lx = x - foundAnchorX;
                    int ly = y - foundAnchorY;
                    int lz = z - foundAnchorZ;

                    if (symbol == '.') {
                        if (isWheel) {
                            continue;
                        }
                        built.add(new Cell(lx, ly, lz, y, x, y, symbol, null, false, false, true, false));
                        continue;
                    }

                    boolean isController = anchorFound && x == foundAnchorX && y == foundAnchorY && z == foundAnchorZ;
                    boolean isFrame = layout.isFrame(symbol);
                    boolean isFlexibleRing = isCollapser && GraviticCollapserStructure.isRing(symbol);
                    Block displayBlock = isFrame
                            ? (advancedFrame ? MATEBlocks.advancedMachineFrame : MATEBlocks.basicMachineStructure)
                            : layout.parts().get(symbol);

                    built.add(new Cell(
                            lx, ly, lz, y, x, y, symbol, displayBlock,
                            isController, isFrame, false, isFlexibleRing
                    ));
                }
            }
        }

        if (isTransmitter) {
            int topLayer = Math.max(0, height - 1);
            built.add(new Cell(0, 5, 1, topLayer, foundAnchorX, height, '.', null, false, false, true, false));
            built.add(new Cell(0, 6, 1, topLayer, foundAnchorX, height + 1, '.', null, false, false, true, false));
        }

        return new MultiblockBlueprint(
                structureId,
                title,
                controller,
                width,
                height,
                depth,
                foundAnchorX,
                foundAnchorY,
                foundAnchorZ,
                hasFrames,
                advancedFrame,
                isWheel,
                wheelRadius,
                isCollapser,
                isPylon,
                isTransmitter,
                List.copyOf(built)
        );
    }

    public ResourceLocation structureId() {
        return structureId;
    }

    public String title() {
        return title;
    }

    public Block controller() {
        return controller;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int depth() {
        return depth;
    }

    public int anchorX() {
        return anchorX;
    }

    public int anchorY() {
        return anchorY;
    }

    public int anchorZ() {
        return anchorZ;
    }

    public boolean hasFrames() {
        return hasFrames;
    }

    public boolean advancedFrame() {
        return advancedFrame;
    }

    public boolean isWheel() {
        return wheel;
    }

    public int wheelRadius() {
        return wheelRadius;
    }

    public boolean isGraviticCollapser() {
        return graviticCollapser;
    }

    public boolean isGraviticPylon() {
        return graviticPylon;
    }

    public boolean isGraviticTransmitter() {
        return graviticTransmitter;
    }

    public List<Cell> cells() {
        return cells;
    }

    public Block expectedBlock(Cell cell, boolean useAdvancedFrame) {
        if (cell.airRequired()) {
            return null;
        }
        if (cell.frame()) {
            return useAdvancedFrame ? MATEBlocks.advancedMachineFrame : MATEBlocks.basicMachineStructure;
        }
        return cell.displayBlock();
    }

    public boolean matchesWorldBlock(Cell cell, int blockId, boolean useAdvancedFrame) {
        if (cell.airRequired()) {
            return blockId == 0;
        }
        if (cell.flexibleRing()) {
            return blockId == MATEBlocks.graviticCasing.blockID
                    || blockId == MATEBlocks.graviticEnergyHatch.blockID
                    || blockId == MATEBlocks.graviticItemHatch.blockID
                    || blockId == MATEBlocks.graviticFluidHatch.blockID;
        }
        if (cell.frame()) {
            Block expected = useAdvancedFrame ? MATEBlocks.advancedMachineFrame : MATEBlocks.basicMachineStructure;
            return blockId == expected.blockID;
        }
        Block expected = cell.displayBlock();
        if (expected == null) return false;
        if (blockId == expected.blockID) return true;
        Block legacy = IndustrialPart.legacyFrame(expected);
        return legacy != null && blockId == legacy.blockID;
    }

    public BlockPos toWorld(int worldAnchorX, int worldAnchorY, int worldAnchorZ,
                            StructureRotation rotation, int localX, int localY, int localZ) {
        BlockPos rotated = rotation.rotate(localX, localY, localZ);
        return new BlockPos(
                worldAnchorX + rotated.x(),
                worldAnchorY + rotated.y(),
                worldAnchorZ + rotated.z()
        );
    }

    public List<BlockPos> pylonGuideOffsets() {
        return graviticCollapser ? COLLAPSER_PYLON_OFFSETS : List.of();
    }

    public MultiblockBlueprint withAdvancedFrame(boolean advanced) {
        if (this.advancedFrame == advanced) {
            return this;
        }
        List<Cell> updated = new ArrayList<>(cells.size());
        Block frameBlock = advanced ? MATEBlocks.advancedMachineFrame : MATEBlocks.basicMachineStructure;
        for (Cell cell : cells) {
            if (cell.frame()) {
                updated.add(new Cell(
                        cell.localX(), cell.localY(), cell.localZ(),
                        cell.layerIndex(), cell.gridX(), cell.gridY(),
                        cell.symbol(), frameBlock,
                        cell.controller(), true, cell.airRequired(), cell.flexibleRing()
                ));
            } else {
                updated.add(cell);
            }
        }
        return new MultiblockBlueprint(
                structureId, title, controller, width, height, depth,
                anchorX, anchorY, anchorZ, hasFrames, advanced,
                wheel, wheelRadius, graviticCollapser, graviticPylon, graviticTransmitter,
                List.copyOf(updated)
        );
    }
}
