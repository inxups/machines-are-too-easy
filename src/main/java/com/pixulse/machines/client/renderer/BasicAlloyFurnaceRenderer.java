package com.pixulse.machines.client.renderer;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.block.BasicAlloyFurnaceBlock;
import com.pixulse.machines.machine.basicalloyfurnace.BasicAlloyFurnaceTile;
import huix.glacier.util.Identifier;
import moddedmite.rustedironcore.api.model.JsonModelRenderType;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchAppearance;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchExpressionEvaluator;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModel;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModelRenderer;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModels;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchNode;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchPose;
import net.minecraft.TileEntity;
import net.minecraft.TileEntitySpecialRenderer;
import org.lwjgl.opengl.GL11;

import java.io.IOException;

public final class BasicAlloyFurnaceRenderer extends TileEntitySpecialRenderer {
    public static final MachineItemRenderer ITEM_RENDERER = BasicAlloyFurnaceRenderer::renderItem;

    private static final Identifier MODEL = new Identifier(
            MachinesAreTooEasy.NAMESPACE + ":models/animated/basic_alloy_furnace.bbmodel");
    private static final BlockbenchAppearance IDLE_APPEARANCE = new BlockbenchAppearance() {
        @Override
        public boolean isVisible(BlockbenchNode node) {
            return !node.name().startsWith("lit_");
        }
    };
    private static final BlockbenchAppearance LIT_APPEARANCE = new BlockbenchAppearance() {
        @Override
        public boolean isVisible(BlockbenchNode node) {
            return !node.name().startsWith("idle_");
        }
    };
    private static boolean reportedLoadFailure;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        var world = tile.getWorldObj();
        if (world == null) {
            return;
        }
        BlockbenchModel model = loadModel();
        if (model == null) {
            return;
        }
        int metadata = world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        boolean lit = BasicAlloyFurnaceBlock.isLit(metadata);
        double seconds = ((BasicAlloyFurnaceTile) tile).clientAnimationTime(partialTick);
        BlockbenchPose pose = lit
                ? BlockbenchPose.evaluate(model, "run", seconds, BlockbenchExpressionEvaluator.NUMBERS)
                : model.bindPose();
        int light = world.getLightBrightnessForSkyBlocks(tile.xCoord, tile.yCoord, tile.zCoord, 0);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5, y, z + 0.5);
            GL11.glRotatef(-90.0F * (metadata & 3), 0.0F, 1.0F, 0.0F);
            GL11.glTranslated(-0.5, 0.0, -0.5);
            BlockbenchModelRenderer.render(model, pose, BlockbenchModels.INSTANCE.textures(model),
                    JsonModelRenderType.CUTOUT, light, index -> 0xFFFFFF,
                    lit ? LIT_APPEARANCE : IDLE_APPEARANCE);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void renderItem(int packedLight) {
        BlockbenchModel model = loadModel();
        if (model == null) {
            return;
        }
        BlockbenchModelRenderer.render(model, model.bindPose(), BlockbenchModels.INSTANCE.textures(model),
                JsonModelRenderType.CUTOUT, packedLight, index -> 0xFFFFFF, IDLE_APPEARANCE);
    }

    private static BlockbenchModel loadModel() {
        try {
            BlockbenchModel model = BlockbenchModels.INSTANCE.load(MODEL);
            reportedLoadFailure = false;
            return model;
        } catch (IOException e) {
            if (!reportedLoadFailure) {
                MachinesAreTooEasy.LOGGER.error("Could not load the basic alloy furnace model", e);
                reportedLoadFailure = true;
            }
            return null;
        }
    }
}
