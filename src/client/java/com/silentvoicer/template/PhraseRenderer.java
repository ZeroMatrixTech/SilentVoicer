package com.silentvoicer.template;

import com.silentvoicer.chat.CustomShareLinks;
import com.silentvoicer.config.CustomAction;
import com.silentvoicer.config.Phrase;
import net.minecraft.SharedConstants;

import java.util.HashMap;
import java.util.Map;

/** Renders a phrase template, resolving each custom action into its SVC marker. */
public final class PhraseRenderer {
    private PhraseRenderer() {
    }

    public static String render(Phrase phrase, TemplateVariables variables) {
        return render(phrase, variables.asMap());
    }

    public static String render(Phrase phrase, Map<String, String> variables) {
        String template = ColorCodes.translateAmpersand(phrase.template());
        if (phrase.customs().isEmpty()) {
            return TemplateRenderer.render(template, variables);
        }
        Map<String, String> values = new HashMap<>(variables);
        for (Map.Entry<String, CustomAction> entry : phrase.customs().entrySet()) {
            CustomAction action = entry.getValue();
            String name = TemplateRenderer.render(ColorCodes.translateAmpersand(action.name()), variables);
            String text = TemplateRenderer.render(ColorCodes.translateAmpersand(action.text()), variables);
            String hover = action.hover() == null ? null : TemplateRenderer.render(ColorCodes.translateAmpersand(action.hover()), variables);
            String problem = CustomShareLinks.validationProblem(name, text, hover);
            if (problem != null) {
                throw new IllegalArgumentException(problem);
            }
            String marker = CustomShareLinks.encode(name, text, hover);
            values.put("player.custom." + entry.getKey(), marker);
            values.put("target.custom." + entry.getKey(), marker);
            values.put("item.custom." + entry.getKey(), marker);
        }
        return TemplateRenderer.render(template, values);
    }

    /** Preview length with ordinary variable placeholders left unexpanded (send still checks the final text). */
    public static int staticPreviewLength(Phrase phrase) {
        return render(phrase, Map.of()).length();
    }

    public static boolean exceedsStaticLimit(Phrase phrase) {
        return staticPreviewLength(phrase) > SharedConstants.MAX_CHAT_LENGTH;
    }

}
