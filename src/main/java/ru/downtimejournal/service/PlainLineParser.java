package ru.downtimejournal.service;

import java.time.LocalDateTime;
import java.util.*;

public class PlainLineParser implements ParserStrategy {
    @Override public List<ParsedMessage> parse(String text) {
        LocalDateTime now = LocalDateTime.now();
        return Arrays.stream(text.split("\\R")).map(String::trim).filter(s -> !s.isBlank())
                .map(s -> new ParsedMessage(now, "", s)).toList();
    }
}
