package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.NoElytraLimit;
import com.astrazenit.noelytralimit.network.PlayerTrailSettingsS2CPayload;
import com.astrazenit.noelytralimit.network.ServerConfigS2CPayload;
import com.astrazenit.noelytralimit.network.SupersonicEventPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

public class NoElytraLimitClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        NoElytraLimit.LOGGER.info("NoElytraLimit: inicializando estela y audio supersónico en el cliente");

        ClientTickEvents.END_CLIENT_TICK.register(ElytraTrailManager::tick);
        ClientTickEvents.END_CLIENT_TICK.register(SupersonicClientManager::tick);
        ClientTickEvents.END_CLIENT_TICK.register(TrailSettingsClient::tick);

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ElytraTrailManager.clear();
            SupersonicClientManager.clear(client);
            TrailSettingsClient.clear();
            ServerConfigClient.reset();
        });

        ClientPlayNetworking.registerGlobalReceiver(SupersonicEventPayload.ID,
                (payload, context) -> SupersonicClientManager.handlePayload(payload));
        ClientPlayNetworking.registerGlobalReceiver(PlayerTrailSettingsS2CPayload.ID,
                (payload, context) -> TrailSettingsClient.handleS2C(payload));
        ClientPlayNetworking.registerGlobalReceiver(ServerConfigS2CPayload.ID,
                (payload, context) -> ServerConfigClient.handleS2C(payload));

        LevelRenderEvents.COLLECT_SUBMITS.register(ElytraTrailRenderer::render);
        LevelRenderEvents.COLLECT_SUBMITS.register(SonicBoomRenderer::render);
    }
}
