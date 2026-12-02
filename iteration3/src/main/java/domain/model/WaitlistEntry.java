package domain.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class WaitlistEntry {
    private final String entryId;
    private final Patient patient;
    private final InternalHealthcareProfessional requestedProfessional;
    private final Specialty requestedSpecialty;
    private final LocalDate dateFrom;
    private final LocalDate dateTo;
    private int priority;
    private String status = "WAITING";
    private final LocalDateTime createdAt;
    private final List<AppointmentOffer> offers = new ArrayList<>();

    public WaitlistEntry(String entryId, Patient patient, InternalHealthcareProfessional requestedProfessional,
            Specialty requestedSpecialty, LocalDate dateFrom, LocalDate dateTo, int priority,
            LocalDateTime createdAt) {
        if (patient == null || createdAt == null || dateFrom == null || dateTo == null)
            throw new IllegalArgumentException("Waitlist entry is missing required data");
        if (requestedProfessional == null && requestedSpecialty == null)
            throw new IllegalArgumentException("A professional or specialty is required");
        if (dateTo.isBefore(dateFrom)) throw new IllegalArgumentException("Invalid date range");
        this.entryId = entryId;
        this.patient = patient;
        this.requestedProfessional = requestedProfessional;
        this.requestedSpecialty = requestedSpecialty;
        this.dateFrom = dateFrom;
        this.dateTo = dateTo;
        this.priority = priority;
        this.createdAt = createdAt;
    }

    public boolean isEligibleFor(AppointmentSlot slot) {
        InternalHealthcareProfessional professional = slot.schedule().professional();
        LocalDate date = slot.startTime().toLocalDate();
        return "WAITING".equals(status) && slot.isAvailable()
                && !date.isBefore(dateFrom) && !date.isAfter(dateTo)
                && (requestedProfessional == null || requestedProfessional == professional)
                && (requestedSpecialty == null || professional.specialties().stream()
                    .anyMatch(s -> s.specialtyId().equals(requestedSpecialty.specialtyId())));
    }

    public void changePriority(int priority) { this.priority = priority; }
    public void remove() { status = "REMOVED"; }
    public void fulfill() { status = "BOOKED"; }
    public AppointmentOffer createOffer(AppointmentSlot slot) {
        if (!isEligibleFor(slot)) throw new IllegalStateException("Slot is not eligible for this entry");
        AppointmentOffer offer = new AppointmentOffer("OFFER-" + entryId + "-" + (offers.size() + 1),
                slot, this, LocalDateTime.now(), "phone");
        offers.add(offer);
        return offer;
    }
    public void restoreStatus(String status) { this.status = status; }
    public void restoreOffer(AppointmentOffer offer) {
        if (offer.waitlistEntry() != this) throw new IllegalArgumentException("Wrong waitlist entry");
        offers.add(offer);
    }

    public String entryId() { return entryId; }
    public Patient patient() { return patient; }
    public InternalHealthcareProfessional requestedProfessional() { return requestedProfessional; }
    public Specialty requestedSpecialty() { return requestedSpecialty; }
    public LocalDate dateFrom() { return dateFrom; }
    public LocalDate dateTo() { return dateTo; }
    public int priority() { return priority; }
    public String status() { return status; }
    public LocalDateTime createdAt() { return createdAt; }
    public List<AppointmentOffer> offers() { return List.copyOf(offers); }
}
