package com.pixulse.machines.client;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.SolidFuelGeneratorStructure;
import huix.glacier.util.Identifier;
import moddedmite.rustedironcore.api.model.JsonModelRenderType;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchAppearance;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModel;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModelRenderer;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModels;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchNode;
import net.minecraft.TileEntity;
import net.minecraft.TileEntitySpecialRenderer;
import org.lwjgl.opengl.GL11;

import java.io.IOException;

public final class SolidFuelGeneratorRenderer extends TileEntitySpecialRenderer {
    private static final Identifier MODEL = new Identifier(
            MachinesAreTooEasy.NAMESPACE + ":models/animated/solid_fuel_generator.bbmodel");
    private static final BlockbenchAppearance IDLE = hideParts("lit_");
    private static final BlockbenchAppearance RUNNING = hideParts("idle_");
    private boolean reportedLoadFailure;

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        var world = tile.getWorldObj();
        if (world == null) {
            return;
        }
        int metadata = world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        if ((metadata & SolidFuelGeneratorStructure.FORMED) == 0) {
            return;
        }
        BlockbenchModel model;
        try {
            model = BlockbenchModels.INSTANCE.load(MODEL);
            reportedLoadFailure = false;
        } catch (IOException e) {
            if (!reportedLoadFailure) {
                MachinesAreTooEasy.LOGGER.error("Could not load the solid fuel generator model", e);
                reportedLoadFailure = true;
            }
            return;
        }
        boolean running = (metadata & SolidFuelGeneratorStructure.RUNNING) != 0;
        int light = world.getLightBrightnessForSkyBlocks(tile.xCoord, tile.yCoord + 2, tile.zCoord, 0);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5, y, z + 0.5);
            GL11.glRotatef(-90.0F * SolidFuelGeneratorStructure.rotation(metadata).ordinal(), 0.0F, 1.0F, 0.0F);
            GL11.glTranslated(-0.5, 0.0, -0.5);
            BlockbenchModelRenderer.render(model, model.bindPose(), BlockbenchModels.INSTANCE.textures(model),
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
