package de.cech12.colorblindnessclient.gametest;

import net.fabricmc.api.ClientModInitializer;

import java.util.Map;

/**
 * Thin Fabric adapter for the common client game tests. Only part of the gametest source set (separate test mod).
 */
public final class FabricClientGameTestAdapter implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientGameTestRunner.start(Map.of());
    }

}
