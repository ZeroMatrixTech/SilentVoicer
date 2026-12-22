package com.silentvoicer.input;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WheelControllerReleaseTest {
    private static Screen dummyScreen() throws Exception {
        Field field = Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        Unsafe unsafe = (Unsafe) field.get(null);
        return (Screen) unsafe.allocateInstance(DummyScreen.class);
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
}
