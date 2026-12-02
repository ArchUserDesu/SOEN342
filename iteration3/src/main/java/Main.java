import application.Terminal;
import persistence.SqliteStore;
import java.nio.file.Path;
import domain.model.*;
import infrastructure.ICal4jCalendarGateway;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Scanner;
import java.util.ArrayList;

public class Main {
    public static void main(String[] args) {
        SqliteStore store = new SqliteStore(Path.of("appointments.sqlite"));
        Terminal terminal = store.load();
        if (terminal.patients().isEmpty()) {
            Patient patient = new Patient("P001", "Emilie", "Lavoie", "LAVE99010101",
                    "RAMQ", LocalDate.of(1999, 1, 1), "514-555-0101");
            terminal = new Terminal(List.of(patient), new ArrayList<>(), new ArrayList<>(),
                    List.of(new Resource(1)));
            store.save(terminal);
        }

        // configure the calendar export gateway
        terminal.setCalendarGateway(new ICal4jCalendarGateway());

        Scanner input = new Scanner(System.in);

        boolean running = true;
        while (running) {
            System.out.println("\n=== Appointment Tracking System ===");
            System.out.println("1. Book an appointment");
            System.out.println("2. Search availability");
            System.out.println("3. Import availabilities from CSV");
            System.out.println("4. Export availabilities to CSV");
            System.out.println("5. Create a referral");
            System.out.println("6. Attach a referral to an appointment");
            System.out.println("7. List all appointments");
            System.out.println("8. Cancel an appointment");
            System.out.println("9. Export appointments to iCalendar (.ics)");
            System.out.println("10. Register patient arrival");
            System.out.println("11. Make availability");
            System.out.println("12. Finalize an appointment (with notes)");
            System.out.println("13. Record a consultation");
            System.out.println("14. Request waitlist placement");
            System.out.println("15. View waitlist");
            System.out.println("16. Offer an appointment to a waitlisted patient");
            System.out.println("17. Change waitlist priority");
            System.out.println("0. Exit");
            System.out.print("Choice: ");
            String choice = input.nextLine().trim();
            try {
                switch (choice) {
                    case "1": bookAppointment(terminal, input); store.save(terminal); break;
                    case "2": searchAvailability(terminal, input); break;
                    case "3": importCsv(terminal, input); store.save(terminal); break;
                    case "4": exportCsv(terminal, input); break;
                    case "5": createReferral(terminal, input); store.save(terminal); break;
                    case "6": attachReferral(terminal, input); store.save(terminal); break;
                    case "7": listAppointments(terminal); break;
                    case "8": cancelAppointment(terminal, input); store.save(terminal); break;
                    case "9": exportICal(terminal, input); break;
                    case "10": registerArrival(terminal, input); store.save(terminal); break;
                    case "11": makeAvailability(terminal, input); store.save(terminal); break;
                    case "12": completeAppointment(terminal, input); store.save(terminal); break;
                    case "13": recordConsultation(terminal, input); store.save(terminal); break;
                    case "14": requestWaitlistPlacement(terminal, input); store.save(terminal); break;
                    case "15": viewWaitlist(terminal); break;
                    case "16": offerToWaitlistedPatient(terminal, input); store.save(terminal); break;
                    case "17": changeWaitlistPriority(terminal, input); store.save(terminal); break;
                    case "0": running = false; break;
                    default: System.out.println("Invalid choice.");
                }
            } catch (RuntimeException error) {
                System.out.println("Rejected: " + error.getMessage());
            }
        }
    }

