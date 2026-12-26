package com.silentvoicer.compat.jei;

import com.silentvoicer.SilentVoicerClient;
import net.minecraft.resources.Identifier;

import java.util.Optional;
import java.util.function.Supplier;

/** Safe to load without JEI. Only its optional plugin installs a live query, never a cached stack. */
public final class JeiRecipeLookup {
    private static volatile Supplier<Optional<Identifier>> lookup = Optional::empty;

    private JeiRecipeLookup() {}

    static void attach(Supplier<Optional<Identifier>> source) {
        lookup = source;
    }

    static void detach() {
        lookup = Optional::empty;
    }

    /** Called only by the explicit inventory shortcut. Leave the key unhandled if JEI cannot answer. */
    public static Optional<Identifier> hoveredItemId() {
        try {
            return lookup.get();
        } catch (LinkageError | RuntimeException unavailable) {
            detach();
            SilentVoicerClient.LOGGER.warn("JEI item lookup unavailable until the next runtime reload.", unavailable);
            return Optional.empty();
        }
    }
}
