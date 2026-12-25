package com.silentvoicer.ui;

import com.silentvoicer.config.Phrase;
import com.silentvoicer.config.WheelContext;
import com.silentvoicer.template.TemplateVariables;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Exercise the real inventory overlay hit testing and rendering of a frozen phrase, without a window. */
public final class WheelClicks {
    private static WheelScreen open(String template, Consumer<String> sender) throws Exception {
        var ctor = TemplateVariables.class.getDeclaredConstructor(Map.class, ItemStack.class);
        ctor.setAccessible(true);
        var snapshot = ctor.newInstance(Map.of("item.name", "苹果"), ItemStack.EMPTY);
        var wheel = new WheelScreen(null, WheelContext.INVENTORY,
                List.of(new Phrase("share", "minecraft:paper", template)), snapshot, true,
                new WheelScreen.Environment(null, null, 20, sender));
        wheel.startOverlay(854, 504);
        return wheel;
    }

    public static void cancel(Consumer<String> sender) throws Exception {
        var wheel = open("never send", sender);
        wheel.mouseClicked(new MouseButtonEvent(317, 298, new MouseButtonInfo(3, 0)), false);
        wheel.mouseClicked(new MouseButtonEvent(427, 252, new MouseButtonInfo(1, 0)), false);
        wheel.mouseClicked(new MouseButtonEvent(381, 362, new MouseButtonInfo(1, 0)), false);
    }

    public static void select(String template, Consumer<String> sender) throws Exception {
        var wheel = open(template, sender);
        var click = new MouseButtonEvent(317, 298, new MouseButtonInfo(1, 0));
        wheel.mouseClicked(click, false);
        wheel.mouseReleased(click);
        wheel.mouseClicked(click, true);
    }
}
