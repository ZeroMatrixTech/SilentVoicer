package com.silentvoicer.recipe;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.LinkedHashMap;
import java.util.Map;

/** Counts the 36 non-equipment inventory stacks and optionally container contents. */
public final class InventoryCounter {
    private static final int MAX_DEPTH = 16;
    private static final int MAX_STACKS = 4096;

    private InventoryCounter() {
    }

    public record Options(boolean countContainers, boolean fullSearch) {
        public static final Options DEFAULT = new Options(true, false);
    }

    public record Counts(Map<String, Long> byItemId, boolean truncated) {
        public long get(String itemId) {
            return this.byItemId.getOrDefault(itemId, 0L);
        }
    }

    public static Counts count(Player player, Options options) {
        return countStacks(player.getInventory().getNonEquipmentItems(), options);
    }

    public static Counts countStacks(Iterable<ItemStack> stacks, Options options) {
        LinkedHashMap<String, Long> counts = new LinkedHashMap<>();
        Counter counter = new Counter(counts, options);
        for (ItemStack stack : stacks) {
            counter.add(stack, 1, true);
        }
        return new Counts(Map.copyOf(counts), counter.truncated);
    }

    private static final class Counter {
        final Map<String, Long> counts;
        final Options options;
        int visited;
        boolean truncated;

        Counter(Map<String, Long> counts, Options options) {
            this.counts = counts;
            this.options = options;
        }

        void add(ItemStack stack, int depth, boolean topLevel) {
            if (stack.isEmpty()) {
                return;
            }
            if (this.visited++ >= MAX_STACKS) {
                this.truncated = true;
                return;
            }
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            try {
                this.counts.merge(id, (long) stack.getCount(), Math::addExact);
            } catch (ArithmeticException e) {
                this.counts.put(id, Long.MAX_VALUE);
                this.truncated = true;
            }
            if (!this.options.countContainers()) {
                return;
            }
            if (depth >= MAX_DEPTH) {
                if (hasContainerContents(stack)) {
                    this.truncated = true;
                }
                return;
            }
            ItemContainerContents container = stack.get(DataComponents.CONTAINER);
            if (container != null) {
                container.nonEmptyItemCopyStream().forEach(child -> this.addChild(child, depth));
            }
            BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
            if (bundle != null) {
                bundle.itemCopies().forEach(child -> this.addChild(child, depth));
            }
        }

        private void addChild(ItemStack child, int parentDepth) {
            if (!this.options.fullSearch() || parentDepth >= MAX_DEPTH) {
                // Direct contents still count; nested container contents do not unless full search is on.
                if (!this.options.fullSearch()) {
                    this.addShallow(child);
                } else {
                    this.truncated = true;
                }
                return;
            }
            this.add(child, parentDepth + 1, false);
        }

        private void addShallow(ItemStack stack) {
            if (stack.isEmpty()) {
                return;
            }
            if (this.visited++ >= MAX_STACKS) {
                this.truncated = true;
                return;
            }
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            this.counts.merge(id, (long) stack.getCount(), (a, b) -> {
                try {
                    return Math.addExact(a, b);
                } catch (ArithmeticException e) {
                    this.truncated = true;
                    return Long.MAX_VALUE;
                }
            });
        }
    }

    private static boolean hasContainerContents(ItemStack stack) {
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null && !container.nonEmptyItems().iterator().hasNext()) {
            return false;
        }
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        return (container != null || (bundle != null && !bundle.isEmpty()));
    }
}
