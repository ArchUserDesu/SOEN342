package domain.gateway;

import java.util.List;

// seperates the application from the calendar export implementation
public interface CalendarExportGateway {
    // export calendar events to an ics. file
    void export(List<CalendarEvent> events, String path);
}
