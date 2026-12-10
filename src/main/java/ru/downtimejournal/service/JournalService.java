package ru.downtimejournal.service;

import ru.downtimejournal.model.DowntimeIncident;
import ru.downtimejournal.storage.JsonJournalStorage;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

public class JournalService {
    private final JsonJournalStorage storage;
    private final TriggerService triggerService;
    private final MonitoringMessageParser monitoringParser;
    private final ParserStrategy messengerParser;
    private final EventTypeService eventTypes;
    private final IncidentStatusService statuses;
    private final TriggerMatchingService matching;
    private final List<JournalObserver> observers = new CopyOnWriteArrayList<>();

    public JournalService(JsonJournalStorage storage, TriggerService triggerService,
                          MonitoringMessageParser monitoringParser, ParserStrategy messengerParser,
                          EventTypeService eventTypes, IncidentStatusService statuses, TriggerMatchingService matching) {
        this.storage = storage;
        this.triggerService = triggerService;
        this.monitoringParser = monitoringParser;
        this.messengerParser = messengerParser;
        this.eventTypes = eventTypes;
        this.statuses = statuses;
        this.matching = matching;
        for (DowntimeIncident incident : storage.findAll()) {
            String migratedType = eventTypes.normalizeStoredType(incident.incidentType);
            String migratedStatus = statuses.normalizeStoredStatus(incident.status);
            if (!Objects.equals(migratedType, incident.incidentType) || !Objects.equals(migratedStatus, incident.status)) {
                incident.incidentType = migratedType;
                incident.status = migratedStatus;
                storage.save(incident);
            }
        }
    }

    public void addObserver(JournalObserver observer) {
        observers.add(observer);
    }

    public List<DowntimeIncident> all() {
        return storage.findAll();
    }

    public DowntimeIncident save(DowntimeIncident incident) {
        if (incident.startDateTime == null) throw new IllegalArgumentException("Укажите дату начала.");
        if (incident.objectName == null || incident.objectName.isBlank()) throw new IllegalArgumentException("Укажите объект.");
        if (incident.cause == null || incident.cause.isBlank()) throw new IllegalArgumentException("Укажите причину.");
        if (incident.status == null || incident.status.isBlank()) incident.status = statuses.defaultStatusId();
        if (!statuses.contains(incident.status)) throw new IllegalArgumentException("Выберите существующий статус.");
        if (statuses.isClosed(incident.status)) {
            if (incident.endDateTime == null || incident.endDateTime.isBefore(incident.startDateTime)) {
                throw new IllegalArgumentException("Время окончания должно быть не раньше начала.");
            }
            incident.durationMinutes = Duration.between(incident.startDateTime, incident.endDateTime).toMinutes();
        } else {
            incident.endDateTime = null;
            incident.durationMinutes = 0;
        }
        if (incident.id <= 0) incident.id = storage.nextId();
        storage.save(incident);
        changed();
        return incident;
    }

    public void close(long id, LocalDateTime end) {
        DowntimeIncident incident = all().stream()
                .filter(item -> item.id == id)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Запись не найдена."));
        incident.closeAt(end);
        incident.status = statuses.closedStatusId();
        storage.save(incident);
        changed();
    }

    public void delete(long id) {
        storage.delete(id);
        changed();
    }

    public ImportAnalysis analyzeMessages(String text, boolean plainLines) {
        ParserStrategy parser = plainLines ? new PlainLineParser() : messengerParser;
        List<DowntimeIncident> incidents = new ArrayList<>();
        List<ParserStrategy.ParsedMessage> unmatched = new ArrayList<>();
        Map<String, List<String>> triggerSnapshot = triggerService.current();
        MessageHandler handlerChain = buildMessageHandlerChain();

        for (ParserStrategy.ParsedMessage message : parseMessages(text, parser)) {
            Optional<DowntimeIncident> found = processMessage(message, triggerSnapshot, handlerChain);
            if (found.isPresent()) incidents.add(found.get());
            else if (message.text() != null && !message.text().isBlank() && !monitoringParser.hasIpHost(message.text())) unmatched.add(message);
        }
        return new ImportAnalysis(List.copyOf(incidents), List.copyOf(unmatched));
    }

    private List<ParserStrategy.ParsedMessage> parseMessages(String text, ParserStrategy parser) {
        List<String> notifications = monitoringParser.splitNotifications(text);
        if (notifications.size() <= 1) return parser.parse(text);
        LocalDateTime receivedAt = LocalDateTime.now();
        return notifications.stream()
                .map(part -> new ParserStrategy.ParsedMessage(receivedAt, "", part))
                .toList();
    }

    private Optional<DowntimeIncident> processMessage(
            ParserStrategy.ParsedMessage message, Map<String, List<String>> triggerSnapshot,
            MessageHandler handlerChain) {
        if (monitoringParser.hasIpHost(message.text())) return Optional.empty();

        MessageContext context = new MessageContext(message, triggerSnapshot);
        handlerChain.handle(context);
        if (context.ignored || context.incident == null) return Optional.empty();

        monitoringParser.apply(context.incident, message.text());
        if (context.incident.endDateTime != null) context.incident.status = statuses.closedStatusId();
        return Optional.of(context.incident);
    }

    private MessageHandler buildMessageHandlerChain() {
        EmptyMessageFilter emptyFilter = new EmptyMessageFilter();
        emptyFilter.then(new TriggerFilterHandler(eventTypes, matching)).then(new ComponentClassifierHandler(matching));
        return emptyFilter;
    }

    public int importAndSave(List<DowntimeIncident> incidents) {
        java.util.Set<String> knownProblemIds = all().stream()
                .map(incident -> incident.problemId)
                .filter(problemId -> problemId != null && !problemId.isBlank())
                .collect(java.util.stream.Collectors.toSet());

        int saved = 0;
        for (DowntimeIncident incident : incidents) {
            String problemId = incident.problemId;
            if (problemId != null && !problemId.isBlank() && !knownProblemIds.add(problemId)) continue;
            save(incident);
            saved++;
        }
        return saved;
    }

    public JournalStatistics statistics(Collection<DowntimeIncident> values) {
        long count = values.size();
        long open = values.stream().filter(item -> !statuses.isClosed(item.status)).count();
        long minutes = values.stream().mapToLong(item -> {
            if (statuses.isClosed(item.status)) return item.durationMinutes;
            if (item.startDateTime == null) return 0;
            return Math.max(0, Duration.between(item.startDateTime, LocalDateTime.now()).toMinutes());
        }).sum();
        return new JournalStatistics(count, open, minutes);
    }

    private void changed() {
        observers.forEach(JournalObserver::journalChanged);
    }

    public record ImportAnalysis(List<DowntimeIncident> recognized, List<ParserStrategy.ParsedMessage> unmatched) { }
}
