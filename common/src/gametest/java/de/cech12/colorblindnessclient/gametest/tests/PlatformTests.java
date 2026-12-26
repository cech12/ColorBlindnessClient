package de.cech12.colorblindnessclient.gametest.tests;

import de.cech12.colorblindnessclient.Constants;
import de.cech12.colorblindnessclient.gametest.ClientTestContext;
import de.cech12.colorblindnessclient.gametest.Platforms;
import de.cech12.colorblindnessclient.platform.Services;
import de.cech12.colorblindnessclient.platform.services.IPlatformHelper;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Tests of the platform services.
 */
public final class PlatformTests {

    /** Loader classes that identify the running loader, keyed by the expected platform name. */
    private static final Map<String, String> LOADER_CLASSES = Map.of(
            Platforms.FABRIC, "net.fabricmc.loader.api.FabricLoader",
            Platforms.FORGE, "net.minecraftforge.fml.loading.FMLLoader",
            Platforms.NEOFORGE, "net.neoforged.fml.loading.FMLLoader");

    private PlatformTests() {}

    /** Tests without a world. */
    public static void register(Map<String, Consumer<ClientTestContext>> tests) {
        tests.put("platform/name_matches_the_loader", PlatformTests::nameMatchesTheLoader);
        tests.put("platform/detects_loaded_mods", PlatformTests::detectsLoadedMods);
        tests.put("platform/detects_development_environment", PlatformTests::detectsDevelopmentEnvironment);
        tests.put("platform/missing_service_is_reported", PlatformTests::missingServiceIsReported);
    }

    /** The platform name of the mod names the loader that actually runs. */
    private static void nameMatchesTheLoader(ClientTestContext context) {
        List<String> running = LOADER_CLASSES.entrySet().stream()
                .filter(entry -> classExists(entry.getValue())).map(Map.Entry::getKey).toList();
        context.assertEquals(running.size(), 1, "number of detected loaders " + running);
        context.assertEquals(Platforms.current(), running.getFirst(), "platform name");
    }

    /** Loaded mods are found, unknown ones are not. */
    private static void detectsLoadedMods(ClientTestContext context) {
        context.assertTrue(Services.PLATFORM.isModLoaded(Constants.MOD_ID), "the mod itself is not detected as loaded");
        context.assertTrue(!Services.PLATFORM.isModLoaded("colorblindnessclient_unknown_mod"), "an unknown mod is detected as loaded");
    }

    /** The game tests run in a development environment. The production name is checked with a fake platform. */
    private static void detectsDevelopmentEnvironment(ClientTestContext context) {
        context.assertTrue(Services.PLATFORM.isDevelopmentEnvironment(), "the development environment is not detected");
        context.assertEquals(Services.PLATFORM.getEnvironmentName(), "development", "environment name");
        context.assertEquals(new ProductionPlatform().getEnvironmentName(), "production", "environment name in production");
    }

    /** A service without implementation fails with a message that names the service. */
    private static void missingServiceIsReported(ClientTestContext context) {
        String message = null;
        try {
            Services.load(PlatformTests.class);
        } catch (NullPointerException e) {
            message = e.getMessage();
        }
        context.assertTrue(message != null, "loading a service without implementation does not fail");
        context.assertTrue(message.contains(PlatformTests.class.getName()), "message \"" + message + "\" does not name the service");
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name, false, PlatformTests.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** Platform of a released game. */
    private static final class ProductionPlatform implements IPlatformHelper {
        @Override
        public String getPlatformName() {
            return "Production";
        }

        @Override
        public boolean isModLoaded(String modId) {
            return false;
        }

        @Override
        public boolean isDevelopmentEnvironment() {
            return false;
        }
    }

}
