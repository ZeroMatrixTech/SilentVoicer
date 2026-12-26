package com.silentvoicer.recipe;

import com.silentvoicer.template.PhrasePreview;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipePlannerTest {
    private static RecipeCandidate slab() {
        return new RecipeCandidate(1, "橡木台阶", "minecraft:oak_slab", 6, "工作台",
                List.of(new RecipeCandidate.Requirement("橡木木板", List.of("minecraft:oak_planks"), 3)),
                List.of("橡木台阶"));
    }

    @Test
    void previewMatchesOakSlabRecipe() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())
                .forEach(pending -> pending.apply());
        var preview = PhrasePreview.variables(null);
        var plan = RecipePlanner.plan(slab(), 4, Map.of("minecraft:oak_planks", 1L));
        assertEquals(new ItemStack(Items.OAK_SLAB).getHoverName().getString(), preview.get("recipe.result.name"));
        for (String field : List.of("result.id", "result.count", "wanted", "crafts", "actual")) {
            assertEquals(plan.variables().get("recipe." + field), preview.get("recipe." + field), field);
        }
    }

    @Test
    void roundsCraftCountUpAndSubtractsInventory() {
        RecipePlanner.Plan plan = RecipePlanner.plan(slab(), 4, Map.of("minecraft:oak_planks", 1L));
        assertEquals("minecraft:oak_slab", plan.variables().get("recipe.result.id"));
        assertEquals("6", plan.variables().get("recipe.result.count"));
        assertEquals(1, plan.crafts());
        assertEquals(6, plan.actual());
        assertEquals(1, plan.missing().size());
        assertEquals(2, plan.missing().getFirst().amount());
        assertEquals("4", plan.variables().get("recipe.wanted"));
        assertEquals("1", plan.variables().get("recipe.crafts"));
        assertEquals("6", plan.variables().get("recipe.actual"));
        assertEquals(net.minecraft.network.chat.Component.translatable("screen.silentvoicer.recipe.missing", "橡木木板x2").getString(),
                plan.variables().get("recipe.missing"));
    }

    @Test
    void exactlyEnoughAndSevenItemsCrossNextCraftBoundary() {
        RecipePlanner.Plan enough = RecipePlanner.plan(slab(), 6, Map.of("minecraft:oak_planks", 3L));
        assertTrue(enough.complete());
        RecipePlanner.Plan more = RecipePlanner.plan(slab(), 7, Map.of("minecraft:oak_planks", 6L));
        assertEquals(2, more.crafts());
        assertEquals(12, more.actual());
        assertTrue(more.complete());
    }

    @Test
    void invalidCountsAndUnsupportedRecipeAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> RecipePlanner.plan(slab(), 0, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> RecipePlanner.plan(slab(), RecipePlanner.MAX_WANTED + 1, Map.of()));
        RecipeCandidate unsupported = new RecipeCandidate(2, "x", "minecraft:x", 1, "?", null, List.of());
        assertThrows(IllegalArgumentException.class, () -> RecipePlanner.plan(unsupported, 1, Map.of()));
    }

    @Test
    void availableMapIsNotMutated() {
        java.util.HashMap<String, Long> available = new java.util.HashMap<>(Map.of("minecraft:oak_planks", 10L));
        RecipePlanner.plan(slab(), 4, available);
        assertEquals(10L, available.get("minecraft:oak_planks"));
    }
}
