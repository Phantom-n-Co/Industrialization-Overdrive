package dev.wp.industrialization_overdrive.network.packet;

import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchBlockEntity;
import dev.wp.industrialization_overdrive.network.IOCustomPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.swedz.tesseract.neoforge.packet.PacketContext;

public record SetMEHatchAmountPacket(int syncId, int index, boolean fluid, long amount) implements IOCustomPacket {
    public static final StreamCodec<ByteBuf, SetMEHatchAmountPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            SetMEHatchAmountPacket::syncId,
            ByteBufCodecs.VAR_INT,
            SetMEHatchAmountPacket::index,
            ByteBufCodecs.BOOL,
            SetMEHatchAmountPacket::fluid,
            ByteBufCodecs.VAR_LONG,
            SetMEHatchAmountPacket::amount,
            SetMEHatchAmountPacket::new);

    @Override
    public void handle(PacketContext ctx) {
        MEHatchBlockEntity hatch = MEHatchBlockEntity.openedBy(ctx, syncId);
        if (hatch != null) hatch.setInputTarget(fluid, index, amount);
    }
}
