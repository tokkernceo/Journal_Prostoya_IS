package ru.downtimejournal.service;

import ru.downtimejournal.storage.JsonObjectGroupStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ObjectGroupService {
    private final JsonObjectGroupStorage storage;
    private final List<String> groups;

    public ObjectGroupService(JsonObjectGroupStorage storage) {
        this.storage = Objects.requireNonNull(storage);
        groups = new ArrayList<>(storage.load());
    }

    public List<String> all() {
        return List.copyOf(groups);
    }

    public void add(String name) {
        String normalized = normalize(name);
        if (containsIgnoreCase(normalized)) throw new IllegalArgumentException("Такая группа уже есть.");
        List<String> updated = new ArrayList<>(groups);
        updated.add(normalized);
        commit(updated);
    }

    public void rename(String oldName, String newName) {
        String normalized = normalize(newName);
        int index = groups.indexOf(oldName);
        if (index < 0) throw new IllegalArgumentException("Группа не найдена.");
        if (groups.stream().anyMatch(group -> !group.equals(oldName) && group.equalsIgnoreCase(normalized)))
            throw new IllegalArgumentException("Группа с таким названием уже есть.");
        if (groups.get(index).equals(normalized)) return;
        List<String> updated = new ArrayList<>(groups);
        updated.set(index, normalized);
        commit(updated);
    }

    public void delete(String name) {
        if (groups.size() <= 1) throw new IllegalArgumentException("Нельзя удалить последнюю группу.");
        if (!groups.contains(name)) throw new IllegalArgumentException("Группа не найдена.");
        List<String> updated = new ArrayList<>(groups);
        updated.remove(name);
        commit(updated);
    }

    private String normalize(String name) {
        String normalized = Objects.toString(name, "").trim();
        if (normalized.isEmpty()) throw new IllegalArgumentException("Название группы не может быть пустым.");
        return normalized;
    }

    private boolean containsIgnoreCase(String name) {
        return groups.stream().anyMatch(group -> group.equalsIgnoreCase(name));
    }

    private void commit(List<String> updated) {
        storage.save(updated);
        groups.clear();
        groups.addAll(updated);
    }
}
