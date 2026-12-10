package ru.downtimejournal.storage;

import ru.downtimejournal.model.DowntimeIncident;
import java.nio.file.Path;
import java.util.*;

public class JsonJournalStorage {
    private final Path file;
    private final Map<Long, DowntimeIncident> index = new LinkedHashMap<>();
    public JsonJournalStorage(Path file) { this.file = file; load(); }
    public synchronized List<DowntimeIncident> findAll() { return new ArrayList<>(index.values()); }
    public synchronized void save(DowntimeIncident incident) { index.put(incident.id, incident); persist(); }
    public synchronized void delete(long id) { index.remove(id); persist(); }
    public synchronized long nextId() { return index.keySet().stream().mapToLong(Long::longValue).max().orElse(0) + 1; }
    private void load() {
        List<DowntimeIncident> loaded = JsonFiles.read(file, JsonFiles.listType(DowntimeIncident.class), new ArrayList<DowntimeIncident>());
        for (DowntimeIncident i : loaded) {
            if (i == null || i.id <= 0) continue;
            index.put(i.id, i);
        }
    }
    private void persist() { JsonFiles.write(file, index.values()); }
}
