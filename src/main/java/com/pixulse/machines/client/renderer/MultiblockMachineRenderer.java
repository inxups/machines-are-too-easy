package com.pixulse.machines.client.renderer;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.client.FluidSprites;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.machine.assembler.InductionHeat;
import com.pixulse.machines.register.IndustrialMachine;
import net.minecraft.Minecraft;
import net.minecraft.Tessellator;
import net.minecraft.TextureMap;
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
import java.util.EnumMap;
import java.util.List;
import java.util.function.IntFunction;

public final class MultiblockMachineRenderer extends TileEntitySpecialRenderer {
    private static final BlockbenchAppearance IDLE = hideParts("lit_");
    private static final BlockbenchAppearance RUNNING = hideParts("idle_");
    private static final EnumMap<IndustrialMachine, Identifier> INDUSTRIAL =
            new EnumMap<>(IndustrialMachine.class);
    static {
        for (var machine : IndustrialMachine.values()) INDUSTRIAL.put(machine, modelId(machine.id));
    }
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
        InductionHeat furnace = null;
        Identifier asset = modelId;
        if (tile instanceof AssemblerTile process && process.industrial()) {
            asset = INDUSTRIAL.get(process.industrialMachine());
            furnace = process.furnace();
        }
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
            model = BlockbenchModels.INSTANCE.load(asset);
            reportedLoadFailure = false;
        } catch (IOException e) {
            if (!reportedLoadFailure) {
                MachinesAreTooEasy.LOGGER.error("Could not load multiblock model {}", asset, e);
                reportedLoadFailure = true;
            }
            return;
        }
        boolean running = (metadata & runningMask) != 0;
        double elapsedSeconds = (world.getTotalWorldTime() + (double) partialTick) / 20.0;
        BlockbenchPose pose = model.bindPose();
        if (running && x*x + y*y + z*z <= 48*48 && model.animations().containsKey("run")) {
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
            if (furnace != null) renderPool(furnace);
        } finally {
            GL11.glPopMatrix();
        }
    }

    /** Three strips follow the stepped firebrick lining without stretching the 16px sprite. */
    private static void renderPool(InductionHeat furnace) {
        boolean residual = furnace.melt() == null;
        if (residual && furnace.percent() == 0) return;
        var icon = FluidSprites.still(residual ? MATEFluid.MOLTEN_STEEL : furnace.melt());
        if (icon == null) return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
            var tess = Tessellator.instance;
            tess.startDrawingQuads();
            float heat = furnace.percent() / 100F;
            tess.setBrightness(0xF000F0);
            if (residual) {
                tess.setColorOpaque_F(0.14F + 0.62F * heat, 0.24F, 0.24F);
            } else {
                tess.setColorOpaque_F(0.52F + 0.48F * heat, 0.14F + 0.86F * heat, 0.08F + 0.92F * heat);
            }
            for (int band = 0; band < 3; band++) {
                int left = band == 1 ? 0 : 2;
                int top = band == 0 ? 0 : band == 1 ? 2 : 14;
                int bottom = band == 0 ? 2 : band == 1 ? 14 : 16;
                double x = (8 + left) / 16D, z = (8 + top) / 16D, end = (8 + bottom) / 16D;
                double u = icon.getInterpolatedU(left), u2 = icon.getInterpolatedU(16 - left);
                double v = icon.getInterpolatedV(top), v2 = icon.getInterpolatedV(bottom);
                double y = residual ? 28.01 / 16D : 29 / 16D;
                tess.addVertexWithUV(x, y, z, u, v);
                tess.addVertexWithUV(x, y, end, u, v2);
                tess.addVertexWithUV(2 - x, y, end, u2, v2);
                tess.addVertexWithUV(2 - x, y, z, u2, v);
            }
            tess.draw();
        } finally {
            GL11.glPopAttrib();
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
