package ru.downtimejournal.service;

import java.util.regex.Pattern;

public class WordPrefixMatchingStrategy implements KeywordMatchingStrategy {
    @Override public boolean matches(String text, String keyword) {
        if (text == null || keyword == null || keyword.isBlank()) return false;
        return Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])" + Pattern.quote(keyword.trim()) + "[\\p{L}\\p{N}]*").matcher(text).find();
    }
}
