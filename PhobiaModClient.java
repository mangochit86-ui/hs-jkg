package com.phobiamod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

@Environment(EnvType.CLIENT)
public class PhobiaModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SyncPayload.ID, (payload, context) -> {
            ClientState.ticksLeft = payload.ticksLeft();
            ClientState.ids = payload.ids();
            ClientState.synced = true;
        });

        // Между пакетами синхронизации (раз в секунду) таймер идёт плавно.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!client.isPaused() && ClientState.ticksLeft > 0) ClientState.ticksLeft--;
        });

        HudRenderCallback.EVENT.register(Hud::render);
        ItemTooltipCallback.EVENT.register(Tooltips::apply);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());
    }
}
