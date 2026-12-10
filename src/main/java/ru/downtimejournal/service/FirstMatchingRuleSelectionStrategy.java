package ru.downtimejournal.service;

import java.util.List;
import java.util.Optional;

public class FirstMatchingRuleSelectionStrategy implements RuleSelectionStrategy {
    @Override public Optional<MatchedTriggerRule> select(List<MatchedTriggerRule> candidates) {
        return candidates.stream().findFirst();
    }
}
