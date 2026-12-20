package com.chikitsaspace.prescriptionservice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import com.chikitsaspace.prescriptionservice.enums.DosageFrequency;
import com.chikitsaspace.prescriptionservice.enums.MedicationDurationUnit;

@Entity
@Table(name = "prescription_items")
public class PrescriptionItem extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescription_id", nullable = false)
    private Prescription prescription;
    @Column(nullable = false, length = 160) private String medicineName;
    @Column(nullable = false, length = 100) private String dosage;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private DosageFrequency frequency;
    @Column(nullable = false) private int duration;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private MedicationDurationUnit durationUnit;
    @Column(length = 500) private String instructions;

    public Prescription getPrescription() { return prescription; }
    public void setPrescription(Prescription v) { prescription = v; }
    public String getMedicineName() { return medicineName; }
    public void setMedicineName(String v) { medicineName = v; }
    public String getDosage() { return dosage; }
    public void setDosage(String v) { dosage = v; }
    public DosageFrequency getFrequency() { return frequency; }
    public void setFrequency(DosageFrequency v) { frequency = v; }
    public int getDuration() { return duration; }
    public void setDuration(int v) { duration = v; }
    public MedicationDurationUnit getDurationUnit() { return durationUnit; }
    public void setDurationUnit(MedicationDurationUnit v) { durationUnit = v; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String v) { instructions = v; }
}
