package com.silentvoicer.recipe;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pure direct-ingredient shortage calculation for one selected recipe and target output count. */
public final class RecipePlanner {
    public static final long MAX_WANTED = 1_000_000L;

    private RecipePlanner() {
    }

    public record Missing(String label, List<String> candidateItemIds, long amount) {
        public Missing {
            candidateItemIds = List.copyOf(candidateItemIds);
        }
    }

    public record Plan(RecipeCandidate candidate, long wanted, long crafts, long actual, List<Missing> missing) {
        public boolean complete() {
            return this.missing.isEmpty();
        }

        public Map<String, String> variables() {
            Map<String, String> result = new LinkedHashMap<>();
            result.put("recipe.result.name", this.candidate.resultName());
            result.put("recipe.result.id", this.candidate.resultId());
            result.put("recipe.result.count", Long.toString(this.candidate.resultCount()));
            result.put("recipe.station", this.candidate.stationName());
            result.put("recipe.wanted", Long.toString(this.wanted));
            result.put("recipe.crafts", Long.toString(this.crafts));
            result.put("recipe.actual", Long.toString(this.actual));
            result.put("recipe.missing", missingText(this));
            return result;
        }
    }

    public static Plan plan(RecipeCandidate candidate, long wanted, Map<String, Long> available) {
        if (candidate == null || !candidate.canCalculate()) {
            throw new IllegalArgumentException("Recipe cannot be calculated");
        }
        if (wanted < 1 || wanted > MAX_WANTED) {
            throw new IllegalArgumentException("Wanted count must be between 1 and " + MAX_WANTED);
        }
        long perCraft = candidate.resultCount();
        if (perCraft < 1) {
            throw new IllegalArgumentException("Recipe result count is invalid");
        }
        long crafts = wanted / perCraft + (wanted % perCraft == 0 ? 0 : 1);
        long actual;
        try {
            actual = Math.multiplyExact(crafts, perCraft);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Recipe amount is too large", e);
        }
        Map<String, Long> remaining = new LinkedHashMap<>(available == null ? Map.of() : available);
        Map<String, Long> missingByKey = new LinkedHashMap<>();
        Map<String, RecipeCandidate.Requirement> requirementByKey = new LinkedHashMap<>();
        for (RecipeCandidate.Requirement requirement : candidate.requirements()) {
            long need;
            try {
                need = Math.multiplyExact(requirement.perCraft(), crafts);
            } catch (ArithmeticException e) {
                throw new IllegalArgumentException("Recipe requirement is too large", e);
            }
            long have = 0;
            for (String itemId : requirement.candidateItemIds()) {
                long count = remaining.getOrDefault(itemId, 0L);
                have += count;
            }
            long consume = Math.min(have, need);
            for (String itemId : requirement.candidateItemIds()) {
                if (consume <= 0) {
                    break;
                }
                long count = remaining.getOrDefault(itemId, 0L);
                long take = Math.min(count, consume);
                remaining.put(itemId, count - take);
                consume -= take;
            }
            long shortfall = need - Math.min(have, need);
            if (shortfall > 0) {
                String key = String.join("|", requirement.candidateItemIds());
                requirementByKey.putIfAbsent(key, requirement);
                missingByKey.merge(key, shortfall, (a, b) -> {
                    try {
                        return Math.addExact(a, b);
                    } catch (ArithmeticException e) {
                        throw new IllegalArgumentException("Recipe shortage is too large", e);
                    }
                });
            }
        }
        List<Missing> missing = new ArrayList<>();
        for (Map.Entry<String, Long> entry : missingByKey.entrySet()) {
            RecipeCandidate.Requirement requirement = requirementByKey.get(entry.getKey());
            missing.add(new Missing(requirement.label(), requirement.candidateItemIds(), entry.getValue()));
        }
        return new Plan(candidate, wanted, crafts, actual, List.copyOf(missing));
    }

    private static String missingText(Plan plan) {
        if (plan.missing().isEmpty()) {
            return Component.translatable("screen.silentvoicer.recipe.all_materials").getString();
        }
        String separator = Component.translatable("screen.silentvoicer.recipe.missing_separator").getString();
        String list = plan.missing().stream()
                .map(m -> m.label() + "x" + m.amount())
                .reduce((a, b) -> a + separator + b).orElse("");
        return Component.translatable("screen.silentvoicer.recipe.missing", list).getString();
    }
}
