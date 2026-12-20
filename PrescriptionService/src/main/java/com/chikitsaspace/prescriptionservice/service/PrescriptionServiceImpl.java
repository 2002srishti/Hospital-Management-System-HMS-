package com.chikitsaspace.prescriptionservice.service;

import com.chikitsaspace.prescriptionservice.dto.request.PrescriptionItemRequest;
import com.chikitsaspace.prescriptionservice.dto.request.PrescriptionRequest;
import com.chikitsaspace.prescriptionservice.dto.response.PrescriptionItemResponse;
import com.chikitsaspace.prescriptionservice.dto.response.PrescriptionResponse;
import com.chikitsaspace.prescriptionservice.entity.Prescription;
import com.chikitsaspace.prescriptionservice.entity.PrescriptionItem;
import com.chikitsaspace.prescriptionservice.event.PrescriptionCreatedEvent;
import com.chikitsaspace.prescriptionservice.enums.PrescriptionStatus;
import com.chikitsaspace.prescriptionservice.exception.PrescriptionNotFoundException;
import com.chikitsaspace.prescriptionservice.mapper.PrescriptionMapper;
import com.chikitsaspace.prescriptionservice.repository.PrescriptionItemRepository;
import com.chikitsaspace.prescriptionservice.repository.PrescriptionRepository;
import java.util.List;
import java.util.UUID;
import java.time.Instant;
import com.chikitsaspace.prescriptionservice.event.PrescriptionEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PrescriptionServiceImpl implements PrescriptionService {
    private final PrescriptionRepository prescriptions;
    private final PrescriptionItemRepository items;
    private final PrescriptionMapper mapper;
    private final PrescriptionValidationService validation;
    private final PrescriptionEventPublisher events;
    public PrescriptionServiceImpl(PrescriptionRepository prescriptions, PrescriptionItemRepository items,
            PrescriptionMapper mapper, PrescriptionValidationService validation, PrescriptionEventPublisher events) {
        this.prescriptions = prescriptions; this.items = items; this.mapper = mapper;
        this.validation = validation; this.events = events;
    }

    @Override @Transactional
    public PrescriptionResponse create(PrescriptionRequest request) {
        validation.validate(request.patientId(), request.doctorId(), request.appointmentId());
        prescriptions.findByAppointmentId(request.appointmentId()).ifPresent(p -> { throw new IllegalArgumentException("A prescription already exists for this appointment"); });
        Prescription p = new Prescription(); p.setPatientId(request.patientId()); p.setDoctorId(request.doctorId());
        p.setAppointmentId(request.appointmentId()); p.setDiagnosis(request.diagnosis().trim()); p.setNotes(request.notes());
        p.setStatus(PrescriptionStatus.ACTIVE);
        p = prescriptions.save(p);
        if (request.items() != null) for (PrescriptionItemRequest item : request.items()) items.save(mapper.toItem(p, item));
        events.enqueue(new PrescriptionCreatedEvent(p.getId(), p.getPatientId(), p.getDoctorId(),
                p.getAppointmentId(), Instant.now()));
        return response(p);
    }

    @Override @Transactional(readOnly = true)
    public List<PrescriptionResponse> search(UUID patientId, UUID doctorId, UUID appointmentId) {
        return prescriptions.search(patientId, doctorId, appointmentId).stream().map(this::response).toList();
    }
    @Override @Transactional(readOnly = true)
    public PrescriptionResponse get(UUID id) { return response(find(id)); }

    @Override @Transactional
    public PrescriptionResponse update(UUID id, PrescriptionRequest request) {
        Prescription p = find(id);
        if (p.getStatus() == PrescriptionStatus.CANCELLED || p.getStatus() == PrescriptionStatus.COMPLETED)
            throw new IllegalArgumentException("Completed or cancelled prescriptions cannot be edited");
        validation.validate(p.getPatientId(), p.getDoctorId(), p.getAppointmentId());
        if (request.diagnosis() != null) p.setDiagnosis(request.diagnosis().trim());
        if (request.notes() != null) p.setNotes(request.notes());
        p = prescriptions.save(p);
        if (request.items() != null) {
            items.deleteAll(items.findByPrescription_IdOrderByCreatedAtAsc(id));
            for (PrescriptionItemRequest item : request.items()) items.save(mapper.toItem(p, item));
        }
        return response(p);
    }

    @Override @Transactional
    public PrescriptionResponse setStatus(UUID id, PrescriptionStatus status) {
        Prescription p = find(id);
        if (status == null) throw new IllegalArgumentException("Prescription status is required");
        boolean validTransition = switch (p.getStatus()) {
            case DRAFT -> status == PrescriptionStatus.ACTIVE || status == PrescriptionStatus.CANCELLED;
            case ACTIVE -> status == PrescriptionStatus.COMPLETED || status == PrescriptionStatus.CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
        if (!validTransition)
            throw new IllegalArgumentException("Cannot change prescription status from " + p.getStatus() + " to " + status);
        p.setStatus(status); return response(prescriptions.save(p));
    }

    @Override @Transactional(readOnly = true)
    public List<PrescriptionItemResponse> items(UUID id) {
        find(id); return items.findByPrescription_IdOrderByCreatedAtAsc(id).stream().map(mapper::toItemResponse).toList();
    }
    @Override @Transactional
    public PrescriptionItemResponse addItem(UUID id, PrescriptionItemRequest request) {
        Prescription parent = editable(id); return mapper.toItemResponse(items.save(mapper.toItem(parent, request)));
    }
    @Override @Transactional
    public PrescriptionItemResponse updateItem(UUID id, UUID itemId, PrescriptionItemRequest request) {
        Prescription parent = editable(id);
        PrescriptionItem item = items.findById(itemId).orElseThrow(() -> new PrescriptionNotFoundException("Prescription item not found: " + itemId));
        if (!item.getPrescription().getId().equals(parent.getId())) throw new PrescriptionNotFoundException("Prescription item not found: " + itemId);
        item.setMedicineName(request.medicineName().trim()); item.setDosage(request.dosage().trim());
        item.setFrequency(request.frequency()); item.setDuration(request.duration()); item.setDurationUnit(request.durationUnit());
        item.setInstructions(request.instructions());
        return mapper.toItemResponse(items.save(item));
    }
    @Override @Transactional
    public void removeItem(UUID id, UUID itemId) {
        Prescription parent = editable(id);
        PrescriptionItem item = items.findById(itemId).orElseThrow(() -> new PrescriptionNotFoundException("Prescription item not found: " + itemId));
        if (!item.getPrescription().getId().equals(parent.getId())) throw new PrescriptionNotFoundException("Prescription item not found: " + itemId);
        items.delete(item);
    }

    @Override @Transactional(readOnly = true)
    public byte[] pdf(UUID id) {
        Prescription p = find(id);
        List<String> lines = new java.util.ArrayList<>(List.of("Prescription " + p.getId(), "Patient: " + p.getPatientId(),
                "Doctor: " + p.getDoctorId(), "Appointment: " + p.getAppointmentId(), "Diagnosis: " + p.getDiagnosis(),
                "Status: " + p.getStatus(), "Notes: " + (p.getNotes() == null ? "" : p.getNotes()), "Medicines:"));
        items.findByPrescription_IdOrderByCreatedAtAsc(id).forEach(i -> lines.add(i.getMedicineName() + " | " + i.getDosage()
                + " | " + i.getFrequency() + " | " + i.getDuration() + " " + i.getDurationUnit()
                + " | " + (i.getInstructions() == null ? "" : i.getInstructions())));
        return com.chikitsaspace.prescriptionservice.util.SimplePdf.render(lines);
    }

    private Prescription find(UUID id) { return prescriptions.findById(id).orElseThrow(() -> new PrescriptionNotFoundException(id)); }
    private Prescription editable(UUID id) {
        Prescription p = find(id);
        if (p.getStatus() == PrescriptionStatus.CANCELLED || p.getStatus() == PrescriptionStatus.COMPLETED)
            throw new IllegalArgumentException("Completed or cancelled prescriptions cannot be edited");
        return p;
    }
    private PrescriptionResponse response(Prescription p) { return mapper.toResponse(p, items.findByPrescription_IdOrderByCreatedAtAsc(p.getId())); }
}
