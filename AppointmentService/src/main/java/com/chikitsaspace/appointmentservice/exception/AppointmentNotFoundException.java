package com.chikitsaspace.appointmentservice.exception;

public class AppointmentNotFoundException extends RuntimeException {
    public AppointmentNotFoundException(String message) {
        super(message);
    }
    public AppointmentNotFoundException(java.util.UUID id) { super("Appointment not found: " + id); }
}
