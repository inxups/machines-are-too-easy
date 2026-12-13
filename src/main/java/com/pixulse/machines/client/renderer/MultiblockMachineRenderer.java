package com.pixulse.machines.client.renderer;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.gravitic.GraviticTier;
import com.pixulse.machines.machine.assembler.AssemblerTile;
import com.pixulse.machines.machine.solidfuelgenerator.SolidFuelGeneratorStructure;
import huix.glacier.util.Identifier;
import moddedmite.rustedironcore.api.model.JsonModelRenderType;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchAnimationSample;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchAppearance;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchExpressionEvaluator;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModel;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModelRenderer;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModels;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchNode;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchPose;
import moddedmite.rustedironcore.api.multiblock.StructureRotation;
import net.minecraft.ResourceLocation;
import net.minecraft.TileEntity;
import net.minecraft.TileEntitySpecialRenderer;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.List;
import java.util.function.IntFunction;

public final class MultiblockMachineRenderer extends TileEntitySpecialRenderer {
    private static final BlockbenchAppearance IDLE = hideParts("lit_");
    private static final BlockbenchAppearance RUNNING = hideParts("idle_");
    private final Identifier modelId;
    private final int formedMask;
    private final int runningMask;
    private final IntFunction<StructureRotation> rotation;
    private boolean reportedLoadFailure;

    public MultiblockMachineRenderer(ResourceLocation structure, int formedMask, int runningMask, IntFunction<StructureRotation> rotation) {
        this.modelId = modelId(structure);
        this.formedMask = formedMask;
        this.runningMask = runningMask;
        this.rotation = rotation;
    }

    private static Identifier modelId(ResourceLocation structure) {
        String name = structure.equals(SolidFuelGeneratorStructure.ID) ? "solid_fuel_generator"
                : structure.equals(SolidFuelGeneratorStructure.OIL_ID) ? "liquid_fuel_generator"
                : structure.getResourcePath();
        return new Identifier(MachinesAreTooEasy.NAMESPACE + ":models/animated/" + name + ".bbmodel");
    }

    /** Draw at the controller origin. New structures without an animated asset use their blocks. */
    public static final class Preview {
        private final Identifier id;
        private final BlockbenchAppearance appearance;
        private boolean missing;

        public Preview(ResourceLocation structure) {
            id = modelId(structure);
            appearance = switch (structure.getResourcePath()) {
                case "gravitic_pylon" -> new GraviticPylonRenderer.PylonAppearance(true, GraviticTier.TIER_1);
                case "gravitic_collapser" -> new GraviticCollapserRenderer.CollapserAppearance(true, false, GraviticTier.TIER_1);
                case "gravitic_transmitter" -> new GraviticTransmitterRenderer.TransmitterAppearance(true, GraviticTier.TIER_2);
                default -> RUNNING;
            };
        }

        public boolean render(double seconds) {
            if (missing) return false;
            BlockbenchModel model;
            try {
                model = BlockbenchModels.INSTANCE.load(id);
            } catch (IOException e) {
                missing = true;
                return false;
            }
            BlockbenchPose pose = model.animations().containsKey("run")
                    ? BlockbenchPose.evaluate(model, "run", seconds, BlockbenchExpressionEvaluator.NUMBERS)
                    : model.bindPose();
            BlockbenchModelRenderer.render(model, pose, BlockbenchModels.INSTANCE.textures(model),
                    JsonModelRenderType.CUTOUT, 0xF000F0, index -> 0xFFFFFF, appearance);
            return true;
        }
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        var world = tile.getWorldObj();
        if (world == null) {
            return;
        }
        int metadata = world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        if ((metadata & formedMask) == 0) {
            return;
        }
        BlockbenchModel model;
        try {
            model = BlockbenchModels.INSTANCE.load(modelId);
            reportedLoadFailure = false;
        } catch (IOException e) {
            if (!reportedLoadFailure) {
                MachinesAreTooEasy.LOGGER.error("Could not load multiblock model {}", modelId, e);
                reportedLoadFailure = true;
            }
            return;
        }
        boolean running = (metadata & runningMask) != 0;
        double elapsedSeconds = (world.getTotalWorldTime() + (double) partialTick) / 20.0;
        BlockbenchPose pose = model.bindPose();
        if (running && model.animations().containsKey("run")) {
            if (tile instanceof AssemblerTile assembler && assembler.isInjectingFluid()
                    && model.animations().containsKey("inject")) {
                pose = BlockbenchPose.evaluate(model, List.of(
                        new BlockbenchAnimationSample("run", elapsedSeconds, 1),
                        new BlockbenchAnimationSample("inject", elapsedSeconds, 1)), BlockbenchExpressionEvaluator.NUMBERS);
            } else {
                pose = BlockbenchPose.evaluate(model, "run", elapsedSeconds, BlockbenchExpressionEvaluator.NUMBERS);
            }
        }
        int light = world.getLightBrightnessForSkyBlocks(tile.xCoord, tile.yCoord + 2, tile.zCoord, 0);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5, y, z + 0.5);
            GL11.glRotatef(-90.0F * rotation.apply(metadata).ordinal(), 0.0F, 1.0F, 0.0F);
            GL11.glTranslated(-0.5, 0.0, -0.5);
            BlockbenchModelRenderer.render(model, pose, BlockbenchModels.INSTANCE.textures(model),
                    JsonModelRenderType.CUTOUT, light, index -> 0xFFFFFF, running ? RUNNING : IDLE);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static BlockbenchAppearance hideParts(String prefix) {
        return new BlockbenchAppearance() {
            @Override
            public boolean isVisible(BlockbenchNode node) {
                return !node.name().startsWith(prefix);
            }
        };
    }
}
