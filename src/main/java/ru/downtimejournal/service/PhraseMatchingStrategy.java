package ru.downtimejournal.service;

import java.util.Locale;

public class PhraseMatchingStrategy implements KeywordMatchingStrategy {
    @Override public boolean matches(String text, String keyword) {
        return text != null && keyword != null && !keyword.isBlank()
                && text.toLowerCase(Locale.ROOT).contains(keyword.trim().toLowerCase(Locale.ROOT));
    }
}
