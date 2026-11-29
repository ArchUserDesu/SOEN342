package domain.model;

import java.time.LocalDateTime;

public final class ResourceAllocation {
    private final String allocationId;
    private final Appointment appointment;
    private final Resource resource;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final int quantity;
    private String status;

    public ResourceAllocation(String allocationId, Appointment appointment, Resource resource,
                              LocalDateTime startTime, LocalDateTime endTime,
                              int quantity, String status) {
        this.allocationId = allocationId;
        this.appointment = appointment;
        this.resource = resource;
        this.startTime = startTime;
        this.endTime = endTime;
        this.quantity = quantity;
        this.status = status;
    }

    public boolean overlaps(LocalDateTime start, LocalDateTime end) {
        return status.equals("ALLOCATED") && start.isBefore(endTime) && startTime.isBefore(end);
    }

    public void release() { status = "RELEASED"; }
    public String allocationId() { return allocationId; }
    public Appointment appointment() { return appointment; }
    public Resource resource() { return resource; }
    public LocalDateTime startTime() { return startTime; }
    public LocalDateTime endTime() { return endTime; }
    public int quantity() { return quantity; }
    public String status() { return status; }
}
