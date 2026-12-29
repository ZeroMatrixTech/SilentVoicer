// Optional Jade integration: Jade by Snownee and contributors, licensed CC BY-NC-SA 4.0.
// Source and license: https://github.com/Snownee/Jade/blob/26.3-fabric/LICENSE.md
// This file only calls Jade's published plugin API; Silent Voicer does not bundle Jade code or assets.
package com.silentvoicer.compat.jade;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.config.IWailaConfig;

/** Loaded only from Jade's client registration. No data providers or server requests. */
public final class JadeClientPlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        // Observe what Jade actually drew. Do not change whether its own HUD renders.
        registration.addAfterRenderCallback((root, animation, graphics, target) -> remember(target));
    }

    private static void remember(Accessor<?> target) {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() != null || client.level == null || client.player == null
                || target.getLevel() != client.level || target.getPlayer() != client.player
                || !IWailaConfig.get().overlay().shouldShowIcon()) {
            JadeTargetIcon.clear();
            return;
        }
        JadeTargetIcon.Target key = switch (target) {
            case BlockAccessor block -> new JadeTargetIcon.BlockTarget(block.getPosition(), block.getBlockState());
            case EntityAccessor entity -> JadeTargetIcon.EntityTarget.of(entity.getEntity());
            default -> null;
        };
        if (key == null) {
            JadeTargetIcon.clear();
            return;
        }
        JadeTargetIcon.remember(client.level, key, target.getPickedResult(), Util.getMillis());
    }
}
