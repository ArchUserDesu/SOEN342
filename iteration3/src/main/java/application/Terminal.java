package application;

import domain.model.*;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import domain.gateway.CalendarExportGateway;

public final class Terminal {
    private Appointment selectedAppointment;
    private final List<Patient> patients;
    private final List<HealthcareProfessional> professionals;
    private final List<Appointment> appointments = new ArrayList<>();
    private final List<Referral> referrals = new ArrayList<>();
    private final List<Schedule> schedules;
    private final List<Resource> resources;
    private List<String> lastImportErrors = new ArrayList<>();
    private CalendarExportService calendarExportService;

    public Terminal(List<Patient> patients, List<HealthcareProfessional> professionals,
                    List<Schedule> schedules, List<Resource> resources) {
        this.patients = patients;
        this.professionals = new ArrayList<>(professionals);
        this.schedules = new ArrayList<>(schedules);
        this.resources = resources;
    }

    public Appointment requestAppointment(String patientId, String serviceType, LocalDateTime dateTime) {
        Patient patient = null;
        for (Patient currentPatient : patients) {
            if (currentPatient.patientId().equals(patientId)) {
                patient = currentPatient;
                break;
            }
        }
        if (patient == null) {
            throw new IllegalStateException("Patient not found");
        }

        InternalHealthcareProfessional professional = null;
        for (HealthcareProfessional currentProfessional : professionals) {
            if (currentProfessional instanceof InternalHealthcareProfessional) {
                InternalHealthcareProfessional internal =
                        (InternalHealthcareProfessional) currentProfessional;
                if (internal.canProvide(serviceType)) {
                    professional = internal;
                    break;
                }
            }
        }
        if (professional == null) {
            throw new IllegalStateException("No professional provides this service");
        }

        List<AppointmentSlot> availableSlots =
                professional.findAvailability(dateTime, dateTime);
        if (availableSlots.isEmpty()) {
            throw new IllegalStateException("No available slot at the requested time");
        }
        AppointmentSlot slot = availableSlots.get(0);

        if (resources.isEmpty()) {
            throw new IllegalStateException("No resources configured");
        }
        for (Resource resource : resources) {
            if (!resource.isAvailable(slot.startTime(), slot.endTime(), 1)) {
                throw new IllegalStateException("Resource unavailable");
            }
        }

        Appointment appointment = new Appointment(
                "APT-" + (appointments.size() + 1), patient, serviceType, dateTime, slot);
        appointment.confirm();
        slot.reserve(appointment);
        appointments.add(appointment);
        selectedAppointment = appointment;
        return appointment;
    }

    public List<Appointment> getAppointmentsForPatient(String patientId) {
        List<Appointment> patientAppointments = new ArrayList<>();

        for (Appointment appointment : appointments) {
            if (appointment.patient().patientId().equals(patientId)) {
                patientAppointments.add(appointment);
            }
        }

        return patientAppointments;
    }

    public List<AppointmentSlot> makeAvailability(String professionalId, LocalDate from, LocalDate to,
                                                  String pattern, LocalTime start, LocalTime end) {
        InternalHealthcareProfessional professional = findInternalProfessional(professionalId);
        if (professional == null) {
            throw new IllegalStateException("Professional not found");
        }
        if (professional.schedules().isEmpty()) {
            professional.addSchedule(new Schedule("SCH-" + professional.professionalId(),
                    "Availability", professional));
        }
        return professional.schedules().get(0).makeAvailability(from, to, pattern, start, end);
    }

    // professionalId and specialty are optional filters (null or blank to ignore)
    public List<AppointmentSlot> searchAvailability(String professionalId, String specialty,
                                                    LocalDate from, LocalDate to) {
        LocalDateTime rangeStart = from.atStartOfDay();
        LocalDateTime rangeEnd = to.atTime(LocalTime.MAX);
        List<AppointmentSlot> found = new ArrayList<>();
        for (HealthcareProfessional currentProfessional : professionals) {
            if (!(currentProfessional instanceof InternalHealthcareProfessional)) continue;
            InternalHealthcareProfessional professional = (InternalHealthcareProfessional) currentProfessional;
            if (professionalId != null && !professionalId.isBlank()
                    && !professional.professionalId().equals(professionalId)) continue;
            if (specialty != null && !specialty.isBlank() && !professional.canProvide(specialty)) continue;
            found.addAll(professional.findAvailability(rangeStart, rangeEnd));
        }
        found.sort((a, b) -> a.startTime().compareTo(b.startTime()));
        return found;
    }

