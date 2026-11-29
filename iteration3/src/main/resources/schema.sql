PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS patients (
    patient_id TEXT PRIMARY KEY,
    first_name TEXT NOT NULL,
    last_name TEXT NOT NULL,
    insurance_number TEXT,
    coverage_type TEXT NOT NULL,
    date_of_birth TEXT NOT NULL,
    phone_number TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS healthcare_professionals (
    professional_id TEXT PRIMARY KEY,
    kind TEXT NOT NULL CHECK (kind IN ('INTERNAL', 'EXTERNAL')),
    first_name TEXT NOT NULL,
    last_name TEXT NOT NULL,
    title TEXT NOT NULL,
    professional_information TEXT NOT NULL,
    phone_number TEXT NOT NULL,
    organization TEXT,
    contact_address TEXT
);

CREATE TABLE IF NOT EXISTS specialties (
    specialty_id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    description TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS professional_specialties (
    professional_id TEXT NOT NULL REFERENCES healthcare_professionals(professional_id),
    specialty_id TEXT NOT NULL REFERENCES specialties(specialty_id),
    PRIMARY KEY (professional_id, specialty_id)
);

CREATE TABLE IF NOT EXISTS clinic_locations (
    location_id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    address TEXT NOT NULL,
    phone_number TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS professional_locations (
    professional_id TEXT NOT NULL REFERENCES healthcare_professionals(professional_id),
    location_id TEXT NOT NULL REFERENCES clinic_locations(location_id),
    PRIMARY KEY (professional_id, location_id)
);

CREATE TABLE IF NOT EXISTS schedules (
    schedule_id TEXT PRIMARY KEY,
    schedule_constraints TEXT NOT NULL,
    professional_id TEXT NOT NULL REFERENCES healthcare_professionals(professional_id)
);

CREATE TABLE IF NOT EXISTS appointment_slots (
    slot_id TEXT PRIMARY KEY,
    start_time TEXT NOT NULL,
    end_time TEXT NOT NULL,
    schedule_id TEXT NOT NULL REFERENCES schedules(schedule_id),
    CHECK (start_time < end_time)
);

CREATE TABLE IF NOT EXISTS referrals (
    referral_id TEXT PRIMARY KEY,
    patient_id TEXT NOT NULL REFERENCES patients(patient_id),
    referring_professional_id TEXT NOT NULL REFERENCES healthcare_professionals(professional_id),
    requested_specialty_id TEXT REFERENCES specialties(specialty_id),
    requested_professional_id TEXT REFERENCES healthcare_professionals(professional_id),
    clinical_reason TEXT NOT NULL,
    priority TEXT NOT NULL,
    status TEXT NOT NULL,
    CHECK (requested_specialty_id IS NOT NULL OR requested_professional_id IS NOT NULL)
);

CREATE TABLE IF NOT EXISTS appointments (
    appointment_id TEXT PRIMARY KEY,
    patient_id TEXT NOT NULL REFERENCES patients(patient_id),
    slot_id TEXT NOT NULL REFERENCES appointment_slots(slot_id),
    referral_id TEXT REFERENCES referrals(referral_id),
    date_time TEXT NOT NULL,
    service_type TEXT NOT NULL,
    status TEXT NOT NULL,
    arrival_time TEXT,
    arrival_status TEXT NOT NULL,
    additional_notes TEXT
);

CREATE TABLE IF NOT EXISTS resources (
    resource_id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    type TEXT NOT NULL,
    capacity INTEGER NOT NULL CHECK (capacity > 0)
);

CREATE TABLE IF NOT EXISTS resource_allocations (
    allocation_id TEXT PRIMARY KEY,
    resource_id TEXT NOT NULL REFERENCES resources(resource_id),
    appointment_id TEXT NOT NULL REFERENCES appointments(appointment_id),
    start_time TEXT NOT NULL,
    end_time TEXT NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    status TEXT NOT NULL,
    CHECK (start_time < end_time)
);

CREATE TABLE IF NOT EXISTS consultations (
    consultation_id TEXT PRIMARY KEY,
    appointment_id TEXT NOT NULL UNIQUE REFERENCES appointments(appointment_id),
    professional_id TEXT NOT NULL REFERENCES healthcare_professionals(professional_id),
    started_at TEXT NOT NULL,
    ended_at TEXT,
    status TEXT NOT NULL,
    CHECK (ended_at IS NULL OR started_at <= ended_at)
);

CREATE TABLE IF NOT EXISTS clinical_records (
    record_id TEXT PRIMARY KEY,
    consultation_id TEXT NOT NULL REFERENCES consultations(consultation_id),
    recorded_at TEXT NOT NULL,
    observations TEXT NOT NULL,
    diagnoses TEXT NOT NULL,
    treatment_recommendations TEXT NOT NULL,
    followup_requirements TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS waitlist_entries (
    entry_id TEXT PRIMARY KEY,
    patient_id TEXT NOT NULL REFERENCES patients(patient_id),
    requested_professional_id TEXT REFERENCES healthcare_professionals(professional_id),
    requested_specialty_id TEXT REFERENCES specialties(specialty_id),
    date_from TEXT NOT NULL,
    date_to TEXT NOT NULL,
    priority INTEGER NOT NULL,
    status TEXT NOT NULL,
    created_at TEXT NOT NULL,
    CHECK (requested_professional_id IS NOT NULL OR requested_specialty_id IS NOT NULL),
    CHECK (date_from <= date_to)
);

CREATE TABLE IF NOT EXISTS appointment_offers (
    offer_id TEXT PRIMARY KEY,
    slot_id TEXT NOT NULL REFERENCES appointment_slots(slot_id),
    entry_id TEXT NOT NULL REFERENCES waitlist_entries(entry_id),
    offered_at TEXT NOT NULL,
    response_at TEXT,
    status TEXT NOT NULL,
    contact_method TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS clinic_staff (
    staff_id TEXT PRIMARY KEY,
    kind TEXT NOT NULL CHECK (kind IN ('CLINIC', 'ADMINISTRATIVE')),
    role TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS activity_records (
    activity_id TEXT PRIMARY KEY,
    staff_id TEXT NOT NULL REFERENCES clinic_staff(staff_id),
    timestamp TEXT NOT NULL,
    action TEXT NOT NULL,
    target_type TEXT NOT NULL,
    target_id TEXT NOT NULL,
    outcome TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_slots_schedule_time ON appointment_slots(schedule_id, start_time);
CREATE INDEX IF NOT EXISTS idx_appointments_patient_time ON appointments(patient_id, date_time);
CREATE INDEX IF NOT EXISTS idx_appointments_slot_status ON appointments(slot_id, status);
CREATE INDEX IF NOT EXISTS idx_allocations_resource_time ON resource_allocations(resource_id, start_time, end_time);
CREATE INDEX IF NOT EXISTS idx_clinical_records_consultation ON clinical_records(consultation_id);
CREATE INDEX IF NOT EXISTS idx_waitlist_status_dates ON waitlist_entries(status, date_from, date_to);
CREATE INDEX IF NOT EXISTS idx_offers_entry ON appointment_offers(entry_id);
CREATE INDEX IF NOT EXISTS idx_activity_staff_time ON activity_records(staff_id, timestamp);
