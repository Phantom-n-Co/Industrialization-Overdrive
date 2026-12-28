package dev.wp.industrialization_overdrive.mixin.mehatch;

import aztech.modern_industrialization.inventory.AbstractConfigurableStack;
import aztech.modern_industrialization.util.Simulation;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchChannel;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchSlot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractConfigurableStack.class, remap = false)
public abstract class AbstractConfigurableStackMixin implements MEHatchSlot {
    @Shadow
    protected boolean machineLocked;

    @Shadow
    protected boolean playerLockable;

    @Unique
    private @Nullable MEHatchChannel io_meHatchChannel;

    @Override
    public @Nullable MEHatchChannel io_getMEHatchChannel() {
        return io_meHatchChannel;
    }

    @Override
    public void io_setMEHatchChannel(@Nullable MEHatchChannel channel) {
        io_meHatchChannel = channel;
    }

    @Inject(method = "<init>(Laztech/modern_industrialization/inventory/AbstractConfigurableStack;)V", at = @At("RETURN"))
    private void io_copyChannel(AbstractConfigurableStack<?, ?> other, CallbackInfo ci) {
        io_meHatchChannel = MEHatchSlot.channelOf(other);
    }

    @ModifyReturnValue(method = "isResourceAllowedByLock(Ljava/lang/Object;)Z", at = @At("RETURN"))
    private boolean io_allowedByChannel(boolean original, Object instance) {
        return io_meHatchChannel == null || machineLocked ? original : io_meHatchChannel.allows(instance);
    }

    @ModifyReturnValue(method = "getLockedInstance", at = @At("RETURN"))
    private @Nullable Object io_lockedByChannel(@Nullable Object original) {
        return io_meHatchChannel == null || machineLocked ? original : io_meHatchChannel.lock();
    }

    @ModifyReturnValue(method = "isPlayerLocked", at = @At("RETURN"))
    private boolean io_playerLockedByChannel(boolean original) {
        return io_meHatchChannel == null ? original : io_meHatchChannel.isRestricted();
    }

    @Inject(method = "playerLock", at = @At("HEAD"), cancellable = true)
    private void io_refusePlayerLockWhenNotLockable(Object instance, Simulation simulation,
            CallbackInfoReturnable<Boolean> cir) {
        if (!playerLockable) cir.setReturnValue(false);
    }

    @WrapOperation(method = "playerLockNoOverride",
            at = @At(value = "INVOKE",
                    target = "Laztech/modern_industrialization/inventory/AbstractConfigurableStack;getTotalCapacityFor(Ljava/lang/Object;)J"))
    private static long io_configureChannelForRecipe(AbstractConfigurableStack<?, ?> stack, Object instance,
            Operation<Long> original, @Local(argsOnly = true) long requiredAmount) {
        MEHatchChannel channel = MEHatchSlot.channelOf(stack);
        if (channel == null) return original.call(stack, instance);
        return channel.configureForRecipe(instance, requiredAmount) ? requiredAmount : 0L;
    }
}
