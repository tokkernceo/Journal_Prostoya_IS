package ru.downtimejournal.service;

import java.util.List;

public record MatchedTriggerRule(String key, List<String> matchedKeywords) { }
