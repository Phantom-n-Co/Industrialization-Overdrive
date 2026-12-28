package dev.wp.industrialization_overdrive.machines.guicomponents.mehatch;

import appeng.api.stacks.GenericStack;
import aztech.modern_industrialization.client.machines.gui.MachineScreen;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchInventories;
import dev.wp.industrialization_overdrive.network.packet.OpenMEHatchEditorPacket;
import dev.wp.industrialization_overdrive.network.packet.SetMEHatchAmountPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class MEHatchScreenInput {
    private MEHatchScreenInput() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class, MEHatchScreenInput::onInit);
        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseScrolled.Pre.class, MEHatchScreenInput::onScroll);
        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonPressed.Pre.class, MEHatchScreenInput::onMouseButton);
        NeoForge.EVENT_BUS.addListener(ScreenEvent.KeyPressed.Pre.class, MEHatchScreenInput::onKey);
    }

    private static @Nullable MEHatchGuiClient hatchOf(Screen screen) {
        return screen instanceof MachineScreen machine ? machine.getMenu().getComponent(MEHatchGuiClient.class) : null;
    }

    private static @Nullable MEHatchIntervalField intervalField(Screen screen) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof MEHatchIntervalField field) return field;
        }
        return null;
    }

    private static @Nullable HoveredTarget hoveredTarget(Screen screen) {
        MEHatchGuiClient hatch = hatchOf(screen);
        if (hatch == null || !hatch.isInput()
                || !(((MachineScreen) screen).getSlotUnderMouse() instanceof MEHatchConfigSlot slot)) {
            return null;
        }
        GenericStack config = hatch.channel(slot.isFluid(), slot.getChannel()).config();
        return config == null ? null : new HoveredTarget(((MachineScreen) screen).getMenu().containerId, slot, config.amount());
    }

    private static void onInit(ScreenEvent.Init.Post event) {
        MEHatchGuiClient hatch = hatchOf(event.getScreen());
        if (hatch != null) event.addListener(new MEHatchIntervalField((MachineScreen) event.getScreen(), hatch));
    }

    private static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (event.getScrollDeltaY() == 0.0D) return;
        boolean increase = event.getScrollDeltaY() > 0.0D;
        MEHatchIntervalField field = intervalField(event.getScreen());
        if (field != null && field.isMouseOver(event.getMouseX(), event.getMouseY())) {
            event.setCanceled(true);
            int step = Screen.hasShiftDown() ? 20 : 1;
            field.adjust(increase ? step : -step);
            return;
        }
        HoveredTarget target = hoveredTarget(event.getScreen());
        if (target != null) {
            event.setCanceled(true);
            target.scroll(increase);
        }
    }

    private static void onMouseButton(ScreenEvent.MouseButtonPressed.Pre event) {
        MEHatchIntervalField field = intervalField(event.getScreen());
        if (field != null && field.isFocused() && !field.isMouseOver(event.getMouseX(), event.getMouseY())) {
            event.getScreen().setFocused(null);
        }
        if (Minecraft.getInstance().options.keyPickItem.matchesMouse(event.getButton())) {
            event.setCanceled(openAmountEditor(event.getScreen()));
        }
    }

    private static void onKey(ScreenEvent.KeyPressed.Pre event) {
        MEHatchIntervalField field = intervalField(event.getScreen());
        if (field != null && field.isFocused() && event.getKeyCode() != GLFW.GLFW_KEY_ESCAPE) {
            event.setCanceled(true);
            if (event.getKeyCode() == GLFW.GLFW_KEY_ENTER || event.getKeyCode() == GLFW.GLFW_KEY_KP_ENTER) {
                event.getScreen().setFocused(null);
            } else {
                field.keyPressed(event.getKeyCode(), event.getScanCode(), event.getModifiers());
            }
        } else if (Minecraft.getInstance().options.keyPickItem.matches(event.getKeyCode(), event.getScanCode())) {
            event.setCanceled(openAmountEditor(event.getScreen()));
        }
    }

    private static boolean openAmountEditor(Screen screen) {
        HoveredTarget target = hoveredTarget(screen);
        if (target == null) return false;
        OpenMEHatchEditorPacket.amount(target.containerId, target.slot.getChannel(), target.slot.isFluid()).sendToServer();
        return true;
    }

    private record HoveredTarget(int containerId, MEHatchConfigSlot slot, long amount) {
        void scroll(boolean increase) {
            long changed = Math.clamp(
                    scrolled(amount, slot.isFluid(), Screen.hasShiftDown(), Screen.hasControlDown(), increase),
                    1L, MEHatchInventories.maxAmount(slot.isFluid()));
            if (changed != amount) {
                new SetMEHatchAmountPacket(containerId, slot.getChannel(), slot.isFluid(), changed).sendToServer();
            }
        }
    }

    private static long scrolled(long amount, boolean fluid, boolean shift, boolean ctrl, boolean increase) {
        if (ctrl && !shift) return increase ? amount * 2L : amount / 2L;
        long step = (fluid ? 1000L : 1L) * (shift ? (ctrl ? 64L : 16L) : 1L);
        return increase
                ? (amount / step + 1L) * step
                : (amount + step - 1L) / step * step - step;
    }
}
