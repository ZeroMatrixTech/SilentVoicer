package com.silentvoicer.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IIngredientListOverlay;
import mezz.jei.api.runtime.IJeiGuiRuntime;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JeiRecipeLookupTest {
    private final SilentVoicerJeiPlugin plugin = new SilentVoicerJeiPlugin();
    private boolean displayed;
    private boolean typing;
    private ItemStack hovered;
    private int reads;

    @AfterEach
    void detach() {
        plugin.onRuntimeUnavailable();
    }

    @Test
    void onlyReadVisibleListItemsOutsideTextInputAndNeverKeepAStack() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())
                .forEach(pending -> pending.apply());
        assertEquals(Identifier.parse("silentvoicer:recipe_search"), plugin.getPluginUid());
        assertTrue(JeiRecipeLookup.hoveredItemId().isEmpty());
        plugin.onRuntimeAvailable(runtime());
        hovered = new ItemStack(Items.OAK_SLAB, 12);
        assertTrue(JeiRecipeLookup.hoveredItemId().isEmpty());
        displayed = true;
        typing = true;
        assertTrue(JeiRecipeLookup.hoveredItemId().isEmpty());
        assertEquals(0, reads);
        typing = false;
        assertEquals(Optional.of(Identifier.parse("minecraft:oak_slab")), JeiRecipeLookup.hoveredItemId());
        assertEquals(12, hovered.getCount());
        hovered = null;
        assertTrue(JeiRecipeLookup.hoveredItemId().isEmpty());
        hovered = ItemStack.EMPTY;
        assertTrue(JeiRecipeLookup.hoveredItemId().isEmpty());
        hovered = new ItemStack(Items.DIAMOND);
        assertEquals(Optional.of(Identifier.parse("minecraft:diamond")), JeiRecipeLookup.hoveredItemId());
        plugin.onRuntimeUnavailable();
        assertTrue(JeiRecipeLookup.hoveredItemId().isEmpty());
        assertEquals(4, reads);
    }

    @Test
    void incompatibleApiFallsBackUntilTheNextRuntime() {
        plugin.onRuntimeAvailable(stub(IJeiRuntime.class, (proxy, method, args) -> {
            throw new NoSuchMethodError("getGuiRuntime");
        }));
        assertTrue(JeiRecipeLookup.hoveredItemId().isEmpty());
        displayed = true;
        plugin.onRuntimeAvailable(runtime());
        assertTrue(JeiRecipeLookup.hoveredItemId().isEmpty());
        assertEquals(1, reads);
    }

    private IJeiRuntime runtime() {
        var overlay = stub(IIngredientListOverlay.class, (proxy, method, args) -> switch (method.getName()) {
            case "isListDisplayed" -> displayed;
            case "hasKeyboardFocus" -> typing;
            case "getIngredientUnderMouse" -> {
                assertSame(VanillaTypes.ITEM_STACK, args[0]);
                reads++;
                yield hovered;
            }
            default -> throw new AssertionError(method);
        });
        var gui = stub(IJeiGuiRuntime.class, (proxy, method, args) -> {
            assertEquals("getIngredientListOverlay", method.getName());
            return overlay;
        });
        return stub(IJeiRuntime.class, (proxy, method, args) -> {
            assertEquals("getGuiRuntime", method.getName());
            return gui;
        });
    }

    private static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }
}