    private static void bookAppointment(Terminal terminal, Scanner input) {
        System.out.println("Available patients:");
        for (Patient patient : terminal.patients()) {
            System.out.println(patient.patientId() + " - "
                    + patient.firstName() + " " + patient.lastName());
        }
        System.out.print("Choose patient ID: ");
        String patientId = input.nextLine();
        System.out.print("Service type: ");
        String serviceType = input.nextLine();
        System.out.print("Year: ");
        int year = Integer.parseInt(input.nextLine().trim());
        System.out.print("Month: ");
        int month = Integer.parseInt(input.nextLine().trim());
        System.out.print("Day: ");
        int day = Integer.parseInt(input.nextLine().trim());
        System.out.print("Hour: ");
        int hour = Integer.parseInt(input.nextLine().trim());
        System.out.print("Minute: ");
        int minute = Integer.parseInt(input.nextLine().trim());

        LocalDateTime dateTime =
                LocalDateTime.of(year, month, day, hour, minute);

        terminal.requestAppointment(patientId, serviceType, dateTime);

        List<Appointment> appointments =
                terminal.getAppointmentsForPatient(patientId);

        System.out.println("\nAppointments for " + patientId + ":");
        if (appointments.isEmpty()) {
            System.out.println("No appointments");
        } else {
            for (Appointment appointment : appointments) {
                System.out.println(
                        appointment.appointmentId() + " | "
                        + appointment.dateTime() + " | "
                        + appointment.serviceType() + " | "
                        + appointment.status());
            }
        }
    }

    private static void importCsv(Terminal terminal, Scanner input) {
        System.out.print("CSV file to import: ");
        String path = input.nextLine().trim();

        int imported = terminal.importAvailabilityFromCSV(path);

        System.out.println("Imported " + imported + " availability slot(s).");

        for (String error : terminal.lastImportErrors()) {
            System.out.println("Skipped - " + error);
        }
    }

    private static void exportCsv(Terminal terminal, Scanner input) {
        System.out.print("CSV file to write: ");
        String path = input.nextLine().trim();

        int exported = terminal.exportAvailabilityToCSV(path);

        System.out.println("Exported " + exported
                + " availability slot(s) to " + path);
    }

    private static void searchAvailability(Terminal terminal, Scanner input) {
        System.out.print("From date (yyyy-MM-dd): ");
        LocalDate from = LocalDate.parse(input.nextLine().trim());

        System.out.print("To date (yyyy-MM-dd): ");
        LocalDate to = LocalDate.parse(input.nextLine().trim());

        System.out.print("Specialty (blank for any): ");
        String specialty = input.nextLine().trim();

        List<AppointmentSlot> slots =
                terminal.searchAvailability(null, specialty, from, to);

        if (slots.isEmpty()) {
            System.out.println("No availability found");
        }

        for (AppointmentSlot slot : slots) {
            System.out.println(
                    slot.schedule().professional().getDisplayName()
                    + " | " + slot.startTime()
                    + " - " + slot.endTime().toLocalTime());
        }
    }

    private static void createReferral(Terminal terminal, Scanner input) {
        System.out.print("Patient ID: ");
        String patientId = input.nextLine().trim();
        System.out.print("Referring professional ID: ");
        String referringId = input.nextLine().trim();
        System.out.print("Requested specialty name (blank for none): ");
        String specialtyName = input.nextLine().trim();
        System.out.print("Requested professional ID (blank for none): ");
        String requestedId = input.nextLine().trim();
        System.out.print("Clinical reason: ");
        String reason = input.nextLine().trim();
        System.out.print("Priority (ROUTINE/URGENT, blank = ROUTINE): ");
        String priority = input.nextLine().trim();

        Specialty specialty = specialtyName.isBlank() ? null
            : new Specialty("SPEC-" + specialtyName.toUpperCase(), specialtyName, "");

        Referral referral = terminal.createReferral(patientId, referringId, specialty, requestedId, reason, priority);

        System.out.println("Created " + referral.referralId()
            + " | priority: " + referral.priority()
            + " | status: " + referral.status());
    }

    private static void attachReferral(Terminal terminal, Scanner input) {
        System.out.print("Appointment ID: ");
        String appointmentId = input.nextLine().trim();
        System.out.print("Referral ID: ");
        String referralId = input.nextLine().trim();

        terminal.attachReferral(appointmentId, referralId);
        System.out.println("Referral " + referralId + " attached to " + appointmentId);
    }

