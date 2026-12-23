package de.cech12.colorblindnessclient.gametest;

import de.cech12.colorblindnessclient.client.ForgeClientEvents;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.Map;

/**
 * Thin Forge adapter for the common client game tests. Only part of the gametest source set, which is loaded as separate
 * test mod (ForgeGradle does not merge it into the main mod).
 */
@Mod(ForgeClientGameTestAdapter.MOD_ID)
public final class ForgeClientGameTestAdapter {

    /** mod id of the test mod */
    public static final String MOD_ID = "colorblindnessclient_gametest";

    /**
     * Constructor of the test mod.
     * @param context mod loading context
     */
    public ForgeClientGameTestAdapter(FMLJavaModLoadingContext context) {
        if (FMLEnvironment.dist.isClient()) {
            ClientGameTestRunner.start(Map.of("loader/missing_events_are_ignored", test -> test.run(() -> {
                ForgeClientEvents.onRender(null);
                ForgeClientEvents.addReloadListener(null);
            })));
        }
    }

}
