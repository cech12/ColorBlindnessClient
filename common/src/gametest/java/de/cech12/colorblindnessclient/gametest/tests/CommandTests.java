package de.cech12.colorblindnessclient.gametest.tests;

import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.tree.CommandNode;
import de.cech12.colorblindnessclient.Constants;
import de.cech12.colorblindnessclient.client.ColorEffect;
import de.cech12.colorblindnessclient.gametest.ClientTestContext;
import de.cech12.colorblindnessclient.gametest.ExpectedEffect;
import net.minecraft.client.multiplayer.ClientPacketListener;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Tests of the client command /cb. The rendering tests use it for every effect.
 */
public final class CommandTests {

    private CommandTests() {}

    /** Tests in a world. */
    public static void register(Map<String, Consumer<ClientTestContext>> tests) {
        tests.put("command/activates_and_clears", CommandTests::activatesAndClears);
        tests.put("command/unknown_effect_changes_nothing", CommandTests::unknownEffectChangesNothing);
        tests.put("command/is_suggested", CommandTests::isSuggested);
        tests.put("command/names_do_not_depend_on_the_language", CommandTests::namesDoNotDependOnTheLanguage);
    }

    /** The command activates an effect, does not toggle it, and replaces or clears it. */
    private static void activatesAndClears(ClientTestContext context) {
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            context.setEffect(effect);
            context.sendCommand("/cb " + effect.path());
            context.waitTicks(2);
            context.waitForEffect(effect);
        }
        context.setEffect(null);
        context.setEffect(null);
    }

    private static void unknownEffectChangesNothing(ClientTestContext context) {
        context.setEffect(ExpectedEffect.DEUTERANOMALY);
        context.sendCommand("/cb unknown");
        context.sendCommand("/cb");
        context.waitTicks(2);
        context.waitForEffect(ExpectedEffect.DEUTERANOMALY);
    }

    /** The chat knows the command and all arguments. */
    private static void isSuggested(ClientTestContext context) {
        Set<String> suggested = context.get(() -> {
            ClientPacketListener connection = context.minecraft.player.connection;
            return connection.commandSuggestions().parse("cb ", connection.getSuggestionsProvider()).computeSuggestions().join()
                    .getList().stream().map(Suggestion::getText).collect(Collectors.toCollection(TreeSet::new));
        });
        context.assertEquals(suggested, expectedNames(), "suggested arguments of /cb");
    }

    /** Turkish has two kinds of i, so "ACHROMATOPSIA" gets another lower case i there. */
    private static void namesDoNotDependOnTheLanguage(ClientTestContext context) {
        Locale locale = Locale.getDefault();
        try {
            Locale.setDefault(Locale.of("tr", "TR"));
            context.assertEquals(names(Constants.getCommands().build()), expectedNames(), "arguments of /cb with Turkish as system language");
            for (ColorEffect effect : ColorEffect.values()) {
                context.assertEquals(effect.getKeyTranslatable(), "key.colorblindnessclient." + effect.name().toLowerCase(Locale.ROOT), "name of the key with Turkish as system language");
            }
        } finally {
            Locale.setDefault(locale);
        }
    }

    private static Set<String> names(CommandNode<?> command) {
        return command.getChildren().stream().map(CommandNode::getName).collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> expectedNames() {
        Set<String> names = Arrays.stream(ExpectedEffect.values()).map(ExpectedEffect::path).collect(Collectors.toCollection(TreeSet::new));
        names.add("clear");
        return names;
    }

}