    private static void listAppointments(Terminal terminal) {
        List<Appointment> all = terminal.appointments();

        if (all.isEmpty()) {
            System.out.println("No appointments");
            return;
        }

        for (Appointment a : all) {
            System.out.println(a.appointmentId() + " | " + a.patient().patientId()
                    + " | " + a.dateTime() + " | " + a.serviceType()
                    + " | " + a.status()
                    + (a.referral() != null ? " | " + a.referral().referralId() : "")
                    + (a.additionalNotes() == null || a.additionalNotes().isBlank()
                            ? "" : " | Notes: " + a.additionalNotes()));
        }
    }

    private static void cancelAppointment(Terminal terminal, Scanner input) {
        System.out.print("Appointment ID to cancel: ");
        String appointmentId = input.nextLine().trim();

        Appointment cancelled = terminal.cancelAppointment(appointmentId);
        System.out.println(cancelled.appointmentId() + " is now " + cancelled.status());

        // the system identifies eligible waitlisted patients automatically
        List<WaitlistEntry> eligible = terminal.eligibleWaitlistEntries(cancelled.slot());
        if (eligible.isEmpty()) {
            System.out.println("No eligible waitlisted patients for the freed slot.");
        } else {
            System.out.println("Eligible waitlisted patients for the freed slot (best priority first):");
            printWaitlist(eligible);
            System.out.println("Use option 16 to offer the slot " + cancelled.slot().slotId() + " by phone.");
        }
    }

    // export appointments to an iCalendar file
    private static void exportICal(Terminal terminal, Scanner input) {
        System.out.print("Export by (1 = professional, 2 = patient, 3 = referral type): ");
        String choice = input.nextLine().trim();

        String mode;
        String prompt;

        switch (choice) {
            case "1":
                mode = "PROFESSIONAL";
                prompt = "Professional ID: ";
                break;
            case "2":
                mode = "PATIENT";
                prompt = "Patient ID: ";
                break;
            case "3":
                mode = "REFERRAL";
                prompt = "Referral type (e.g. specialty name): ";
                break;
            default:
                System.out.println("Invalid choice.");
                return;
        }

        System.out.print(prompt);
        String key = input.nextLine().trim();

        System.out.print("Start date yyyy-MM-dd (blank = today): ");
        String fromText = input.nextLine().trim();
        LocalDate from = fromText.isBlank() ? null : LocalDate.parse(fromText);

        System.out.print("File to write (e.g. appointments.ics): ");
        String path = input.nextLine().trim();

        int count = terminal.exportAppointmentsToICal(mode, key, from, path);

        if (count == 0){
            System.out.println("No matching appointments. No file created.");
        } else {
            System.out.println("Exported " + count + " appointment(s) to " + path);
        }
    }

    private static void registerArrival(Terminal terminal, Scanner input) {
        System.out.print("Search patient (insurance number, date of birth yyyy-MM-dd, phone or name): ");
        String criteria = input.nextLine().trim();
        List<Appointment> matches = terminal.searchTodaysAppointments(criteria);
        if (matches.isEmpty()) {
            System.out.println("No appointment found for today. Retry the search or return to the menu.");
            return;
        }
        System.out.println("Today's matching appointments:");
        for (Appointment a : matches) {
            System.out.println(a.appointmentId() + " | " + a.patient().firstName() + " "
                    + a.patient().lastName() + " | " + a.startTime().toLocalTime()
                    + " | " + a.serviceType() + " | " + a.status()
                    + " | arrival: " + a.arrivalStatus());
        }
        System.out.print("Appointment ID to check in: ");
        String appointmentId = input.nextLine().trim();

        // the selected appointment must be one of the search results
        boolean found = false;
        for (Appointment match : matches) {
            if (match.appointmentId().equals(appointmentId)) { found = true; break; }
        }
        if (!found) {
            System.out.println("Appointment not found in search results.");
            return;
        }

        System.out.print("Confirm patient arrival? (y/n): ");
        if (!input.nextLine().trim().equalsIgnoreCase("y")) {
            System.out.println("Check-in cancelled. Nothing was changed.");
            return;
        }
        Appointment a = terminal.registerArrival(appointmentId);
        System.out.println("Arrival registered: " + a.appointmentId() + " | "
                + a.arrivalStatus() + " at " + a.arrivalTime()
                + " (activity record created)");
    }

