package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import aztech.modern_industrialization.inventory.AbstractConfigurableStack;
import org.jetbrains.annotations.Nullable;

public interface MEHatchSlot {
    @Nullable MEHatchChannel io_getMEHatchChannel();

    void io_setMEHatchChannel(@Nullable MEHatchChannel channel);

    static @Nullable MEHatchChannel channelOf(AbstractConfigurableStack<?, ?> stack) {
        return ((MEHatchSlot) stack).io_getMEHatchChannel();
    }
}
