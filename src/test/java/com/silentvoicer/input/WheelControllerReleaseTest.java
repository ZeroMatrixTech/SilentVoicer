package com.silentvoicer.input;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WheelControllerReleaseTest {
    private static Screen dummyScreen() throws Exception {
        Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
        Field field = unsafeType.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        Object unsafe = field.get(null);
        Method allocate = unsafeType.getMethod("allocateInstance", Class.class);
        return (Screen) allocate.invoke(unsafe, DummyScreen.class);
    }

    private static final class DummyScreen extends Screen {
        private DummyScreen() {
            super(Component.empty());
        }
    }

    @Test
    void suppressedReleaseIsConsumedOnceForTheSameScreen() throws Exception {
        WheelController.clearInventoryOverlay(null);
        Screen screen = dummyScreen();
        WheelController.afterOverlayClick(screen);
        assertTrue(WheelController.isReleaseSuppressed(screen));
        assertTrue(WheelController.consumeSuppressedRelease(screen));
        assertFalse(WheelController.isReleaseSuppressed(screen));
        assertFalse(WheelController.consumeSuppressedRelease(screen));
    }

    @Test
    void suppressedReleaseDoesNotLeakToAnotherScreen() throws Exception {
        WheelController.clearInventoryOverlay(null);
        Screen first = dummyScreen();
        Screen second = dummyScreen();
        WheelController.afterOverlayClick(first);
        assertFalse(WheelController.consumeSuppressedRelease(second));
        assertTrue(WheelController.isReleaseSuppressed(first));
        assertTrue(WheelController.consumeSuppressedRelease(first));
    }
    @Test
    void aNewClickClearsStaleSuppressedReleaseForTheSameScreen() throws Exception {
        WheelController.clearInventoryOverlay(null);
        Screen screen = dummyScreen();
        WheelController.afterOverlayClick(screen);
        assertTrue(WheelController.isReleaseSuppressed(screen));
        WheelController.onInventoryClickStart(screen);
        assertFalse(WheelController.isReleaseSuppressed(screen));
        assertFalse(WheelController.consumeSuppressedRelease(screen));
    }

}
