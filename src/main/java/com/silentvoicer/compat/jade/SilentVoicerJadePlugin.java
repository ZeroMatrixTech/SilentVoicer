// Optional Jade integration: Jade by Snownee and contributors, licensed CC BY-NC-SA 4.0.
// Source and license: https://github.com/Snownee/Jade/blob/26.3-fabric/LICENSE.md
// This file only calls Jade's published plugin API; Silent Voicer does not bundle Jade code or assets.
package com.silentvoicer.compat.jade;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Jade may discover its plugin on either side. Only the client needs the optional HUD adapter. */
@WailaPlugin
public final class SilentVoicerJadePlugin implements IWailaPlugin {
    @Override
    @Environment(EnvType.CLIENT)
    public void registerClient(IWailaClientRegistration registration) {
        for (var plugin : FabricLoader.getInstance().getEntrypoints("silentvoicer_jade_client", IWailaPlugin.class)) {
            plugin.registerClient(registration);
        }
    }
}
