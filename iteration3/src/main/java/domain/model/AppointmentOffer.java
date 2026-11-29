package domain.model;

import java.time.LocalDateTime;

public final class AppointmentOffer {
    private final String offerId;
    private final AppointmentSlot slot;
    private final WaitlistEntry waitlistEntry;
    private final LocalDateTime offeredAt;
    private LocalDateTime responseAt;
    private String status = "PENDING";
    private final String contactMethod;

    public AppointmentOffer(String offerId, AppointmentSlot slot, WaitlistEntry waitlistEntry,
            LocalDateTime offeredAt, String contactMethod) {
        this.offerId = offerId;
        this.slot = slot;
        this.waitlistEntry = waitlistEntry;
        this.offeredAt = offeredAt;
        this.contactMethod = contactMethod;
    }

    public void accept() { respond("ACCEPTED"); }
    public void decline() { respond("DECLINED"); }
    private void respond(String newStatus) {
        if (!"PENDING".equals(status)) throw new IllegalStateException("Offer already answered");
        status = newStatus;
        responseAt = LocalDateTime.now();
    }
    public static AppointmentOffer restore(String id, AppointmentSlot slot, WaitlistEntry entry,
            LocalDateTime offeredAt, LocalDateTime responseAt, String status, String contactMethod) {
        AppointmentOffer offer = new AppointmentOffer(id, slot, entry, offeredAt, contactMethod);
        offer.responseAt = responseAt;
        offer.status = status;
        return offer;
    }

    public String offerId() { return offerId; }
    public AppointmentSlot slot() { return slot; }
    public WaitlistEntry waitlistEntry() { return waitlistEntry; }
    public LocalDateTime offeredAt() { return offeredAt; }
    public LocalDateTime responseAt() { return responseAt; }
    public String status() { return status; }
    public String contactMethod() { return contactMethod; }
}
