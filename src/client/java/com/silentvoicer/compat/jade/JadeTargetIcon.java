// Optional Jade integration: Jade by Snownee and contributors, licensed CC BY-NC-SA 4.0.
// Source and license: https://github.com/Snownee/Jade/blob/26.3-fabric/LICENSE.md
// This file only calls Jade's published plugin API; Silent Voicer does not bundle Jade code or assets.
package com.silentvoicer.compat.jade;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.lang.ref.WeakReference;
import java.util.UUID;

/** Jade-free wheel boundary. Only a recent pick result for exactly the opening target may be shown. */
public final class JadeTargetIcon {
    private static final long MAX_AGE_MS = 250;
    private static WeakReference<Level> level;
    private static Pick latest;

    private JadeTargetIcon() {
    }

    sealed interface Target permits BlockTarget, EntityTarget {
    }

    record BlockTarget(BlockPos position, BlockState state) implements Target {
        BlockTarget {
            position = position.immutable();
        }
    }

    record EntityTarget(int id, UUID uuid) implements Target {
        static EntityTarget of(Entity entity) {
            return new EntityTarget(entity.getId(), entity.getUUID());
        }
    }

    record Pick(Target target, ItemStack icon, long shownAt) {
        Pick {
            icon = icon.copyWithCount(1);
        }

        ItemStack forTarget(Target current, long now) {
            long age = now - this.shownAt;
            return age >= 0 && age <= MAX_AGE_MS && this.target.equals(current) ? this.icon.copy() : ItemStack.EMPTY;
        }
    }

    static void remember(Level world, Target target, ItemStack icon, long now) {
        level = new WeakReference<>(world);
        latest = icon.isEmpty() ? null : new Pick(target, icon, now);
    }

    static void clear() {
        latest = null;
        level = null;
    }

    /** Freeze once when opening a world wheel. Missing Jade, a miss, or an old view yields no icon. */
    public static ItemStack capture(Minecraft client) {
        if (latest == null || client == null || client.level == null || level.get() != client.level) {
            return ItemStack.EMPTY;
        }
        Target current = switch (client.hitResult) {
            case BlockHitResult block when block.getType() == HitResult.Type.BLOCK ->
                    new BlockTarget(block.getBlockPos(), client.level.getBlockState(block.getBlockPos()));
            case EntityHitResult entity when !entity.getEntity().isRemoved() -> EntityTarget.of(entity.getEntity());
            case null, default -> null;
        };
        return latest.forTarget(current, Util.getMillis());
    }
}
