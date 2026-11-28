import application.Terminal;
import domain.model.*;
import infrastructure.ICal4jCalendarGateway;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Scanner;
import java.util.ArrayList;

public class Main {
    public static void main(String[] args) {
        Patient patient = new Patient("P001", "Emilie", "Lavoie", "LAVE99010101",
                "RAMQ", LocalDate.of(1999, 1, 1), "514-555-0101");

        // System starts fresh, professionals and schedules are loaded with "Import from CSV"
        Terminal terminal = new Terminal(
                List.of(patient), new ArrayList<>(), new ArrayList<>(),
                List.of(new Resource(1)));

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
            System.out.println("0. Exit");
            System.out.print("Choice: ");
            String choice = input.nextLine().trim();
            try {
                switch (choice) {
                    case "1": bookAppointment(terminal, patient, input); break;
                    case "2": searchAvailability(terminal, input); break;
                    case "3": importCsv(terminal, input); break;
                    case "4": exportCsv(terminal, input); break;
                    case "5": createReferral(terminal, input); break;
                    case "6": attachReferral(terminal, input); break;
                    case "7": listAppointments(terminal); break;
                    case "8": cancelAppointment(terminal, input); break;
                    case "9": exportICal(terminal, input); break;
                    case "0": running = false; break;
                    default: System.out.println("Invalid choice.");
                }
            } catch (RuntimeException error) {
                System.out.println("Rejected: " + error.getMessage());
            }
        }
    }

    private static void bookAppointment(Terminal terminal, Patient patient, Scanner input) {
        System.out.println("Available patients:");
        System.out.println(patient.patientId() + " - "
                + patient.firstName() + " " + patient.lastName());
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

        try {
            terminal.requestAppointment(patientId, serviceType, dateTime);
        } catch (IllegalStateException error) {
            System.out.println("Rejected: " + error.getMessage());
        }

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

    // create a referral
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
            + " | type: " + referral.referralType()
            + " | priority: " + referral.priority()
            + " | status: " + referral.status());
    }

    // attach a referral to an appointment
    private static void attachReferral(Terminal terminal, Scanner input) {
        System.out.print("Appointment ID: ");
        String appointmentId = input.nextLine().trim();
        System.out.print("Referral ID: ");
        String referralId = input.nextLine().trim();

        terminal.attachReferral(appointmentId, referralId);
        System.out.println("Referral " + referralId + " attached to " + appointmentId);
    }

    // display all appointments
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
                    + (a.referral() != null ? " | " + a.referral().referralId() : ""));
        }
    }

    // cancel an existing appointment 
    private static void cancelAppointment(Terminal terminal, Scanner input) {
        System.out.print("Appointment ID to cancel: ");
        String appointmentId = input.nextLine().trim();

        Appointment cancelled = terminal.cancelAppointment(appointmentId);
        System.out.println(cancelled.appointmentId() + " is now " + cancelled.status());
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
}
