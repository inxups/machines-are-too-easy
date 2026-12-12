package com.pixulse.machines.client;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.WaterWheelTile;
import huix.glacier.util.Identifier;
import moddedmite.rustedironcore.api.model.JsonModelRenderType;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModel;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModelRenderer;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModels;
import net.minecraft.TileEntity;
import net.minecraft.TileEntitySpecialRenderer;
import org.lwjgl.opengl.GL11;

import java.io.IOException;

final class WaterWheelRenderer extends TileEntitySpecialRenderer {
    // Separate meshes preserve the 16-pixel grid at every radius.
    private static final Identifier[] MODELS = {modelId(1), modelId(2), modelId(3)};
    private final boolean[] reported = new boolean[MODELS.length];

    private static Identifier modelId(int radius) {
        return new Identifier(MachinesAreTooEasy.NAMESPACE + ":models/animated/water_wheel_" + radius + ".bbmodel");
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        if (!(tile instanceof WaterWheelTile wheel) || tile.getWorldObj() == null) return;
        int index = wheel.radius() - 1;
        if (index < 0 || index >= MODELS.length) return;
        BlockbenchModel model;
        try {
            model = BlockbenchModels.INSTANCE.load(MODELS[index]);
            reported[index] = false;
        } catch (IOException e) {
            if (!reported[index]) {
                MachinesAreTooEasy.LOGGER.error("Could not load water wheel model {}", MODELS[index], e);
                reported[index] = true;
            }
            return;
        }

        var world = tile.getWorldObj();
        int meta = world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        int light = world.getLightBrightnessForSkyBlocks(tile.xCoord, tile.yCoord + 1, tile.zCoord, 0);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
            GL11.glRotatef(-90F * (meta & 3), 0, 1, 0);
            GL11.glRotatef(wheel.angle(partialTick), 0, 0, 1);
            GL11.glTranslated(-0.5, -0.5, -0.5);
            BlockbenchModelRenderer.render(model, model.bindPose(), BlockbenchModels.INSTANCE.textures(model),
                    JsonModelRenderType.CUTOUT, light, tint -> 0xFFFFFF);
        } finally {
            GL11.glPopMatrix();
        }
    }
}
