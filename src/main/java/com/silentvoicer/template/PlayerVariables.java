package com.silentvoicer.template;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;

/** Player-position variables captured when the wheel opens. */
final class PlayerVariables {
    private PlayerVariables() {
    }

    static void putInto(Map<String, String> values, Player player) {
        BlockPos pos = player.blockPosition();
        values.put("player.x", Integer.toString(pos.getX()));
        values.put("player.y", Integer.toString(pos.getY()));
        values.put("player.z", Integer.toString(pos.getZ()));
        float health = player.getHealth();
        float maxHealth = player.getMaxHealth();
        values.put("player.health", number(health));
        values.put("player.health_all", number(health) + "/" + number(maxHealth));
        int hunger = player.getFoodData().getFoodLevel();
        values.put("player.hunger", Integer.toString(hunger));
        values.put("player.hunger_all", hunger + "/20");
        values.put("player.armor", Integer.toString((int) Math.floor(player.getAttributeValue(Attributes.ARMOR))));
        values.put("player.dimension", player.level().dimension().identifier().toString());
        Holder<Biome> biome = player.level().getBiome(pos);
        String biomeId = biome.unwrapKey().map(key -> key.identifier().toString()).orElse("");
        String biomeName = biomeId.isEmpty() ? "" : Component.translatable("biome." + biomeId.replace(':', '.')).getString();
        values.put("player.biome", biomeName.equals("biome." + biomeId.replace(':', '.')) ? biomeId : biomeName);
    }

    static String number(float value) {
        if (value == (long) value) {
            return Long.toString((long) value);
        }
        return new BigDecimal(Float.toString(value)).stripTrailingZeros().toPlainString();
    }
}
