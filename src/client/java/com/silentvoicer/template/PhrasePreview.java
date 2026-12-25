package com.silentvoicer.template;

import com.silentvoicer.chat.ItemShareLinks;
import com.silentvoicer.chat.TargetShareLinks;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.Map;

/** Deterministic fake snapshot used only by the editor preview; never reads live world state. */
public final class PhrasePreview {
    private PhrasePreview() {
    }

    public static Map<String, String> variables(Minecraft client) {
        Map<String, String> v = new LinkedHashMap<>();
        v.put("player.x", "-128");
        v.put("player.y", "70");
        v.put("player.z", "256");
        v.put("player.health", "18");
        v.put("player.health_all", "18/20");
        v.put("player.hunger", "17");
        v.put("player.hunger_all", "17/20");
        v.put("player.armor", "7");
        v.put("player.dimension", "minecraft:overworld");
        v.put("player.biome", Component.translatable("biome.minecraft.plains").getString());
        v.put("world.time", Component.translatable("screen.silentvoicer.world.time", "12", "08:30").getString());
        v.put("world.day", "12");
        v.put("world.clock", "08:30");
        v.put("world.weather", Component.translatable("screen.silentvoicer.weather.clear").getString());
        String sampleTargetName = new ItemStack(Items.GRASS_BLOCK).getHoverName().getString();
        v.put("target.name", sampleTargetName);
        v.put("target.id", "minecraft:grass_block");
        v.put("target.kind", Component.translatable("screen.silentvoicer.target_kind.block").getString());
        v.put("target.x", "-127");
        v.put("target.y", "69");
        v.put("target.z", "256");
        v.put("target.landing", "-127 70 256");
        v.put("target.general", TargetShareLinks.encodeBlock("minecraft:grass_block", sampleTargetName));
        for (int radius = 1; radius <= 16; radius++) {
            v.put("target.same_kind:" + radius, "4");
        }
        ItemStack sample = new ItemStack(Items.OAK_PLANKS, 32);
        v.put("item.name", sample.getHoverName().getString());
        v.put("item.id", "minecraft:oak_planks");
        v.put("item.count", "32");
        v.put("item.custom_name", "");
        v.put("item.max_damage", "");
        v.put("item.damage", "");
        v.put("item.enchantments", "");
        if (client != null && client.level != null) {
            var registries = client.level.registryAccess();
            v.put("item.general", ItemShareLinks.encode(sample, registries));
            v.put("item.link", ItemShareLinks.encodeLink(sample, registries));
        } else {
            v.put("item.general", "");
            v.put("item.link", "");
        }
        v.put("recipe.result.name", new ItemStack(Items.OAK_STAIRS).getHoverName().getString());
        v.put("recipe.result.id", "minecraft:oak_stairs");
        v.put("recipe.result.count", "6");
        v.put("recipe.station", new ItemStack(Items.CRAFTING_TABLE).getHoverName().getString());
        v.put("recipe.wanted", "4");
        v.put("recipe.crafts", "1");
        v.put("recipe.actual", "6");
        v.put("recipe.missing", Component.translatable("screen.silentvoicer.recipe.missing", sample.getHoverName().getString() + "x2").getString());
        return v;
    }
}