    // Import professional availability from a CSV file, return number of slots imported
    public int importAvailabilityFromCSV(String filePath) {
        AvailabilityCsvImporter importer = new AvailabilityCsvImporter(professionals, schedules);
        lastImportErrors = new ArrayList<>();
        try {
            int imported = importer.importFrom(filePath);
            lastImportErrors = new ArrayList<>(importer.errors());
            return imported;
        } catch (IOException | InvalidPathException error) {
            throw new IllegalStateException("Could not read file: " + error.getMessage());
        }
    }

    // Rows rejected by most recent import
    public List<String> lastImportErrors() {
        return new ArrayList<>(lastImportErrors);
    }

    // Export all professional availability to CSV file, return number of rows written
    public int exportAvailabilityToCSV(String filePath) {
        try {
            return new AvailabilityCsvExporter(professionals).exportTo(filePath);
        } catch (IOException | InvalidPathException error) {
            throw new IllegalStateException("Could not write file: " + error.getMessage());
        }
    }

    // create a referral for a patient
    public Referral createReferral(String patientId, String referringProfessionalId, Specialty requestedSpecialty, String requestedProfessionalId, String clinicalReason, String priority) {
        Patient patient = null;
        for (Patient p : patients) {
            if (p.patientId().equals(patientId)) { patient = p; break; }
        }
        if (patient == null) throw new IllegalStateException("Patient not found");
        HealthcareProfessional referring = findProfessional(referringProfessionalId);
        HealthcareProfessional requested = (requestedProfessionalId == null || requestedProfessionalId.isBlank())
                ? null : findProfessional(requestedProfessionalId);
        Referral referral = new Referral("REF-" + (referrals.size() + 1), patient,
                referring, requestedSpecialty, requested, clinicalReason, priority);
        referrals.add(referral);
        return referral;
    }

    // attach a referral to an existing appointment
    public void attachReferral(String appointmentId, String referralId) {
        Appointment appointment = findAppointment(appointmentId);
        for (Referral r : referrals) {
            if (r.referralId().equals(referralId)) {
                appointment.attachReferral(r);
                return;
            }
        }
        throw new IllegalStateException("Referral not found");
    }

    public List<Referral> referrals() { return new ArrayList<>(referrals); }

    public List<Appointment> appointments() { return new ArrayList<>(appointments); }

    // find appointment by ID
    private Appointment findAppointment(String appointmentId) {
        for (Appointment a : appointments) {
            if (a.appointmentId().equals(appointmentId)) return a;
        }
        throw new IllegalStateException("Appointment not found");
    }

    // cancel an appointment and release its slot
    public Appointment cancelAppointment(String appointmentId) {
        Appointment appointment = findAppointment(appointmentId);

        if (appointment.status().equals("CANCELLED")) {
            throw new IllegalStateException("Appointment is already cancelled");
        }

        if (appointment.status().equals("COMPLETED")) {
            throw new IllegalStateException("A completed appointment cannot be cancelled");
        }

        appointment.cancel();
        return appointment;
    }

    // configure the calendar export gateway
    public void setCalendarGateway(CalendarExportGateway gateway) {
        this.calendarExportService = new CalendarExportService(gateway);
    }

    // export appointments based on the selected filter
    public int exportAppointmentsToICal(String mode, String key,
                                        LocalDate from, String path) {
        if (calendarExportService == null) {
            throw new IllegalStateException("No calendar gateway configured");
        }

        switch (mode.toUpperCase()) {
            case "PROFESSIONAL":
                return calendarExportService.exportForProfessional(appointments, key, from, path);
            case "PATIENT":
                return calendarExportService.exportForPatient(appointments, key, from, path);
            case "REFERRAL":
                return calendarExportService.exportForReferralType(appointments, key, from, path);
            default:
                throw new IllegalArgumentException("Unknown export mode: " + mode);
        }
    }

    // find professional by ID
    private HealthcareProfessional findProfessional(String professionalId) {
        for (HealthcareProfessional p : professionals) {
            if (p.professionalId().equals(professionalId)) return p;
        }
        throw new IllegalStateException("Professional not found: " + professionalId);
    }    

    private InternalHealthcareProfessional findInternalProfessional(String professionalId) {
        for (HealthcareProfessional currentProfessional : professionals) {
            if (currentProfessional instanceof InternalHealthcareProfessional
                    && currentProfessional.professionalId().equals(professionalId)) {
                return (InternalHealthcareProfessional) currentProfessional;
            }
        }
        return null;
    }
}
