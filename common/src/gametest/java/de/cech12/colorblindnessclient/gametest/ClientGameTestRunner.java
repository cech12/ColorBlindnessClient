package de.cech12.colorblindnessclient.gametest;

import de.cech12.colorblindnessclient.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.sounds.SoundSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Runs the client game tests in a real game client and closes the game afterward. Vanilla has no client game tests and
 * only Fabric offers an API for them, so this small runner is used to run the same tests on every loader.
 * <p>
 * The tests only run if the system property {@value #REPORT_PROPERTY} is set (Gradle task runClientGameTest). The exit
 * code is 0 if all tests passed.
 */
public final class ClientGameTestRunner {

    /** System property with the path of the JUnit report. */
    public static final String REPORT_PROPERTY = "colorblindnessclient.clientgametest.report";
    /** System property that also runs the disabled tests, to reproduce their bugs. */
    public static final String RUN_DISABLED_PROPERTY = "colorblindnessclient.clientgametest.runDisabled";

    /** skipped tests with the reason */
    private static final Map<String, String> skipped = new LinkedHashMap<>();

    private ClientGameTestRunner() {}

    /**
     * Starts the tests in the background if they are requested. Called once by every loader while the client starts.
     *
     * @param loaderTests tests that only exist on this loader, keyed by name
     */
    public static void start(Map<String, Consumer<ClientTestContext>> loaderTests) {
        String report = System.getProperty(REPORT_PROPERTY);
        if (report == null) {
            return;
        }
        Thread runner = new Thread(() -> System.exit(runAll(loaderTests, Path.of(report)) ? 0 : 1), "client game tests");
        runner.setDaemon(true);
        runner.start();
    }

    private static boolean runAll(Map<String, Consumer<ClientTestContext>> loaderTests, Path report) {
        Map<String, Throwable> failures = new LinkedHashMap<>();
        Map<String, Double> seconds = new LinkedHashMap<>();
        try {
            Files.deleteIfExists(report);
            ClientTestContext context = prepareGame();
            // the order is important: tests without world, tests in the world, tests after leaving the world
            runTests(context, ColorBlindnessClientGameTests.titleScreenTests(), failures, seconds);
            context.joinWorld();
            runTests(context, ColorBlindnessClientGameTests.worldTests(), failures, seconds);
            runTests(context, loaderTests, failures, seconds);
            runTests(context, ColorBlindnessClientGameTests.leavingTests(), failures, seconds);
        } catch (Exception | AssertionError e) {
            Constants.LOG.error("The client game tests were aborted", e);
            failures.put("setup", e);
            seconds.put("setup", 0D);
        }
        Constants.LOG.info("{} client game tests finished, {} skipped: {}, {} failed: {}",
                seconds.size(), skipped.size(), skipped.keySet(), failures.size(), failures.keySet());
        try {
            writeReport(report, seconds, failures);
        } catch (IOException e) {
            Constants.LOG.error("Cannot write the report {}", report, e);
            return false;
        }
        return failures.isEmpty();
    }

    private static ClientTestContext prepareGame() {
        while (Minecraft.getInstance() == null) {
            ClientTestContext.sleep(100);
        }
        ClientTestContext context = new ClientTestContext(Minecraft.getInstance());
        context.waitFor("game is loaded", () -> context.minecraft.isGameLoadFinished()
                && context.minecraft.gui.overlay() == null && context.minecraft.gui.screen() != null);
        context.run(() -> {
            // the tests must also run in a window without focus
            context.minecraft.options.pauseOnLostFocus = false;
            context.minecraft.options.onboardAccessibility = false;
            context.minecraft.options.narrator().set(NarratorStatus.OFF);
            context.minecraft.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0D);
        });
        return context;
    }

    private static void runTests(ClientTestContext context, Map<String, Consumer<ClientTestContext>> tests,
                                 Map<String, Throwable> failures, Map<String, Double> seconds) {
        tests.forEach((name, test) -> {
            String disabledReason = ColorBlindnessClientGameTests.disabledTests().get(name);
            if (disabledReason != null && !Boolean.getBoolean(RUN_DISABLED_PROPERTY)) {
                Constants.LOG.warn("Client game test skipped: {} ({})", name, disabledReason);
                seconds.put(name, 0D);
                skipped.put(name, disabledReason);
                return;
            }
            long start = System.nanoTime();
            try {
                test.accept(context);
                Constants.LOG.info("Client game test passed: {}", name);
            } catch (Exception | AssertionError e) {
                Constants.LOG.error("Client game test FAILED: {}", name, e);
                failures.put(name, e);
            }
            seconds.put(name, (System.nanoTime() - start) / 1e9);
        });
    }

    /** Same format as the reports of the vanilla game test server. */
    private static void writeReport(Path report, Map<String, Double> seconds, Map<String, Throwable> failures) throws IOException {
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<testsuite name=\"client\">\n");
        seconds.forEach((name, time) -> {
            xml.append("  <testcase classname=\"client\" name=\"").append(name).append("\" time=\"").append(time).append("\">");
            if (skipped.containsKey(name)) {
                xml.append("<skipped message=\"").append(escape(skipped.get(name))).append("\"/>");
            }
            Throwable failure = failures.get(name);
            if (failure != null) {
                xml.append("<failure message=\"").append(escape(String.valueOf(failure.getMessage()))).append("\"/>");
            }
            xml.append("</testcase>\n");
        });
        Files.createDirectories(report.getParent());
        Files.writeString(report, xml.append("</testsuite>\n"), StandardCharsets.UTF_8);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("\n", " ");
    }

}
