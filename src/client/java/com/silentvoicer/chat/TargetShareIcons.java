package com.silentvoicer.chat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

/** Optional client-side icons for shared targets; a missing icon never blocks the tooltip. */
public final class TargetShareIcons {
    private TargetShareIcons() {
    }

    public static Component iconFor(TargetShareLinks.Snapshot snapshot) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return null;
        }
        ItemStack iconStack = iconStack(snapshot);
        if (iconStack.isEmpty()) {
            return null;
        }
        try {
            ItemStackRenderState renderState = new ItemStackRenderState();
            client.getItemModelResolver().updateForTopItem(renderState, iconStack, ItemDisplayContext.GUI,
                    client.level, null, 0);
            if (renderState.isEmpty()) {
                return null;
            }
            Material.Baked material = renderState.pickParticleMaterial(RandomSource.create(0L));
            if (material == null) {
                return null;
            }
            TextureAtlasSprite sprite = material.sprite();
            return Component.object(new AtlasSprite(toAtlasId(sprite.atlasLocation()), sprite.contents().name()));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Object-component atlases use keys (minecraft:blocks), while TextureAtlasSprite still exposes old texture paths. */
    static Identifier toAtlasId(Identifier atlasLocation) {
        if (atlasLocation.equals(TextureAtlas.LOCATION_BLOCKS)) {
            return AtlasIds.BLOCKS;
        }
        if (atlasLocation.equals(TextureAtlas.LOCATION_ITEMS)) {
            return AtlasIds.ITEMS;
        }
        if (atlasLocation.equals(TextureAtlas.LOCATION_PARTICLES)) {
            return AtlasIds.PARTICLES;
        }
        return atlasLocation;
    }

    private static ItemStack iconStack(TargetShareLinks.Snapshot snapshot) {
        Identifier id = Identifier.tryParse(snapshot.id());
        if (id == null) {
            return ItemStack.EMPTY;
        }
        if ("block".equals(snapshot.kind())) {
            Block block = BuiltInRegistries.BLOCK.getValue(id);
            return block == null ? ItemStack.EMPTY : block.asItem().getDefaultInstance();
        }
        if ("entity".equals(snapshot.kind())) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
            if (type == null) {
                return ItemStack.EMPTY;
            }
            Optional<Holder<net.minecraft.world.item.Item>> egg = SpawnEggItem.byId(type);
            return egg.map(holder -> new ItemStack(holder)).orElse(ItemStack.EMPTY);
        }
        return ItemStack.EMPTY;
    }
}
