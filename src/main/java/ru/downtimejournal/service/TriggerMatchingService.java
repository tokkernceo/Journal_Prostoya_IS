package ru.downtimejournal.service;

import ru.downtimejournal.model.TriggerMatchingSettings;
import java.util.*;
import java.util.function.Predicate;

public class TriggerMatchingService {
    private final KeywordMatchingStrategy keywordMatcher;
    private final RuleSelectionStrategy ruleSelector;

    public TriggerMatchingService(TriggerMatchingSettings settings) {
        Objects.requireNonNull(settings, "Настройки сопоставления не заданы.");
        keywordMatcher = createMatcher(settings.keywordMatchingMode);
        ruleSelector = createSelector(settings.ruleSelectionMode);
    }

    public boolean matches(String text, String keyword) { return keywordMatcher.matches(text, keyword); }
    public Optional<String> selectKeyword(Collection<String> keywords) {
        List<MatchedTriggerRule> candidates = keywords.stream().filter(keyword -> keyword != null && !keyword.isBlank())
                .map(keyword -> new MatchedTriggerRule(keyword, List.of(keyword))).toList();
        return ruleSelector.select(candidates).map(MatchedTriggerRule::key);
    }
    public List<String> matchingKeywords(String text, Collection<String> keywords) {
        return keywords.stream().filter(keyword -> matches(text, keyword)).toList();
    }
    public Optional<MatchedTriggerRule> selectRule(String text, Map<String,List<String>> rules, Predicate<String> category) {
        List<MatchedTriggerRule> matches = rules.entrySet().stream().filter(entry -> category.test(entry.getKey()))
                .map(entry -> new MatchedTriggerRule(entry.getKey(), matchingKeywords(text, entry.getValue())))
                .filter(rule -> !rule.matchedKeywords().isEmpty()).toList();
        return ruleSelector.select(matches);
    }

    private static KeywordMatchingStrategy createMatcher(String mode) {
        if ("WORD_PREFIX".equals(mode)) return new WordPrefixMatchingStrategy();
        if ("PHRASE".equals(mode)) return new PhraseMatchingStrategy();
        throw new IllegalArgumentException("Неизвестный режим сопоставления ключевых слов: " + mode);
    }
    private static RuleSelectionStrategy createSelector(String mode) {
        if ("MOST_SPECIFIC".equals(mode)) return new MostSpecificRuleSelectionStrategy();
        if ("FIRST".equals(mode)) return new FirstMatchingRuleSelectionStrategy();
        throw new IllegalArgumentException("Неизвестный режим выбора правила: " + mode);
    }
}
