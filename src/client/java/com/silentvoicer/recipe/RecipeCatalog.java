package com.silentvoicer.recipe;

import com.silentvoicer.search.PinyinText;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Reads all recipe displays known to the client recipe book into searchable candidates. */
public final class RecipeCatalog {
    private RecipeCatalog() {
    }

    public static List<RecipeCandidate> all(ClientRecipeBook book, ContextMap context) {
        LinkedHashMap<RecipeDisplayId, RecipeDisplayEntry> unique = new LinkedHashMap<>();
        for (var collection : book.getCollections()) {
            for (RecipeDisplayEntry entry : collection.getRecipes()) {
                unique.putIfAbsent(entry.id(), entry);
            }
        }
        List<RecipeCandidate> candidates = new ArrayList<>();
        for (RecipeDisplayEntry entry : unique.values()) {
            RecipeCandidate candidate = convert(entry, context);
            if (candidate != null) {
                candidates.add(candidate);
            }
        }
        return List.copyOf(candidates);
    }

    private static RecipeCandidate convert(RecipeDisplayEntry entry, ContextMap context) {
        List<ItemStack> results = entry.resultItems(context);
        if (results.isEmpty() || results.getFirst().isEmpty()) {
            return null;
        }
        ItemStack first = results.getFirst();
        String resultName = first.getHoverName().getString();
        String resultId = BuiltInRegistries.ITEM.getKey(first.getItem()).toString();
        String station = stationName(entry.display(), context);
        List<RecipeCandidate.Requirement> requirements = requirements(entry.display(), context);
        Set<String> terms = new LinkedHashSet<>();
        terms.add(resultName);
        terms.add(resultId);
        String path = BuiltInRegistries.ITEM.getKey(first.getItem()).getPath();
        terms.add(path);
        terms.add(path.replace('_', ' '));
        String pinyin = PinyinText.full(resultName);
        terms.add(pinyin);
        terms.add(PinyinText.initials(resultName));
        for (ItemStack result : results) {
            terms.add(result.getHoverName().getString());
            terms.add(BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
        }
        return new RecipeCandidate(entry.id().index(), resultName, resultId, first.getCount(),
                station, requirements, List.copyOf(terms));
    }

    private static String stationName(RecipeDisplay display, ContextMap context) {
        List<ItemStack> stations = display.craftingStation().resolveForStacks(context);
        if (stations.isEmpty() || stations.getFirst().isEmpty()) {
            return Component.translatable("screen.silentvoicer.recipe.no_station").getString();
        }
        return stations.getFirst().getHoverName().getString();
    }

    /** Multi-item tags use their localized tag label; single-item tags and unknown tags keep the item name(s). */
    private static String requirementLabel(SlotDisplay slot, Set<String> ids, Set<String> names) {
        if (slot instanceof SlotDisplay.TagSlotDisplay tagged && ids.size() > 1) {
            var tag = tagged.tag().unwrapKey();
            if (tag.isPresent()) {
                String key = tagLabelKey(tag.get().location().toString());
                if (Language.getInstance().has(key)) {
                    return Component.translatable(key).getString();
                }
            }
        }
        return String.join("/", names);
    }

    static String tagLabelKey(String tagId) {
        return "tag.silentvoicer.item." + tagId.replace(':', '.');
    }

    /** null = this display type has no known way to read direct ingredients. */
    private static List<RecipeCandidate.Requirement> requirements(RecipeDisplay display, ContextMap context) {
        List<SlotDisplay> slots;
        if (display instanceof ShapedCraftingRecipeDisplay shaped) {
            slots = shaped.ingredients();
        } else if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
            slots = shapeless.ingredients();
        } else if (display instanceof FurnaceRecipeDisplay furnace) {
            slots = List.of(furnace.ingredient());
        } else if (display instanceof StonecutterRecipeDisplay stonecutter) {
            slots = List.of(stonecutter.input());
        } else if (display instanceof SmithingRecipeDisplay smithing) {
            slots = List.of(smithing.template(), smithing.base(), smithing.addition());
        } else {
            return null;
        }
        List<RecipeCandidate.Requirement> result = new ArrayList<>();
        for (SlotDisplay slot : slots) {
            List<ItemStack> candidates = slot.resolveForStacks(context).stream()
                    .filter(stack -> !stack.isEmpty()).toList();
            if (candidates.isEmpty()) {
                continue;
            }
            LinkedHashSet<String> ids = new LinkedHashSet<>();
            LinkedHashSet<String> names = new LinkedHashSet<>();
            long perCraft = 1;
            for (ItemStack candidate : candidates) {
                ids.add(BuiltInRegistries.ITEM.getKey(candidate.getItem()).toString());
                names.add(candidate.getHoverName().getString());
                perCraft = Math.max(perCraft, candidate.getCount());
            }
            result.add(new RecipeCandidate.Requirement(requirementLabel(slot, ids, names),
                    List.copyOf(ids), perCraft));
        }
        return List.copyOf(result);
    }
}
