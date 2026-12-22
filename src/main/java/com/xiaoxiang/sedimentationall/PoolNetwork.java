package com.xiaoxiang.sedimentationall;

import com.xiaoxiang.cultivation.cultivation.CultivationCapability;
import com.xiaoxiang.sedimentationall.SedimentationPlan.PoolView;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PoolNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("xiaoxiang_sedimentation_all", "pool"), () -> VERSION,
            VERSION::equals, VERSION::equals);
    private static PoolView clientView;

    public enum Action { STATUS, ON, OFF, BUY }

    private record Request(Action action) {
    }

    private PoolNetwork() {
    }

    static void register() {
        CHANNEL.messageBuilder(Request.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((request, buffer) -> buffer.writeByte(request.action().ordinal()))
                .decoder(PoolNetwork::readRequest)
                .consumerMainThread((request, context) -> {
                    var player = context.get().getSender();
                    if (player == null) {
                        return;
                    }
                    CultivationCapability.get(player).ifPresent(data -> {
                        switch (request.action()) {
                            case ON -> SedimentationPlan.setPoolActive(player, data, true);
                            case OFF -> SedimentationPlan.setPoolActive(player, data, false);
                            case BUY -> SedimentationPlan.buy(player);
                            case STATUS -> { }
                        }
                        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), SedimentationPlan.view(data));
                    });
                }).add();
        CHANNEL.messageBuilder(PoolView.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PoolNetwork::writeView)
                .decoder(PoolNetwork::readView)
                .consumerMainThread((view, context) -> clientView = view).add();
    }

    public static void request(Action action) {
        CHANNEL.sendToServer(new Request(action));
    }

    public static PoolView clientView() {
        return clientView;
    }

    public static void clearClientView() {
        clientView = null;
    }

    private static Request readRequest(FriendlyByteBuf buffer) {
        int id = buffer.readUnsignedByte();
        Action[] actions = Action.values();
        return new Request(id < actions.length ? actions[id] : Action.STATUS);
    }

    private static void writeView(PoolView view, FriendlyByteBuf buffer) {
        buffer.writeBoolean(view.active());
        buffer.m_130070_(view.stage());
        buffer.writeLong(view.balance());
        buffer.writeLong(view.limit());
        buffer.writeLong(view.stageCount());
        buffer.writeInt(view.totalCount());
        buffer.writeInt(view.stageLimit());
        buffer.writeInt(view.stageRemaining());
        buffer.writeLong(view.nextCost());
        buffer.writeLong(view.totalNeed());
        buffer.writeLong(view.shortfall());
        buffer.writeInt(view.exchangeCount());
        buffer.writeLong(view.exchangeCost());
        buffer.writeBoolean(view.completed());
        buffer.writeBoolean(view.available());
    }

    private static PoolView readView(FriendlyByteBuf buffer) {
        return new PoolView(buffer.readBoolean(), buffer.m_130277_(), buffer.readLong(), buffer.readLong(),
                buffer.readLong(), buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readLong(),
                buffer.readLong(), buffer.readLong(), buffer.readInt(), buffer.readLong(),
                buffer.readBoolean(), buffer.readBoolean());
    }
}
