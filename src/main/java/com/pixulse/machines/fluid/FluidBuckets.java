package com.pixulse.machines.fluid;

import net.minecraft.ItemBucket;
import net.minecraft.ItemBucketMilk;
import net.minecraft.ItemStack;
import net.minecraft.ItemVessel;

/**
 * Helpers for converting between MITE multi-metal buckets and {@link MATEFluid}.
 */
public final class FluidBuckets {
    public static final int BUCKET_VOLUME = 1000;

    private FluidBuckets() {
    }

    public static boolean isBucket(ItemStack stack) {
        return stack != null && stack.stackSize > 0
                && (stack.getItem() instanceof ItemBucket || stack.getItem() instanceof ItemBucketMilk);
    }

    public static MATEFluid getFluid(ItemStack stack) {
        if (!isBucket(stack) || !(stack.getItem() instanceof ItemVessel vessel) || vessel.isEmpty()) {
            return null;
        }
        return MATEFluid.byMaterial(vessel.getContents());
    }

    public static boolean isEmptyBucket(ItemStack stack) {
        return isBucket(stack) && stack.getItem() instanceof ItemVessel vessel && vessel.isEmpty();
    }

    public static boolean isSupportedBucket(ItemStack stack) {
        return isEmptyBucket(stack) || getFluid(stack) != null;
    }

    public static ItemStack drainBucket(ItemStack stack) {
        if (getFluid(stack) == null || !(stack.getItem() instanceof ItemVessel vessel)) {
            return null;
        }
        ItemVessel empty = vessel.getEmptyVessel();
        return empty != null ? new ItemStack(empty, 1) : null;
    }

    public static ItemStack fillBucket(ItemStack emptyBucket, MATEFluid fluid) {
        if (fluid == null || fluid.material() == null || !isEmptyBucket(emptyBucket) || !(emptyBucket.getItem() instanceof ItemVessel vessel)) {
            return null;
        }
        ItemVessel filled = vessel.getPeerForContents(fluid.material());
        return filled != null ? new ItemStack(filled, 1) : null;
    }
}
