package com.silentvoicer.template;

import com.silentvoicer.chat.TargetShareLinks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.Map;

/** World target variables captured from the hit result when the wheel opens. */
final class TargetVariables {
    private TargetVariables() {
    }

    static void putInto(Map<String, String> values, Player player, HitResult hitResult) {
        String targetName = "";
        String targetId = "";
        String targetKind = "";
        String targetGeneral = "";
        BlockPos targetPos = null;
        boolean targetHasCollision = false;
        if (hitResult instanceof BlockHitResult blockHit && hitResult.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = player.level().getBlockState(pos);
            Block block = state.getBlock();
            targetPos = pos;
            targetHasCollision = !CollisionContext.empty().getCollisionShape(state, player.level(), pos).isEmpty();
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
        values.put("target.landing", targetPos == null ? "" : landingCoordinates(targetPos, targetHasCollision));
        values.put("target.general", targetGeneral);
        boolean hasLivingTarget = hitResult instanceof EntityHitResult eh && eh.getEntity() instanceof LivingEntity;
        for (int radius = 1; radius <= 16; radius++) {
            values.put("target.same_kind:" + radius, hasLivingTarget
                    ? Integer.toString(sameKindCount(player, ((EntityHitResult) hitResult).getEntity(), radius)) : "");
        }
    }

    private static int sameKindCount(Player player, Entity target, int radius) {
        double r2 = (double) radius * radius;
        return player.level().getEntities(target, target.getBoundingBox().inflate(radius),
                entity -> entity instanceof LivingEntity && entity.getType() == target.getType()
                        && entity != target && entity.distanceToSqr(target) <= r2).size();
    }

    /** Space-separated landing coordinates: one block higher only for collidable block targets. */
    static String landingCoordinates(BlockPos pos, boolean hasCollision) {
        return pos.getX() + " " + (pos.getY() + (hasCollision ? 1 : 0)) + " " + pos.getZ();
    }
}
