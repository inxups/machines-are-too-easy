package com.pixulse.machines.client.emi;

import com.google.common.collect.Lists;
import com.pixulse.machines.MachinesAreTooEasy;
import com.pixulse.machines.client.FluidSprites;
import com.pixulse.machines.fluid.FluidBuckets;
import com.pixulse.machines.fluid.MATEFluid;
import com.pixulse.machines.register.MATEItems;
import dev.emi.emi.EmiPort;
import dev.emi.emi.api.render.EmiRender;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.serializer.EmiStackSerializer;
import dev.emi.emi.config.EmiConfig;
import dev.emi.emi.runtime.EmiDrawContext;
import net.minecraft.Icon;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.Minecraft;
import net.minecraft.NBTTagCompound;
import net.minecraft.ResourceLocation;
import net.minecraft.Tessellator;
import net.minecraft.TextureMap;
import net.xiaoyu233.fml.FishModLoader;
import org.lwjgl.opengl.GL11;
import shims.java.net.minecraft.client.gui.DrawContext;
import shims.java.net.minecraft.client.gui.tooltip.TooltipComponent;
import shims.java.net.minecraft.text.Text;
import shims.java.net.minecraft.util.Formatting;

import java.util.List;
import java.util.Objects;

public final class FluidEmiStack extends EmiStack {
    private final MATEFluid fluid;

    private FluidEmiStack(MATEFluid fluid, long amount) {
        this.fluid = Objects.requireNonNull(fluid, "fluid");
        this.amount = amount;
    }

    public static EmiStack of(MATEFluid fluid) {
        return of(fluid, FluidBuckets.BUCKET_VOLUME);
    }

    public static EmiStack of(MATEFluid fluid, long amount) {
        if (fluid == null || amount <= 0) {
            return EmiStack.EMPTY;
        }
        return new FluidEmiStack(fluid, amount);
    }

    public MATEFluid fluid() {
        return fluid;
    }

    @Override
    public EmiStack copy() {
        FluidEmiStack copy = new FluidEmiStack(fluid, amount);
        copy.setChance(chance);
        copy.setRemainder(getRemainder().copy());
        copy.comparison = comparison;
        return copy;
    }

    @Override
    public boolean isEmpty() {
        return fluid == null || amount <= 0;
    }

    @Override
    public NBTTagCompound getNbt() {
        return null;
    }

    @Override
    public Object getKey() {
        return fluid;
    }

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(MachinesAreTooEasy.NAMESPACE, fluid.id());
    }

    @Override
    public ItemStack getItemStack() {
        return switch (fluid) {
            case WATER -> new ItemStack(Item.bucketIronWater);
            case LAVA -> new ItemStack(Item.bucketIronLava);
            case MILK -> new ItemStack(Item.bucketIronMilk);
            case OIL -> new ItemStack(MATEItems.ancientMetalOilBucket);
            case REFINED_OIL -> new ItemStack(MATEItems.ancientMetalRefinedOilBucket);
            case LIQUID_RUBBER -> super.getItemStack();
        };
    }

    @Override
    public Text getName() {
        return Text.translatable(fluid.translationKey());
    }

    @Override
    public List<Text> getTooltipText() {
        return List.of(getName(), Text.translatable("mate.emi.fluid_amount", amount));
    }

    @Override
    public List<TooltipComponent> getTooltip() {
        List<TooltipComponent> list = Lists.newArrayList();
        if (!isEmpty()) {
            list.add(TooltipComponent.of(EmiPort.ordered(getName())));
            list.add(TooltipComponent.of(EmiPort.ordered(
                    Text.translatable("mate.emi.fluid_amount", amount).formatted(Formatting.GRAY))));
            if (!FishModLoader.hasMod("better_tips") && (EmiConfig.appendModId || EmiConfig.appendItemModId)) {
                list.add(TooltipComponent.of(EmiPort.ordered(
                        Text.literal(MachinesAreTooEasy.DISPLAY_NAME).formatted(Formatting.BLUE, Formatting.ITALIC))));
            }
            list.addAll(super.getTooltip());
        }
        return list;
    }

    @Override
    public void render(DrawContext draw, int x, int y, float delta, int flags) {
        if ((flags & RENDER_ICON) != 0) {
            renderFluidTiled(draw, fluid, x, y, 16, 16);
        }
        if ((flags & RENDER_REMAINDER) != 0) {
            EmiRender.renderRemainderIcon(this, draw, x, y);
        }
    }

    public static void renderFluidTiled(DrawContext draw, MATEFluid fluid, int x, int y, int width, int height) {
        if (fluid == null || width <= 0 || height <= 0) {
            return;
        }
        Icon icon = FluidSprites.still(fluid);
        if (icon == null) {
            EmiDrawContext ctx = EmiDrawContext.wrap(draw);
            ctx.fill(x, y, width, height, fluid.colorArgb());
            ctx.fill(x, y, Math.min(2, width), height, fluid.highlightArgb());
            if (height >= 4) {
                ctx.fill(x, y, width, 1, fluid.highlightArgb());
            }
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.getTextureManager() == null) {
            return;
        }

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);

        Tessellator tess = Tessellator.instance;
        float minU = icon.getMinU();
        float minV = icon.getMinV();
        for (int dx = 0; dx < width; dx += 16) {
            int tileW = Math.min(16, width - dx);
            float maxU = icon.getInterpolatedU(tileW);
            for (int dy = 0; dy < height; dy += 16) {
                int tileH = Math.min(16, height - dy);
                float maxV = icon.getInterpolatedV(tileH);
                int px = x + dx;
                int py = y + dy;
                tess.startDrawingQuads();
                tess.addVertexWithUV(px, py + tileH, 0.0D, minU, maxV);
                tess.addVertexWithUV(px + tileW, py + tileH, 0.0D, maxU, maxV);
                tess.addVertexWithUV(px + tileW, py, 0.0D, maxU, minV);
                tess.addVertexWithUV(px, py, 0.0D, minU, minV);
                tess.draw();
            }
        }
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static final class Serializer implements EmiStackSerializer<FluidEmiStack> {
        @Override
        public String getType() {
            return "mate_fluid";
        }

        @Override
        public EmiStack create(ResourceLocation id, NBTTagCompound nbt, long amount) {
            MATEFluid fluid = id == null ? null : MATEFluid.byId(id.getResourcePath());
            return FluidEmiStack.of(fluid, amount > 0 ? amount : FluidBuckets.BUCKET_VOLUME);
        }
    }
}
