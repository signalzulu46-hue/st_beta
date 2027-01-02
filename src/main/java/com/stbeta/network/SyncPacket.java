package com.stbeta.network;

import com.stbeta.jetpack.JetpackData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// Sunucu -> Istemci: bir oyuncunun giydigi jetpack'in guncel hali
public class SyncPacket {

    private final int entityId;
    private final ItemStack stack;

    public SyncPacket(int entityId, ItemStack stack) {
        this.entityId = entityId;
        this.stack = stack;
    }

    public static void encode(SyncPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeItem(msg.stack);
    }

    public static SyncPacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        ItemStack stack = buf.readItem();
        return new SyncPacket(id, stack);
    }

    public static void handle(SyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            if (msg.stack.isEmpty()) {
                JetpackData.CLIENT.remove(msg.entityId);
            } else {
                JetpackData.CLIENT.put(msg.entityId, msg.stack);
            }
        });
        c.setPacketHandled(true);
    }
}
