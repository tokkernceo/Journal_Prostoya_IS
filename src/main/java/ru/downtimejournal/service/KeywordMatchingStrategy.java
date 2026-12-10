package ru.downtimejournal.service;

public interface KeywordMatchingStrategy {
    boolean matches(String text, String keyword);
}
