package ru.downtimejournal.service;

import java.util.List;
import java.util.Optional;

public interface RuleSelectionStrategy {
    Optional<MatchedTriggerRule> select(List<MatchedTriggerRule> candidates);
}
