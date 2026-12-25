package de.cech12.colorblindnessclient.gametest;

import de.cech12.colorblindnessclient.client.ColorBlindnessKeyMappings;
import de.cech12.colorblindnessclient.client.ColorEffect;
import net.minecraft.client.KeyMapping;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * The documented effects of the mod with their expected values, independent of the mod code. The color matrix maps the
 * red, green and blue value of a pixel (columns) to its new red, green and blue value (rows).
 */
public enum ExpectedEffect {

    ACHROMATOMALY("Achromatomaly - Color weakness", ColorEffect.ACHROMATOMALY, () -> ColorBlindnessKeyMappings.ACHROMATOMALY,
            0.618, 0.320, 0.062,
            0.163, 0.775, 0.062,
            0.163, 0.320, 0.516),
    ACHROMATOPSIA("Achromatopsia - Color blindness", ColorEffect.ACHROMATOPSIA, () -> ColorBlindnessKeyMappings.ACHROMATOPSIA,
            0.299, 0.587, 0.114,
            0.299, 0.587, 0.114,
            0.299, 0.587, 0.114),
    DEUTERANOMALY("Deuteranomaly - Green weakness", ColorEffect.DEUTERANOMALY, () -> ColorBlindnessKeyMappings.DEUTERANOMALY,
            0.80000, 0.20000, 0.00000,
            0.25833, 0.74167, 0.00000,
            0.00000, 0.14167, 0.85833),
    DEUTERANOPIA("Deuteranopia - Green blindness", ColorEffect.DEUTERANOPIA, () -> ColorBlindnessKeyMappings.DEUTERANOPIA,
            0.625, 0.375, 0.000,
            0.700, 0.300, 0.000,
            0.000, 0.300, 0.700),
    PROTANOMALY("Protanomaly - Red weakness", ColorEffect.PROTANOMALY, () -> ColorBlindnessKeyMappings.PROTANOMALY,
            0.81667, 0.18333, 0.00000,
            0.33333, 0.66667, 0.00000,
            0.00000, 0.12500, 0.87500),
    PROTANOPIA("Protanopia - Red blindness", ColorEffect.PROTANOPIA, () -> ColorBlindnessKeyMappings.PROTANOPIA,
            0.56667, 0.43333, 0.00000,
            0.55833, 0.44167, 0.00000,
            0.00000, 0.24167, 0.75833),
    TRITANOMALY("Tritanomaly - Blue weakness", ColorEffect.TRITANOMALY, () -> ColorBlindnessKeyMappings.TRITANOMALY,
            0.96667, 0.03333, 0.00000,
            0.00000, 0.73333, 0.26667,
            0.00000, 0.18333, 0.81667),
    TRITANOPIA("Tritanopia - Blue blindness", ColorEffect.TRITANOPIA, () -> ColorBlindnessKeyMappings.TRITANOPIA,
            0.95000, 0.05000, 0.00000,
            0.00000, 0.43333, 0.56667,
            0.00000, 0.47500, 0.52500);

    /** English name in the controls screen */
    public final String englishName;
    private final ColorEffect effect;
    private final Supplier<KeyMapping> keyMapping;
    private final double[] matrix;

    ExpectedEffect(String englishName, ColorEffect effect, Supplier<KeyMapping> keyMapping, double... matrix) {
        this.englishName = englishName;
        this.effect = effect;
        this.keyMapping = keyMapping;
        this.matrix = matrix;
    }

    /** @return name of the command argument, also used by the resources */
    public String path() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** @return translation key of the key mapping */
    public String translationKey() {
        return "key.colorblindnessclient." + this.path();
    }

    /** @return effect of the mod */
    public ColorEffect effect() {
        return this.effect;
    }

    /** @return key mapping of the mod that toggles this effect */
    public KeyMapping keyMapping() {
        return this.keyMapping.get();
    }

    /** @return matrix value of the given row (output color) and column (input color) */
    public double matrix(int row, int column) {
        return this.matrix[row * 3 + column];
    }

    /**
     * @param rgb color of a pixel
     * @return color of the pixel with this effect
     */
    public int apply(int rgb) {
        int[] in = {rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF};
        int result = 0;
        for (int row = 0; row < 3; row++) {
            double value = 0;
            for (int column = 0; column < 3; column++) {
                value += this.matrix(row, column) * in[column];
            }
            result = result << 8 | (int) Math.clamp(Math.round(value), 0, 255);
        }
        return result;
    }

}
