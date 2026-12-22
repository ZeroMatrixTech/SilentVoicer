package com.silentvoicer.template;

import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TemplateVariablesItemTest {
    @Test
    void noItemLeavesEveryItemVariableEmpty() {
        Map<String, String> values = new HashMap<>();
        TemplateVariables.captureItem(values, ItemStack.EMPTY, null);
        for (String key : new String[]{"name", "id", "count", "custom_name", "damage", "max_damage", "enchantments", "general"}) {
            assertEquals("", values.get("item." + key), key);
        }
    }
}
