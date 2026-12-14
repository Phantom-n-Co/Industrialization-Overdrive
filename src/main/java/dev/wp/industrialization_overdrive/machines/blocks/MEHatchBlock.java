package dev.wp.industrialization_overdrive.machines.blocks;

import aztech.modern_industrialization.machines.MachineBlock;
import aztech.modern_industrialization.machines.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.BiFunction;

public final class MEHatchBlock extends MachineBlock {
    public MEHatchBlock(BiFunction<BlockPos, BlockState, MachineBlockEntity> blockEntityConstructor,
            Properties properties) {
        super(blockEntityConstructor, properties);
    }
}
