package com.silentvoicer.compat.jei;

import com.silentvoicer.SilentVoicerClient;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/** Loaded through JEI's Fabric plugin entry point only when JEI is present. */
@JeiPlugin
public final class SilentVoicerJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(SilentVoicerClient.MOD_ID, "recipe_search");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        JeiRecipeLookup.attach(() -> {
            var list = runtime.getGuiRuntime().getIngredientListOverlay();
            if (!list.isListDisplayed() || list.hasKeyboardFocus()) {
                return Optional.empty();
            }
            // Ask the list itself, not the general screen helper (which also sees inventory slots).
            ItemStack item = list.getIngredientUnderMouse(VanillaTypes.ITEM_STACK);
            if (item == null || item.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(BuiltInRegistries.ITEM.getKey(item.getItem()));
        });
    }

    @Override
    public void onRuntimeUnavailable() {
        JeiRecipeLookup.detach();
    }
}
