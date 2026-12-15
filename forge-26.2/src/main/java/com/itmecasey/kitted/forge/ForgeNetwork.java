package com.itmecasey.kitted.forge;

import java.util.function.Supplier;

import com.itmecasey.kitted.menu.PopoverState;
import com.itmecasey.kitted.net.PopoverPayload;
import com.itmecasey.kitted.net.SlotsPayload;
import com.itmecasey.kitted.net.VisualTogglePayload;
import com.itmecasey.kitted.slot.SlotRegistry;
import com.itmecasey.kitted.storage.StorageLogic;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The channel. Forge hands a codec a plain buffer, so the messages that carry items or registry data are wrapped in a
 * registry buffer here. Forge swallows an exception thrown in a handler, so every handler logs its own.
 */
public final class ForgeNetwork {
    private static final Logger LOGGER = LoggerFactory.getLogger("Kitted");

    public static final SimpleChannel CHANNEL = ChannelBuilder
            .named(Identifier.fromNamespaceAndPath("kitted", "main")).networkProtocolVersion(1).simpleChannel();

    /**
     * The registries of the server, which encodes what it sends, and of the client, which decodes it. In single player
     * both exist in one process, so each side must use its own: the client's connection is not always there when the
     * server sends.
     */
    public static volatile Supplier<RegistryAccess> serverRegistries = () -> RegistryAccess.EMPTY;
    public static volatile Supplier<RegistryAccess> clientRegistries = () -> RegistryAccess.EMPTY;

    private ForgeNetwork() {
    }

    private static <M> StreamCodec<FriendlyByteBuf, M> wrap(StreamCodec<RegistryFriendlyByteBuf, M> codec) {
        // Only for messages that touch no registry.
        return StreamCodec.of((buffer, message) -> codec.encode(new RegistryFriendlyByteBuf(buffer, RegistryAccess.EMPTY), message),
                buffer -> codec.decode(new RegistryFriendlyByteBuf(buffer, RegistryAccess.EMPTY)));
    }

    public static void register() {
        CHANNEL.messageBuilder(SlotsPayload.class).codec(wrap(SlotsPayload.CODEC))
                .consumerMainThread((message, context) -> guard("slots", () -> SlotRegistry.setClient(message.slots()))).add();
        CHANNEL.messageBuilder(EquipmentMessage.class).codec(EquipmentMessage.codec(() -> serverRegistries.get(), () -> clientRegistries.get()))
                .consumerMainThread((message, context) -> guard("equipment",
                        () -> ClientEquipment.set(message.player(), message.equipment()))).add();
        CHANNEL.messageBuilder(PopoverPayload.class).codec(wrap(PopoverPayload.CODEC))
                .consumerMainThread((message, context) -> guard("popover", () -> {
                    if (context.getSender() != null) PopoverState.set(context.getSender(), message.open());
                })).add();
        CHANNEL.messageBuilder(VisualTogglePayload.class).codec(wrap(VisualTogglePayload.CODEC))
                .consumerMainThread((message, context) -> guard("toggle", () -> {
                    if (context.getSender() != null) StorageLogic.toggle(context.getSender(), message, ForgeSync::send);
                })).add();
    }

    private static void guard(String what, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            LOGGER.error("Kitted could not handle a {} message", what, e);
        }
    }

    public static void toServer(Object message) {
        CHANNEL.send(message, PacketDistributor.SERVER.noArg());
    }

    public static void toPlayer(ServerPlayer player, Object message) {
        if (player.connection != null) CHANNEL.send(message, PacketDistributor.PLAYER.with(player));
    }
}
