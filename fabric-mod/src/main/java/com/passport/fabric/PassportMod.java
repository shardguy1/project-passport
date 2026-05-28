package com.passport.fabric;

import com.google.gson.Gson;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class PassportMod implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Register outgoing mod list payload
        PayloadTypeRegistry.serverboundPlay().register(ModListPayload.ID, ModListPayload.CODEC);

        // Register incoming custom GUI payload
        OpenGuiPacketReceiver.register();

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            sendModList(client);
        });
    }

    private void sendModList(Minecraft client) {
        Gson gson = new Gson();
        List<ModInfo> mods = new ArrayList<>();

        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            String id = mod.getMetadata().getId();
            String name = mod.getMetadata().getName();
            mods.add(new ModInfo(id, name));
        }

        String json = gson.toJson(mods);

        if (ClientPlayNetworking.canSend(ModListPayload.ID)) {
            ClientPlayNetworking.send(new ModListPayload(json));
            if (client.player != null) {
                client.player.sendSystemMessage(Component.literal("§a[Passport] Passport stamped by server"));
            }
        } else {
            if (client.player != null) {
                client.player.sendSystemMessage(Component.literal("§c[Passport] Server cannot receive your Passport!"));
            }
        }
    }

    public record ModListPayload(String jsonBytes) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<ModListPayload> ID =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("passport", "query"));

        public static final StreamCodec<FriendlyByteBuf, ModListPayload> CODEC = StreamCodec.of(
                (buf, payload) -> {
                    byte[] bytes = payload.jsonBytes().getBytes(StandardCharsets.UTF_8);
                    buf.writeBytes(bytes);
                },
                buf -> {
                    byte[] bytes = new byte[buf.readableBytes()];
                    buf.readBytes(bytes);
                    return new ModListPayload(new String(bytes, StandardCharsets.UTF_8));
                }
        );

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }

    private record ModInfo(String id, String name) {}
}