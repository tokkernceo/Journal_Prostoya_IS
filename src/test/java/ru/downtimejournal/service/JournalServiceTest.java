package ru.downtimejournal.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.downtimejournal.model.*;
import ru.downtimejournal.storage.*;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class JournalServiceTest {
    @TempDir Path temp;
    private MonitoringMessageParser monitoringParser() { return new MonitoringMessageParser(new ru.downtimejournal.storage.JsonMonitoringRulesStorage(Path.of("data/monitoring_rules.json")).load()); }
    private ParserStrategy messengerParser() { return new MessengerChatParser(new ru.downtimejournal.storage.JsonMessengerParserRuleStorage(Path.of("data/chat_parser_rules.json")).load()); }
    private EventTypeService eventTypes() {
        Path file = temp.resolve("event-types.json");
        new JsonEventTypeStorage(file).save(new JsonEventTypeStorage(Path.of("data/event_types.json")).load());
        return new EventTypeService(new JsonEventTypeStorage(file), new JsonKeywordTypeStorage(temp.resolve("keyword-types.json")),
                new JsonEventTypeAliasStorage(Path.of("data/event_type_legacy_aliases.json")));
    }
    private IncidentStatusService statuses() { return new IncidentStatusService(new JsonIncidentStatusStorage(Path.of("data/incident_statuses.json"))); }
    private TriggerMatchingService matching() { return new TriggerMatchingService(new JsonTriggerMatchingSettingsStorage(Path.of("data/trigger_matching_settings.json")).load()); }
    private JournalService service() { return new JournalService(new JsonJournalStorage(temp.resolve("journal.json")),new TriggerService(new JsonTriggerStorage(Path.of("data/triggers.json"))),monitoringParser(),messengerParser(),eventTypes(),statuses(),matching()); }
    @Test void plainParserSplitsLines() { assertEquals(2,new PlainLineParser().parse("сбой\nобычный разговор").size()); }
    @Test void chatParserFindsDateAndSender() { var m=messengerParser().parse("12.04.2025 09:30 Иванов: Сервер упал").get(0);assertEquals("Иванов",m.sender());assertEquals(2025,m.dateTime().getYear());assertTrue(m.text().contains("упал")); }
    @Test void chatParserAcceptsTimestampWithoutSenderDelimiter() { var m=messengerParser().parse("09.12.2026 23:18 Обновление РРИС, скоро будут изменения").get(0);assertEquals("Обновление РРИС, скоро будут изменения",m.text());assertEquals(23,m.dateTime().getHour()); }
    @Test void chatParserKeepsMultilineBody() { var m=messengerParser().parse("2025-04-12 09:30 Иванов: Ошибка\nпродолжается").get(0);assertTrue(m.text().contains("продолжается")); }
    @Test void filtersMessagesWithoutIncidentTrigger() { assertEquals(1,service().analyzeMessages("Домой захотел\nСервер упал",true).recognized().size()); }
    @Test void storedGisTriggerMatchesBareMessageAndChatMode() {
        DowntimeIncident found = service().analyzeMessages("гис недоступна", false).recognized().get(0);
        assertEquals("ГИС", found.objectGroup);
        assertTrue(found.matchedTriggers.contains("гис недоступна"));
    }
    @Test void unmatchedMessageCanBeTrainedWithCustomEventType() {
        Path eventTypesFile = temp.resolve("event-types.json");
        Path keywordTypesFile = temp.resolve("keyword-types.json");
        new JsonEventTypeStorage(eventTypesFile).save(new JsonEventTypeStorage(Path.of("data/event_types.json")).load());
        EventTypeService eventTypes = new EventTypeService(
                new JsonEventTypeStorage(eventTypesFile), new JsonKeywordTypeStorage(keywordTypesFile),
                new JsonEventTypeAliasStorage(Path.of("data/event_type_legacy_aliases.json")));
        eventTypes.add("Аварийный сбор");
        TriggerService triggers = new TriggerService(new JsonTriggerStorage(temp.resolve("triggers.json")));
        triggers.update(Map.of("incident", List.of(), "planned", List.of(), "group:ЛВС", List.of()));
        JournalService journal = new JournalService(new JsonJournalStorage(temp.resolve("journal.json")), triggers,
                monitoringParser(), messengerParser(), eventTypes, statuses(), matching());

        String message = "Начался аварийный сбор специалистов";
        assertEquals(1, journal.analyzeMessages(message, true).unmatched().size());
        triggers.update(Map.of("incident", List.of(), "planned", List.of(), "group:ЛВС", List.of("аварийный сбор")));
        eventTypes.assign("аварийный сбор", "Аварийный сбор");
        eventTypes = new EventTypeService(new JsonEventTypeStorage(eventTypesFile), new JsonKeywordTypeStorage(keywordTypesFile),
                new JsonEventTypeAliasStorage(Path.of("data/event_type_legacy_aliases.json")));
        assertEquals("Аварийный сбор", eventTypes.typeForKeyword("АВАРИЙНЫЙ СБОР"));

        DowntimeIncident recognized = journal.analyzeMessages(message, true).recognized().get(0);
        assertEquals("ЛВС", recognized.objectGroup);
        assertEquals("Аварийный сбор", recognized.incidentType);
    }
    @Test void groupTriggerCreatesTaskNamedAfterGroupWithoutGlobalTrigger() {
        TriggerService triggers=new TriggerService(new JsonTriggerStorage(temp.resolve("triggers.json")));
        triggers.update(Map.of("incident",List.of(),"planned",List.of(),"group:ГИС",List.of("портал ГИС")));
        JournalService journal=new JournalService(new JsonJournalStorage(temp.resolve("journal.json")),triggers,monitoringParser(),messengerParser(),eventTypes(),statuses(),matching());
        DowntimeIncident found=journal.analyzeMessages("Пользователи обсуждают портал ГИС",true).recognized().get(0);
        assertEquals("ГИС",found.objectGroup);
        assertEquals("ГИС",found.objectName);
        assertTrue(found.matchedTriggers.contains("портал ГИС"));
    }
    @Test void syncGroupsRemovesDeletedGroupTriggersAndKeepsClassifierRules() {
        JsonTriggerStorage storage=new JsonTriggerStorage(temp.resolve("triggers.json"));
        TriggerService triggers=new TriggerService(storage);
        Map<String,List<String>> all=triggers.getTriggers();
        all.put("group:Удалённая группа",List.of("старый триггер"));
        all.put("group:ГИС",List.of("портал"));
        all.put("classifier:Сервер / Виртуальная машина",List.of("сервер"));
        triggers.update(all);
        triggers.syncGroups(List.of("ГИС"));
        assertFalse(triggers.getTriggers().containsKey("group:Удалённая группа"));
        assertEquals(List.of("портал"),triggers.getTriggers().get("group:ГИС"));
        assertTrue(triggers.getTriggers().containsKey("classifier:Сервер / Виртуальная машина"));
        assertFalse(new TriggerService(storage).getTriggers().containsKey("group:Удалённая группа"));
    }
    @Test void triggerSnapshotsCannotMutateServiceState() {
        TriggerService triggers=new TriggerService(new JsonTriggerStorage(temp.resolve("triggers.json")));
        triggers.update(Map.of("incident",List.of("сбой")));
        assertThrows(UnsupportedOperationException.class,()->triggers.current().put("incident",List.of("другое")));
        assertThrows(UnsupportedOperationException.class,()->triggers.current().get("incident").add("другое"));
        assertEquals(List.of("сбой"),triggers.current().get("incident"));
    }
    @Test void groupTriggerKeywordsAreEnteredByLineAndMustBeUniqueAcrossGroups() {
        assertEquals(List.of("сеть недоступна", "icmp timeout", "ещё слово"), TriggerService.parseLines("  сеть недоступна  \r\nicmp timeout, ещё слово\n"));
        Map<String,List<String>> values = new LinkedHashMap<>();
        values.put("group:ЛВС", List.of("сеть недоступна"));
        values.put("group:ГИС", List.of("СЕТЬ НЕДОСТУПНА"));
        assertTrue(TriggerService.duplicateGroupTrigger(values).orElseThrow().contains("ЛВС"));
        assertThrows(IllegalArgumentException.class, () -> new TriggerService(new JsonTriggerStorage(temp.resolve("triggers.json"))).update(values));
    }
    @Test void statusNamesAndLifecycleRolesAreConfigurationDriven() {
        JsonIncidentStatusStorage storage = new JsonIncidentStatusStorage(temp.resolve("statuses.json"));
        IncidentStatusSettings settings = new IncidentStatusSettings();
        settings.defaultStatusId = "ACTIVE";
        settings.closedStatusId = "RESOLVED";
        settings.statuses = new ArrayList<>(List.of(new IncidentStatusDefinition("ACTIVE", "В работе"), new IncidentStatusDefinition("RESOLVED", "Готово")));
        storage.save(settings);
        IncidentStatusService statuses = new IncidentStatusService(storage);

        String reviewId = statuses.add("На проверке");
        statuses.setDefault(reviewId);
        assertEquals(reviewId, statuses.defaultStatusId());
        assertThrows(IllegalArgumentException.class, () -> statuses.setClosed(reviewId));
        statuses.setDefault("ACTIVE");
        statuses.setClosed(reviewId);
        assertTrue(statuses.isClosed(reviewId));
        assertEquals("На проверке", statuses.label(reviewId));
    }
    @Test void matchingStrategyIsChosenFromConfiguration() {
        TriggerMatchingSettings settings = new TriggerMatchingSettings();
        settings.keywordMatchingMode = "PHRASE";
        settings.ruleSelectionMode = "FIRST";
        TriggerMatchingService matching = new TriggerMatchingService(settings);
        assertTrue(matching.matches("восстановление", "станов"));
    }
    @Test void monitoringAlertWithIpHostIsIgnored() {
        TriggerService triggers=new TriggerService(new JsonTriggerStorage(temp.resolve("triggers.json")));
        triggers.update(Map.of("incident",List.of(),"planned",List.of(),"group:ЛВС Организации",List.of("unavailable by icmp ping")));
        JournalService journal=new JournalService(new JsonJournalStorage(temp.resolve("journal.json")),triggers,monitoringParser(),messengerParser(),eventTypes(),statuses(),matching());
        assertTrue(journal.analyzeMessages("⚠️ Проблема: ICMP: Unavailable by ICMP ping Хост: [172.16.244.244](https://172.16.244.244/)",true).recognized().isEmpty());
    }
    @Test void classifiesUsingMostSpecificMatchingRule() { var t=Map.of("classifier:Сервер / Виртуальная машина",List.of("сервер"),"classifier:Сетевая инфраструктура",List.of("интернет"));assertEquals("Сетевая инфраструктура",ComponentClassifierHandler.classify("сервер и интернет",t,matching())); }
    @Test void closeCalculatesDuration() { DowntimeIncident i=new DowntimeIncident();i.startDateTime=LocalDateTime.of(2025,1,1,10,0);i.closeAt(LocalDateTime.of(2025,1,1,11,45));assertEquals(105,i.durationMinutes); }
    @Test void closeRejectsEarlierTime() { DowntimeIncident i=new DowntimeIncident();i.startDateTime=LocalDateTime.of(2025,1,1,10,0);assertThrows(IllegalArgumentException.class,()->i.closeAt(LocalDateTime.of(2025,1,1,9,0))); }
    @Test void saveAndReloadJson() { JournalService s=service();DowntimeIncident i=new DowntimeIncident();i.startDateTime=LocalDateTime.now();i.objectName="сервер";i.cause="сбой";s.save(i);assertEquals(1,s.all().size());assertEquals(1,new JsonJournalStorage(temp.resolve("journal.json")).findAll().size()); }
    @Test void importAndSaveSkipsExistingProblemIdsAndReturnsSavedCount() {
        JournalService journal = service();
        DowntimeIncident existing = new DowntimeIncident();
        existing.startDateTime = LocalDateTime.now();
        existing.objectName = "host-1";
        existing.cause = "ICMP unavailable";
        existing.problemId = "1005586";
        journal.save(existing);

        DowntimeIncident duplicate = new DowntimeIncident();
        duplicate.startDateTime = LocalDateTime.now();
        duplicate.objectName = "host-1";
        duplicate.cause = "ICMP unavailable";
        duplicate.problemId = "1005586";
        DowntimeIncident fresh = new DowntimeIncident();
        fresh.startDateTime = LocalDateTime.now();
        fresh.objectName = "host-2";
        fresh.cause = "ICMP unavailable";
        fresh.problemId = "1005587";

        assertEquals(1, journal.importAndSave(List.of(duplicate, fresh)));
        assertEquals(2, journal.all().size());
    }
    @Test void statsCountOpenAndClosed() { JournalService s=service();DowntimeIncident i=new DowntimeIncident();i.startDateTime=LocalDateTime.now().minusMinutes(90);i.objectName="x";i.cause="y";s.save(i);var stats=s.statistics(s.all());assertEquals(1,stats.totalIncidents());assertEquals(1,stats.openIncidents()); }
    @Test void corruptJsonFallsBackToEmpty() { assertTrue(new JsonJournalStorage(temp.resolve("missing.json")).findAll().isEmpty()); }
}
