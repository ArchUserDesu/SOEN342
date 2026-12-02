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

Typical flow: import the CSV (3) → book (1) → register arrival (10) → record consultation (13) → finalize with notes (12).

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
