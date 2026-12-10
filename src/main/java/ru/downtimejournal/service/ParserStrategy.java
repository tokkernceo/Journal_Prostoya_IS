package ru.downtimejournal.service;

import java.time.LocalDateTime;
import java.util.List;

public interface ParserStrategy {
    List<ParsedMessage> parse(String text);
    record ParsedMessage(LocalDateTime dateTime, String sender, String text) { }
}
