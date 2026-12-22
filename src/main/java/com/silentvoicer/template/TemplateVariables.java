package com.silentvoicer.template;

import net.minecraft.core.BlockPos;
import com.silentvoicer.chat.ItemShareLinks;
import com.silentvoicer.chat.TargetShareLinks;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Immutable variable snapshot captured when the wheel opens. */
public final class TemplateVariables {
    private static final String[] ITEM_VARIABLE_KEYS = {
            "item.name", "item.id", "item.count", "item.custom_name",
            "item.damage", "item.max_damage", "item.enchantments", "item.general"
    };

    private final Map<String, String> values;

    private TemplateVariables(Map<String, String> values) {
        this.values = Collections.unmodifiableMap(values);
    }

    /**
     * Captures the player's block position and, when present, the aimed block or entity.
     * The hit result must be the one from opening the wheel; nothing here is re-read later.
     */
    public static TemplateVariables capture(Player player, HitResult hitResult) {
        return capture(player, hitResult, ItemStack.EMPTY);
    }

    public static TemplateVariables capture(Player player, HitResult hitResult, ItemStack hoveredStack) {
        Map<String, String> values = new LinkedHashMap<>();
        BlockPos playerPos = player.blockPosition();
        values.put("player.x", Integer.toString(playerPos.getX()));
        values.put("player.y", Integer.toString(playerPos.getY()));
        values.put("player.z", Integer.toString(playerPos.getZ()));

        String targetName = "";
        String targetId = "";
        String targetKind = "";
        String targetGeneral = "";
        BlockPos targetPos = null;
        if (hitResult instanceof BlockHitResult blockHit && hitResult.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = player.level().getBlockState(pos);
            Block block = state.getBlock();
            targetPos = pos;
            targetName = block.getName().getString();
            targetId = BuiltInRegistries.BLOCK.getKey(block).toString();
            targetKind = Component.translatable("screen.silentvoicer.target_kind.block").getString();
            targetGeneral = TargetShareLinks.encodeBlock(targetId, targetName);
        } else if (hitResult instanceof EntityHitResult entityHit && hitResult.getType() == HitResult.Type.ENTITY) {
            Entity entity = entityHit.getEntity();
            targetPos = entity.blockPosition();
            Component customName = entity.getCustomName();
            targetName = (customName != null ? customName : entity.getType().getDescription()).getString();
            targetId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
            targetKind = Component.translatable("screen.silentvoicer.target_kind.entity").getString();
            if (entity instanceof LivingEntity living) {
                targetGeneral = TargetShareLinks.encodeEntity(targetId, targetName, living.getHealth(), living.getMaxHealth());
            } else {
                targetGeneral = TargetShareLinks.encodeEntity(targetId, targetName, null, null);
            }
        }
        values.put("target.name", targetName);
        values.put("target.id", targetId);
        values.put("target.kind", targetKind);
        values.put("target.x", targetPos == null ? "" : Integer.toString(targetPos.getX()));
        values.put("target.y", targetPos == null ? "" : Integer.toString(targetPos.getY()));
        values.put("target.z", targetPos == null ? "" : Integer.toString(targetPos.getZ()));
        values.put("target.general", targetGeneral);
        captureItem(values, hoveredStack, player.level().registryAccess());
        return new TemplateVariables(values);
    }

    /** Captures a copy of the hovered stack so later inventory changes cannot affect the wheel. */
    static void captureItem(Map<String, String> values, ItemStack hoveredStack, HolderLookup.Provider registries) {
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

    public Map<String, String> asMap() {
        return this.values;
    }
}
