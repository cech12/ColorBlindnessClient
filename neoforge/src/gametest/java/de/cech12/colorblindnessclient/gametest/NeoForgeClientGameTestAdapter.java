package de.cech12.colorblindnessclient.gametest;

import de.cech12.colorblindnessclient.Constants;
import de.cech12.colorblindnessclient.client.NeoForgeClientEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.Map;

/**
 * Thin NeoForge adapter for the common client game tests. Only part of the gametest source set.
 */
@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class NeoForgeClientGameTestAdapter {

    private NeoForgeClientGameTestAdapter() {}

    @SubscribeEvent
    public static void start(FMLClientSetupEvent event) {
        ClientGameTestRunner.start(Map.of("loader/missing_events_are_ignored", context -> context.run(() -> {
            NeoForgeClientEvents.onRender(null);
            NeoForgeClientEvents.addReloadListener(null);
        })));
    }

}
