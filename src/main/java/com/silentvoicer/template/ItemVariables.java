package com.silentvoicer.template;

import com.silentvoicer.chat.ItemShareLinks;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Inventory item variables captured from a copy of the hovered stack. */
final class ItemVariables {
    private static final String[] ITEM_VARIABLE_KEYS = {
            "item.name", "item.id", "item.count", "item.custom_name",
            "item.damage", "item.max_damage", "item.enchantments", "item.general", "item.link"
    };

    private ItemVariables() {
    }

    static void putInto(Map<String, String> values, ItemStack hoveredStack, HolderLookup.Provider registries) {
        ItemStack stack = hoveredStack == null ? ItemStack.EMPTY : hoveredStack.copy();
        if (stack.isEmpty()) {
            for (String key : ITEM_VARIABLE_KEYS) {
                values.put(key, "");
            }
            return;
        }
        values.put("item.name", stack.getHoverName().getString());
        values.put("item.id", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        values.put("item.count", Integer.toString(stack.getCount()));
        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        values.put("item.custom_name", customName == null ? "" : customName.getString());
        int maxDamage = stack.getMaxDamage();
        values.put("item.max_damage", maxDamage > 0 ? Integer.toString(maxDamage) : "");
        values.put("item.damage", maxDamage > 0 ? Integer.toString(stack.getDamageValue()) : "");
        values.put("item.enchantments", enchantmentsText(stack));
        values.put("item.general", ItemShareLinks.encode(stack, registries));
        values.put("item.link", ItemShareLinks.encodeLink(stack, registries));
    }

    private static String enchantmentsText(ItemStack stack) {
        Map<Holder<Enchantment>, Integer> merged = new LinkedHashMap<>();
        ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored != null) {
            for (var entry : stored.entrySet()) {
                merged.merge(entry.getKey(), entry.getIntValue(), Math::max);
            }
        }
        ItemEnchantments applied = stack.get(DataComponents.ENCHANTMENTS);
        if (applied != null) {
            for (var entry : applied.entrySet()) {
                merged.merge(entry.getKey(), entry.getIntValue(), Math::max);
            }
        }
        if (merged.isEmpty()) {
            return "";
        }
        List<Component> names = new ArrayList<>(merged.size());
        for (var entry : merged.entrySet()) {
            names.add(Enchantment.getFullname(entry.getKey(), entry.getValue()));
        }
        names.sort(Comparator.comparing(Component::getString));
        String separator = Component.translatable("screen.silentvoicer.item_enchantment_separator").getString();
        StringBuilder text = new StringBuilder();
        for (Component name : names) {
            if (!text.isEmpty()) {
                text.append(separator);
            }
            text.append(name.getString());
        }
        return text.toString();
    }
}
