package com.chikitsaspace.prescriptionservice.dto.response;

import com.chikitsaspace.prescriptionservice.enums.DosageFrequency;
import com.chikitsaspace.prescriptionservice.enums.MedicationDurationUnit;
import java.util.UUID;

public record PrescriptionItemResponse(UUID id, String medicineName, String dosage,
        DosageFrequency frequency, int duration, MedicationDurationUnit durationUnit,
        String instructions) {
}
