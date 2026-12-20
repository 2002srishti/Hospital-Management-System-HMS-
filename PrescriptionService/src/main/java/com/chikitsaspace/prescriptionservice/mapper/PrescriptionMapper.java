package com.chikitsaspace.prescriptionservice.mapper;

import com.chikitsaspace.prescriptionservice.dto.request.PrescriptionItemRequest;
import com.chikitsaspace.prescriptionservice.dto.response.PrescriptionItemResponse;
import com.chikitsaspace.prescriptionservice.dto.response.PrescriptionResponse;
import com.chikitsaspace.prescriptionservice.entity.Prescription;
import com.chikitsaspace.prescriptionservice.entity.PrescriptionItem;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PrescriptionMapper {
    public PrescriptionItem toItem(Prescription parent, PrescriptionItemRequest request) {
        PrescriptionItem item = new PrescriptionItem(); item.setPrescription(parent);
        item.setMedicineName(request.medicineName().trim()); item.setDosage(request.dosage().trim());
        item.setFrequency(request.frequency()); item.setDuration(request.duration());
        item.setDurationUnit(request.durationUnit()); item.setInstructions(request.instructions());
        return item;
    }
    public PrescriptionItemResponse toItemResponse(PrescriptionItem i) {
        return new PrescriptionItemResponse(i.getId(), i.getMedicineName(), i.getDosage(), i.getFrequency(),
                i.getDuration(), i.getDurationUnit(), i.getInstructions());
    }
    public PrescriptionResponse toResponse(Prescription p, List<PrescriptionItem> items) {
        return new PrescriptionResponse(p.getId(), p.getPatientId(), p.getDoctorId(), p.getAppointmentId(),
                p.getDiagnosis(), p.getNotes(), p.getStatus(), items.stream().map(this::toItemResponse).toList(),
                p.getCreatedAt(), p.getUpdatedAt());
    }
}
