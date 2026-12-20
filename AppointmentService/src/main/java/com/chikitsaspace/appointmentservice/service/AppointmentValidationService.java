package com.chikitsaspace.appointmentservice.service;

import com.chikitsaspace.appointmentservice.client.DoctorServiceClient;
import com.chikitsaspace.appointmentservice.client.PatientServiceClient;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class AppointmentValidationService {
    private final PatientServiceClient patients;
    private final DoctorServiceClient doctors;
    public AppointmentValidationService(PatientServiceClient patients, DoctorServiceClient doctors) {
        this.patients = patients; this.doctors = doctors;
    }
    public void validatePeople(UUID patientId, UUID doctorId, UUID departmentId) {
        Map<String, Object> patient = patients.getPatient(patientId);
        Map<String, Object> doctor = doctors.getDoctor(doctorId);
        Map<String, Object> department = patients.getDepartment(departmentId);
        if (!"PATIENT".equals(patient.get("userType")) || !Boolean.TRUE.equals(patient.get("active")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "patientId must identify an active patient");
        if (!"DOCTOR".equals(doctor.get("userType")) || !Boolean.TRUE.equals(doctor.get("active")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "doctorId must identify an active doctor");
        if (!Boolean.TRUE.equals(department.get("active")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "department is inactive");
        Object doctorDepartment = doctor.get("departmentId");
        if (doctorDepartment != null && !departmentId.toString().equals(doctorDepartment.toString()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "doctor is not assigned to the requested department");
    }

    public void validateDoctor(UUID doctorId) {
        Map<String, Object> doctor = doctors.getDoctor(doctorId);
        if (!"DOCTOR".equals(doctor.get("userType")) || !Boolean.TRUE.equals(doctor.get("active")))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "doctorId must identify an active doctor");
    }
}
