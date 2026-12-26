package com.silentvoicer.companion;

import com.silentvoicer.config.WheelContext;

import java.util.List;

/** Read-only, connection-scoped server text. Never merged into local configuration or templates. */
public final class ServerPhrases {
    private static volatile Snapshot current = new Snapshot(List.of(), List.of());

    private ServerPhrases() {
    }

    public record Option(String name, String text) {
    }

    public record Snapshot(List<Option> world, List<Option> inventory) {
        public Snapshot {
            world = List.copyOf(world);
            inventory = List.copyOf(inventory);
        }

        public boolean contains(String text) {
            for (Option option : this.world) {
                if (option.text().equals(text)) return true;
            }
            for (Option option : this.inventory) {
                if (option.text().equals(text)) return true;
            }
            return false;
        }

        public List<Option> forWheel(WheelContext context) {
            return switch (context) {
                case WORLD -> world;
                case INVENTORY -> inventory;
            };
        }

        public boolean isCurrent() {
            // The same content can occur after reconnecting to a different server.
            return this == current;
        }
    }

    public static Snapshot snapshot() {
        return current;
    }

    public static boolean contains(String text) {
        return current.contains(text);
    }

    public static void replace(List<Option> world, List<Option> inventory) {
        current = new Snapshot(world, inventory);
    }

    public static void clear() {
        replace(List.of(), List.of());
    }
}
