package com.silentvoicer.ui;

import com.silentvoicer.companion.ServerPhrases;
import com.silentvoicer.companion.ServerPhrases.Option;
import com.silentvoicer.config.WheelContext;
import net.minecraft.SharedConstants;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ServerPhrasesTest {
    private static final Option WORLD = new Option("World", "Hello");
    private static final Option INVENTORY = new Option("Inventory", "Literal {item.name}");
    private final List<String> sent = new ArrayList<>();

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void disconnect() {
        ServerPhrases.clear();
    }

    @Test
    void snapshotIsReadOnlyAndAnIdenticalReplacementInvalidatesIt() {
        var world = new ArrayList<>(List.of(WORLD));
        ServerPhrases.replace(world, List.of(INVENTORY));
        var snapshot = ServerPhrases.snapshot();
        world.clear();
        assertEquals(List.of(WORLD), snapshot.forWheel(WheelContext.WORLD));
        assertEquals(List.of(INVENTORY), snapshot.forWheel(WheelContext.INVENTORY));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.inventory().clear());
        assertTrue(snapshot.isCurrent());
        ServerPhrases.replace(snapshot.world(), snapshot.inventory());
        assertFalse(snapshot.isCurrent());
        assertTrue(ServerPhrases.snapshot().isCurrent());
    }

    private WheelScreen open(WheelContext context) {
        var wheel = new WheelScreen(null, context, List.of(), null, true,
                new WheelScreen.Environment(null, null, 20, this.sent::add));
        wheel.startOverlay(854, 504);
        click(wheel, 64, 18);
        return wheel;
    }

    private static void click(WheelScreen wheel, int x, int y) {
        var event = new MouseButtonEvent(x, y, new MouseButtonInfo(1, 0));
        wheel.mouseClicked(event, false);
        wheel.mouseReleased(event);
    }

    private static void confirm(WheelScreen wheel) {
        click(wheel, 487, 474);
    }

    @Test
    void onlyAFullPreviewAndExplicitConfirmationCanSendOnce() {
        ServerPhrases.replace(List.of(WORLD), List.of(INVENTORY));
        var wheel = open(WheelContext.INVENTORY);
        click(wheel, 427, 69);
        confirm(wheel);
        assertFalse(wheel.serverMenu.preview(text -> false));
        confirm(wheel);
        assertTrue(wheel.serverMenu.preview(INVENTORY.text()::equals));
        wheel.mouseClicked(new MouseButtonEvent(487, 474, new MouseButtonInfo(3, 0)), false);
        assertTrue(this.sent.isEmpty());
        confirm(wheel);
        confirm(wheel);
        assertEquals(List.of(INVENTORY.text()), this.sent);
    }

    @Test
    void backClearsTheOldConfirmationAndScrollingSelectsAnotherPage() {
        var options = IntStream.range(0, 20).mapToObj(i -> new Option("Name", "Message " + i)).toList();
        ServerPhrases.replace(options, List.of());
        var wheel = open(WheelContext.WORLD);
        click(wheel, 427, 69);
        assertTrue(wheel.serverMenu.preview("Message 0"::equals));
        click(wheel, 367, 474);
        wheel.mouseScrolled(427, 69, 0, -1);
        click(wheel, 427, 69);
        confirm(wheel);
        assertTrue(this.sent.isEmpty());
        assertTrue(wheel.serverMenu.preview("Message 16"::equals));
        confirm(wheel);
        assertEquals(List.of("Message 16"), this.sent);
    }

    @Test
    void returningToTheWheelDiscardsPendingSelection() {
        ServerPhrases.replace(List.of(WORLD), List.of());
        var wheel = open(WheelContext.WORLD);
        click(wheel, 427, 69);
        assertTrue(wheel.serverMenu.preview(WORLD.text()::equals));
        click(wheel, 367, 474);
        click(wheel, 367, 474);
        confirm(wheel);
        click(wheel, 64, 18);
        confirm(wheel);
        assertFalse(wheel.serverMenu.preview(text -> true));
        assertTrue(this.sent.isEmpty());
    }

    @Test
    void disconnectOrRefreshCannotConfirmAFrozenSelection() {
        ServerPhrases.replace(List.of(WORLD), List.of());
        var wheel = open(WheelContext.WORLD);
        click(wheel, 427, 69);
        assertTrue(wheel.serverMenu.preview(WORLD.text()::equals));
        ServerPhrases.replace(List.of(WORLD), List.of());
        confirm(wheel);
        wheel = open(WheelContext.WORLD);
        click(wheel, 427, 69);
        assertTrue(wheel.serverMenu.preview(WORLD.text()::equals));
        ServerPhrases.clear();
        confirm(wheel);
        assertTrue(this.sent.isEmpty());
    }

    @Test
    void laterArrivalsDoNotChangeAnAlreadyOpenWheel() {
        ServerPhrases.clear();
        var wheel = open(WheelContext.INVENTORY);
        ServerPhrases.replace(List.of(), List.of(INVENTORY));
        click(wheel, 64, 18);
        click(wheel, 427, 69);
        assertFalse(wheel.serverMenu.preview(text -> true));
        confirm(wheel);
        assertTrue(this.sent.isEmpty());
    }

    @Test
    void localWheelStillUsesTheSameSectorAndSubstitutions() throws Exception {
        WheelClicks.select("Local {item.name}", this.sent::add);
        ServerPhrases.replace(List.of(WORLD), List.of(INVENTORY));
        WheelClicks.cancel(this.sent::add);
        WheelClicks.select("Local {item.name}", this.sent::add);
        assertEquals(List.of("Local 苹果", "Local 苹果"), this.sent);
    }

    @Test
    void ordinaryChatOnlyEvenIfGivenAnInvalidOption() {
        for (String invalid : List.of(" /help", "bold §a", "split\nline", "a".repeat(257),
                "[SVW:1:example]", "[svx:example]")) {
            ServerPhrases.replace(List.of(new Option("Name", invalid)), List.of());
            var wheel = open(WheelContext.WORLD);
            click(wheel, 427, 69);
            wheel.serverMenu.preview(text -> true);
            confirm(wheel);
        }
        assertTrue(this.sent.isEmpty());
    }
}
