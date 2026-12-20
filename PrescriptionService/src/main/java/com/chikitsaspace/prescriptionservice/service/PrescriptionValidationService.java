package com.chikitsaspace.prescriptionservice.service;

import com.chikitsaspace.prescriptionservice.client.AppointmentServiceClient;
import com.chikitsaspace.prescriptionservice.client.UserServiceClient;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PrescriptionValidationService {
    private final UserServiceClient users;
    private final AppointmentServiceClient appointments;
    public PrescriptionValidationService(UserServiceClient users, AppointmentServiceClient appointments) {
        this.users = users; this.appointments = appointments;
    }
    public void validate(UUID patientId, UUID doctorId, UUID appointmentId) {
        Map<String, Object> patient = users.getEligibility(patientId);
        Map<String, Object> doctor = users.getEligibility(doctorId);
        if (!"PATIENT".equals(patient.get("userType")) || !Boolean.TRUE.equals(patient.get("active")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "patientId must identify an active patient");
        if (!"DOCTOR".equals(doctor.get("userType")) || !Boolean.TRUE.equals(doctor.get("active")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "doctorId must identify an active doctor");
        Map<String, Object> appointment = appointments.get(appointmentId);
        if (!patientId.toString().equals(String.valueOf(appointment.get("patientId")))
                || !doctorId.toString().equals(String.valueOf(appointment.get("doctorId"))))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment does not match the patient and doctor");
        String status = String.valueOf(appointment.get("status"));
        if (!status.equals("CONFIRMED") && !status.equals("COMPLETED"))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Prescription requires a confirmed or completed appointment");
    }
}
