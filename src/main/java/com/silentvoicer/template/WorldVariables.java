package com.silentvoicer.template;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.Map;

/** World-level environment variables sampled from the player's dimension at wheel-open time. */
final class WorldVariables {
    private static final long TICKS_PER_DAY = 24_000L;

    private WorldVariables() {
    }

    static void putInto(Map<String, String> values, Player player) {
        long time = player.level().getDefaultClockTime();
        long day = Math.floorDiv(time, TICKS_PER_DAY) + 1;
        String clock = clock(time);
        values.put("world.time", Component.translatable("screen.silentvoicer.world.time", Long.toString(day), clock).getString());
        values.put("world.day", Long.toString(day));
        values.put("world.clock", clock);
        String weather;
        if (player.level().isThundering()) {
            weather = Component.translatable("screen.silentvoicer.weather.thunder").getString();
        } else if (player.level().isRaining()) {
            weather = Component.translatable("screen.silentvoicer.weather.rain").getString();
        } else {
            weather = Component.translatable("screen.silentvoicer.weather.clear").getString();
        }
        values.put("world.weather", weather);
    }

    /** 24-hour clock where tick 0 is Minecraft's 06:00. */
    static String clock(long clockTicks) {
        long inDay = Math.floorMod(clockTicks, TICKS_PER_DAY);
        int minutes = (int) (((inDay + 6000L) % TICKS_PER_DAY) * 24L * 60L / TICKS_PER_DAY);
        return String.format(java.util.Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60);
    }
}
