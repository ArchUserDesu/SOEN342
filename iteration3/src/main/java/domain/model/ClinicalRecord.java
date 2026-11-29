package domain.model;

import java.time.LocalDateTime;

public final class ClinicalRecord {
    private final String recordId;
    private final LocalDateTime recordedAt;
    private String observations;
    private String diagnoses;
    private String treatmentRecommendations;
    private String followupRequirements;

    public ClinicalRecord(String recordId, LocalDateTime recordedAt, String observations,
            String diagnoses, String treatmentRecommendations, String followupRequirements) {
        this.recordId = recordId;
        this.recordedAt = recordedAt;
        this.observations = observations;
        this.diagnoses = diagnoses;
        this.treatmentRecommendations = treatmentRecommendations;
        this.followupRequirements = followupRequirements;
    }

    public void update(ClinicalRecord info) {
        observations = info.observations;
        diagnoses = info.diagnoses;
        treatmentRecommendations = info.treatmentRecommendations;
        followupRequirements = info.followupRequirements;
    }

    public String recordId() { return recordId; }
    public LocalDateTime recordedAt() { return recordedAt; }
    public String observations() { return observations; }
    public String diagnoses() { return diagnoses; }
    public String treatmentRecommendations() { return treatmentRecommendations; }
    public String followupRequirements() { return followupRequirements; }
}
