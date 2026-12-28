package dev.wp.industrialization_overdrive.mixin.mehatch;

import aztech.modern_industrialization.client.machines.gui.MachineMenuClient;
import aztech.modern_industrialization.client.machines.gui.MachineScreen;
import aztech.modern_industrialization.client.screen.MIHandledScreen;
import aztech.modern_industrialization.inventory.BackgroundRenderedSlot;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.wp.industrialization_overdrive.machines.guicomponents.mehatch.MEHatchGuiClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MachineScreen.class)
public abstract class MachineScreenMixin extends MIHandledScreen<MachineMenuClient> {
    private MachineScreenMixin(MachineMenuClient menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderSlotHighlight(GuiGraphics graphics, Slot slot, int mouseX, int mouseY, float partialTick) {
        if (getMenu().getComponent(MEHatchGuiClient.class) != null) MEHatchGuiClient.renderSlotHighlight(graphics, slot);
        else super.renderSlotHighlight(graphics, slot, mouseX, mouseY, partialTick);
    }

    @Inject(method = "renderSlot", at = @At("HEAD"), cancellable = true, remap = false)
    private void io_renderChannelSlot(GuiGraphics graphics, Slot slot, CallbackInfo ci) {
        MEHatchGuiClient hatch = getMenu().getComponent(MEHatchGuiClient.class);
        if (hatch != null && MEHatchGuiClient.isChannelSlot(slot)) {
            ci.cancel();
            hatch.renderSlot(graphics, slot);
        }
    }

    @WrapOperation(method = "renderConfigurableSlotBackgrounds", remap = false,
            at = @At(value = "INVOKE",
                    target = "Laztech/modern_industrialization/inventory/BackgroundRenderedSlot;getBackgroundAtlasLocation()Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation io_hideChannelSlotBackground(BackgroundRenderedSlot slot, Operation<ResourceLocation> original) {
        return getMenu().getComponent(MEHatchGuiClient.class) != null && MEHatchGuiClient.isChannelSlot((Slot) slot)
                ? null
                : original.call(slot);
    }
}
