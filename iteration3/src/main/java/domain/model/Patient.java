package domain.model;

import java.time.LocalDate;

public final class Patient {
    private final String patientId;
    private final String firstName;
    private final String lastName;
    private final String insuranceNumber;
    private final String coverageType;
    private final LocalDate dateOfBirth;
    private final String phoneNumber;

    public Patient(String patientId, String firstName, String lastName, String insuranceNumber,
                   String coverageType, LocalDate dateOfBirth, String phoneNumber) {
        this.patientId = patientId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.insuranceNumber = insuranceNumber;
        this.coverageType = coverageType;
        this.dateOfBirth = dateOfBirth;
        this.phoneNumber = phoneNumber;
    }

    // search by patient ID, insurance number, date of birth (yyyy-MM-dd), phone number, or (partial) name
    public boolean matches(String searchCriteria) {
        if (searchCriteria == null || searchCriteria.isBlank()) return false;
        String q = searchCriteria.trim();
        String lower = q.toLowerCase();
        return patientId.equalsIgnoreCase(q)
                || (insuranceNumber != null && insuranceNumber.equalsIgnoreCase(q))
                || (dateOfBirth != null && dateOfBirth.toString().equals(q))
                || (phoneNumber != null && phoneNumber.equals(q))
                || (firstName != null && firstName.toLowerCase().contains(lower))
                || (lastName != null && lastName.toLowerCase().contains(lower))
                || ((firstName + " " + lastName).toLowerCase().contains(lower));
    }

    public String patientId() { return patientId; }
    public String firstName() { return firstName; }
    public String lastName() { return lastName; }
    public String insuranceNumber() { return insuranceNumber; }
    public String coverageType() { return coverageType; }
    public LocalDate dateOfBirth() { return dateOfBirth; }
    public String phoneNumber() { return phoneNumber; }
}
