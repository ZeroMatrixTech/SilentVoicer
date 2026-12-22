package com.silentvoicer.template;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Immutable snapshot of all template variables captured when the wheel opens. */
public final class TemplateVariables {
    private final Map<String, String> values;

    private TemplateVariables(Map<String, String> values) {
        this.values = Collections.unmodifiableMap(values);
    }

    /** Captures player position and, when present, the aimed block or entity. */
    public static TemplateVariables capture(Player player, HitResult hitResult) {
        return capture(player, hitResult, ItemStack.EMPTY);
    }

    /** Captures all variable domains from the single opening moment. */
    public static TemplateVariables capture(Player player, HitResult hitResult, ItemStack hoveredStack) {
        Map<String, String> values = new LinkedHashMap<>();
        PlayerVariables.putInto(values, player);
        TargetVariables.putInto(values, player, hitResult);
        ItemVariables.putInto(values, hoveredStack, player.level().registryAccess());
        return new TemplateVariables(values);
    }

    public Map<String, String> asMap() {
        return this.values;
    }
}
