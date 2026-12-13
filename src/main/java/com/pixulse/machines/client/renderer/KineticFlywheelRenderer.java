package com.pixulse.machines.client.renderer;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelStructure;
import com.pixulse.machines.machine.kineticflywheel.KineticFlywheelTile;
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

public final class KineticFlywheelRenderer extends TileEntitySpecialRenderer {
    private static final Identifier MODEL = new Identifier(
            MachinesAreTooEasy.NAMESPACE + ":models/animated/kinetic_flywheel.bbmodel");
    private static boolean reportedLoadFailure;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        var world = tile.getWorldObj();
        if (world == null) {
            return;
        }
        int metadata = world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        if ((metadata & KineticFlywheelStructure.FORMED) == 0) return;
        int light = world.getLightBrightnessForSkyBlocks(tile.xCoord, tile.yCoord + 2, tile.zCoord, 0);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5, y, z + 0.5);
            GL11.glRotatef(-90.0F * (metadata & 3), 0, 1, 0);
            GL11.glTranslated(-1.5, 0, -0.5);
            render(((KineticFlywheelTile) tile).turns(partialTick), light);
        } finally {
            GL11.glPopMatrix();
        }
    }

    public static void renderPreview(double turns) {
        render(turns, 0xF000F0);
    }

    private static void render(double turns, int light) {
        BlockbenchModel model = loadModel();
        if (model == null) return;
        BlockbenchPose pose = turns == 0 ? model.bindPose()
                : BlockbenchPose.evaluate(model, "spin", turns, BlockbenchExpressionEvaluator.NUMBERS);
        BlockbenchModelRenderer.render(model, pose, BlockbenchModels.INSTANCE.textures(model),
                JsonModelRenderType.CUTOUT, light, index -> 0xFFFFFF);
    }

    private static BlockbenchModel loadModel() {
        try {
            BlockbenchModel model = BlockbenchModels.INSTANCE.load(MODEL);
            reportedLoadFailure = false;
            return model;
        } catch (IOException e) {
            if (!reportedLoadFailure) {
                MachinesAreTooEasy.LOGGER.error("Could not load the kinetic flywheel model", e);
                reportedLoadFailure = true;
            }
            return null;
        }
    }
}
