package com.chikitsaspace.prescriptionservice.dto.request;

import com.chikitsaspace.prescriptionservice.enums.DosageFrequency;
import com.chikitsaspace.prescriptionservice.enums.MedicationDurationUnit;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PrescriptionItemRequest(@NotBlank String medicineName, @NotBlank String dosage,
        @NotNull DosageFrequency frequency, @Min(1) int duration,
        @NotNull MedicationDurationUnit durationUnit, String instructions) {
}
