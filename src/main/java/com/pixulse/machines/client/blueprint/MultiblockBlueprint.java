package com.pixulse.machines.client.blueprint;

import com.inxups.inxvscore.client.blueprint.Blueprint;
import com.inxups.inxvscore.client.preview.StructureCell;
import com.inxups.inxvscore.client.preview.StructureLayout;
import com.pixulse.machines.machine.gravitic.collapser.GraviticCollapserStructure;
import com.pixulse.machines.machine.waterwheel.WaterWheelTile;
import com.pixulse.machines.machine.MachinePattern;
import com.pixulse.machines.register.IndustrialPart;
import com.pixulse.machines.register.MATEBlocks;
import moddedmite.rustedironcore.api.multiblock.BlockPos;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.Block;
import net.minecraft.I18n;
import net.minecraft.ItemStack;
import net.minecraft.ResourceLocation;
import net.minecraft.World;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/** MATE-specific interpretation of registered machine patterns for the shared ICore projection. */
public record MultiblockBlueprint(MachinePattern.Layout pattern, StructureLayout layout,
                                  List<BlockPos> clearance) implements Blueprint.Rules {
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

    public static MultiblockBlueprint from(MachinePattern.Layout pattern) {
        Block controller = pattern.controller();
        boolean collapser = controller == MATEBlocks.graviticCollapserController;
        var layers = pattern.layers();
        int height = layers.size(), depth = layers.get(0).size(), width = layers.get(0).get(0).length();
        var cells = new ArrayList<StructureCell>();
        var air = new ArrayList<BlockPos>();
        StructureCell anchor = null;
        for (int y = 0; y < height; y++) {
            for (int z = 0; z < depth; z++) {
                String row = layers.get(y).get(z);
                for (int x = 0; x < width; x++) {
                    char symbol = row.charAt(x);
                    if (symbol == ' ') continue;
                    if (symbol == '.') {
                        if (controller != MATEBlocks.waterWheel) air.add(new BlockPos(x, y, z));
                        continue;
                    }
                    var cell = new StructureCell(x, y, z, symbol, pattern.parts().get(symbol), 0,
                            collapser && GraviticCollapserStructure.isRing(symbol));
                    cells.add(cell);
                    if (anchor == null && symbol == pattern.anchor()) anchor = cell;
                }
            }
        }
        if (anchor == null) throw new IllegalArgumentException("Missing controller in " + pattern.id());
        var layout = new StructureLayout(width, height, depth, anchor.x(), anchor.y(), anchor.z(), cells);
        air.replaceAll(pos -> new BlockPos(pos.x() - layout.anchorX(), pos.y() - layout.anchorY(), pos.z() - layout.anchorZ()));
        if (controller == MATEBlocks.graviticTransmitter) {
            air.add(new BlockPos(0, 5, 1));
            air.add(new BlockPos(0, 6, 1));
        }
        return new MultiblockBlueprint(pattern, layout, List.copyOf(air));
    }

    public Blueprint blueprint() {
        String title = new ItemStack(controller()).getDisplayName();
        if (isWheel()) title += " " + height() + " × " + height();
        if (!pattern.uniformFrames()) {
            return new Blueprint(structureId(), title, List.of(new Blueprint.Material("", layout)), this, clearance);
        }
        var advanced = layout.cells().stream().map(cell -> pattern.isFrame(cell.symbol())
                ? new StructureCell(cell.x(), cell.y(), cell.z(), cell.symbol(), MATEBlocks.advancedMachineFrame,
                        cell.metadata(), cell.visibleWhenAssembled())
                : cell).toList();
        var upgraded = new StructureLayout(width(), height(), depth(),
                layout.anchorX(), layout.anchorY(), layout.anchorZ(), advanced);
        return new Blueprint(structureId(), title, List.of(
                new Blueprint.Material(I18n.getString("mate.blueprint.frame.basic"), layout),
                new Blueprint.Material(I18n.getString("mate.blueprint.frame.advanced"), upgraded)), this, clearance);
    }

    public ResourceLocation structureId() { return pattern.id(); }
    public Block controller() { return pattern.controller(); }

    public int height() { return layout.height(); }
    public int width() { return layout.width(); }
    public int depth() { return layout.depth(); }
    public boolean isWheel() { return controller() == MATEBlocks.waterWheel; }
    public int wheelRadius() { return height() / 2; }

    @Override
    public boolean rotatable() { return controller() != MATEBlocks.graviticPylonController; }

    @Override
    public StructureRotation snappedRotation(int metadata, StructureRotation aimed) {
        return rotatable() ? StructureRotation.values()[metadata & 3] : StructureRotation.NONE;
    }

    @Override
    public boolean matches(StructureCell cell, int id, int metadata) {
        if (highlight(cell)) {
            return id == MATEBlocks.graviticCasing.blockID || id == MATEBlocks.graviticEnergyHatch.blockID
                    || id == MATEBlocks.graviticItemHatch.blockID || id == MATEBlocks.graviticFluidHatch.blockID;
        }
        Block expected = cell.block();
        if (id == expected.blockID) return true;
        if (pattern.isFrame(cell.symbol())) return false;
        Block legacy = IndustrialPart.legacyFrame(expected);
        return legacy != null && id == legacy.blockID;
    }

    @Override
    public boolean formed(World world, BlockPos pos, boolean complete) {
        if (world.getBlockId(pos.x(), pos.y(), pos.z()) != controller().blockID) return false;
        if (isWheel()) {
            return world.getBlockTileEntity(pos.x(), pos.y(), pos.z()) instanceof WaterWheelTile wheel
                    && wheel.radius() >= wheelRadius();
        }
        return (world.getBlockMetadata(pos.x(), pos.y(), pos.z()) & 4) != 0;
    }

    @Override
    public boolean highlight(StructureCell cell) {
        return controller() == MATEBlocks.graviticCollapserController && GraviticCollapserStructure.isRing(cell.symbol());
    }

    @Override
    public String placementSuffix(StructureCell cell) {
        return highlight(cell) ? I18n.getString("mate.blueprint.hint.ring_suffix") : "";
    }

    @Override
    public Blueprint.Inspector inspector() {
        if (controller() != MATEBlocks.graviticCollapserController) return null;
        return new Blueprint.Inspector() {
            private int energy, item, fluid;

            @Override
            public void matched(StructureCell cell, Block actual, int metadata) {
                if (!highlight(cell)) return;
                if (actual == MATEBlocks.graviticEnergyHatch) energy++;
                if (actual == MATEBlocks.graviticItemHatch) item++;
                if (actual == MATEBlocks.graviticFluidHatch) fluid++;
            }

            @Override
            public Blueprint.Status finish(Blueprint.Markers markers) {
                int pylons = 0;
                for (var offset : COLLAPSER_PYLON_OFFSETS) {
                    if (markers.check(offset, MATEBlocks.graviticPylonController)) pylons++;
                }
                return new Blueprint.Status(I18n.getStringParams("mate.blueprint.gravitic_hatches",
                        energy, item, fluid, pylons),
                        energy >= 1 && energy <= 4 && item >= 1 && item <= 4 && fluid >= 1 && fluid <= 4);
            }
        };
    }

    @Override
    public void transform(StructureCell cell) {
        Block part = cell.block();
        if (!isWheel() || (part != MATEBlocks.wheelSpoke && part != MATEBlocks.wheelPaddle)) return;
        int half = wheelRadius();
        int dx = Integer.signum(cell.x() - half);
        int dy = Integer.signum(cell.y() - half);
        float step = (float) Math.hypot(dx, dy);
        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        GL11.glRotatef((float) Math.toDegrees(Math.atan2(-dx, dy)), 0.0F, 0.0F, 1.0F);
        if (part == MATEBlocks.wheelPaddle) {
            GL11.glTranslatef(0.0F, -0.125F * step, 0.0F);
        }
        if (Math.max(Math.abs(cell.x() - half), Math.abs(cell.y() - half)) == 1) {
            float extension = step * 0.5F - 0.125F;
            GL11.glTranslatef(0.0F, -extension / 2.0F, 0.0F);
            step += extension * (part == MATEBlocks.wheelPaddle ? 4.0F / 3.0F : 1.0F);
        }
        GL11.glScalef(1.0F, step, 1.0F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
    }
}