    private static void makeAvailability(Terminal terminal, Scanner input) {
        List<HealthcareProfessional> professionals = terminal.professionals();
        if (professionals.isEmpty()) {
            System.out.println("No professionals in the system yet. Import them from CSV first (option 3).");
            return;
        }
        System.out.println("Professionals:");
        for (HealthcareProfessional p : professionals) {
            if (p instanceof InternalHealthcareProfessional) {
                System.out.println(p.professionalId() + " - " + p.getDisplayName());
            }
        }
        System.out.print("Professional ID: ");
        String professionalId = input.nextLine().trim();
        System.out.print("From date (yyyy-MM-dd): ");
        LocalDate from = LocalDate.parse(input.nextLine().trim());
        System.out.print("To date (yyyy-MM-dd): ");
        LocalDate to = LocalDate.parse(input.nextLine().trim());
        System.out.print("Repeat pattern (DAILY, MONTHLY, or weekdays like MONDAY,WEDNESDAY): ");
        String pattern = input.nextLine().trim();
        System.out.print("Start time (HH:mm): ");
        LocalTime start = LocalTime.parse(input.nextLine().trim());
        System.out.print("End time (HH:mm): ");
        LocalTime end = LocalTime.parse(input.nextLine().trim());

        List<AppointmentSlot> created = terminal.makeAvailability(professionalId, from, to, pattern, start, end);
        if (created.isEmpty()) {
            System.out.println("No dates matched that pattern in the range. Nothing was created.");
            return;
        }
        System.out.println("Created " + created.size() + " availability slot(s):");
        for (AppointmentSlot slot : created) {
            System.out.println(slot.startTime() + " -> " + slot.endTime());
        }
    }

    private static void completeAppointment(Terminal terminal, Scanner input) {
        System.out.print("Appointment ID to finalize: ");
        String appointmentId = input.nextLine().trim();
        System.out.print("Additional notes (fees, follow-up, prescriptions... free text): ");
        String notes = input.nextLine();
        Appointment a = terminal.completeAppointment(appointmentId, notes);
        System.out.println(a.appointmentId() + " is now " + a.status()
                + (a.additionalNotes().isBlank() ? "" : " | notes saved"));
    }

    private static void recordConsultation(Terminal terminal, Scanner input) {
        System.out.print("Patient search (insurance number, date of birth, phone number or name): ");
        List<Appointment> arrived = terminal.searchArrivedAppointments(input.nextLine().trim());
        if (arrived.isEmpty()) {
            System.out.println("No arrived appointment found for today.");
            return;
        }
        for (Appointment a : arrived) {
            System.out.println(a.appointmentId() + " | " + a.patient().firstName() + " " + a.patient().lastName()
                    + " | " + a.startTime() + " | " + a.serviceType());
        }
        System.out.print("Appointment ID: ");
        Consultation consultation = terminal.startConsultation(input.nextLine().trim());
        System.out.println("Consultation " + consultation.consultationId() + " started.");

        System.out.print("Observations: ");
        String observations = input.nextLine();
        System.out.print("Diagnoses: ");
        String diagnoses = input.nextLine();
        System.out.print("Treatment recommendations: ");
        String treatment = input.nextLine();
        System.out.print("Follow-up requirements: ");
        String followup = input.nextLine();
        terminal.recordClinicalInformation(consultation.consultationId(), observations, diagnoses, treatment, followup);
        System.out.println("Clinical information recorded.");

        System.out.print("End the consultation now? (y/n): ");
        if (input.nextLine().trim().equalsIgnoreCase("y")) {
            terminal.endConsultation(consultation.consultationId());
            System.out.println("Consultation " + consultation.consultationId() + " is " + consultation.status()
                    + ". Use option 12 to finalize the appointment.");
        } else {
            System.out.println("Consultation left in progress.");
        }
    }

