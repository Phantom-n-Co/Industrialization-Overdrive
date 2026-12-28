package dev.wp.industrialization_overdrive.mixin.mehatch;

import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.item.ItemVariant;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchChannel;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchInventories;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchSlot;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ConfigurableItemStack.class, remap = false)
public abstract class ConfigurableItemStackMixin {
    @ModifyReturnValue(method = "getCapacity", at = @At("RETURN"))
    private long io_channelCapacity(long original) {
        MEHatchChannel channel = MEHatchSlot.channelOf((ConfigurableItemStack) (Object) this);
        return channel == null ? original : channel.shownCapacity();
    }

    @ModifyReturnValue(method = "getRemainingCapacityFor(Laztech/modern_industrialization/thirdparty/fabrictransfer/api/item/ItemVariant;)J",
            at = @At("RETURN"))
    private long io_channelRemainingCapacity(long original, ItemVariant key) {
        ConfigurableItemStack self = (ConfigurableItemStack) (Object) this;
        MEHatchChannel channel = MEHatchSlot.channelOf(self);
        if (channel == null) return original;
        return self.isResourceAllowedByLock(key.getItem()) ? channel.remainingCapacity(self) : 0L;
    }

    @ModifyReturnValue(method = "getTotalCapacityFor(Lnet/minecraft/world/item/Item;)J", at = @At("RETURN"))
    private long io_channelTotalCapacity(long original, Item instance) {
        return MEHatchSlot.channelOf((ConfigurableItemStack) (Object) this) == null ? original : MEHatchInventories.MAX_ITEM_AMOUNT;
    }
}
