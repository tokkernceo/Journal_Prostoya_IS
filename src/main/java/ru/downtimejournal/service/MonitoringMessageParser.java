package ru.downtimejournal.service;

import ru.downtimejournal.model.DowntimeIncident;
import ru.downtimejournal.model.MonitoringRuleSet;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MonitoringMessageParser {
    private final MonitoringRuleSet rules;
    private final Pattern notificationMarker;
    private final Pattern hostPattern;
    private final Pattern severityPattern;
    private final Pattern problemIdPattern;
    private final Pattern restoredAtPattern;
    private final Pattern eventDatePattern;
    private final Pattern durationPattern;
    private final Pattern ipAddressPattern;
    private final DateTimeFormatter dateTimeFormatter;

    public MonitoringMessageParser(MonitoringRuleSet rules) {
        this.rules = Objects.requireNonNull(rules, "Правила мониторинга не заданы.");
        validateRules(rules);
        notificationMarker = compile(rules.notificationMarkerPattern);
        hostPattern = compile(rules.hostPattern);
        severityPattern = compile(rules.severityPattern);
        problemIdPattern = compile(rules.problemIdPattern);
        restoredAtPattern = compile(rules.restoredAtPattern);
        eventDatePattern = compile(rules.eventDatePattern);
        durationPattern = compile(rules.durationPattern);
        ipAddressPattern = compile(rules.ipAddressPattern);
        dateTimeFormatter = DateTimeFormatter.ofPattern(rules.dateTimeFormat);
    }

    public List<String> splitNotifications(String text) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : (text == null ? "" : text).split("\\R", -1)) {
            if (notificationMarker.matcher(line).matches()) {
                if (current.length() > 0) parts.add(current.toString().trim());
                current = new StringBuilder(line);
            } else if (current.length() > 0) {
                current.append('\n').append(line);
            }
        }
        if (current.length() > 0) parts.add(current.toString().trim());
        return parts;
    }

    public boolean hasIpHost(String message) {
        Matcher matcher = hostPattern.matcher(safe(message));
        if (!matcher.find()) return false;
        String host = firstGroup(matcher, rules.hostLinkedGroup, rules.hostPlainGroup);
        return rules.ignoreIpHosts && host != null && ipAddressPattern.matcher(host.trim()).matches();
    }

    public void apply(DowntimeIncident incident, String message) {
        Matcher host = hostPattern.matcher(safe(message));
        if (host.find()) incident.hostName = firstGroup(host, rules.hostLinkedGroup, rules.hostPlainGroup, "");
        incident.severity = findValue(severityPattern, message, rules.severityValueGroup);
        incident.problemId = findValue(problemIdPattern, message, rules.problemIdValueGroup);

        String eventDate = findValue(eventDatePattern, message, rules.eventDateValueGroup);
        if (!eventDate.isBlank()) incident.startDateTime = parseDate(eventDate, incident.startDateTime);

        String restoredAt = findValue(restoredAtPattern, message, rules.restoredAtValueGroup);
        Matcher duration = durationPattern.matcher(safe(message));
        if (restoredAt.isBlank() || !duration.find()) return;

        try {
            LocalDateTime end = LocalDateTime.parse(restoredAt, dateTimeFormatter);
            long totalSeconds = 0;
            for (Map.Entry<String, String> unit : rules.durationCaptureGroups.entrySet()) {
                String raw = duration.group(unit.getValue());
                if (raw == null || raw.isBlank()) continue;
                long count = Long.parseLong(raw);
                totalSeconds = Math.addExact(totalSeconds, Math.multiplyExact(count, rules.durationUnitSeconds.get(unit.getKey())));
            }
            if (totalSeconds <= 0) return;
            incident.endDateTime = end;
            incident.startDateTime = end.minusSeconds(totalSeconds);
            incident.durationMinutes = totalSeconds / 60;
        } catch (DateTimeParseException | ArithmeticException | NumberFormatException ignored) { }
    }

    private LocalDateTime parseDate(String value, LocalDateTime fallback) {
        try { return LocalDateTime.parse(value, dateTimeFormatter); }
        catch (DateTimeParseException ignored) { return fallback; }
    }

    private String findValue(Pattern pattern, String text, String group) {
        Matcher matcher = pattern.matcher(safe(text));
        return matcher.find() ? firstGroup(matcher, group, null, "") : "";
    }

    private static String firstGroup(Matcher matcher, String first, String second) {
        return firstGroup(matcher, first, second, null);
    }

    private static String firstGroup(Matcher matcher, String first, String second, String fallback) {
        String value = group(matcher, first);
        if (value == null) value = group(matcher, second);
        return value == null ? fallback : value.trim();
    }

    private static String group(Matcher matcher, String name) {
        if (name == null || name.isBlank()) return null;
        try { return matcher.group(name); }
        catch (IllegalArgumentException ignored) { return null; }
    }

    private static Pattern compile(String expression) {
        if (expression == null || expression.isBlank()) throw new IllegalArgumentException("В наборе правил не задано регулярное выражение.");
        return Pattern.compile(expression);
    }

    private static void validateRules(MonitoringRuleSet rules) {
        requireGroup(rules.hostLinkedGroup, "Имя группы связанного хоста не задано.");
        requireGroup(rules.hostPlainGroup, "Имя группы обычного хоста не задано.");
        requireGroup(rules.severityValueGroup, "Имя группы серьёзности не задано.");
        requireGroup(rules.problemIdValueGroup, "Имя группы идентификатора проблемы не задано.");
        requireGroup(rules.restoredAtValueGroup, "Имя группы даты восстановления не задано.");
        requireGroup(rules.eventDateValueGroup, "Имя группы даты события не задано.");
        if (rules.durationCaptureGroups == null || rules.durationCaptureGroups.isEmpty())
            throw new IllegalArgumentException("Не заданы группы длительности.");
        if (rules.durationUnitSeconds == null) throw new IllegalArgumentException("Не заданы единицы длительности.");
        for (String unit : rules.durationCaptureGroups.keySet()) {
            Long multiplier = rules.durationUnitSeconds.get(unit);
            if (multiplier == null || multiplier <= 0)
                throw new IllegalArgumentException("Для единицы длительности не задан множитель: " + unit);
        }
        if (rules.dateTimeFormat == null || rules.dateTimeFormat.isBlank())
            throw new IllegalArgumentException("Не задан формат даты и времени мониторинга.");
    }

    private static void requireGroup(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
    }

    private static String safe(String value) { return value == null ? "" : value; }
}
