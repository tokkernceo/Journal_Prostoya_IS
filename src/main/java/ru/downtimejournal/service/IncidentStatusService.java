package ru.downtimejournal.service;

import ru.downtimejournal.model.IncidentStatusDefinition;
import ru.downtimejournal.model.IncidentStatusSettings;
import ru.downtimejournal.storage.JsonIncidentStatusStorage;

import java.util.*;

public class IncidentStatusService {
    private final JsonIncidentStatusStorage storage;
    private final IncidentStatusSettings settings;

    public IncidentStatusService(JsonIncidentStatusStorage storage) {
        this.storage = Objects.requireNonNull(storage);
        settings = storage.load();
        validate(settings);
    }

    public List<IncidentStatusDefinition> all() {
        return settings.statuses.stream().map(status -> new IncidentStatusDefinition(status.id, status.label)).toList();
    }
    public String defaultStatusId() { return settings.defaultStatusId; }
    public String closedStatusId() { return settings.closedStatusId; }
    public boolean isDefault(String statusId) { return Objects.equals(settings.defaultStatusId, statusId); }
    public boolean isClosed(String statusId) { return Objects.equals(settings.closedStatusId, statusId); }
    public String label(String statusId) {
        return settings.statuses.stream().filter(status -> Objects.equals(status.id, statusId))
                .map(status -> status.label).findFirst().orElse(Objects.toString(statusId, ""));
    }
    public boolean contains(String statusId) {
        return settings.statuses.stream().anyMatch(status -> Objects.equals(status.id, statusId));
    }
    public String normalizeStoredStatus(String statusId) { return contains(statusId) ? statusId : defaultStatusId(); }

    public String add(String label) {
        String normalized = Objects.requireNonNullElse(label, "").trim();
        if (normalized.isBlank()) throw new IllegalArgumentException("Введите название статуса.");
        if (settings.statuses.stream().anyMatch(status -> status.label.equalsIgnoreCase(normalized)))
            throw new IllegalArgumentException("Такой статус уже существует.");
        String id = UUID.randomUUID().toString();
        settings.statuses.add(new IncidentStatusDefinition(id, normalized));
        storage.save(settings);
        return id;
    }

    public void setDefault(String id) {
        requireKnown(id);
        if (Objects.equals(id, settings.closedStatusId)) throw new IllegalArgumentException("Статус по умолчанию должен отличаться от статуса закрытия.");
        settings.defaultStatusId = id;
        storage.save(settings);
    }

    public void setClosed(String id) {
        requireKnown(id);
        if (Objects.equals(id, settings.defaultStatusId)) throw new IllegalArgumentException("Статус закрытия должен отличаться от статуса по умолчанию.");
        settings.closedStatusId = id;
        storage.save(settings);
    }

    public void remove(String id) {
        if (Objects.equals(id, settings.defaultStatusId) || Objects.equals(id, settings.closedStatusId))
            throw new IllegalArgumentException("Основной статус и статус закрытия удалить нельзя.");
        if (settings.statuses.removeIf(status -> Objects.equals(status.id, id))) storage.save(settings);
    }

    private void requireKnown(String id) {
        if (!contains(id)) throw new IllegalArgumentException("Выберите существующий статус.");
    }

    private static void validate(IncidentStatusSettings value) {
        if (value.statuses == null || value.statuses.isEmpty()) throw new IllegalStateException("В data/incident_statuses.json не заданы статусы.");
        if (value.defaultStatusId == null || value.closedStatusId == null
                || value.defaultStatusId.equals(value.closedStatusId)
                || value.statuses.stream().noneMatch(status -> Objects.equals(status.id, value.defaultStatusId))
                || value.statuses.stream().noneMatch(status -> Objects.equals(status.id, value.closedStatusId)))
            throw new IllegalStateException("Проверьте defaultStatusId и closedStatusId в data/incident_statuses.json.");
        Set<String> ids = new HashSet<>();
        for (IncidentStatusDefinition status : value.statuses) {
            if (status.id == null || status.id.isBlank() || status.label == null || status.label.isBlank() || !ids.add(status.id))
                throw new IllegalStateException("В списке статусов найдена пустая или повторяющаяся запись.");
        }
    }
}
