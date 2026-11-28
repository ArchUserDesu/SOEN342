package application;

import domain.gateway.CalendarEvent;
import domain.gateway.CalendarExportGateway;
import domain.model.Appointment;
import domain.model.InternalHealthcareProfessional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// filter appointments and prepare them for calendar export
public final class CalendarExportService {
    private final CalendarExportGateway gateway;

    public CalendarExportService(CalendarExportGateway gateway) {
        this.gateway = gateway;
    }

    // export appointments for a specific professional
    public int exportForProfessional(List<Appointment> all, String professionalId, LocalDate from, String path) {
        List<Appointment> selected = new ArrayList<>();
        for (Appointment a : all) {
            if (professionalOf(a).professionalId().equals(professionalId)) selected.add(a);
        }
        return write(selected, from, path, false);
    }

    // export appointments for a specific patient
    public int exportForPatient(List<Appointment> all, String patientId, LocalDate from, String path) {
        List<Appointment> selected = new ArrayList<>();
        for (Appointment a : all) {
            if (a.patient().patientId().equals(patientId)) selected.add(a);
        }
        return write(selected, from, path, true);
    }

    // export appointments matching a referral type
    public int exportForReferralType(List<Appointment> all, String referralType, LocalDate from, String path) {
        List<Appointment> selected = new ArrayList<>();
        for (Appointment a : all) {
            if (a.referral() != null && a.referral().referralType().equalsIgnoreCase(referralType)) {
                selected.add(a);
            }
        }
        return write(selected, from, path, false);
    }

    // exclude cancelled apppoinments and apply the start date filter
    private int write(List<Appointment> candidates, LocalDate from, String path, boolean patientCalendar) {
        LocalDate start = (from == null) ? LocalDate.now() : from; 
        List<CalendarEvent> events = new ArrayList<>();
        for (Appointment a : candidates) {
            if (a.status().equals("CANCELLED")) continue;                 
            if (a.slot().startTime().toLocalDate().isBefore(start)) continue; 
            events.add(toEvent(a, patientCalendar));
        }

        if (events.isEmpty()){
            return 0;
        }
        
        gateway.export(events, path);
        return events.size();
    }

    // create a calendar event without confidential patient detais
    private CalendarEvent toEvent(Appointment a, boolean patientCalendar) {
        String summary = a.serviceType();
        if (patientCalendar) {
            // include the professional's name in the patient's calendar
            summary = a.serviceType() + " with " + professionalOf(a).getDisplayName();
        }
        return new CalendarEvent(a.appointmentId() + "@clinic.local", summary, null,
                a.slot().startTime(), a.slot().endTime());
    }

    // get the professional assigned to the appointment
    private InternalHealthcareProfessional professionalOf(Appointment a) {
        return a.slot().schedule().professional();
    }
}
