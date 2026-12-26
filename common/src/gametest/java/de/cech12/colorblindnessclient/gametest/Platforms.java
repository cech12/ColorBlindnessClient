package de.cech12.colorblindnessclient.gametest;

import de.cech12.colorblindnessclient.platform.Services;

/**
 * Platform names of the loaders (see IPlatformHelper#getPlatformName).
 */
public final class Platforms {

    /** platform name of Fabric */
    public static final String FABRIC = "Fabric";
    /** platform name of Forge */
    public static final String FORGE = "Forge";
    /** platform name of NeoForge */
    public static final String NEOFORGE = "NeoForge";

    private Platforms() {}

    /** @return platform name of the running loader */
    public static String current() {
        return Services.PLATFORM.getPlatformName();
    }

}
