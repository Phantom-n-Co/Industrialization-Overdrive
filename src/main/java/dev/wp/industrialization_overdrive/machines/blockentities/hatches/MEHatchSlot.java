package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import org.jetbrains.annotations.Nullable;

public interface MEHatchSlot {
    @Nullable Channel io_getMEHatchChannel();

    void io_setMEHatchChannel(@Nullable Channel channel);

    record Channel(MEHatchBlockEntity hatch, boolean fluid, int index) {
        public long configureForRecipeLock(Object instance, long requiredAmount) {
            return hatch.configureForRecipeLock(fluid, index, instance, requiredAmount);
        }
    }
}
