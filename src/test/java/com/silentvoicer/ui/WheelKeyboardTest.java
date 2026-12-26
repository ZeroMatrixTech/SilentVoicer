package com.silentvoicer.ui;

import com.silentvoicer.companion.ServerPhrases;
import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.WheelContext;
import com.silentvoicer.template.TemplateVariables;
import net.minecraft.SharedConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static com.mojang.blaze3d.platform.InputConstants.*;
import static org.junit.jupiter.api.Assertions.*;

class WheelKeyboardTest {
    private final List<String> sent = new ArrayList<>();
    private WheelScreen wheel;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @AfterEach
    void disconnect() {
        ServerPhrases.clear();
    }

    private void open(WheelContext context, int count) throws Exception {
        var ctor = TemplateVariables.class.getDeclaredConstructor(Map.class, ItemStack.class);
        ctor.setAccessible(true);
        var variables = ctor.newInstance(Map.of("player.name", "Alex"), ItemStack.EMPTY);
        var phrases = IntStream.rangeClosed(1, count).mapToObj(index ->
                new Phrase("name" + index, "minecraft:paper", "local " + index + " {player.name}")).toList();
        this.wheel = new WheelScreen(null, context, phrases, variables, true,
                new WheelScreen.Environment(null, null, 20, this.sent::add));
        this.wheel.startOverlay(320, 240);
    }

    private void openServerList() throws Exception {
        var options = IntStream.rangeClosed(1, 8).mapToObj(index ->
                new ServerPhrases.Option("name" + index, "server " + index)).toList();
        ServerPhrases.replace(List.of(), options);
        open(WheelContext.INVENTORY, 2);
        // SDL left shift + Tab moves backwards to the server entry.
        this.wheel.keyPressed(new KeyEvent(KEY_TAB, 0, 1));
        tap(KEY_RETURN);
    }

    private void down(int key) {
        this.wheel.keyPressed(new KeyEvent(key, 0, 0));
    }

    private void up(int key) {
        this.wheel.keyReleased(new KeyEvent(key, 0, 0));
    }

    private void tap(int... keys) {
        for (int key : keys) {
            down(key);
            up(key);
        }
    }

    private void openAll() throws Exception {
        open(WheelContext.WORLD, 14);
        // Six direct sectors, then All phrases.
        tap(KEY_TAB, KEY_TAB, KEY_TAB, KEY_TAB, KEY_TAB, KEY_TAB, KEY_TAB, KEY_SPACE);
    }

    @Test
    void noInitialActivationAndOnlyOneDispatchForAChosenLocalPhrase() throws Exception {
        open(WheelContext.WORLD, 7);
        tap(KEY_RETURN, KEY_NUMPADENTER, KEY_SPACE);
        assertTrue(this.sent.isEmpty());
        tap(KEY_DOWN, KEY_RIGHT, KEY_LEFT, KEY_UP, KEY_LEFT, KEY_NUMPADENTER);
        tap(KEY_RETURN, KEY_TAB, KEY_SPACE);
        assertEquals(List.of("local 7 Alex"), this.sent);
    }

    @Test
    void heldActivationKeysMustAllBeReleasedEvenWhenInitialPressHadNoFocus() throws Exception {
        open(WheelContext.INVENTORY, 1);
        down(KEY_RETURN);
        tap(KEY_TAB);
        down(KEY_RETURN);
        down(KEY_SPACE);
        up(KEY_RETURN);
        tap(KEY_NUMPADENTER);
        down(KEY_SPACE);
        assertTrue(this.sent.isEmpty());
        up(KEY_SPACE);
        tap(KEY_SPACE);
        assertEquals(List.of("local 1 Alex"), this.sent);
    }

    @Test
    void allListRequiresANewFocusAfterPageOrScrollOrResize() throws Exception {
        openAll();
        tap(KEY_RETURN, KEY_TAB, KEY_PAGEDOWN, KEY_RETURN);
        assertTrue(this.sent.isEmpty());
        tap(KEY_DOWN);
        assertTrue(this.wheel.mouseScrolled(100, 100, 0, 1));
        tap(KEY_SPACE, KEY_TAB);
        this.wheel.updateOverlaySize(400, 264);
        tap(KEY_RETURN);
        assertTrue(this.sent.isEmpty());
        tap(KEY_DOWN, KEY_RETURN);
        assertEquals(List.of("local 6 Alex"), this.sent);
    }

    @Test
    void backAndEscapeResetFocusAndCancelWithoutSending() throws Exception {
        openAll();
        tap(KEY_UP, KEY_RETURN, KEY_RETURN);
        assertTrue(this.sent.isEmpty());
        tap(KEY_TAB, KEY_SPACE);
        assertEquals(List.of("local 1 Alex"), this.sent);
        openServerList();
        tap(KEY_TAB, KEY_SPACE, KEY_ESCAPE, KEY_RETURN, KEY_ESCAPE, KEY_RETURN);
        assertEquals(List.of("local 1 Alex"), this.sent);
    }

    @Test
    void fullServerPreviewAndSeparateSelectionAreRequired() throws Exception {
        openServerList();
        tap(KEY_RETURN, KEY_TAB, KEY_PAGEDOWN, KEY_RETURN, KEY_DOWN);
        down(KEY_SPACE);
        assertTrue(this.wheel.serverMenu.preview("server 6"::equals));
        tap(KEY_TAB, KEY_TAB);
        down(KEY_SPACE);
        tap(KEY_RETURN);
        assertTrue(this.sent.isEmpty());
        up(KEY_SPACE);
        tap(KEY_RETURN, KEY_RETURN);
        assertEquals(List.of("server 6"), this.sent);
    }

    @Test
    void serverPageButtonsAndBackAreReachableWithoutSending() throws Exception {
        openServerList();
        tap(KEY_UP, KEY_UP, KEY_SPACE, KEY_TAB, KEY_RETURN);
        assertTrue(this.wheel.serverMenu.preview("server 6"::equals));
        tap(KEY_TAB, KEY_SPACE, KEY_UP, KEY_UP, KEY_RETURN, KEY_TAB, KEY_SPACE);
        assertTrue(this.wheel.serverMenu.preview("server 1"::equals));
        assertTrue(this.sent.isEmpty());
    }

    @Test
    void serverRefreshAndResizeDisarmConfirmation() throws Exception {
        openServerList();
        tap(KEY_DOWN, KEY_RETURN);
        assertTrue(this.wheel.serverMenu.preview("server 1"::equals));
        tap(KEY_UP);
        this.wheel.updateOverlaySize(400, 250);
        tap(KEY_RETURN);
        assertFalse(this.wheel.serverMenu.preview(text -> false));
        tap(KEY_UP, KEY_RETURN);
        assertTrue(this.sent.isEmpty());
        tap(KEY_DOWN, KEY_RETURN);
        assertTrue(this.wheel.serverMenu.preview("server 1"::equals));
        tap(KEY_UP);
        ServerPhrases.clear();
        tap(KEY_RETURN);
        assertTrue(this.sent.isEmpty());
    }

    @Test
    void mouseSelectionStillUsesPointerInsteadOfKeyboardHighlight() throws Exception {
        open(WheelContext.INVENTORY, 3);
        tap(KEY_TAB, KEY_TAB);
        this.wheel.mouseClicked(new MouseButtonEvent(104, 143, new MouseButtonInfo(1, 0)), false);
        assertEquals(List.of("local 1 Alex"), this.sent);
    }
}
