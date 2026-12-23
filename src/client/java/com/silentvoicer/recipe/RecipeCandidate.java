package com.silentvoicer.recipe;

import java.util.List;

/** One concrete crafting/recipe display row shown by the recipe search. */
public record RecipeCandidate(long displayId, String resultName, String resultId, long resultCount,
                              String stationName, List<Requirement> requirements, List<String> searchTerms) {
    public RecipeCandidate {
        requirements = requirements == null ? null : List.copyOf(requirements);
        searchTerms = searchTerms == null ? List.of() : List.copyOf(searchTerms);
    }

    public boolean canCalculate() {
        return this.requirements != null;
    }

    /** A single SlotDisplay occurrence: one item (or any candidate) per craft. */
    public record Requirement(String label, List<String> candidateItemIds, long perCraft) {
        public Requirement {
            candidateItemIds = List.copyOf(candidateItemIds);
        }
    }
}
