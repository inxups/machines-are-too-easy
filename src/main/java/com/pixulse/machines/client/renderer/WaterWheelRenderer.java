package com.pixulse.machines.client.renderer;

import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.machine.waterwheel.WaterWheelTile;
import huix.glacier.util.Identifier;
import moddedmite.rustedironcore.api.model.JsonModelRenderType;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModel;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModelRenderer;
import moddedmite.rustedironcore.api.model.blockbench.BlockbenchModels;
import net.minecraft.TileEntity;
import net.minecraft.TileEntitySpecialRenderer;
import org.lwjgl.opengl.GL11;

import java.io.IOException;

public final class WaterWheelRenderer extends TileEntitySpecialRenderer {
    // Separate meshes preserve the 16-pixel grid at every radius.
    private static final Identifier[] MODELS = {modelId(1), modelId(2), modelId(3)};
    private static final boolean[] REPORTED = new boolean[MODELS.length];

    private static Identifier modelId(int radius) {
        return new Identifier(MachinesAreTooEasy.NAMESPACE + ":models/animated/water_wheel_" + radius + ".bbmodel");
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTick) {
        if (!(tile instanceof WaterWheelTile wheel) || wheel.radius() == 0 || tile.getWorldObj() == null) return;
        var world = tile.getWorldObj();
        int meta = world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord);
        int light = world.getLightBrightnessForSkyBlocks(tile.xCoord, tile.yCoord + 1, tile.zCoord, 0);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
            GL11.glRotatef(-90F * (meta & 3), 0, 1, 0);
            renderRotor(wheel.radius(), wheel.angle(partialTick), light);
        } finally {
            GL11.glPopMatrix();
        }
    }

    // The preview supplies the same fixed hub that the block renderer draws in-world.
    public static void renderPreview(int radius, float angle) {
        renderRotor(radius, angle, 0xF000F0);
    }

    private static void renderRotor(int radius, float angle, int light) {
        int index = radius - 1;
        if (index < 0 || index >= MODELS.length) return;
        BlockbenchModel model;
        try {
            model = BlockbenchModels.INSTANCE.load(MODELS[index]);
            REPORTED[index] = false;
        } catch (IOException e) {
            if (!REPORTED[index]) {
                MachinesAreTooEasy.LOGGER.error("Could not load water wheel model {}", MODELS[index], e);
                REPORTED[index] = true;
            }
            return;
        }

        GL11.glPushMatrix();
        try {
            GL11.glRotatef(angle, 0, 0, 1);
            GL11.glTranslated(-0.5, -0.5, -0.5);
            BlockbenchModelRenderer.render(model, model.bindPose(), BlockbenchModels.INSTANCE.textures(model),
                    JsonModelRenderType.CUTOUT, light, tint -> 0xFFFFFF);
        } finally {
            GL11.glPopMatrix();
        }
    }
}
