package com.pixulse.machines.block;

import moddedmite.rustedironcore.api.sound.BlockSoundSet;
import net.minecraft.BlockConstants;
import net.minecraft.BlockContainer;
import net.minecraft.Material;

abstract class MachineBlock extends BlockContainer {
    protected MachineBlock(int id, Material material, BlockConstants constants) {
        super(id, material, constants);
    }

    protected final void setBlockSound(BlockSoundSet sound) {
        setStepSound(sound);
    }
}
