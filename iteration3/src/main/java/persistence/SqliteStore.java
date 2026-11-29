package persistence;

import application.Terminal;
import domain.model.*;

import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class SqliteStore {
    private final Path database;

    public SqliteStore(Path database) {
        this.database = database.toAbsolutePath();
    }

    private Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    // initialize the database tables using schema.sql
    private void initializeDatabase(Connection connection) throws SQLException {
        try (InputStream input = SqliteStore.class.getResourceAsStream("/schema.sql")) {
            if (input == null) {
                throw new IllegalStateException("schema.sql not found");
            }

            String schema = new String(input.readAllBytes(), StandardCharsets.UTF_8);

            try (Statement statement = connection.createStatement()) {
                for (String sql : schema.split(";")) {
                    if (!sql.isBlank()) {
                        statement.execute(sql.trim());
                    }
                }
            }
        } catch (IOException error) {
            throw new IllegalStateException("Could not read database schema", error);
        }
    }

    public Terminal load() {
        try (Connection connection = connect()) {
            initializeDatabase(connection);
            Map<String, Patient> patients = new LinkedHashMap<>();
            Map<String, HealthcareProfessional> professionals = new LinkedHashMap<>();
            Map<String, Specialty> specialties = new LinkedHashMap<>();
            Map<String, ClinicLocation> locations = new LinkedHashMap<>();
            Map<String, Schedule> schedules = new LinkedHashMap<>();
            Map<String, AppointmentSlot> slots = new LinkedHashMap<>();
            Map<String, Referral> referrals = new LinkedHashMap<>();
            Map<String, Appointment> appointments = new LinkedHashMap<>();
            Map<String, Resource> resources = new LinkedHashMap<>();
            Map<String, Consultation> consultations = new LinkedHashMap<>();
            Map<String, WaitlistEntry> waitlistEntries = new LinkedHashMap<>();
            Map<String, ClinicStaff> staff = new LinkedHashMap<>();

            read(connection, "SELECT * FROM patients", row -> {
                Patient patient = new Patient(row.getString("patient_id"), row.getString("first_name"),
                        row.getString("last_name"), row.getString("insurance_number"),
                        row.getString("coverage_type"), LocalDate.parse(row.getString("date_of_birth")),
                        row.getString("phone_number"));
                patients.put(patient.patientId(), patient);
            });
            read(connection, "SELECT * FROM healthcare_professionals", row -> {
                String id = row.getString("professional_id");
                HealthcareProfessional professional = "INTERNAL".equals(row.getString("kind"))
                        ? new InternalHealthcareProfessional(id, row.getString("first_name"), row.getString("last_name"),
                        row.getString("title"), row.getString("professional_information"), row.getString("phone_number"))
                        : new ExternalHealthcareProfessional(id, row.getString("first_name"), row.getString("last_name"),
                        row.getString("title"), row.getString("professional_information"), row.getString("phone_number"),
                        row.getString("organization"), row.getString("contact_address"));
                professionals.put(id, professional);
            });
            read(connection, "SELECT * FROM specialties", row -> {
                Specialty specialty = new Specialty(row.getString("specialty_id"), row.getString("name"),
                        row.getString("description"));
                specialties.put(specialty.specialtyId(), specialty);
            });
            read(connection, "SELECT * FROM clinic_locations", row -> {
                ClinicLocation location = new ClinicLocation(row.getString("location_id"), row.getString("name"),
                        row.getString("address"), row.getString("phone_number"));
                locations.put(location.locationId(), location);
            });
            read(connection, "SELECT * FROM professional_specialties", row -> {
                InternalHealthcareProfessional professional = (InternalHealthcareProfessional)
                        professionals.get(row.getString("professional_id"));
                professional.addSpecialty(specialties.get(row.getString("specialty_id")));
            });
            read(connection, "SELECT * FROM professional_locations", row -> {
                InternalHealthcareProfessional professional = (InternalHealthcareProfessional)
                        professionals.get(row.getString("professional_id"));
                professional.addClinicLocation(locations.get(row.getString("location_id")));
            });
            read(connection, "SELECT * FROM schedules", row -> {
                InternalHealthcareProfessional professional = (InternalHealthcareProfessional)
                        professionals.get(row.getString("professional_id"));
                Schedule schedule = new Schedule(row.getString("schedule_id"), row.getString("schedule_constraints"), professional);
                professional.addSchedule(schedule);
                schedules.put(schedule.scheduleId(), schedule);
            });
            read(connection, "SELECT * FROM appointment_slots", row -> {
                Schedule schedule = schedules.get(row.getString("schedule_id"));
                AppointmentSlot slot = new AppointmentSlot(row.getString("slot_id"),
                        LocalDateTime.parse(row.getString("start_time")),
                        LocalDateTime.parse(row.getString("end_time")), schedule);
                schedule.restoreSlot(slot);
                slots.put(slot.slotId(), slot);
            });
            read(connection, "SELECT * FROM referrals", row -> {
                Referral referral = new Referral(row.getString("referral_id"),
                        patients.get(row.getString("patient_id")),
                        professionals.get(row.getString("referring_professional_id")),
                        specialties.get(row.getString("requested_specialty_id")),
                        professionals.get(row.getString("requested_professional_id")),
                        row.getString("clinical_reason"), row.getString("priority"));
                referral.updateStatus(row.getString("status"));
                referrals.put(referral.referralId(), referral);
            });
            read(connection, "SELECT * FROM appointments ORDER BY date_time", row -> {
                String arrival = row.getString("arrival_time");
                AppointmentSlot slot = slots.get(row.getString("slot_id"));
                Appointment appointment = Appointment.restore(row.getString("appointment_id"),
                        patients.get(row.getString("patient_id")), row.getString("service_type"),
                        LocalDateTime.parse(row.getString("date_time")), slot, row.getString("status"),
                        arrival == null ? null : LocalDateTime.parse(arrival),
                        row.getString("arrival_status"), referrals.get(row.getString("referral_id")),
                        row.getString("additional_notes"));
                if (!"CANCELLED".equals(appointment.status())) slot.reserve(appointment);
                appointments.put(appointment.appointmentId(), appointment);
            });
            read(connection, "SELECT * FROM resources", row -> {
                Resource resource = new Resource(row.getString("resource_id"), row.getString("name"),
                        row.getString("type"), row.getInt("capacity"));
                resources.put(resource.resourceId(), resource);
            });
            read(connection, "SELECT * FROM resource_allocations", row -> {
                Resource resource = resources.get(row.getString("resource_id"));
                ResourceAllocation allocation = new ResourceAllocation(row.getString("allocation_id"),
                        appointments.get(row.getString("appointment_id")), resource,
                        LocalDateTime.parse(row.getString("start_time")),
                        LocalDateTime.parse(row.getString("end_time")), row.getInt("quantity"), row.getString("status"));
                resource.restoreAllocation(allocation);
            });
            read(connection, "SELECT * FROM consultations", row -> {
                String endedAt = row.getString("ended_at");
                Consultation consultation = Consultation.restore(row.getString("consultation_id"),
                        LocalDateTime.parse(row.getString("started_at")),
                        endedAt == null ? null : LocalDateTime.parse(endedAt), row.getString("status"),
                        appointments.get(row.getString("appointment_id")),
                        (InternalHealthcareProfessional) professionals.get(row.getString("professional_id")));
                consultations.put(consultation.consultationId(), consultation);
            });
            read(connection, "SELECT * FROM clinical_records", row -> {
                ClinicalRecord record = new ClinicalRecord(row.getString("record_id"),
                        LocalDateTime.parse(row.getString("recorded_at")), row.getString("observations"),
                        row.getString("diagnoses"), row.getString("treatment_recommendations"),
                        row.getString("followup_requirements"));
                consultations.get(row.getString("consultation_id")).restoreClinicalRecord(record);
            });
            read(connection, "SELECT * FROM waitlist_entries", row -> {
                WaitlistEntry entry = new WaitlistEntry(row.getString("entry_id"),
                        patients.get(row.getString("patient_id")),
                        (InternalHealthcareProfessional) professionals.get(row.getString("requested_professional_id")),
                        specialties.get(row.getString("requested_specialty_id")),
                        LocalDate.parse(row.getString("date_from")), LocalDate.parse(row.getString("date_to")),
                        row.getInt("priority"), LocalDateTime.parse(row.getString("created_at")));
                entry.restoreStatus(row.getString("status"));
                waitlistEntries.put(entry.entryId(), entry);
            });
            read(connection, "SELECT * FROM appointment_offers", row -> {
                String responseAt = row.getString("response_at");
                WaitlistEntry entry = waitlistEntries.get(row.getString("entry_id"));
                entry.restoreOffer(AppointmentOffer.restore(row.getString("offer_id"),
                        slots.get(row.getString("slot_id")), entry,
                        LocalDateTime.parse(row.getString("offered_at")),
                        responseAt == null ? null : LocalDateTime.parse(responseAt),
                        row.getString("status"), row.getString("contact_method")));
            });
            read(connection, "SELECT * FROM clinic_staff", row -> {
                ClinicStaff member = "ADMINISTRATIVE".equals(row.getString("kind"))
                        ? new AdministrativeStaff(row.getString("staff_id"), row.getString("role"))
                        : new ClinicStaff(row.getString("staff_id"), row.getString("role"));
                staff.put(member.staffId(), member);
            });
            read(connection, "SELECT * FROM activity_records", row -> {
                ActivityRecord record = new ActivityRecord(row.getString("activity_id"),
                        LocalDateTime.parse(row.getString("timestamp")), row.getString("action"),
                        row.getString("target_type"), row.getString("target_id"), row.getString("outcome"));
                staff.get(row.getString("staff_id")).restoreActivity(record);
            });
            return new Terminal(new ArrayList<>(patients.values()), new ArrayList<>(professionals.values()),
                    new ArrayList<>(schedules.values()), new ArrayList<>(resources.values()),
                    new ArrayList<>(referrals.values()), new ArrayList<>(appointments.values()),
                    new ArrayList<>(consultations.values()), new ArrayList<>(waitlistEntries.values()),
                    new ArrayList<>(staff.values()));
        } catch (SQLException error) {
            throw new IllegalStateException("Could not load SQLite database", error);
        }
    }

    public void save(Terminal terminal) {
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try {
                try (Statement statement = connection.createStatement()) {
                    for (String table : List.of("activity_records", "clinic_staff", "clinical_records",
                            "consultations", "appointment_offers", "waitlist_entries",
                            "resource_allocations", "appointments", "referrals",
                            "appointment_slots", "schedules", "professional_locations", "professional_specialties",
                            "clinic_locations", "specialties", "healthcare_professionals", "resources", "patients")) {
                        statement.executeUpdate("DELETE FROM " + table);
                    }
                }
                for (Patient p : terminal.patients()) execute(connection,
                        "INSERT INTO patients VALUES (?,?,?,?,?,?,?)", p.patientId(), p.firstName(), p.lastName(),
                        p.insuranceNumber(), p.coverageType(), p.dateOfBirth().toString(), p.phoneNumber());

                Map<String, HealthcareProfessional> professionals = new LinkedHashMap<>();
                for (HealthcareProfessional p : terminal.professionals()) professionals.put(p.professionalId(), p);
                for (Referral r : terminal.referrals()) {
                    professionals.put(r.referringProfessional().professionalId(), r.referringProfessional());
                    if (r.requestedProfessional() != null)
                        professionals.put(r.requestedProfessional().professionalId(), r.requestedProfessional());
                }
                for (WaitlistEntry entry : terminal.waitlistEntries()) {
                    if (entry.requestedProfessional() != null)
                        professionals.put(entry.requestedProfessional().professionalId(), entry.requestedProfessional());
                }
                for (HealthcareProfessional p : professionals.values()) execute(connection,
                        "INSERT INTO healthcare_professionals VALUES (?,?,?,?,?,?,?,?,?)", p.professionalId(),
                        p instanceof InternalHealthcareProfessional ? "INTERNAL" : "EXTERNAL", p.firstName(),
                        p.lastName(), p.title(), p.professionalInformation(), p.phoneNumber(),
                        p instanceof ExternalHealthcareProfessional external ? external.organization() : null,
                        p instanceof ExternalHealthcareProfessional external ? external.contactAddress() : null);

                Map<String, Specialty> specialties = new LinkedHashMap<>();
                Map<String, ClinicLocation> locations = new LinkedHashMap<>();
                Map<String, Schedule> schedules = new LinkedHashMap<>();
                for (HealthcareProfessional p : professionals.values()) {
                    if (p instanceof InternalHealthcareProfessional internal) {
                        for (Specialty s : internal.specialties()) specialties.put(s.specialtyId(), s);
                        for (ClinicLocation l : internal.clinicLocations()) locations.put(l.locationId(), l);
                        for (Schedule s : internal.schedules()) schedules.put(s.scheduleId(), s);
                    }
                }
                for (Referral r : terminal.referrals())
                    if (r.requestedSpecialty() != null)
                        specialties.put(r.requestedSpecialty().specialtyId(), r.requestedSpecialty());
                for (WaitlistEntry entry : terminal.waitlistEntries())
                    if (entry.requestedSpecialty() != null)
                        specialties.put(entry.requestedSpecialty().specialtyId(), entry.requestedSpecialty());
                for (Specialty s : specialties.values()) execute(connection,
                        "INSERT INTO specialties VALUES (?,?,?)", s.specialtyId(), s.name(), s.description());
                for (ClinicLocation l : locations.values()) execute(connection,
                        "INSERT INTO clinic_locations VALUES (?,?,?,?)", l.locationId(), l.name(), l.address(), l.phoneNumber());
                for (HealthcareProfessional p : professionals.values()) {
                    if (p instanceof InternalHealthcareProfessional internal) {
                        for (Specialty s : internal.specialties()) execute(connection,
                                "INSERT OR IGNORE INTO professional_specialties VALUES (?,?)", p.professionalId(), s.specialtyId());
                        for (ClinicLocation l : internal.clinicLocations()) execute(connection,
                                "INSERT OR IGNORE INTO professional_locations VALUES (?,?)", p.professionalId(), l.locationId());
                    }
                }
                for (Schedule s : schedules.values()) {
                    execute(connection, "INSERT INTO schedules VALUES (?,?,?)", s.scheduleId(),
                            s.scheduleConstraints(), s.professional().professionalId());
                    for (AppointmentSlot slot : s.slots()) execute(connection,
                            "INSERT INTO appointment_slots VALUES (?,?,?,?)", slot.slotId(),
                            slot.startTime().toString(), slot.endTime().toString(), s.scheduleId());
                }
                for (Referral r : terminal.referrals()) execute(connection,
                        "INSERT INTO referrals VALUES (?,?,?,?,?,?,?,?)", r.referralId(), r.patient().patientId(),
                        r.referringProfessional().professionalId(),
                        r.requestedSpecialty() == null ? null : r.requestedSpecialty().specialtyId(),
                        r.requestedProfessional() == null ? null : r.requestedProfessional().professionalId(),
                        r.clinicalReason(), r.priority(), r.status());
                for (Appointment a : terminal.appointments()) execute(connection,
                        "INSERT INTO appointments VALUES (?,?,?,?,?,?,?,?,?,?)", a.appointmentId(),
                        a.patient().patientId(), a.slot().slotId(),
                        a.referral() == null ? null : a.referral().referralId(),
                        a.dateTime().toString(), a.serviceType(), a.status(),
                        a.arrivalTime() == null ? null : a.arrivalTime().toString(),
                        a.arrivalStatus(), a.additionalNotes());
                for (Resource r : terminal.resources()) {
                    execute(connection, "INSERT INTO resources VALUES (?,?,?,?)", r.resourceId(), r.name(), r.type(), r.capacity());
                    for (ResourceAllocation allocation : r.allocations()) execute(connection,
                            "INSERT INTO resource_allocations VALUES (?,?,?,?,?,?,?)", allocation.allocationId(),
                            r.resourceId(), allocation.appointment().appointmentId(), allocation.startTime().toString(),
                            allocation.endTime().toString(), allocation.quantity(), allocation.status());
                }
                for (Consultation consultation : terminal.consultations()) {
                    execute(connection, "INSERT INTO consultations VALUES (?,?,?,?,?,?)",
                            consultation.consultationId(), consultation.appointment().appointmentId(),
                            consultation.professional().professionalId(), consultation.startedAt().toString(),
                            consultation.endedAt() == null ? null : consultation.endedAt().toString(),
                            consultation.status());
                    for (ClinicalRecord record : consultation.clinicalRecords()) execute(connection,
                            "INSERT INTO clinical_records VALUES (?,?,?,?,?,?,?)", record.recordId(),
                            consultation.consultationId(), record.recordedAt().toString(), record.observations(),
                            record.diagnoses(), record.treatmentRecommendations(), record.followupRequirements());
                }
                for (WaitlistEntry entry : terminal.waitlistEntries()) {
                    execute(connection, "INSERT INTO waitlist_entries VALUES (?,?,?,?,?,?,?,?,?)", entry.entryId(),
                            entry.patient().patientId(), entry.requestedProfessional() == null ? null
                                : entry.requestedProfessional().professionalId(),
                            entry.requestedSpecialty() == null ? null : entry.requestedSpecialty().specialtyId(),
                            entry.dateFrom().toString(), entry.dateTo().toString(), entry.priority(),
                            entry.status(), entry.createdAt().toString());
                    for (AppointmentOffer offer : entry.offers()) execute(connection,
                            "INSERT INTO appointment_offers VALUES (?,?,?,?,?,?,?)", offer.offerId(),
                            offer.slot().slotId(), entry.entryId(), offer.offeredAt().toString(),
                            offer.responseAt() == null ? null : offer.responseAt().toString(),
                            offer.status(), offer.contactMethod());
                }
                for (ClinicStaff member : terminal.staff()) {
                    execute(connection, "INSERT INTO clinic_staff VALUES (?,?,?)", member.staffId(),
                            member instanceof AdministrativeStaff ? "ADMINISTRATIVE" : "CLINIC", member.role());
                    for (ActivityRecord record : member.activityRecords()) execute(connection,
                            "INSERT INTO activity_records VALUES (?,?,?,?,?,?,?)", record.activityId(),
                            member.staffId(), record.timestamp().toString(), record.action(),
                            record.targetType(), record.targetId(), record.outcome());
                }
                connection.commit();
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Could not save SQLite database", error);
        }
    }

    private interface RowReader { void accept(ResultSet row) throws SQLException; }

    private static void read(Connection connection, String sql, RowReader reader) throws SQLException {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) reader.accept(result);
        }
    }

    private static void execute(Connection connection, String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            statement.executeUpdate();
        }
    }
}
