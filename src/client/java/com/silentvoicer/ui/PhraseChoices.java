package com.silentvoicer.ui;

import com.silentvoicer.config.PhraseCategory;
import com.silentvoicer.config.WheelContext;
import com.silentvoicer.search.SearchText;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

final class PhraseChoices {
    private PhraseChoices() {
    }

    record Choice(String value, String description, ItemStack icon) {
        String label() {
            return icon == null ? "{" + value + "}  ·  " + description : description + "  ·  " + value;
        }
    }

    static boolean available(String key, WheelContext wheel, PhraseCategory category) {
        if (key.startsWith("player.") || key.startsWith("world.")) {
            return true;
        }
        if (wheel == WheelContext.INVENTORY) {
            return (category == PhraseCategory.ITEM && key.startsWith("item."))
                    || (category == PhraseCategory.RECIPE && key.startsWith("recipe."));
        }
        if (!key.startsWith("target.")) {
            return false;
        }
        return switch (category) {
            case TARGET, ENTITY -> true;
            case BLOCK -> !key.startsWith("target.same_kind:");
            default -> false;
        };
    }

    static String descriptionKey(String key) {
        return "screen.silentvoicer.variable." + key.split(":", 2)[0];
    }

    // Use the preview's ordered snapshot keys, including all 16 supported radii.
    static List<Choice> variables(Set<String> keys, WheelContext wheel, PhraseCategory category) {
        return keys.stream().filter(key -> available(key, wheel, category)).map(key -> {
            int colon = key.indexOf(':');
            String description = colon < 0 ? Component.translatable(descriptionKey(key)).getString()
                    : Component.translatable(descriptionKey(key), key.substring(colon + 1)).getString();
            return new Choice(key, description, null);
        }).toList();
    }

    static List<Choice> icons() {
        List<Choice> icons = new ArrayList<>();
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            if (!id.getNamespace().equals("minecraft")) {
                continue;
            }
            var item = BuiltInRegistries.ITEM.getValue(id);
            if (item != Items.AIR) {
                ItemStack stack = new ItemStack(item);
                icons.add(new Choice(id.toString(), stack.getHoverName().getString(), stack));
            }
        }
        icons.sort(Comparator.comparing(Choice::value));
        return icons;
    }

    static List<Choice> search(List<Choice> choices, String query) {
        if (SearchText.normalize(query).isEmpty()) {
            return choices;
        }
        record Match(Choice choice, int score) {}
        List<Match> matches = new ArrayList<>();
        for (Choice choice : choices) {
            String id = choice.value();
            String shortId = id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
            int score = SearchText.score(query, id, shortId, choice.description());
            if (score > 0) {
                matches.add(new Match(choice, score));
            }
        }
        return matches.stream().sorted(Comparator.comparingInt(Match::score).reversed())
                .map(Match::choice).toList();
    }
}
