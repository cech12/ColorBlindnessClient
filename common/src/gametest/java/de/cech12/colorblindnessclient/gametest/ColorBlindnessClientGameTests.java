package de.cech12.colorblindnessclient.gametest;

import de.cech12.colorblindnessclient.gametest.tests.CommandTests;
import de.cech12.colorblindnessclient.gametest.tests.KeyTests;
import de.cech12.colorblindnessclient.gametest.tests.PlatformTests;
import de.cech12.colorblindnessclient.gametest.tests.ReloadTests;
import de.cech12.colorblindnessclient.gametest.tests.RenderTests;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Central list of all client game tests.
 */
final class ColorBlindnessClientGameTests {

    private ColorBlindnessClientGameTests() {}

    /** Tests without a world. */
    static Map<String, Consumer<ClientTestContext>> titleScreenTests() {
        Map<String, Consumer<ClientTestContext>> tests = new LinkedHashMap<>();
        PlatformTests.register(tests);
        KeyTests.registerTitleScreenTests(tests);
        return tests;
    }

    /** Tests in a world. Every test activates the effect it needs. */
    static Map<String, Consumer<ClientTestContext>> worldTests() {
        Map<String, Consumer<ClientTestContext>> tests = new LinkedHashMap<>();
        RenderTests.register(tests);
        CommandTests.register(tests);
        KeyTests.register(tests);
        ReloadTests.register(tests);
        return tests;
    }

    /** Tests that end the world. */
    static Map<String, Consumer<ClientTestContext>> leavingTests() {
        return Map.of("render/only_changed_in_the_world", RenderTests::onlyChangedInTheWorld);
    }

    /**
     * Tests that fail because of a known bug of the mod, with the reason. They are skipped until the bug is fixed.
     */
    static Map<String, String> disabledTests() {
        return Map.of("command/names_do_not_depend_on_the_language",
                "KI-1: the names of effects and keys are wrong if the system language is Turkish");
    }

}
