package infrastructure;

import domain.gateway.CalendarEvent;
import domain.gateway.CalendarExportGateway;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.Description;
import net.fortuna.ical4j.model.property.ProdId;
import net.fortuna.ical4j.model.property.Uid;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

// implements calendar export using iCal4j Library
public final class ICal4jCalendarGateway implements CalendarExportGateway {

    @Override
    public void export(List<CalendarEvent> events, String path) {
        Calendar calendar = new Calendar();
        calendar.add(new ProdId("-//SOEN342 Clinic//Appointment Tracking System//EN"));
        calendar.withDefaults(); 

        // convert each appointment event to an iCalendar event
        for (CalendarEvent event : events) {
            // LocalDateTime => "floating" time, imported as local time by calendar apps
            VEvent vEvent = new VEvent(event.start(), event.end(), event.summary());
            vEvent.add(new Uid(event.uid()));
            if (event.description() != null && !event.description().isBlank()) {
                vEvent.add(new Description(event.description()));
            }
            calendar.add(vEvent);
        }

        // write the calendar to the specified file
        try {
            Files.writeString(Path.of(path), calendar.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Could not write calendar file: " + e.getMessage());
        }
    }
}
