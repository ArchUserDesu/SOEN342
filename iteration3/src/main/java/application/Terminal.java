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
    private final List<Consultation> consultations = new ArrayList<>();
    private final List<WaitlistEntry> waitlistEntries = new ArrayList<>();
    private final List<ClinicStaff> staff = new ArrayList<>();
    private final List<Schedule> schedules;
    private final List<Resource> resources;
    private List<String> lastImportErrors = new ArrayList<>();
    private CalendarExportService calendarExportService;

    public Terminal(List<Patient> patients, List<HealthcareProfessional> professionals,
                    List<Schedule> schedules, List<Resource> resources) {
        this(patients, professionals, schedules, resources, List.of(), List.of());
    }

    public Terminal(List<Patient> patients, List<HealthcareProfessional> professionals,
                    List<Schedule> schedules, List<Resource> resources,
                    List<Referral> referrals, List<Appointment> appointments) {
        this(patients, professionals, schedules, resources, referrals, appointments,
                List.of(), List.of(), List.of());
    }

    public Terminal(List<Patient> patients, List<HealthcareProfessional> professionals,
                    List<Schedule> schedules, List<Resource> resources,
                    List<Referral> referrals, List<Appointment> appointments,
                    List<Consultation> consultations, List<WaitlistEntry> waitlistEntries,
                    List<ClinicStaff> staff) {
        this.patients = patients;
        this.professionals = new ArrayList<>(professionals);
        this.schedules = new ArrayList<>(schedules);
        this.resources = new ArrayList<>(resources);
        this.referrals.addAll(referrals);
        this.appointments.addAll(appointments);
        this.consultations.addAll(consultations);
        this.waitlistEntries.addAll(waitlistEntries);
        this.staff.addAll(staff);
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
        for (Resource resource : resources) resource.allocate(appointment, 1);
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

    public List<String> lastImportErrors() {
        return new ArrayList<>(lastImportErrors);
    }

    public int exportAvailabilityToCSV(String filePath) {
        try {
            return new AvailabilityCsvExporter(professionals).exportTo(filePath);
        } catch (IOException | InvalidPathException error) {
            throw new IllegalStateException("Could not write file: " + error.getMessage());
        }
    }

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

    public List<Patient> patients() { return new ArrayList<>(patients); }
    public List<HealthcareProfessional> professionals() { return new ArrayList<>(professionals); }
    public List<Schedule> schedules() { return new ArrayList<>(schedules); }
    public List<Resource> resources() { return new ArrayList<>(resources); }
    public List<Referral> referrals() { return new ArrayList<>(referrals); }
    public List<Consultation> consultations() { return new ArrayList<>(consultations); }
    public List<WaitlistEntry> waitlistEntries() { return new ArrayList<>(waitlistEntries); }
    public List<ClinicStaff> staff() { return new ArrayList<>(staff); }

    public List<Appointment> appointments() { return new ArrayList<>(appointments); }

    // search today's non-cancelled appointments by patient info
    // (insurance number, date of birth, phone number or name)
    public List<Appointment> searchTodaysAppointments(String searchCriteria) {
        if (searchCriteria == null || searchCriteria.isBlank()) {
            throw new IllegalArgumentException("Enter at least one search criterion");
        }
        List<Appointment> matches = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (Appointment a : appointments) {
            if (a.status().equals("CANCELLED")) continue;
            if (!a.startTime().toLocalDate().equals(today)) continue;
            if (a.patient().matches(searchCriteria)) matches.add(a);
        }
        return matches;
    }

    // check a patient in (must be CONFIRMED, booked for today, not already arrived)
    // and log the check-in as an activity record of the responsible staff member
    public Appointment registerArrival(String appointmentId) {
        Appointment appointment = findAppointment(appointmentId);
        if (!appointment.isEligibleForCheckIn()) {
            throw new IllegalStateException(
                    "Appointment is not eligible for check-in (must be confirmed, today, and not already arrived)");
        }
        appointment.registerArrival(LocalDateTime.now());
        administrativeStaff().logActivity("CHECK_IN", "APPOINTMENT", appointment.appointmentId());
        return appointment;
    }

    // the administrative staff member performing actions (created on first use)
    private AdministrativeStaff administrativeStaff() {
        for (ClinicStaff member : staff) {
            if (member instanceof AdministrativeStaff) return (AdministrativeStaff) member;
        }
        AdministrativeStaff admin = new AdministrativeStaff("STAFF-1", "Administrative Staff");
        staff.add(admin);
        return admin;
    }

    // close and finalize an appointment, saving free-text additional notes
    public Appointment completeAppointment(String appointmentId, String additionalNotes) {
        Appointment appointment = findAppointment(appointmentId);
        if (!appointment.isEligibleForConsultation()) {
            throw new IllegalStateException(
                    "Appointment cannot be finalized (it must be confirmed and the patient must have arrived)");
        }
        appointment.complete(additionalNotes == null ? "" : additionalNotes.trim());
        return appointment;
    }

    private Appointment findAppointment(String appointmentId) {
        for (Appointment a : appointments) {
            if (a.appointmentId().equals(appointmentId)) return a;
        }
        throw new IllegalStateException("Appointment not found");
    }

    public Appointment cancelAppointment(String appointmentId) {
        Appointment appointment = findAppointment(appointmentId);

        if (appointment.status().equals("CANCELLED")) {
            throw new IllegalStateException("Appointment is already cancelled");
        }

        if (appointment.status().equals("COMPLETED")) {
            throw new IllegalStateException("A completed appointment cannot be cancelled");
        }

        appointment.cancel();
        for (Resource resource : resources) resource.releaseFor(appointment);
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
