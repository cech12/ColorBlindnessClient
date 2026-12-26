package de.cech12.colorblindnessclient.gametest.tests;

import com.mojang.blaze3d.platform.NativeImage;
import de.cech12.colorblindnessclient.gametest.ClientTestContext;
import de.cech12.colorblindnessclient.gametest.ExpectedEffect;

import java.util.Map;
import java.util.function.Consumer;

/**
 * Tests of the rendered colors. They compare the colors in the game window with the expected ones.
 */
public final class RenderTests {

    /** Black, white, gray, the pure colors and some mixed ones. */
    private static final int[] COLORS = {
            0x000000, 0xFFFFFF, 0x808080, 0xFF0000, 0x00FF00, 0x0000FF, 0xFFFF00, 0xFF00FF, 0x00FFFF, 0xC86432, 0x1E90FF, 0x406020
    };

    private RenderTests() {}

    /** Tests in a world. */
    public static void register(Map<String, Consumer<ClientTestContext>> tests) {
        tests.put("render/unchanged_without_effect", context -> assertEffect(context, null));
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            tests.put("render/" + effect.path(), context -> assertEffect(context, effect));
        }
        tests.put("render/unchanged_after_clearing_the_effect", context -> {
            assertEffect(context, ExpectedEffect.DEUTERANOPIA);
            assertEffect(context, null);
        });
        tests.put("render/changes_the_world", RenderTests::changesTheWorld);
    }

    /** The menus outside of a world are never changed. After joining a world again, the effect is still active. */
    public static void onlyChangedInTheWorld(ClientTestContext context) {
        context.setEffect(ExpectedEffect.ACHROMATOPSIA);
        context.leaveWorld();
        assertRendered(context, null);
        context.joinWorld();
        assertRendered(context, ExpectedEffect.ACHROMATOPSIA);
        context.setEffect(null);
        context.leaveWorld();
    }

    /** The world itself is colored without effect and gray with achromatopsia. */
    private static void changesTheWorld(ClientTestContext context) {
        context.run(() -> context.minecraft.player.setXRot(20));
        context.setEffect(null);
        int without = maximumColorDifference(context.screenshot());
        context.assertTrue(without > 50, "the test world is not colored, difference of the color values is only " + without);
        context.setEffect(ExpectedEffect.ACHROMATOPSIA);
        int with = maximumColorDifference(context.screenshot());
        context.assertTrue(with <= 1, "the world is not gray with achromatopsia, difference of the color values is " + with);
    }

    private static int maximumColorDifference(NativeImage image) {
        try (image) {
            int maximum = 0;
            for (int argb : image.getPixels()) {
                int red = argb >> 16 & 0xFF;
                int green = argb >> 8 & 0xFF;
                int blue = argb & 0xFF;
                maximum = Math.max(maximum, Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue)));
            }
            return maximum;
        }
    }

    private static void assertEffect(ClientTestContext context, ExpectedEffect effect) {
        context.setEffect(effect);
        assertRendered(context, effect);
    }

    /** Checks that all colors are rendered with this effect (or unchanged with null). */
    static void assertRendered(ClientTestContext context, ExpectedEffect effect) {
        int[] rendered = context.renderColors(COLORS);
        // the shader rounds the colors
        int tolerance = 1;
        for (int i = 0; i < COLORS.length; i++) {
            int expected = effect == null ? COLORS[i] : effect.apply(COLORS[i]);
            for (int shift = 0; shift <= 16; shift += 8) {
                int difference = Math.abs((expected >> shift & 0xFF) - (rendered[i] >> shift & 0xFF));
                context.assertTrue(difference <= tolerance, String.format("color #%06X with %s is rendered as #%06X instead of #%06X",
                        COLORS[i], effect, rendered[i], expected));
            }
        }
    }

}
