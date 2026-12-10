package ru.downtimejournal.service;

import ru.downtimejournal.model.DowntimeIncident;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

public final class CsvReportExporter {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final String[] HEADERS = {"№ п/п", "Дата и время начала", "Дата и время окончания", "Длительность (ч / мин)", "Объект", "Тип события", "ФИО и должность работника", "Причина простоя"};
    private CsvReportExporter() { }

    public static String toCsv(List<DowntimeIncident> incidents) {
        StringBuilder out = new StringBuilder("\uFEFF");
        appendRow(out, HEADERS);
        for (int n = 0; n < incidents.size(); n++) {
            DowntimeIncident i = incidents.get(n);
            appendRow(out, new String[]{String.valueOf(n + 1), format(i.startDateTime), format(i.endDateTime), i.durationText(),
                    Objects.toString(i.objectName, ""), Objects.toString(i.incidentType, ""), joinPerson(i), Objects.toString(i.cause, "")});
        }
        return out.toString();
    }

    private static String format(java.time.LocalDateTime value) { return value == null ? "" : value.format(DATE); }
    private static String joinPerson(DowntimeIncident i) {
        String name = Objects.toString(i.employeeName, "").trim();
        String position = Objects.toString(i.employeePosition, "").trim();
        return name.isEmpty() ? position : position.isEmpty() ? name : name + ", " + position;
    }
    private static void appendRow(StringBuilder out, String[] fields) {
        for (int n = 0; n < fields.length; n++) {
            if (n > 0) out.append(';');
            String value = Objects.toString(fields[n], "").replace("\r\n", "\n").replace('\r', '\n').replace("\n", "\r\n");
            out.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        out.append("\r\n");
    }
}
