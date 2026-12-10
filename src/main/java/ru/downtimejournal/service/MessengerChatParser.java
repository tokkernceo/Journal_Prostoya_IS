package ru.downtimejournal.service;

import ru.downtimejournal.model.MessengerHeaderRule;
import ru.downtimejournal.model.MessengerParserRuleSet;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MessengerChatParser implements ParserStrategy {
    private final List<CompiledHeaderRule> rules;

    public MessengerChatParser(MessengerParserRuleSet ruleSet) {
        rules = ruleSet.headers.stream().map(CompiledHeaderRule::new).toList();
    }

    @Override public List<ParsedMessage> parse(String text) {
        List<ParsedMessage> result = new ArrayList<>();
        LocalDateTime currentTime = null;
        String sender = "";
        StringBuilder body = new StringBuilder();
        for (String line : (text == null ? "" : text).split("\\R", -1)) {
            ParsedHeader header = findHeader(line);
            if (header != null) {
                if (body.length() > 0) result.add(new ParsedMessage(currentTime, sender, body.toString().trim()));
                currentTime = header.dateTime;
                sender = header.sender;
                body = new StringBuilder(header.text);
            } else if (body.length() > 0 && !line.isBlank()) {
                body.append('\n').append(line);
            } else if (!line.isBlank()) {
                currentTime = LocalDateTime.now();
                sender = "";
                body.append(line);
            }
        }
        if (body.length() > 0) result.add(new ParsedMessage(currentTime, sender, body.toString().trim()));
        return result;
    }

    private ParsedHeader findHeader(String line) {
        for (CompiledHeaderRule rule : rules) {
            Matcher matcher = rule.pattern.matcher(line.trim());
            if (!matcher.matches()) continue;
            try {
                LocalDate date;
                String dateValue = group(matcher, rule.source.dateGroup);
                if (dateValue != null) {
                    date = LocalDate.parse(dateValue, DateTimeFormatter.ofPattern(rule.source.dateFormat));
                } else {
                    int year = Integer.parseInt(group(matcher, rule.source.yearGroup));
                    if (year < 100) year += rule.source.twoDigitYearBase;
                    date = LocalDate.of(year, Integer.parseInt(group(matcher, rule.source.monthGroup)),
                            Integer.parseInt(group(matcher, rule.source.dayGroup)));
                }
                LocalTime time = LocalTime.parse(group(matcher, rule.source.timeGroup),
                        DateTimeFormatter.ofPattern(rule.source.timeFormat));
                return new ParsedHeader(LocalDateTime.of(date, time),
                        value(group(matcher, rule.source.senderGroup)), value(group(matcher, rule.source.textGroup)));
            } catch (DateTimeParseException | NumberFormatException | NullPointerException ignored) { }
        }
        return null;
    }

    private static String group(Matcher matcher, String name) {
        if (name == null || name.isBlank()) return null;
        try { return matcher.group(name); }
        catch (IllegalArgumentException ignored) { return null; }
    }
    private static String value(String text) { return text == null ? "" : text; }
    private record ParsedHeader(LocalDateTime dateTime, String sender, String text) { }
    private record CompiledHeaderRule(MessengerHeaderRule source, Pattern pattern) {
        private CompiledHeaderRule(MessengerHeaderRule source) { this(source, Pattern.compile(source.pattern)); }
    }
}
