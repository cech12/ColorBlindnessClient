package de.cech12.colorblindnessclient.gametest.tests;

import de.cech12.colorblindnessclient.client.EffectRendererHelper;
import de.cech12.colorblindnessclient.gametest.ClientTestContext;
import de.cech12.colorblindnessclient.gametest.ExpectedEffect;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;

/**
 * Tests of the resource reload (F3+T, changed resource packs).
 */
public final class ReloadTests {

    private ReloadTests() {}

    /** Tests in a world. */
    public static void register(Map<String, Consumer<ClientTestContext>> tests) {
        tests.put("reload/effects_still_work", ReloadTests::effectsStillWork);
        tests.put("reload/unloaded_shaders_are_skipped", ReloadTests::unloadedShadersAreSkipped);
        tests.put("reload/repeated_reset_keeps_the_shaders", ReloadTests::repeatedResetKeepsTheShaders);
        tests.put("reload/unloading_while_rendering_does_not_crash", ReloadTests::unloadingWhileRenderingDoesNotCrash);
    }

    /** Reloading the resources with an active effect does not crash and all effects still work (26.1-2.0.0.1). */
    private static void effectsStillWork(ClientTestContext context) {
        for (int i = 0; i < 2; i++) {
            context.setEffect(ExpectedEffect.PROTANOPIA);
            context.reloadResources();
            RenderTests.assertRendered(context, ExpectedEffect.PROTANOPIA);
        }
        assertAllEffectsWork(context);
    }

    /** Between unloading and loading the shaders the game is rendered without effect. */
    private static void unloadedShadersAreSkipped(ClientTestContext context) {
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            context.setEffect(effect);
            context.run(EffectRendererHelper::unloadShaders);
            try {
                RenderTests.assertRendered(context, null);
            } finally {
                context.run(EffectRendererHelper::resetShaders);
            }
            RenderTests.assertRendered(context, effect);
        }
    }

    /** Loading the shaders again without unloading them changes nothing. */
    private static void repeatedResetKeepsTheShaders(ClientTestContext context) {
        context.run(EffectRendererHelper::resetShaders);
        assertAllEffectsWork(context);
    }

    /** A resource reload unloads the shaders in a background thread, also while a frame is rendered. */
    private static void unloadingWhileRenderingDoesNotCrash(ClientTestContext context) {
        context.setEffect(ExpectedEffect.TRITANOPIA);
        // one round per frame, because the game only frees the memory of the shaders after a frame
        for (int round = 0; round < 200; round++) {
            long delay = round % 50 * 10_000L;
            context.run(() -> {
                EffectRendererHelper.resetShaders();
                CompletableFuture<Void> unloading = CompletableFuture.runAsync(() -> {
                    LockSupport.parkNanos(delay);
                    EffectRendererHelper.unloadShaders();
                });
                EffectRendererHelper.renderColorBlindnessEffect(0);
                unloading.join();
            });
        }
        context.run(EffectRendererHelper::resetShaders);
        RenderTests.assertRendered(context, ExpectedEffect.TRITANOPIA);
    }

    private static void assertAllEffectsWork(ClientTestContext context) {
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            context.setEffect(effect);
            RenderTests.assertRendered(context, effect);
        }
    }

}
