package ru.downtimejournal.service;

import ru.downtimejournal.storage.JsonEventTypeStorage;
import ru.downtimejournal.storage.JsonKeywordTypeStorage;
import ru.downtimejournal.storage.JsonEventTypeAliasStorage;

import java.util.*;

public class EventTypeService {
    private final JsonEventTypeStorage typeStorage;
    private final JsonKeywordTypeStorage keywordStorage;
    private final TriggerMatchingService matching;
    private List<String> types;
    private Map<String, String> keywordTypes;

    public EventTypeService(JsonEventTypeStorage typeStorage, JsonKeywordTypeStorage keywordStorage, JsonEventTypeAliasStorage aliasStorage,
                            TriggerMatchingService matching) {
        this.typeStorage = typeStorage;
        this.keywordStorage = keywordStorage;
        this.matching = Objects.requireNonNull(matching);
        types = new ArrayList<>(typeStorage.load());
        if (types.isEmpty()) throw new IllegalStateException("В data/event_types.json не заданы типы событий.");
        typeStorage.save(types);
        keywordTypes = new LinkedHashMap<>();
        keywordStorage.load().forEach((keyword, type) -> {
            if (types.contains(type)) keywordTypes.put(normalize(keyword), type);
        });
        keywordStorage.save(keywordTypes);
        legacyAliases = aliasStorage == null ? Map.of() : aliasStorage.load();
    }
    private final Map<String,String> legacyAliases;

    public List<String> all() { return List.copyOf(types); }
    public String defaultType() { return types.get(0); }
    public String normalizeStoredType(String value) {
        if (value == null || value.isBlank()) return defaultType();
        return legacyAliases.getOrDefault(value.toUpperCase(Locale.ROOT), value);
    }

    public void add(String name) {
        String value = Objects.requireNonNullElse(name, "").trim();
        if (value.isBlank()) throw new IllegalArgumentException("Введите название типа события.");
        if (types.stream().anyMatch(type -> type.equalsIgnoreCase(value))) {
            throw new IllegalArgumentException("Такой тип события уже существует.");
        }
        types.add(value);
        if (typeStorage != null) typeStorage.save(types);
    }

    public void remove(String name) {
        if (defaultType().equals(name)) {
            throw new IllegalArgumentException("Тип по умолчанию удалить нельзя.");
        }
        if (types.remove(name)) {
            keywordTypes.replaceAll((keyword, type) -> type.equals(name) ? defaultType() : type);
            persist();
        }
    }

    public String typeForKeyword(String keyword) {
        return keywordTypes.getOrDefault(normalize(keyword), defaultType());
    }

    public void assign(String keyword, String eventType) {
        String normalized = normalize(keyword);
        if (normalized.isBlank()) return;
        String type = types.stream().filter(value -> value.equalsIgnoreCase(eventType)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Выберите существующий тип события."));
        keywordTypes.put(normalized, type);
        persist();
    }

    public void assignIfMissing(String keyword, String eventType) {
        if (!normalize(keyword).isBlank() && !keywordTypes.containsKey(normalize(keyword))) assign(keyword, eventType);
    }

    public String typeForKeywords(Collection<String> keywords) {
        return matching.selectKeyword(keywords).map(EventTypeService::normalize)
                .map(keywordTypes::get).filter(Objects::nonNull).orElse(defaultType());
    }
    private void persist() {
        if (typeStorage != null) typeStorage.save(types);
        if (keywordStorage != null) keywordStorage.save(keywordTypes);
    }
    private static String normalize(String value) { return Objects.requireNonNullElse(value, "").trim().toLowerCase(Locale.ROOT); }
}
