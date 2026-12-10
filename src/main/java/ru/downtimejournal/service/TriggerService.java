package ru.downtimejournal.service;

import ru.downtimejournal.storage.JsonTriggerStorage;
import java.util.*;

public class TriggerService {
    private final JsonTriggerStorage storage;
    private Map<String, List<String>> triggers;
    public TriggerService(JsonTriggerStorage storage) { this.storage = storage; triggers = storage.load(); }
    public Map<String,List<String>> getTriggers() { Map<String,List<String>> copy=new LinkedHashMap<>(); triggers.forEach((k,v)->copy.put(k,new ArrayList<>(v))); return copy; }
    public void update(Map<String,List<String>> value) {
        Optional<String> duplicate = duplicateGroupTrigger(value);
        if (duplicate.isPresent()) throw new IllegalArgumentException(duplicate.get());
        commit(copyOf(value));
    }
    public void migrateLegacyCategories(Map<String,String> legacyCategories, EventTypeService eventTypes) {
        Map<String,List<String>> updated = copyOf(triggers);
        List<String> general = new ArrayList<>(updated.getOrDefault(TriggerKeys.INCIDENT, List.of()));
        boolean changed = false;
        for (Map.Entry<String,String> mapping : legacyCategories.entrySet()) {
            List<String> words = updated.remove(mapping.getKey());
            if (words == null || words.isEmpty()) continue;
            general.addAll(words);
            String type = eventTypes.normalizeStoredType(mapping.getValue());
            words.forEach(word -> eventTypes.assignIfMissing(word, type));
            changed = true;
        }
        if (changed) {
            updated.put(TriggerKeys.INCIDENT, general.stream().distinct().toList());
            update(updated);
        }
    }
    public static List<String> parseLines(String text) {
        return Arrays.stream(Objects.requireNonNullElse(text, "").split("[,;]|\\R"))
                .map(String::trim).filter(value -> !value.isBlank()).toList();
    }
    public static Optional<String> duplicateGroupTrigger(Map<String,List<String>> values) {
        Map<String,String> owners = new LinkedHashMap<>();
        for (Map.Entry<String,List<String>> entry : values.entrySet()) {
            if (!entry.getKey().startsWith(TriggerKeys.GROUP_PREFIX)) continue;
            String group = entry.getKey().substring(TriggerKeys.GROUP_PREFIX.length());
            for (String value : entry.getValue()) {
                if (value == null || value.isBlank()) continue;
                String keyword = value.trim();
                String normalized = keyword.toLowerCase(Locale.ROOT);
                String previousGroup = owners.putIfAbsent(normalized, group);
                if (previousGroup != null) {
                    return Optional.of("Триггер «" + keyword + "» уже указан "
                            + (previousGroup.equals(group) ? "в этой группе." : "в группе «" + previousGroup + "»."));
                }
            }
        }
        return Optional.empty();
    }
    public Map<String,List<String>> current() {
        Map<String,List<String>> snapshot=new LinkedHashMap<>();
        triggers.forEach((key,words)->snapshot.put(key,List.copyOf(words)));
        return Collections.unmodifiableMap(snapshot);
    }
    public static String groupKey(String name) { return TriggerKeys.GROUP_PREFIX + name; }
    public void ensureGroups(Collection<String> names) {
        Map<String,List<String>> updated=copyOf(triggers);
        boolean changed=false;
        for(String name:names) changed|=updated.putIfAbsent(groupKey(name),new ArrayList<>())==null;
        if(changed) commit(updated);
    }
    public void syncGroups(Collection<String> names) {
        Map<String,List<String>> updated=copyOf(triggers);
        Set<String> valid=new HashSet<>();
        for(String name:names) valid.add(groupKey(name));
        boolean changed=updated.keySet().removeIf(key->key.startsWith(TriggerKeys.GROUP_PREFIX)&&!valid.contains(key));
        for(String name:names) changed|=updated.putIfAbsent(groupKey(name),new ArrayList<>())==null;
        if(changed) commit(updated);
    }
    public void renameGroup(String oldName,String newName) {
        Map<String,List<String>> updated=copyOf(triggers);
        List<String> old=updated.remove(groupKey(oldName));
        if(old!=null) {
            LinkedHashSet<String> merged=new LinkedHashSet<>(updated.getOrDefault(groupKey(newName),List.of()));
            merged.addAll(old);
            updated.put(groupKey(newName),new ArrayList<>(merged));
        }
        updated.putIfAbsent(groupKey(newName),new ArrayList<>());
        commit(updated);
    }
    public void removeGroup(String name) {
        Map<String,List<String>> updated=copyOf(triggers);
        if(updated.remove(groupKey(name))!=null) commit(updated);
    }
    private void commit(Map<String,List<String>> updated) { storage.save(updated); triggers=updated; }
    private static Map<String,List<String>> copyOf(Map<String,List<String>> source) {
        Map<String,List<String>> copy=new LinkedHashMap<>();
        source.forEach((key,value)->copy.put(key,new ArrayList<>(value)));
        return copy;
    }
}
