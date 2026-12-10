package ru.downtimejournal.service;

import org.junit.jupiter.api.Test;
import ru.downtimejournal.model.DowntimeIncident;
import ru.downtimejournal.storage.JsonMonitoringRulesStorage;
import java.time.LocalDateTime;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class MonitoringMessageParserTest {
    private MonitoringMessageParser parser() { return new MonitoringMessageParser(new JsonMonitoringRulesStorage(Path.of("data/monitoring_rules.json")).load()); }
    @Test void separatesSeveralEmojiMarkedNotifications() {
        var parts=parser().splitNotifications("noise\n[🔧](emoji)\nРешено\n[⚠️](emoji)\nПроблема");
        assertEquals(2,parts.size());
        assertTrue(parts.get(0).contains("Решено"));
        assertTrue(parts.get(1).contains("Проблема"));
    }

    @Test void recognizesIpInMarkdownHostField() {
        assertTrue(parser().hasIpHost("Хост: [172.16.244.244](https://172.16.244.244/)"));
        assertFalse(parser().hasIpHost("Хост: miac-server-cupol"));
    }

    @Test void parsesResolvedNotificationAndDuration() {
        DowntimeIncident incident=new DowntimeIncident();
        parser().apply(incident,"Решено за 1d 2h 37m 0s: ICMP\nДата восстановления: 2026.12.08 14:53:19\nХост: miac-server-cupol\nСерьезность: High\nID проблемы: 1046921");
        assertNotNull(incident.endDateTime);
        assertEquals(LocalDateTime.of(2026,12,8,14,53,19),incident.endDateTime);
        assertEquals(1597,incident.durationMinutes);
        assertEquals(LocalDateTime.of(2026,12,7,12,16,19),incident.startDateTime);
        assertEquals("miac-server-cupol",incident.hostName);
        assertEquals("High",incident.severity);
        assertEquals("1046921",incident.problemId);
    }
}
