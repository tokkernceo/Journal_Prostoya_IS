package ru.downtimejournal.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DowntimeIncident {
    public long id;
    public LocalDateTime startDateTime;
    public LocalDateTime endDateTime;
    public long durationMinutes;
    public String objectGroup = "";
    public String objectName = "";
    public String employeeName = "";
    public String employeePosition = "";
    public String cause = "";
    public String status = "";
    public String incidentType = "";
    public String sourceMessage = "";
    public String hostName = "";
    public String severity = "";
    public String problemId = "";
    public List<String> matchedTriggers = new ArrayList<>();

    public DowntimeIncident() { }
    public void closeAt(LocalDateTime end) {
        if (startDateTime == null || end == null || end.isBefore(startDateTime))
            throw new IllegalArgumentException("Время окончания должно быть не раньше начала.");
        endDateTime = end;
        durationMinutes = Duration.between(startDateTime, end).toMinutes();
    }
    public String durationText() {
        if (startDateTime == null && endDateTime == null) return "—";
        long minutes;
        if (endDateTime != null && startDateTime != null)
            minutes = Duration.between(startDateTime, endDateTime).toMinutes();
        else if (endDateTime != null)
            minutes = durationMinutes;
        else
            minutes = Duration.between(startDateTime, LocalDateTime.now()).toMinutes();
        long safeMinutes = Math.max(0, minutes);
        return safeMinutes / 60 + " ч " + safeMinutes % 60 + " мин";
    }
}
