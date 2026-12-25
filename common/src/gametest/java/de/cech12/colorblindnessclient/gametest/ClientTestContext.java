package de.cech12.colorblindnessclient.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import de.cech12.colorblindnessclient.Constants;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;

import java.lang.reflect.Method;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Operations of the client game tests. The tests run in their own thread, everything that touches the game is
 * executed in the client or server thread.
 */
public final class ClientTestContext {

    private static final int TIMEOUT_SECONDS = 60;

    /** the running game */
    public final Minecraft minecraft;
    private String worldId;

    ClientTestContext(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    /** Runs a task in the client thread and returns its result. */
    public <T> T get(Supplier<T> task) {
        return await(this.minecraft.submit(task), "task in the client thread");
    }

    /** Runs a task in the client thread and waits for it. */
    public void run(Runnable task) {
        this.get(() -> {
            task.run();
            return null;
        });
    }

    /** Waits until a condition is true (checked in the client thread). */
    public void waitFor(String description, BooleanSupplier condition) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS);
        while (!this.get(condition::getAsBoolean)) {
            if (System.nanoTime() > end) {
                throw new AssertionError("Timeout while waiting for: " + description);
            }
            sleep(20);
        }
    }

    /** Fails the test if the condition is false. */
    public void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /** Fails the test if the values are not equal. */
    public void assertEquals(Object actual, Object expected, String what) {
        this.assertTrue(Objects.equals(actual, expected), what + " is " + actual + " instead of " + expected);
    }

    /** Creates a flat world and joins it. */
    public void joinWorld() {
        this.worldId = "clientgametest-" + System.currentTimeMillis();
        this.run(() -> this.minecraft.createWorldOpenFlows().createFreshLevel(
                this.worldId,
                new LevelSettings(this.worldId, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                        new GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures()), WorldDataConfiguration.DEFAULT),
                new WorldOptions(0, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                this.minecraft.screen));
        this.waitFor("player joined the world", () -> this.minecraft.player != null && this.minecraft.level != null
                && this.minecraft.getSingleplayerServer() != null && this.serverPlayer() != null);
        this.waitFor("world is shown", () -> this.minecraft.screen == null && this.minecraft.getOverlay() == null);
    }

    /** Leaves the world and deletes it. */
    public void leaveWorld() {
        this.run(() -> this.minecraft.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE));
        this.waitFor("player left the world", () -> this.minecraft.player == null && this.minecraft.getSingleplayerServer() == null);
        try (LevelStorageSource.LevelStorageAccess access = this.minecraft.getLevelSource().createAccess(this.worldId)) {
            access.deleteLevel();
        } catch (java.io.IOException e) {
            throw new AssertionError("Cannot delete the test world", e);
        }
    }

    private ServerPlayer serverPlayer() {
        return this.minecraft.getSingleplayerServer().getPlayerList().getPlayer(this.minecraft.player.getUUID());
    }

    /** Activates exactly this effect (or none) like a player who types the command into the chat. */
    public void setEffect(ExpectedEffect effect) {
        this.sendCommand("/cb " + (effect == null ? "clear" : effect.path()));
        this.waitForEffect(effect);
    }

    /** Sends a command like the chat screen. */
    public void sendCommand(String command) {
        this.run(() -> new ChatScreen("", false).handleChatInput(command, false));
    }

    /** Waits until this effect (or none) is active. */
    public void waitForEffect(ExpectedEffect effect) {
        this.waitFor("active effect is " + effect, () -> Constants.getActiveEffect() == (effect == null ? null : effect.effect()));
    }

    /** Presses and releases a key of the keyboard, and waits until the game has handled it. */
    public void pressKey(int key) {
        this.run(() -> {
            long window = this.minecraft.getWindow().handle();
            this.keyPress(window, InputConstants.PRESS, new KeyEvent(key, 0, 0));
            this.keyPress(window, InputConstants.RELEASE, new KeyEvent(key, 0, 0));
        });
        this.waitTicks(2);
    }

    /** KeyboardHandler#keyPress is private before Minecraft 26.3. */
    private void keyPress(long window, int action, KeyEvent event) {
        try {
            Method method = KeyboardHandler.class.getDeclaredMethod("keyPress", long.class, int.class, KeyEvent.class);
            method.setAccessible(true);
            method.invoke(this.minecraft.keyboardHandler, window, action, event);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot press a key", e);
        }
    }

    /** Waits until the client has executed some ticks in the world. */
    public void waitTicks(int ticks) {
        int end = this.get(() -> this.minecraft.player.tickCount) + ticks;
        this.waitFor(ticks + " ticks are over", () -> this.minecraft.player.tickCount >= end);
    }

    /** Closes the open screen, so that the keyboard controls the player. */
    public void closeScreen() {
        this.run(() -> this.minecraft.setScreen(null));
    }

    /** Reloads all resources like F3+T and waits until the reload is finished. */
    public void reloadResources() {
        CompletableFuture<Void> reload = this.get(this.minecraft::reloadResourcePacks);
        await(reload, "resource reload");
        this.waitFor("loading overlay is gone", () -> this.minecraft.getOverlay() == null);
    }

    /**
     * Shows stripes of the given colors in the game window and reads the colors that are really rendered.
     *
     * @return one rendered color per given color
     */
    public int[] renderColors(int... colors) {
        NativeImage image = this.screenshot(colors);
        try (image) {
            int[] result = new int[colors.length];
            for (int i = 0; i < colors.length; i++) {
                // lower part of the window: toasts are shown at the top
                result[i] = image.getPixel(image.getWidth() * (2 * i + 1) / (2 * colors.length), image.getHeight() * 3 / 4) & 0xFFFFFF;
            }
            return result;
        }
    }

    /** Takes a screenshot of the stripes, or of the world without colors. The caller must close it. */
    public NativeImage screenshot(int... colors) {
        SwatchScreen screen = this.get(() -> {
            SwatchScreen swatches = new SwatchScreen(colors);
            this.minecraft.setScreen(swatches);
            return swatches;
        });
        this.waitFor("test screen is rendered", () -> screen.frames.get() >= 3);
        CompletableFuture<NativeImage> image = new CompletableFuture<>();
        this.run(() -> {
            this.assertTrue(this.minecraft.screen == screen, "the test screen was closed by " + this.minecraft.screen);
            // the target still contains the last complete frame, that is also copied to the window
            Screenshot.takeScreenshot(this.minecraft.getMainRenderTarget(), image::complete);
        });
        return await(image, "screenshot");
    }

    private static <T> T await(CompletableFuture<T> future, String description) {
        try {
            return future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (java.util.concurrent.ExecutionException e) {
            throw new AssertionError(description + " failed: " + e.getCause(), e.getCause());
        } catch (java.util.concurrent.TimeoutException e) {
            throw new AssertionError("Timeout: " + description, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(description + " was interrupted", e);
        }
    }

    static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("The test was interrupted", e);
        }
    }

}
