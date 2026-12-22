package com.silentvoicer.template;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Immutable variable snapshot captured when the wheel opens. */
public final class TemplateVariables {
    private final Map<String, String> values;

    private TemplateVariables(Map<String, String> values) {
        this.values = Collections.unmodifiableMap(values);
    }

    /**
     * Captures the player's block position and, when present, the aimed block or entity.
     * The hit result must be the one from opening the wheel; nothing here is re-read later.
     */
    public static TemplateVariables capture(Player player, HitResult hitResult) {
        Map<String, String> values = new LinkedHashMap<>();
        BlockPos playerPos = player.blockPosition();
        values.put("player.x", Integer.toString(playerPos.getX()));
        values.put("player.y", Integer.toString(playerPos.getY()));
        values.put("player.z", Integer.toString(playerPos.getZ()));

        String targetName = "";
        String targetId = "";
        String targetKind = "";
        BlockPos targetPos = null;
        if (hitResult instanceof BlockHitResult blockHit && hitResult.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = player.level().getBlockState(pos);
            Block block = state.getBlock();
            targetPos = pos;
            targetName = block.getName().getString();
            targetId = BuiltInRegistries.BLOCK.getKey(block).toString();
            targetKind = Component.translatable("screen.silentvoicer.target_kind.block").getString();
        } else if (hitResult instanceof EntityHitResult entityHit && hitResult.getType() == HitResult.Type.ENTITY) {
            Entity entity = entityHit.getEntity();
            targetPos = entity.blockPosition();
            Component customName = entity.getCustomName();
            targetName = (customName != null ? customName : entity.getType().getDescription()).getString();
            targetId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
            targetKind = Component.translatable("screen.silentvoicer.target_kind.entity").getString();
        }
        values.put("target.name", targetName);
        values.put("target.id", targetId);
        values.put("target.kind", targetKind);
        values.put("target.x", targetPos == null ? "" : Integer.toString(targetPos.getX()));
        values.put("target.y", targetPos == null ? "" : Integer.toString(targetPos.getY()));
        values.put("target.z", targetPos == null ? "" : Integer.toString(targetPos.getZ()));
        return new TemplateVariables(values);
    }

    public Map<String, String> asMap() {
        return this.values;
    }
}
