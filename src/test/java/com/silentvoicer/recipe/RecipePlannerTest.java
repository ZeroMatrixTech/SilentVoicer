package com.silentvoicer.recipe;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipePlannerTest {
    private static RecipeCandidate stairs() {
        return new RecipeCandidate(1, "橡木台阶", "minecraft:oak_stairs", 6, "工作台",
                List.of(new RecipeCandidate.Requirement("橡木木板", List.of("minecraft:oak_planks"), 3)),
                List.of("橡木台阶"));
    }

    @Test
    void roundsCraftCountUpAndSubtractsInventory() {
        RecipePlanner.Plan plan = RecipePlanner.plan(stairs(), 4, Map.of("minecraft:oak_planks", 1L));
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
        RecipePlanner.Plan enough = RecipePlanner.plan(stairs(), 6, Map.of("minecraft:oak_planks", 3L));
        assertTrue(enough.complete());
        RecipePlanner.Plan more = RecipePlanner.plan(stairs(), 7, Map.of("minecraft:oak_planks", 6L));
        assertEquals(2, more.crafts());
        assertEquals(12, more.actual());
        assertTrue(more.complete());
    }

    @Test
    void invalidCountsAndUnsupportedRecipeAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> RecipePlanner.plan(stairs(), 0, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> RecipePlanner.plan(stairs(), RecipePlanner.MAX_WANTED + 1, Map.of()));
        RecipeCandidate unsupported = new RecipeCandidate(2, "x", "minecraft:x", 1, "?", null, List.of());
        assertThrows(IllegalArgumentException.class, () -> RecipePlanner.plan(unsupported, 1, Map.of()));
    }

    @Test
    void availableMapIsNotMutated() {
        java.util.HashMap<String, Long> available = new java.util.HashMap<>(Map.of("minecraft:oak_planks", 10L));
        RecipePlanner.plan(stairs(), 4, available);
        assertEquals(10L, available.get("minecraft:oak_planks"));
    }
}
