package dev.wp.industrialization_overdrive.machines.guicomponents.mehatch;

import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AmountFormat;
import appeng.api.stacks.GenericStack;
import appeng.client.gui.Icon;
import appeng.client.gui.me.common.StackSizeRenderer;
import appeng.core.localization.ButtonToolTips;
import aztech.modern_industrialization.client.machines.gui.ClientComponentRenderer;
import aztech.modern_industrialization.client.machines.gui.GuiComponentClient;
import aztech.modern_industrialization.client.machines.gui.MachineScreen;
import aztech.modern_industrialization.inventory.AbstractConfigurableStack;
import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.machines.gui.GuiComponent;
import aztech.modern_industrialization.util.FluidHelper;
import aztech.modern_industrialization.util.TextHelper;
import dev.wp.industrialization_overdrive.IO;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchChannel;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchInventories;
import dev.wp.industrialization_overdrive.network.packet.OpenMEHatchEditorPacket;
import dev.wp.industrialization_overdrive.network.packet.SetMEHatchSettingPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public final class MEHatchGuiClient extends GuiComponentClient<Boolean, MEHatchGui.Data> {
    private static final ResourceLocation ITEM_BACKGROUND = IO.id("textures/gui/container/me_item_hatch.png");
    private static final ResourceLocation FLUID_BACKGROUND = IO.id("textures/gui/container/me_fluid_hatch.png");
    private static final ResourceLocation MIXED_BACKGROUND = IO.id("textures/gui/container/me_mixed_hatch.png");

    private static final int LABEL_COLOUR = 0x404040;
    private static final int DISABLED_COLOUR = 0x878FA5;
    private static final int WARNING_COLOUR = 0xCE2401;
    private static final int CONFIGURED_COLOUR = 0xFFC44E26;
    private static final int RESERVED_COLOUR = 0xFFA0731F;

    private static final int TOGGLE_X = 8;
    private static final int TOGGLE_BOX = 10;
    private static final int TOGGLE_LABEL_X = TOGGLE_BOX + 3;

    private static final int PRIORITY_X = 152;
    private static final int PRIORITY_Y = -5;
    private static final int PRIORITY_SIZE = 20;

    private static final int COG_OFFSET = 18;

    public MEHatchGuiClient(Boolean params, MEHatchGui.Data data) {
        super(params, data);
    }

    boolean isInput() {
        return params;
    }

    int transferInterval() {
        return data.transferInterval();
    }

    boolean storageMode() {
        return data.storageMode();
    }

    MEHatchGui.Channel channel(boolean fluid, int index) {
        return data.channels(fluid).get(index);
    }

    private boolean isMixed() {
        return !data.items().isEmpty() && !data.fluids().isEmpty();
    }

    @Override
    public void setupMenu(GuiComponent.MenuFacade menu) {
        MEHatchConfigSlot.addRows(menu, null, !data.items().isEmpty(), !data.fluids().isEmpty());
    }

    @Override
    public ClientComponentRenderer createRenderer(MachineScreen screen) {
        return new Renderer(screen);
    }

    public static boolean isChannelSlot(Slot slot) {
        return slot instanceof MEHatchConfigSlot || stackOf(slot) != null;
    }

    private static @Nullable AbstractConfigurableStack<?, ?> stackOf(Slot slot) {
        if (slot instanceof ConfigurableItemStack.ConfigurableItemSlot item) return item.getConfStack();
        return slot instanceof ConfigurableFluidStack.ConfigurableFluidSlot fluid ? fluid.getConfStack() : null;
    }

    private static @Nullable AEKey reservedKey(AbstractConfigurableStack<?, ?> stack) {
        return stack.isMachineLocked() ? MEHatchChannel.keyOf(stack.getLockedInstance()) : null;
    }

    public void renderSlot(GuiGraphics graphics, Slot slot) {
        if (slot instanceof MEHatchConfigSlot configSlot) {
            GenericStack config = channel(configSlot.isFluid(), configSlot.getChannel()).config();
            if (config != null) renderStack(graphics, slot, config.what(), config.amount());
            return;
        }

        AbstractConfigurableStack<?, ?> stack = stackOf(slot);
        MEHatchGui.Channel channel = channel(stack instanceof ConfigurableFluidStack, MEHatchInventories.channelAt(slot.x));
        AEKey reserved = reservedKey(stack);
        if (channel.config() != null || reserved != null) {
            graphics.renderOutline(slot.x - 1, slot.y - 1, 18, 18, channel.config() != null ? CONFIGURED_COLOUR : RESERVED_COLOUR);
        }
        if (channel.stock() != null) {
            renderStack(graphics, slot, channel.stock().what(), channel.stock().amount());
        } else if (reserved != null) {
            renderStack(graphics, slot, reserved, 0L);
        } else if (channel.config() != null) {
            renderStack(graphics, slot, channel.config().what(), 0L);
        }
    }

    private static void renderStack(GuiGraphics graphics, Slot slot, AEKey what, long amount) {
        Minecraft minecraft = Minecraft.getInstance();
        AEKeyRendering.drawInGui(minecraft, graphics, slot.x, slot.y, what);
        StackSizeRenderer.renderSizeLabel(graphics, minecraft.font, slot.x, slot.y,
                amount == 0L ? "0" : what.formatAmount(amount, AmountFormat.SLOT), false);
    }

    public static void renderSlotHighlight(GuiGraphics graphics, Slot slot) {
        int x = slot.x;
        int y = slot.y;
        graphics.hLine(x, x + 16, y - 1, 0xFFDAFFFF);
        graphics.hLine(x - 1, x + 16, y + 16, 0xFFDAFFFF);
        graphics.vLine(x - 1, y - 2, y + 16, 0xFFDAFFFF);
        graphics.vLine(x + 16, y - 2, y + 16, 0xFFDAFFFF);
        graphics.fillGradient(RenderType.guiOverlay(), x, y, x + 16, y + 16, 0x669CD3FF, 0x669CD3FF, 0);
    }

    private static Component formatCount(boolean fluid, long amount) {
        return fluid ? formatAmount(true, amount) : IO.text().meHatchItemCount(formatAmount(false, amount));
    }

    private static Component formatAmount(boolean fluid, long amount) {
        if (fluid) return FluidHelper.getFluidAmount(amount);
        if (amount < 100_000L || Screen.hasShiftDown()) return Component.literal(String.format("%,d", amount));
        TextHelper.Amount abbreviated = TextHelper.getAmount(amount);
        return Component.literal(abbreviated.digit() + " " + abbreviated.unit());
    }

    private static Component formatAmount(boolean fluid, long amount, long max) {
        if (fluid) return FluidHelper.getFluidAmount(amount, max);
        if (max < 100_000L || Screen.hasShiftDown()) return Component.literal(String.format("%,d / %,d", amount, max));
        TextHelper.MaxedAmount abbreviated = TextHelper.getMaxedAmount(amount, max);
        return Component.literal(abbreviated.digit() + " / " + abbreviated.maxDigit() + " " + abbreviated.unit());
    }

    private static Component state(boolean enabled) {
        return enabled ? IO.text().enabled() : IO.text().disabled();
    }

    private List<Component> toggleTooltip() {
        if (params) {
            return List.of(IO.text().meHatchSmartPullState(state(data.smartPull())),
                    IO.text().meHatchSmartPullDescription(), IO.text().meHatchSmartPullMinimum());
        }
        List<Component> lines = new ArrayList<>(List.of(IO.text().meHatchStorageModeState(state(data.storageMode())),
                IO.text().meHatchStorageModeDescription()));
        if (!data.hasCell()) lines.add(IO.text().meHatchStorageModeNeedsCell());
        return lines;
    }

    private List<Component> priorityTooltip() {
        Component priority = IO.text().meHatchPriority(data.priority());
        return params
                ? List.of(priority, IO.text().meHatchPriorityInputDescription())
                : List.of(priority, IO.text().meHatchPriorityDescription(), IO.text().meHatchPriorityStorageOnly());
    }

    private List<Component> intervalTooltip() {
        Component description = params ? IO.text().meHatchIntervalDescription() : IO.text().meHatchIntervalOutputDescription();
        return data.storageMode()
                ? List.of(description, IO.text().meHatchIntervalStorageMode())
                : List.of(description, IO.text().meHatchIntervalControls());
    }

    private List<Component> configTooltip(boolean fluid, int index) {
        GenericStack config = channel(fluid, index).config();
        if (config == null) {
            return List.of(fluid ? IO.text().meHatchNoFluidSet() : IO.text().meHatchNoItemSet(), IO.text().meHatchSetHint());
        }
        List<Component> lines = new ArrayList<>();
        lines.add(config.what().getDisplayName());
        lines.add(params
                ? IO.text().meHatchKeepsStocked(formatAmount(fluid, config.amount()))
                : IO.text().meHatchOutputOnlyThis());
        if (!Screen.hasShiftDown()) {
            lines.add(IO.text().meHatchHoldShiftForControls());
            return lines;
        }
        if (params) {
            lines.add(IO.text().meHatchControlScroll());
            lines.add(IO.text().meHatchControlScrollModifiers());
            lines.add(IO.text().meHatchControlEnterAmount("pickItem"));
        }
        lines.add(IO.text().meHatchControlReplace());
        lines.add(IO.text().meHatchControlClear());
        return lines;
    }

    private List<Component> stockTooltip(boolean fluid, int index, AbstractConfigurableStack<?, ?> stack) {
        MEHatchGui.Channel channel = channel(fluid, index);
        GenericStack stock = channel.stock();
        GenericStack config = channel.config();
        AEKey reserved = reservedKey(stack);
        AEKey named = stock != null ? stock.what() : reserved != null ? reserved : config != null ? config.what() : null;
        Component name = named == null ? IO.text().meHatchStockEmpty() : named.getDisplayName();
        long amount = stock == null ? 0L : stock.amount();

        List<Component> lines = new ArrayList<>();
        if (params) {
            lines.add(name);
            if (config != null) lines.add(formatAmount(fluid, amount, channel.target()));
            else if (stock != null) lines.add(formatAmount(fluid, amount));
            lines.add(config == null ? IO.text().meHatchUnconfigured() : IO.text().meHatchStockedFromNetwork());
            if (config != null && channel.target() > config.amount()) {
                lines.add(IO.text().meHatchSmartPullRaised(formatAmount(fluid, config.amount())));
            }
        } else {
            lines.add(stock == null ? name : IO.text().meHatchNameWithAmount(name, formatCount(fluid, amount)));
            boolean open = Stream.concat(data.items().stream(), data.fluids().stream()).allMatch(other -> other.config() == null);
            if (data.storageMode() && !data.hasCell()) lines.add(IO.text().meHatchStorageModeNeedsCell());
            else if (config != null) lines.add(IO.text().meHatchSentToNetwork());
            else lines.add(open ? IO.text().meHatchOutputOpen() : IO.text().meHatchUnconfigured());
        }
        if (reserved != null) lines.add(IO.text().meHatchReservedForRecipe());
        return lines;
    }

    private final class Renderer implements ClientComponentRenderer {
        private final MachineScreen screen;

        private Renderer(MachineScreen screen) {
            this.screen = screen;
        }

        @Override
        public void addButtons(ButtonContainer container) {
            addToggle(container);
            container.addButton(PRIORITY_X, PRIORITY_Y, PRIORITY_SIZE, PRIORITY_SIZE,
                    syncId -> OpenMEHatchEditorPacket.priority(syncId).sendToServer(),
                    MEHatchGuiClient.this::priorityTooltip,
                    (screen, button, graphics, mouseX, mouseY, partialTick) -> {
                        (button.isHoveredOrFocused() ? Icon.TAB_BUTTON_BACKGROUND_FOCUS : Icon.TAB_BUTTON_BACKGROUND)
                                .getBlitter().dest(button.getX(), button.getY()).blit(graphics);
                        Icon.PRIORITY.getBlitter().dest(button.getX() + 2, button.getY() + 1).blit(graphics);
                    },
                    () -> true);
            if (params) {
                addAmountButtons(container, false);
                addAmountButtons(container, true);
            }
        }

        private void addToggle(ButtonContainer container) {
            Font font = Minecraft.getInstance().font;
            Component label = params ? IO.text().meHatchSmartPullLabel() : IO.text().meHatchStorageModeLabel();
            SetMEHatchSettingPacket.Setting setting = params
                    ? SetMEHatchSettingPacket.Setting.SMART_PULL
                    : SetMEHatchSettingPacket.Setting.STORAGE_MODE;
            container.addButton(TOGGLE_X, MEHatchIntervalField.Y + (MEHatchIntervalField.HEIGHT - TOGGLE_BOX) / 2,
                    TOGGLE_LABEL_X + font.width(label), TOGGLE_BOX,
                    syncId -> SetMEHatchSettingPacket.of(syncId, setting, !isToggled()).sendToServer(),
                    MEHatchGuiClient.this::toggleTooltip,
                    (screen, button, graphics, mouseX, mouseY, partialTick) -> {
                        int x = button.getX();
                        int y = button.getY();
                        graphics.fill(x, y, x + TOGGLE_BOX, y + TOGGLE_BOX, button.isHoveredOrFocused() ? 0xFFFFFFFF : 0xFFA0A0A0);
                        graphics.fill(x + 1, y + 1, x + TOGGLE_BOX - 1, y + TOGGLE_BOX - 1, 0xFF000000);
                        if (isToggled()) graphics.fill(x + 3, y + 3, x + TOGGLE_BOX - 3, y + TOGGLE_BOX - 3, 0xFF55FF55);
                        graphics.drawString(font, label, x + TOGGLE_LABEL_X, y + (TOGGLE_BOX - font.lineHeight) / 2 + 1,
                                data.storageMode() && !data.hasCell() ? WARNING_COLOUR : LABEL_COLOUR, false);
                    },
                    () -> true);
        }

        private boolean isToggled() {
            return params ? data.smartPull() : data.storageMode();
        }

        private void addAmountButtons(ButtonContainer container, boolean fluid) {
            for (int index = 0; index < data.channels(fluid).size(); index++) {
                int channel = index;
                container.addButton(MEHatchInventories.channelX(index),
                        MEHatchInventories.configY(fluid, isMixed()) - COG_OFFSET, 16, 16,
                        syncId -> OpenMEHatchEditorPacket.amount(syncId, channel, fluid).sendToServer(),
                        () -> List.of(ButtonToolTips.InterfaceSetStockAmount.text()),
                        (screen, button, graphics, mouseX, mouseY, partialTick) ->
                                (button.isHoveredOrFocused() ? Icon.COG : Icon.COG_DISABLED).getBlitter()
                                        .dest(button.getX(), button.getY()).blit(graphics),
                        () -> channel(fluid, channel).config() != null);
            }
        }

        @Override
        public void renderBackground(GuiGraphics graphics, int leftPos, int topPos) {
            ResourceLocation background = isMixed() ? MIXED_BACKGROUND : data.items().isEmpty() ? FLUID_BACKGROUND : ITEM_BACKGROUND;
            graphics.blit(background, leftPos, topPos, 0, 0, screen.getGuiParams().backgroundWidth,
                    screen.getGuiParams().backgroundHeight);

            Font font = Minecraft.getInstance().font;
            Component label = IO.text().meHatchIntervalLabel();
            int x = leftPos + MEHatchIntervalField.X;
            int y = topPos + MEHatchIntervalField.Y + (MEHatchIntervalField.HEIGHT - font.lineHeight) / 2 + 1;
            int colour = data.storageMode() ? DISABLED_COLOUR : LABEL_COLOUR;
            graphics.drawString(font, label, x - 3 - font.width(label), y, colour, false);
            graphics.drawString(font, IO.text().meHatchIntervalUnit(), x + MEHatchIntervalField.WIDTH + 3, y, colour, false);
        }

        @Override
        public boolean renderTooltip(MachineScreen screen, Font font, GuiGraphics graphics,
                int leftPos, int topPos, int cursorX, int cursorY) {
            List<Component> lines = tooltipAt(cursorX - leftPos, cursorY - topPos);
            if (lines == null) return false;
            graphics.renderTooltip(font, lines, Optional.empty(), cursorX, cursorY);
            return true;
        }

        private @Nullable List<Component> tooltipAt(int x, int y) {
            if (x >= MEHatchIntervalField.X && x < MEHatchIntervalField.X + MEHatchIntervalField.WIDTH
                    && y >= MEHatchIntervalField.Y && y < MEHatchIntervalField.Y + MEHatchIntervalField.HEIGHT) {
                return intervalTooltip();
            }
            Slot slot = screen.getSlotUnderMouse();
            if (slot instanceof MEHatchConfigSlot config) return configTooltip(config.isFluid(), config.getChannel());
            AbstractConfigurableStack<?, ?> stack = slot == null ? null : stackOf(slot);
            return stack == null ? null
                    : stockTooltip(stack instanceof ConfigurableFluidStack, MEHatchInventories.channelAt(slot.x), stack);
        }
    }
}
