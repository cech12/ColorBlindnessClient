package de.cech12.colorblindnessclient.gametest.tests;

import com.mojang.blaze3d.platform.InputConstants;
import de.cech12.colorblindnessclient.gametest.ClientTestContext;
import de.cech12.colorblindnessclient.gametest.ExpectedEffect;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.locale.Language;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Tests of the key mappings. The keys are pressed like on a real keyboard.
 */
public final class KeyTests {

    /** Keys without function in the game: F13 for the first effect, F14 for the second one, ... */
    private static final int FIRST_KEY = InputConstants.KEY_F13;

    private KeyTests() {}

    /** Tests without a world. */
    public static void registerTitleScreenTests(Map<String, Consumer<ClientTestContext>> tests) {
        tests.put("keys/are_in_the_controls_screen", KeyTests::areInTheControlsScreen);
        tests.put("keys/are_translated", KeyTests::areTranslated);
        tests.put("keys/are_saved", KeyTests::areSaved);
    }

    /** Tests in a world. */
    public static void register(Map<String, Consumer<ClientTestContext>> tests) {
        tests.put("keys/toggle_the_effects", KeyTests::toggleTheEffects);
        tests.put("keys/switch_between_the_effects", KeyTests::switchBetweenTheEffects);
        tests.put("keys/do_nothing_while_a_screen_is_open", KeyTests::doNothingWhileAScreenIsOpen);
        tests.put("keys/do_nothing_without_a_bound_key", KeyTests::doNothingWithoutABoundKey);
    }

    /** All keys are registered in the own category and not bound by default, so they never conflict with other mods. */
    private static void areInTheControlsScreen(ClientTestContext context) {
        List<KeyMapping> registered = Arrays.asList(context.minecraft.options.keyMappings);
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            KeyMapping key = effect.keyMapping();
            context.assertEquals(key.getName(), effect.translationKey(), "name of the key of " + effect);
            context.assertEquals(registered.stream().filter(mapping -> mapping == key).count(), 1L, "number of registered keys of " + effect);
            context.assertEquals(key.getDefaultKey(), InputConstants.UNKNOWN, "default key of " + effect);
            context.assertEquals(key.getCategory().id().toString(), "colorblindnessclient:keymappings", "category of " + effect);
        }
        long own = registered.stream().filter(key -> key.getName().contains("colorblindnessclient")).count();
        context.assertEquals(own, (long) ExpectedEffect.values().length, "number of keys of the mod");
    }

    /** The controls screen shows the documented English names. */
    private static void areTranslated(ClientTestContext context) {
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            context.assertEquals(context.get(() -> Language.getInstance().getOrDefault(effect.keyMapping().getName())), effect.englishName, "name of " + effect);
        }
        String category = context.get(() -> ExpectedEffect.ACHROMATOPSIA.keyMapping().getCategory().label().getString());
        context.assertEquals(category, "Color Blindness Post Effects", "name of the category");
    }

    /** Bound keys are saved in the options file and loaded again. */
    private static void areSaved(ClientTestContext context) {
        withKeys(context, () -> context.run(() -> {
            context.minecraft.options.save();
            for (ExpectedEffect effect : ExpectedEffect.values()) {
                effect.keyMapping().setKey(InputConstants.UNKNOWN);
            }
            context.minecraft.options.load();
            for (ExpectedEffect effect : ExpectedEffect.values()) {
                context.assertEquals(effect.keyMapping().saveString(), key(effect).getName(), "loaded key of " + effect);
            }
        }));
        context.run(context.minecraft.options::save);
    }

    /** A key enables its effect, pressing it again disables it. */
    private static void toggleTheEffects(ClientTestContext context) {
        withKeys(context, () -> {
            for (ExpectedEffect effect : ExpectedEffect.values()) {
                context.setEffect(null);
                context.closeScreen();
                press(context, effect);
                context.waitForEffect(effect);
                RenderTests.assertRendered(context, effect);
                context.closeScreen();
                press(context, effect);
                context.waitForEffect(null);
                RenderTests.assertRendered(context, null);
            }
        });
    }

    /** The key of another effect replaces the active effect. */
    private static void switchBetweenTheEffects(ClientTestContext context) {
        withKeys(context, () -> {
            context.setEffect(null);
            context.closeScreen();
            for (ExpectedEffect effect : ExpectedEffect.values()) {
                press(context, effect);
                context.waitForEffect(effect);
            }
            context.setEffect(null);
        });
    }

    /** Typing in the chat does not change the colors. */
    private static void doNothingWhileAScreenIsOpen(ClientTestContext context) {
        withKeys(context, () -> {
            context.setEffect(ExpectedEffect.TRITANOMALY);
            context.run(() -> context.minecraft.gui.setScreen(new ChatScreen("", false)));
            press(context, ExpectedEffect.TRITANOMALY);
            press(context, ExpectedEffect.PROTANOPIA);
            context.closeScreen();
            context.waitTicks(2);
            context.waitForEffect(ExpectedEffect.TRITANOMALY);
        });
    }

    /** Without bound keys no key changes the effect. */
    private static void doNothingWithoutABoundKey(ClientTestContext context) {
        context.setEffect(ExpectedEffect.PROTANOMALY);
        context.closeScreen();
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            press(context, effect);
        }
        context.waitForEffect(ExpectedEffect.PROTANOMALY);
    }

    private static InputConstants.Key key(ExpectedEffect effect) {
        return InputConstants.Type.KEYBOARD.getOrCreate(FIRST_KEY + effect.ordinal());
    }

    private static void press(ClientTestContext context, ExpectedEffect effect) {
        context.pressKey(FIRST_KEY + effect.ordinal());
    }

    /** Runs a test while every effect is bound to its key. */
    private static void withKeys(ClientTestContext context, Runnable test) {
        bind(context, true);
        try {
            test.run();
        } finally {
            bind(context, false);
        }
    }

    private static void bind(ClientTestContext context, boolean bound) {
        context.run(() -> {
            for (ExpectedEffect effect : ExpectedEffect.values()) {
                effect.keyMapping().setKey(bound ? key(effect) : effect.keyMapping().getDefaultKey());
            }
            KeyMapping.resetMapping();
        });
    }

}
