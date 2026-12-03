# SOEN 342 – Appointment Tracking System

A command-line Appointment Tracking System for a clinic. It manages patients, healthcare professionals, availabilities, appointments, referrals, consultations and a waitlist, and persists everything in SQLite.

## Team

| Team Member | Role | ID | Github Username |
|---|---|---|---|
| Aymane Ajbar | Leader | 40276382 | ArchUserDesu |
| Youssef Dammak | Member | 40273615 | youssefdammak |
| Shekinah Nagarasa | Member | 40287073 | shekinah-jn |

## Features

| Menu | Feature |
|---|---|
| 1 | Book an appointment (checks the professional's availability and resources) |
| 2 | Search availability (by professional and/or specialty, date range) |
| 3 / 4 | Import / export availabilities from / to CSV |
| 5 / 6 | Create a referral / attach a referral to an appointment |
| 7 | List all appointments |
| 8 | Cancel an appointment (the system then identifies the eligible waitlisted patients automatically) |
| 9 | Export appointments to iCalendar (`.ics`) by professional, patient or referral type |
| 10 | Register patient arrival |
| 11 | Make availability (date range, repetition pattern, start and end time) |
| 12 | Finalize an appointment, with free-text additional notes |
| 13 | Record a consultation (clinical information for an arrived patient) |
| 14 | Request waitlist placement |
| 15 | View the waitlist |
| 16 | Offer an appointment to a waitlisted patient (offer is made by phone; accepting books the appointment, declining can remove the patient) |
| 17 | Change waitlist priority (1 = highest) |

Payments, invoices and electronic prescribing are out of scope for this implementation (decision of the Board of Directors). Fees, prescriptions and other details are written in the appointment's *additional notes* when it is finalized (menu 12).

## How to run

Requirements: JDK 17 or newer and Maven 3.9+.

```
cd iteration3
mvn compile exec:java
```

The app stores its data in `appointments.sqlite`, created in the directory it is started from (the schema is in `src/main/resources/schema.sql`). A new database is seeded with one patient (`P001`). To load availabilities, use menu option 3 with `availability_sample.csv`:

```
First Name,Last Name,Title,Specialty,Date,Start,End
Amélie,Tremblay,Dr.,Family Medicine,2026-11-02,09:00,09:30
```

## Quick start for testing

**1. Load the professionals and availabilities.** Run option 3 and enter `availability_sample.csv` (it is in `iteration3/`). Professionals get their IDs in the order they appear in the file, and the specialty name is what you type as the "service type" when booking:

| Professional ID | Professional | Specialty (use this exact name) | Sample availability |
|---|---|---|---|
| `PRO001` | Dr. Amélie Tremblay | Family Medicine | 2026-11-02, 09:00–10:00 (two 30-minute slots) |
| `PRO002` | Dr. Marc Bouchard | Cardiology | 2026-11-02 10:00–11:00; 2026-11-04 14:00–15:00 |
| `PRO003` | Nurse Practitioner Sophie Gagnon | Primary Care | 2026-11-02, 11:00–11:30 |
| `PRO004` | Dr. Nadia Haddad | Dermatology | 2026-11-03, 13:00–14:00 (two 30-minute slots) |
| `PRO005` | Dr. David Roy | Orthopedics | 2026-11-04, 08:00–08:45 |

**2. Find where the IDs are shown.**

| ID | Where to see it |
|---|---|
| Patient ID (`P001`) | Listed at the start of options 1 and 14 |
| Professional ID (`PRO001`…) | Listed at the start of option 11 (and in the table above) |
| Appointment ID (`APT-1`…) | Printed by option 7 (list all appointments), and by options 10, 12 and 13 when you search |
| Referral ID (`REF-1`…) | Printed when you create a referral (option 5) |
| Waitlist entry ID (`WL-1`…) | Printed by option 15 |
| Slot ID | Printed by option 8 when a cancellation frees a slot |

**3. Search for availability (option 2).** Enter a from date and a to date (`yyyy-MM-dd`) and a specialty, or leave the specialty blank for any. For the sample file, use `2026-11-02` to `2026-11-04` and `Cardiology`. The result lists professional, start and end time.

**4. Book an appointment (option 1).** Enter `P001`, a specialty name from the table (for example `Cardiology`) and a date and time equal to a listed slot's start time (for example 2026, 11, 2, 10, 0). If nothing matches, the system explains why. Use option 2 to find a valid time. A date in the past is fine for booking, but see step 5 for arrival.

**5. Test patient arrival (option 10) with an appointment for today.** Registering an arrival only works for an appointment dated **today**, and the sample CSV dates are fixed in 2026-11. Create availability for today with option 11:

1. Choose option 11 and enter a professional ID, for example `PRO001`.
2. From date and to date: today's date (`yyyy-MM-dd`).
3. Repeat pattern: `DAILY`. (You can also use `MONTHLY`, or weekdays such as `MONDAY,WEDNESDAY`.)
4. Start time and end time, for example `09:00` and `10:00`. Option 11 creates one slot per matching day that starts at the start time.
5. Book with option 1: patient `P001`, service type `Family Medicine` (the specialty of `PRO001`), today's year, month, day, and **exactly the start time** of the slot (hour `9`, minute `0`). A time inside the window that is not the slot's start is rejected.
6. Choose option 10, search the patient (insurance number `LAVE99010101`, or the name `Emilie` / `Lavoie`), then type the appointment ID it lists (for example `APT-2`) and confirm with `y`.

**6. Continue the flow.** Record the consultation (13) for the arrived patient, then finalize the appointment with notes (12). Full typical flow: import the CSV (3) → make availability for today (11) → book (1) → register arrival (10) → record consultation (13) → finalize with notes (12).

**Waitlist test.** Option 14 only accepts a request when no availability exists in the requested range (for example `Cardiology` in December 2026). To see an offer: cancel a booked appointment (8), read the eligible waitlist entries it prints, then offer the slot with option 16.

## Architecture

Code is in `iteration3/src/main/java`:

| Layer | Package / class | Role |
|---|---|---|
| Presentation | `Main` | Console menu |
| Application | `application.Terminal`, `CalendarExportService`, CSV importer/exporter | System operations and use-case logic |
| Domain | `domain.model.*` | Entities: `Appointment`, `AppointmentSlot`, `Schedule`, `Referral`, `Consultation`, `ClinicalRecord`, `WaitlistEntry`, `AppointmentOffer`, `Resource`, … |
| Domain | `domain.gateway.CalendarExportGateway`, `CalendarEvent` | Gateway interface for calendar export |
| Infrastructure | `infrastructure.ICal4jCalendarGateway` | Gateway implementation using the iCal4j library |
| Persistence | `persistence.SqliteStore` | Loads and saves the whole system in SQLite |

**iCalendar export (Gateway pattern).** `CalendarExportService` filters the appointments (cancelled ones are excluded; the start date defaults to today) and builds `CalendarEvent` objects containing only an id, a summary, and start and end times. RAMQ numbers, insurance details, diagnoses and patient names (in professional calendars) are never passed on. `ICal4jCalendarGateway` turns those events into a `.ics` file, so the domain does not depend on iCal4j.

## Documentation

| Artifact | Location |
|---|---|
| Use-case diagram (latest) | `iteration3/use-case-diagram/` |
| UML class diagrams (latest) | `iteration3/class-diagram/` |
| System data model | `iteration3/data-model/` (schema in `iteration3/schema.sql`) |
| iCalendar export sequence diagram | `iteration3/sequence-diagram/` |
| OCL constraints (6) | `iteration3/ocl-constraints/ocl-constraints.pdf` |
| SSDs | `iteration1/ssd/` (Iteration I use cases), `iteration2/ssd/` (availability, waitlist, updated Request Appointment) |
| Fully dressed scenarios, operation contracts | `iteration1/fully-dressed-scenarios/`, `iteration1/operation-contracts/` |
| Interaction diagrams | `iteration2/intraction-diagram/` |
| Domain model | `iteration2/domain-model/` |
| Iteration II proof of concept | `iteration2/poc/` (git tag `iteration2`) |
