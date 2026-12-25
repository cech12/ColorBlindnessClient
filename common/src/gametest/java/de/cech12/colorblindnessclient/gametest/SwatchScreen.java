package de.cech12.colorblindnessclient.gametest;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fills the game window with vertical stripes of known colors. Without colors it shows the world unchanged.
 */
final class SwatchScreen extends Screen {

    /** number of frames that were prepared with this screen */
    final AtomicInteger frames = new AtomicInteger();
    private final int[] colors;

    SwatchScreen(int... colors) {
        super(Component.literal("ColorBlindness Client game test"));
        this.colors = colors;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // no blur and no darkening
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        for (int i = 0; i < this.colors.length; i++) {
            int left = this.width * i / this.colors.length;
            int right = this.width * (i + 1) / this.colors.length;
            graphics.fill(left, 0, right, this.height, 0xFF000000 | this.colors[i]);
        }
        this.frames.incrementAndGet();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

}
