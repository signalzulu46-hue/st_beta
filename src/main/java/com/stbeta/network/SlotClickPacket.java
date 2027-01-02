package com.stbeta.network;

import com.stbeta.jetpack.JetpackData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// Istemci -> Sunucu: envanterdeki jetpack yuvasina tiklandi
public class SlotClickPacket {

    private final boolean shift;

    public SlotClickPacket(boolean shift) {
        this.shift = shift;
    }

    public static void encode(SlotClickPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.shift);
    }

    public static SlotClickPacket decode(FriendlyByteBuf buf) {
        return new SlotClickPacket(buf.readBoolean());
    }

    public static void handle(SlotClickPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sender = c.getSender();
            if (sender != null) {
                JetpackData.handleSlotClick(sender, msg.shift);
            }
        });
        c.setPacketHandled(true);
    }
}
