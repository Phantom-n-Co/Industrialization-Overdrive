package dev.wp.industrialization_overdrive.machines.guicomponents.mehatch;

import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.AETextField;
import aztech.modern_industrialization.client.machines.gui.MachineScreen;
import dev.wp.industrialization_overdrive.IO;
import dev.wp.industrialization_overdrive.machines.components.MEHatchConfigComponent;
import dev.wp.industrialization_overdrive.network.packet.SetMEHatchSettingPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

final class MEHatchIntervalField extends AETextField {
    static final int X = 128;
    static final int Y = 17;
    static final int WIDTH = 34;
    static final int HEIGHT = 12;

    private static final int VALID_COLOUR = 0xF2F2F2;
    private static final int INVALID_COLOUR = 0xFF1900;

    private final MachineScreen screen;
    private final MEHatchGuiClient hatch;

    private int shown = -1;

    MEHatchIntervalField(MachineScreen screen, MEHatchGuiClient hatch) {
        super(StyleManager.loadStyleDoc("/screens/priority.json"), Minecraft.getInstance().font,
                screen.x() + X, screen.y() + Y, WIDTH, HEIGHT);
        this.screen = screen;
        this.hatch = hatch;
        setBordered(false);
        setMessage(IO.text().meHatchIntervalLabel());
        setMaxLength(Integer.toString(MEHatchConfigComponent.MAX_TRANSFER_INTERVAL).length());
        setFilter(text -> text.chars().allMatch(Character::isDigit));
        setResponder(text -> setTextColor(typed() > 0 ? VALID_COLOUR : INVALID_COLOUR));
        followServer();
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        setEditable(!hatch.storageMode());
        followServer();
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void setFocused(boolean focused) {
        boolean left = isFocused() && !focused;
        super.setFocused(focused);
        if (!left) return;
        if (typed() > 0) {
            send(typed());
        } else {
            shown = -1;
            followServer();
        }
    }

    void adjust(int delta) {
        if (!hatch.storageMode()) send((typed() > 0 ? typed() : hatch.transferInterval()) + delta);
    }

    private int typed() {
        return getValue().isEmpty() ? -1 : Integer.parseInt(getValue());
    }

    private void send(int ticks) {
        int clamped = Math.clamp(ticks, 1, MEHatchConfigComponent.MAX_TRANSFER_INTERVAL);
        shown = hatch.transferInterval();
        setValue(Integer.toString(clamped));
        if (clamped != shown) {
            new SetMEHatchSettingPacket(screen.getMenu().containerId, SetMEHatchSettingPacket.Setting.INTERVAL, clamped)
                    .sendToServer();
        }
    }

    private void followServer() {
        int synced = hatch.transferInterval();
        if (!isFocused() && synced != shown) {
            shown = synced;
            setValue(Integer.toString(synced));
        }
    }
}
