package dev.wp.industrialization_overdrive.machines.guicomponents.mehatch;

import appeng.api.stacks.GenericStack;
import aztech.modern_industrialization.machines.gui.GuiComponent;
import aztech.modern_industrialization.machines.gui.GuiComponentServer;
import dev.wp.industrialization_overdrive.IO;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchBlockEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class MEHatchGui implements GuiComponentServer<Boolean, MEHatchGui.Data> {
    public static final Type<Boolean, Data> TYPE = new Type<>(IO.id("me_hatch"), ByteBufCodecs.BOOL, Data.STREAM_CODEC);

    private final MEHatchBlockEntity hatch;

    public MEHatchGui(MEHatchBlockEntity hatch) {
        this.hatch = hatch;
    }

    @Override
    public Boolean getParams() {
        return hatch.isInput();
    }

    @Override
    public Data extractData() {
        return hatch.collectGuiData();
    }

    @Override
    public Type<Boolean, Data> getType() {
        return TYPE;
    }

    @Override
    public void setupMenu(GuiComponent.MenuFacade menu) {
        MEHatchConfigSlot.addRows(menu, hatch, !hatch.getInventory().getItemStacks().isEmpty(),
                !hatch.getInventory().getFluidStacks().isEmpty());
    }

    public record Channel(@Nullable GenericStack config, @Nullable GenericStack stock, long target) {
        static final StreamCodec<RegistryFriendlyByteBuf, Channel> STREAM_CODEC = StreamCodec.of(
                (buffer, channel) -> {
                    GenericStack.writeBuffer(channel.config, buffer);
                    GenericStack.writeBuffer(channel.stock, buffer);
                    buffer.writeVarLong(channel.target);
                },
                buffer -> new Channel(GenericStack.readBuffer(buffer), GenericStack.readBuffer(buffer), buffer.readVarLong()));
    }

    public record Data(List<Channel> items, List<Channel> fluids, int transferInterval, boolean smartPull,
            boolean storageMode, int priority, boolean hasCell) {
        private static final StreamCodec<RegistryFriendlyByteBuf, List<Channel>> CHANNELS =
                Channel.STREAM_CODEC.apply(ByteBufCodecs.list());

        static final StreamCodec<RegistryFriendlyByteBuf, Data> STREAM_CODEC = StreamCodec.of(
                (buffer, data) -> {
                    CHANNELS.encode(buffer, data.items);
                    CHANNELS.encode(buffer, data.fluids);
                    buffer.writeVarInt(data.transferInterval);
                    buffer.writeBoolean(data.smartPull);
                    buffer.writeBoolean(data.storageMode);
                    buffer.writeVarInt(data.priority);
                    buffer.writeBoolean(data.hasCell);
                },
                buffer -> new Data(CHANNELS.decode(buffer), CHANNELS.decode(buffer), buffer.readVarInt(),
                        buffer.readBoolean(), buffer.readBoolean(), buffer.readVarInt(), buffer.readBoolean()));

        public List<Channel> channels(boolean fluid) {
            return fluid ? fluids : items;
        }
    }
}
