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
    private final ItemStack hoveredItemSnapshot;

    private TemplateVariables(Map<String, String> values, ItemStack hoveredItem) {
        this.values = Collections.unmodifiableMap(values);
        this.hoveredItemSnapshot = hoveredItem == null ? ItemStack.EMPTY : hoveredItem.copy();
    }

    /** Captures player position and, when present, the aimed block or entity. */
    public static TemplateVariables capture(Player player, HitResult hitResult) {
        return capture(player, hitResult, ItemStack.EMPTY);
    }

    /** Captures all variable domains from the single opening moment. */
    public static TemplateVariables capture(Player player, HitResult hitResult, ItemStack hoveredStack) {
        Map<String, String> values = new LinkedHashMap<>();
        PlayerVariables.putInto(values, player);
        WorldVariables.putInto(values, player);
        TargetVariables.putInto(values, player, hitResult);
        ItemVariables.putInto(values, hoveredStack, player.level().registryAccess());
        return new TemplateVariables(values, hoveredStack);
    }

    public Map<String, String> asMap() {
        return this.values;
    }

    /** Adds recipe.* variables to a copy while preserving the opening-moment snapshot. */
    public TemplateVariables withValues(Map<String, String> extra) {
        var merged = new LinkedHashMap<String, String>(this.values);
        merged.putAll(extra);
        return new TemplateVariables(merged, this.hoveredItemSnapshot);
    }

    /** Read-only inventory snapshot for the vanilla item tooltip; EMPTY for the world wheel. */
    public ItemStack hoveredItemSnapshot() {
        return this.hoveredItemSnapshot;
    }
}
