package com.passport.fabric;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class OpenGuiPacketReceiver {
    public static final Identifier OPEN_GUI_CHANNEL = Identifier.fromNamespaceAndPath("hackingnotcheating", "open_gui");
    private static final Gson gson = new Gson();

    public static void register() {
        // Register the payload type on the clientbound play channel
        PayloadTypeRegistry.clientboundPlay().register(OpenGuiPayload.ID, OpenGuiPayload.CODEC);

        // When a packet arrives, open the custom screen
        ClientPlayNetworking.registerGlobalReceiver(OpenGuiPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                List<ModListScreen.ModEntry> mods = payload.mods();
                String target = payload.targetName();
                context.client().setScreen(new ModListScreen(target, mods));
            });
        });
    }

    // Payload definition
    public record OpenGuiPayload(String targetName, List<ModListScreen.ModEntry> mods) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<OpenGuiPayload> ID =
                new CustomPacketPayload.Type<>(OPEN_GUI_CHANNEL);

        public static final StreamCodec<FriendlyByteBuf, OpenGuiPayload> CODEC = StreamCodec.of(
                (buf, payload) -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("target", payload.targetName());
                    List<Map<String, Object>> modList = new ArrayList<>();
                    for (ModListScreen.ModEntry mod : payload.mods()) {
                        Map<String, Object> m = new HashMap<>();
                        m.put("id", mod.id());
                        m.put("name", mod.name());
                        m.put("blacklisted", mod.blacklisted());
                        modList.add(m);
                    }
                    map.put("mods", modList);
                    String json = gson.toJson(map);
                    byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
                    buf.writeBytes(bytes);
                },
                buf -> {
                    byte[] bytes = new byte[buf.readableBytes()];
                    buf.readBytes(bytes);
                    String json = new String(bytes, StandardCharsets.UTF_8);
                    Map<String, Object> map = gson.fromJson(json, new TypeToken<Map<String, Object>>(){}.getType());
                    String target = (String) map.get("target");
                    List<Map<String, Object>> modListMap = (List<Map<String, Object>>) map.get("mods");
                    List<ModListScreen.ModEntry> mods = new ArrayList<>();
                    for (Map<String, Object> m : modListMap) {
                        mods.add(new ModListScreen.ModEntry(
                                (String) m.get("id"),
                                (String) m.get("name"),
                                (Boolean) m.get("blacklisted")
                        ));
                    }
                    return new OpenGuiPayload(target, mods);
                }
        );

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }
}