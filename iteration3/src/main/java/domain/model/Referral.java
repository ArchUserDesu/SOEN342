package domain.model;

// represents a referral issued by a healthcare professional
public final class Referral {
    private final String referralId;
    private final Patient patient;
    private final HealthcareProfessional referringProfessional;
    private final Specialty requestedSpecialty;              
    private final HealthcareProfessional requestedProfessional; 
    private final String clinicalReason;
    private final String priority;  
    private String status = "PENDING";

    public Referral(String referralId, Patient patient,
                    HealthcareProfessional referringProfessional,
                    Specialty requestedSpecialty,
                    HealthcareProfessional requestedProfessional,
                    String clinicalReason, String priority) {

        // checks that the required infos are provided
        if (patient == null) {
            throw new IllegalArgumentException("A referral must have a patient");
        }
        if (referringProfessional == null) {
            throw new IllegalArgumentException("A referral must identify a referring professional");
        }

        // a referral needs at least one specialty or professional
        if (requestedSpecialty == null && requestedProfessional == null) {
            throw new IllegalArgumentException(
                    "A referral must identify a requested specialty or professional");
        }
        this.referralId = referralId;
        this.patient = patient;
        this.referringProfessional = referringProfessional;
        this.requestedSpecialty = requestedSpecialty;
        this.requestedProfessional = requestedProfessional;
        this.clinicalReason = clinicalReason == null ? "" : clinicalReason;
        
        // use ROUTINE if no priority is specified
        this.priority = (priority == null || priority.isBlank()) ? "ROUTINE" : priority.toUpperCase();
    }

    // used to filter appointments for iCalendar export
    public String referralType() {
        return requestedSpecialty != null
                ? requestedSpecialty.name()
                : requestedProfessional.getDisplayName();
    }

    public String referralId() { return referralId; }
    public Patient patient() { return patient; }
    public HealthcareProfessional referringProfessional() { return referringProfessional; }
    public Specialty requestedSpecialty() { return requestedSpecialty; }
    public HealthcareProfessional requestedProfessional() { return requestedProfessional; }
    public String clinicalReason() { return clinicalReason; }
    public String priority() { return priority; }
    public String status() { return status; }
    public void updateStatus(String newStatus) { this.status = newStatus; }
}
