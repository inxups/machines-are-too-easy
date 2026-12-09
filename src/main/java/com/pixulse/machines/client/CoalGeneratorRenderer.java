package com.pixulse.machines.client;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.CoalGeneratorStructure;
import com.pixulse.machines.machine.CoalGeneratorTile;
import huix.glacier.util.Identifier;
import moddedmite.rustedironcore.api.model.JsonModelRenderType;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchExpressionEvaluator;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModel;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModelRenderer;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModels;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchPose;
import net.minecraft.TileEntity;
import net.minecraft.TileEntitySpecialRenderer;
import org.lwjgl.opengl.GL11;

import java.io.IOException;

public final class CoalGeneratorRenderer extends TileEntitySpecialRenderer {
    private static final Identifier MODEL = new Identifier(
            MachinesAreTooEasy.MOD_ID + ":models/animated/coal_generator.bbmodel");
    private boolean reportedLoadFailure;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        var world = tile.getWorldObj();
        int metadata = world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        if ((metadata & CoalGeneratorStructure.FORMED) == 0) {
            return;
        }
        BlockbenchModel model;
        try {
            model = BlockbenchModels.INSTANCE.load(MODEL);
            reportedLoadFailure = false;
        } catch (IOException e) {
            if (!reportedLoadFailure) {
                MachinesAreTooEasy.LOGGER.error("Could not load the coal generator model", e);
                reportedLoadFailure = true;
            }
            return;
        }
        boolean running = (metadata & CoalGeneratorStructure.RUNNING) != 0;
        double seconds = ((CoalGeneratorTile) tile).clientAnimationTime(partialTick);
        var pose = running ? BlockbenchPose.evaluate(model, "run", seconds, BlockbenchExpressionEvaluator.NUMBERS)
                : model.bindPose();
        int light = world.getLightBrightnessForSkyBlocks(tile.xCoord, tile.yCoord + 2, tile.zCoord, 0);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + .5, y, z + .5);
            GL11.glRotatef(-90.0F * CoalGeneratorStructure.rotation(metadata).ordinal(), 0, 1, 0);
            GL11.glTranslated(-.5, 0, -.5);
            BlockbenchModelRenderer.render(model, pose, BlockbenchModels.INSTANCE.textures(model),
                    JsonModelRenderType.CUTOUT, light, index -> 0xFFFFFF);
        } finally {
            GL11.glPopMatrix();
        }
    }
}