    private static void requestWaitlistPlacement(Terminal terminal, Scanner input) {
        System.out.println("Available patients:");
        for (Patient patient : terminal.patients()) {
            System.out.println(patient.patientId() + " - " + patient.firstName() + " " + patient.lastName());
        }
        System.out.print("Patient ID: ");
        String patientId = input.nextLine().trim();
        System.out.print("Professional ID (blank for any): ");
        String professionalId = input.nextLine().trim();
        System.out.print("Specialty (blank for any): ");
        String specialty = input.nextLine().trim();
        System.out.print("From date (yyyy-MM-dd): ");
        LocalDate from = LocalDate.parse(input.nextLine().trim());
        System.out.print("To date (yyyy-MM-dd): ");
        LocalDate to = LocalDate.parse(input.nextLine().trim());

        WaitlistEntry entry = terminal.requestWaitlistPlacement(patientId, professionalId, specialty, from, to);
        System.out.println("Waitlist entry " + entry.entryId() + " created with priority " + entry.priority() + ".");
    }

    private static void viewWaitlist(Terminal terminal) {
        List<WaitlistEntry> entries = terminal.searchWaitlist(null);
        if (entries.isEmpty()) {
            System.out.println("The waitlist is empty.");
            return;
        }
        printWaitlist(entries);
    }

    private static void printWaitlist(List<WaitlistEntry> entries) {
        for (WaitlistEntry entry : entries) {
            String target = entry.requestedProfessional() != null
                    ? entry.requestedProfessional().getDisplayName() : entry.requestedSpecialty().name();
            System.out.println(entry.entryId() + " | priority " + entry.priority() + " | "
                    + entry.patient().firstName() + " " + entry.patient().lastName()
                    + " (" + entry.patient().phoneNumber() + ") | " + target
                    + " | " + entry.dateFrom() + " to " + entry.dateTo());
        }
    }

    private static void offerToWaitlistedPatient(Terminal terminal, Scanner input) {
        System.out.print("Slot ID to offer: ");
        String slotId = input.nextLine().trim();
        System.out.print("Waitlist entry ID (see option 15 or the cancel output): ");
        String entryId = input.nextLine().trim();

        AppointmentOffer offer = terminal.offerAppointment(entryId, slotId);
        System.out.println("Offer " + offer.offerId() + " recorded. Call the patient at "
                + offer.waitlistEntry().patient().phoneNumber() + ".");
        System.out.print("Did the patient accept? (y/n): ");
        boolean accepted = input.nextLine().trim().equalsIgnoreCase("y");

        Appointment booked = terminal.respondToOffer(offer.offerId(), accepted);
        if (booked != null) {
            System.out.println("Appointment " + booked.appointmentId() + " booked for " + booked.startTime() + ".");
            return;
        }
        System.out.println("Offer declined.");
        System.out.print("Remove the patient from the waitlist? (y/n): ");
        if (input.nextLine().trim().equalsIgnoreCase("y")) {
            terminal.removeFromWaitlist(entryId);
            System.out.println("Patient removed from the waitlist.");
        }
    }

    private static void changeWaitlistPriority(Terminal terminal, Scanner input) {
        viewWaitlist(terminal);
        System.out.print("Waitlist entry ID: ");
        String entryId = input.nextLine().trim();
        System.out.print("New priority (1 = highest): ");
        int priority = Integer.parseInt(input.nextLine().trim());
        terminal.changeWaitlistPriority(entryId, priority);
        System.out.println("Priority of " + entryId + " is now " + priority + ".");
    }
}
