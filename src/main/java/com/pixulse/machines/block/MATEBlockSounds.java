package com.pixulse.machines.block;

import com.pixulse.machines.MachinesAreTooEasy;
import moddedmite.rustedironcore.api.sound.BlockSoundSet;
import moddedmite.rustedironcore.api.sound.SoundEvents;
import net.minecraft.ResourceLocation;

final class MATEBlockSounds {
    static final BlockSoundSet WOOD = create("wood");
    static final BlockSoundSet METAL = create("metal");

    private MATEBlockSounds() {
    }

    private static BlockSoundSet create(String material) {
        String prefix = "block." + material + ".";
        return new BlockSoundSet(1.0F, 1.0F,
                register(prefix + "break"), register(prefix + "step"), register(prefix + "place"),
                register(prefix + "hit"), register(prefix + "fall"));
    }

    private static ResourceLocation register(String name) {
        return SoundEvents.register(new ResourceLocation(MachinesAreTooEasy.NAMESPACE, name, false)).getId();
    }
}
