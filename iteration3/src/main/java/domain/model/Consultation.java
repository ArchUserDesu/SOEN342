package domain.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class Consultation {
    private final String consultationId;
    private final LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private String status = "IN_PROGRESS";
    private final Appointment appointment;
    private final InternalHealthcareProfessional professional;
    private final List<ClinicalRecord> clinicalRecords = new ArrayList<>();

    public Consultation(String consultationId, LocalDateTime startedAt, Appointment appointment,
            InternalHealthcareProfessional professional) {
        if (appointment == null || professional == null || startedAt == null)
            throw new IllegalArgumentException("A consultation needs an appointment, professional and start time");
        if (appointment.slot().schedule().professional() != professional)
            throw new IllegalArgumentException("Professional must be assigned to the appointment");
        this.consultationId = consultationId;
        this.startedAt = startedAt;
        this.appointment = appointment;
        this.professional = professional;
    }

    public void recordClinicalInformation(ClinicalRecord info) {
        if (!"IN_PROGRESS".equals(status)) throw new IllegalStateException("Consultation has ended");
        clinicalRecords.add(info);
    }
    public void restoreClinicalRecord(ClinicalRecord info) { clinicalRecords.add(info); }

    public void endConsultation(LocalDateTime at) {
        if (!"IN_PROGRESS".equals(status) || at.isBefore(startedAt))
            throw new IllegalArgumentException("Invalid consultation end time");
        endedAt = at;
        status = "COMPLETED";
    }

    public static Consultation restore(String id, LocalDateTime startedAt, LocalDateTime endedAt,
            String status, Appointment appointment, InternalHealthcareProfessional professional) {
        Consultation consultation = new Consultation(id, startedAt, appointment, professional);
        consultation.endedAt = endedAt;
        consultation.status = status;
        return consultation;
    }

    public String consultationId() { return consultationId; }
    public LocalDateTime startedAt() { return startedAt; }
    public LocalDateTime endedAt() { return endedAt; }
    public String status() { return status; }
    public Appointment appointment() { return appointment; }
    public InternalHealthcareProfessional professional() { return professional; }
    public List<ClinicalRecord> clinicalRecords() { return List.copyOf(clinicalRecords); }
}
