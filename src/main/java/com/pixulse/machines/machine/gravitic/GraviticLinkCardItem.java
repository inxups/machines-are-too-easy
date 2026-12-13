package com.pixulse.machines.machine.gravitic;

import huix.glacier.api.extension.item.GlacierItem;
import huix.glacier.api.registry.MinecraftRegistry;
import net.minecraft.EntityPlayer;
import net.minecraft.EnumChatFormatting;
import net.minecraft.ItemStack;
import net.minecraft.Material;
import net.minecraft.NBTTagCompound;
import net.minecraft.Slot;
import net.minecraft.StatCollector;

import java.util.List;
import java.util.UUID;

public final class GraviticLinkCardItem extends GlacierItem {
    private static final String KEY_MOST = "LinkIdMost";
    private static final String KEY_LEAST = "LinkIdLeast";
    private static final String KEY_DIM = "TargetDim";
    private static final String KEY_X = "TargetX";
    private static final String KEY_Y = "TargetY";
    private static final String KEY_Z = "TargetZ";
    private static final String KEY_TIER = "GravityTier";
    private static final String KEY_TICK = "BoundAtTick";

    public GraviticLinkCardItem(MinecraftRegistry registry, int id, Material material, String texture) {
        super(registry, id, material, texture);
        setMaxStackSize(1);
    }

    public static boolean isBound(ItemStack stack) {
        return readLinkId(stack) != null && readTier(stack) >= GraviticTier.TIER_2;
    }

    public static UUID readLinkId(ItemStack stack) {
        if (stack == null || stack.stackTagCompound == null) {
            return null;
        }
        NBTTagCompound tag = stack.stackTagCompound;
        if (!tag.hasKey(KEY_MOST) || !tag.hasKey(KEY_LEAST)) {
            return null;
        }
        long most = tag.getLong(KEY_MOST);
        long least = tag.getLong(KEY_LEAST);
        return (most == 0L && least == 0L) ? null : new UUID(most, least);
    }

    public static int readDimension(ItemStack stack) {
        return stack != null && stack.stackTagCompound != null ? stack.stackTagCompound.getInteger(KEY_DIM) : 0;
    }

    public static int readTier(ItemStack stack) {
        return stack != null && stack.stackTagCompound != null ? (stack.stackTagCompound.getByte(KEY_TIER) & 0xFF) : 0;
    }

    public static int readX(ItemStack stack) {
        return stack != null && stack.stackTagCompound != null ? stack.stackTagCompound.getInteger(KEY_X) : 0;
    }

    public static int readY(ItemStack stack) {
        return stack != null && stack.stackTagCompound != null ? stack.stackTagCompound.getInteger(KEY_Y) : 0;
    }

    public static int readZ(ItemStack stack) {
        return stack != null && stack.stackTagCompound != null ? stack.stackTagCompound.getInteger(KEY_Z) : 0;
    }

    public static void writeBinding(ItemStack stack, GraviticLinkRegistry.TransmitterRecord record, long worldTime) {
        if (stack == null || record == null) {
            return;
        }
        NBTTagCompound tag = stack.stackTagCompound;
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setLong(KEY_MOST, record.linkId().getMostSignificantBits());
        tag.setLong(KEY_LEAST, record.linkId().getLeastSignificantBits());
        tag.setInteger(KEY_DIM, record.dimensionId());
        tag.setInteger(KEY_X, record.x());
        tag.setInteger(KEY_Y, record.y());
        tag.setInteger(KEY_Z, record.z());
        tag.setByte(KEY_TIER, (byte) record.tier());
        tag.setLong(KEY_TICK, worldTime);
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return isBound(stack);
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void addInformation(ItemStack stack, EntityPlayer player, List info, boolean extendedInfo, Slot slot) {
        super.addInformation(stack, player, info, extendedInfo, slot);
        if (!isBound(stack)) {
            info.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("mate.link_card.unbound"));
            return;
        }
        int tier = readTier(stack);
        int dim = readDimension(stack);
        EnumChatFormatting color = tier == GraviticTier.TIER_3 ? EnumChatFormatting.GOLD : EnumChatFormatting.LIGHT_PURPLE;
        info.add(color + StatCollector.translateToLocal(GraviticTier.translationKey(tier)));
        info.add(EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "mate.link_card.target",
                StatCollector.translateToLocal(GraviticTier.dimensionKey(dim)),
                readX(stack), readY(stack), readZ(stack)));
    }
}
