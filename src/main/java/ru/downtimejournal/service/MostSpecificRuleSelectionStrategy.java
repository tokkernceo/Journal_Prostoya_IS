package ru.downtimejournal.service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class MostSpecificRuleSelectionStrategy implements RuleSelectionStrategy {
    @Override public Optional<MatchedTriggerRule> select(List<MatchedTriggerRule> candidates) {
        return candidates.stream().max(Comparator.comparingInt(rule -> rule.matchedKeywords().stream()
                .mapToInt(String::length).max().orElse(0)));
    }
}
