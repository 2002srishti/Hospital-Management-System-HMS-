package com.chikitsaspace.prescriptionservice.exception;

public class PrescriptionNotFoundException extends RuntimeException {
    public PrescriptionNotFoundException(String message) {
        super(message);
    }
    public PrescriptionNotFoundException(java.util.UUID id) { super("Prescription not found: " + id); }
}
