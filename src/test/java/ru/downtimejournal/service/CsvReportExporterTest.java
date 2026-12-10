package ru.downtimejournal.service;

import org.junit.jupiter.api.Test;
import ru.downtimejournal.model.DowntimeIncident;
import java.time.LocalDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CsvReportExporterTest {
    @Test void writesUtf8BomAndExcelFriendlyRows() {
        String csv = CsvReportExporter.toCsv(List.of());
        assertTrue(csv.startsWith("\uFEFF\"№ п/п\";"));
        assertTrue(csv.endsWith("\r\n"));
    }

    @Test void quotesDelimitersQuotesAndMultilineText() {
        DowntimeIncident incident = new DowntimeIncident();
        incident.startDateTime = LocalDateTime.of(2026, 12, 9, 10, 5);
        incident.endDateTime = LocalDateTime.of(2026, 12, 9, 11, 5);
        incident.durationMinutes = 60;
        incident.objectName = "Сервер; \"основной\"";
        incident.cause = "Сбой; требуется\nперезапуск";
        String csv = CsvReportExporter.toCsv(List.of(incident));
        assertTrue(csv.contains("\"Сервер; \"\"основной\"\"\""));
        assertTrue(csv.contains("\"Сбой; требуется\r\nперезапуск\""));
        assertTrue(csv.contains("09.12.2026 10:05"));
    }
}
