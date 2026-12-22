package com.silentvoicer.template;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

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
    }
}
