package com.astrazenit.noelytralimit.client;

import com.astrazenit.noelytralimit.ConfigScreenIntegration;
import com.astrazenit.noelytralimit.NoElytraLimit;
import com.astrazenit.noelytralimit.network.PlayerTrailSettingsS2CPayload;
import com.astrazenit.noelytralimit.network.ServerConfigS2CPayload;
import com.astrazenit.noelytralimit.network.SupersonicEventPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = NoElytraLimit.MODID, dist = Dist.CLIENT)
public class NoElytraLimitClient {
    public NoElytraLimitClient(IEventBus modBus) {
        NoElytraLimit.LOGGER.info("NoElytraLimit: inicializando estela y audio supersónico en el cliente");

        ModLoadingContext.get().registerExtensionPoint(
                IConfigScreenFactory.class, ConfigScreenIntegration::new);

        NeoForge.EVENT_BUS.addListener(NoElytraLimitClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(NoElytraLimitClient::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(ElytraTrailRenderer::render);
        NeoForge.EVENT_BUS.addListener(SonicBoomRenderer::render);

        modBus.addListener(NoElytraLimitClient::registerPayloadHandlers);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        ElytraTrailManager.tick(client);
        SupersonicClientManager.tick(client);
        TrailSettingsClient.tick(client);
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ElytraTrailManager.clear();
        SupersonicClientManager.clear(Minecraft.getInstance());
        TrailSettingsClient.clear();
        ServerConfigClient.reset();
    }

    private static void registerPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(SupersonicEventPayload.ID, (payload, context) -> SupersonicClientManager.handlePayload(payload));
        event.register(PlayerTrailSettingsS2CPayload.ID, (payload, context) -> TrailSettingsClient.handleS2C(payload));
        event.register(ServerConfigS2CPayload.ID, (payload, context) -> ServerConfigClient.handleS2C(payload));
    }
}
