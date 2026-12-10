package ru.downtimejournal;

import ru.downtimejournal.service.*;
import ru.downtimejournal.storage.*;
import ru.downtimejournal.ui.MainFrame;
import ru.downtimejournal.ui.UiTheme;
import javax.swing.*;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.Properties;

public class DowntimeJournalApp {
    public static void main(String[] args) {
        UiTheme.install();
        Properties config=new Properties();
        Path configFile=Path.of("data","config.properties");
        try(Reader reader=Files.newBufferedReader(configFile, StandardCharsets.UTF_8)){config.load(reader);}catch(Exception ignored){ }
        Path data=Path.of(config.getProperty("data.directory","data"));
        JsonTriggerStorage triggerStorage=new JsonTriggerStorage(data.resolve("triggers.json"));
        TriggerService triggers=new TriggerService(triggerStorage);
        TriggerMatchingService matching=new TriggerMatchingService(new JsonTriggerMatchingSettingsStorage(data.resolve("trigger_matching_settings.json")).load());
        EventTypeService eventTypes=new EventTypeService(new JsonEventTypeStorage(data.resolve("event_types.json")),new JsonKeywordTypeStorage(data.resolve("keyword_event_types.json")),new JsonEventTypeAliasStorage(data.resolve("event_type_legacy_aliases.json")),matching);
        triggers.migrateLegacyCategories(new JsonLegacyTriggerTypeStorage(data.resolve("legacy_trigger_type_keys.json")).load(),eventTypes);
        ObjectGroupService groups=new ObjectGroupService(new JsonObjectGroupStorage(data.resolve("object_groups.json")));
        triggers.syncGroups(groups.all());
        IncidentStatusService statuses=new IncidentStatusService(new JsonIncidentStatusStorage(data.resolve("incident_statuses.json")));
        MonitoringMessageParser monitoringParser=new MonitoringMessageParser(new JsonMonitoringRulesStorage(data.resolve("monitoring_rules.json")).load());
        ParserStrategy messengerParser=new MessengerChatParser(new JsonMessengerParserRuleStorage(data.resolve("chat_parser_rules.json")).load());
        JournalService journal=new JournalService(new JsonJournalStorage(data.resolve("downtime_journal.json")),triggers,monitoringParser,messengerParser,eventTypes,statuses,matching);
        SwingUtilities.invokeLater(()->new MainFrame(journal,triggers,groups,eventTypes,statuses).setVisible(true));
    }
}
