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
        for (String customId : phrase.referencedCustomIds()) {
            CustomAction action = phrase.customs().get(customId);
            if (action == null) {
                continue;
            }
            String name = TemplateRenderer.render(ColorCodes.translateAmpersand(action.name()), variables);
            String text = TemplateRenderer.render(ColorCodes.translateAmpersand(action.text()), variables);
            String hover = action.hover() == null ? null : TemplateRenderer.render(ColorCodes.translateAmpersand(action.hover()), variables);
            String problem = CustomShareLinks.validationProblem(name, text, hover);
            if (problem != null) {
                throw new IllegalArgumentException(problem);
            }
            String marker = CustomShareLinks.encode(name, text, hover);
            values.put("player.custom." + customId, marker);
            values.put("target.custom." + customId, marker);
            values.put("item.custom." + customId, marker);
        }
        return TemplateRenderer.render(template, values);
    }

    /** Preview length with ordinary variable placeholders left unexpanded (send still checks the final text). */
    public static int staticPreviewLength(Phrase phrase) {
        String rendered = render(phrase, Map.of());
        // A placeholder's literal spelling is not a sample value to compress.
        return phrase.template().contains("{") ? rendered.length() : ChatMessage.prepare(rendered).length();
    }

    public static boolean exceedsStaticLimit(Phrase phrase) {
        return staticPreviewLength(phrase) > SharedConstants.MAX_CHAT_LENGTH;
    }

}
