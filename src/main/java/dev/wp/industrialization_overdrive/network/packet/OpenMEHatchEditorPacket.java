package dev.wp.industrialization_overdrive.network.packet;

import appeng.menu.implementations.PriorityMenu;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchBlockEntity;
import dev.wp.industrialization_overdrive.machines.guicomponents.mehatch.MEHatchAmountMenu;
import dev.wp.industrialization_overdrive.network.IOCustomPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.swedz.tesseract.neoforge.packet.PacketContext;

public record OpenMEHatchEditorPacket(int syncId, Editor editor, int index, boolean fluid) implements IOCustomPacket {
    public enum Editor {
        AMOUNT,
        PRIORITY
    }

    public static final StreamCodec<ByteBuf, OpenMEHatchEditorPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            OpenMEHatchEditorPacket::syncId,
            ByteBufCodecs.idMapper(ByIdMap.continuous(Editor::ordinal, Editor.values(), ByIdMap.OutOfBoundsStrategy.ZERO),
                    Editor::ordinal),
            OpenMEHatchEditorPacket::editor,
            ByteBufCodecs.VAR_INT,
            OpenMEHatchEditorPacket::index,
            ByteBufCodecs.BOOL,
            OpenMEHatchEditorPacket::fluid,
            OpenMEHatchEditorPacket::new);

    public static OpenMEHatchEditorPacket amount(int syncId, int index, boolean fluid) {
        return new OpenMEHatchEditorPacket(syncId, Editor.AMOUNT, index, fluid);
    }

    public static OpenMEHatchEditorPacket priority(int syncId) {
        return new OpenMEHatchEditorPacket(syncId, Editor.PRIORITY, 0, false);
    }

    @Override
    public void handle(PacketContext ctx) {
        ctx.assertServerbound();
        if (!(ctx.getPlayer() instanceof ServerPlayer player)) {
            return;
        }

        MEHatchBlockEntity hatch = MEHatchBlockEntity.getActiveHatch(player, syncId);
        if (hatch == null) {
            return;
        }
        switch (editor) {
            case AMOUNT -> MEHatchAmountMenu.open(player, hatch, fluid, index);
            case PRIORITY -> hatch.openEditor(player, PriorityMenu.TYPE);
        }
    }
}
