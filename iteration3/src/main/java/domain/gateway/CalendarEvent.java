package domain.gateway;

import java.time.LocalDateTime;

// stores the infos needed for a calendar event
public record CalendarEvent(String uid, String summary, String description, LocalDateTime start, LocalDateTime end) {
}
