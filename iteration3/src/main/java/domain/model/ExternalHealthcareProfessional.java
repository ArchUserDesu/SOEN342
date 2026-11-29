package domain.model;

public final class ExternalHealthcareProfessional extends HealthcareProfessional {
    private final String organization;
    private final String contactAddress;

    public ExternalHealthcareProfessional(String professionalId, String firstName, String lastName,
            String title, String professionalInformation, String phoneNumber,
            String organization, String contactAddress) {
        super(professionalId, firstName, lastName, title, professionalInformation, phoneNumber);
        this.organization = organization;
        this.contactAddress = contactAddress;
    }

    public String organization() { return organization; }
    public String contactAddress() { return contactAddress; }
}
