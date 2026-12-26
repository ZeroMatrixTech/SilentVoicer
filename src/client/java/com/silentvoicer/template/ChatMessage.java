package com.silentvoicer.template;

import com.silentvoicer.chat.StyledMessageLinks;
import net.minecraft.SharedConstants;

/** The preview and wheel check the same two limits. Only valid messages carry a wire value. */
public record ChatMessage(String wire, int length, Problem problem) {
    public enum Problem { NONE, EMPTY, RENDERED_TOO_LONG, ENCODED_TOO_LONG }

    public static ChatMessage prepare(String rendered) {
        if (ColorCodes.toPlainText(rendered).isBlank()) {
            return new ChatMessage(null, 0, Problem.EMPTY);
        }
        if (rendered.length() > SharedConstants.MAX_CHAT_LENGTH) {
            return new ChatMessage(null, rendered.length(), Problem.RENDERED_TOO_LONG);
        }
        String wire = StyledMessageLinks.encodeIfStyled(rendered);
        if (wire.length() > SharedConstants.MAX_CHAT_LENGTH) {
            return new ChatMessage(null, wire.length(), Problem.ENCODED_TOO_LONG);
        }
        return new ChatMessage(wire, wire.length(), Problem.NONE);
    }

    public boolean canSend() {
        return problem == Problem.NONE;
    }
}
