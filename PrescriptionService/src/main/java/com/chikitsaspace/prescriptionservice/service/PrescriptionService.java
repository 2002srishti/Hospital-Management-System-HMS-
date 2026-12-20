package com.chikitsaspace.prescriptionservice.service;

import com.chikitsaspace.prescriptionservice.dto.request.PrescriptionItemRequest;
import com.chikitsaspace.prescriptionservice.dto.request.PrescriptionRequest;
import com.chikitsaspace.prescriptionservice.dto.response.PrescriptionItemResponse;
import com.chikitsaspace.prescriptionservice.dto.response.PrescriptionResponse;
import com.chikitsaspace.prescriptionservice.enums.PrescriptionStatus;
import java.util.List;
import java.util.UUID;

public interface PrescriptionService {
    PrescriptionResponse create(PrescriptionRequest request);
    List<PrescriptionResponse> search(UUID patientId, UUID doctorId, UUID appointmentId);
    PrescriptionResponse get(UUID id);
    PrescriptionResponse update(UUID id, PrescriptionRequest request);
    PrescriptionResponse setStatus(UUID id, PrescriptionStatus status);
    List<PrescriptionItemResponse> items(UUID prescriptionId);
    PrescriptionItemResponse addItem(UUID prescriptionId, PrescriptionItemRequest request);
    PrescriptionItemResponse updateItem(UUID prescriptionId, UUID itemId, PrescriptionItemRequest request);
    void removeItem(UUID prescriptionId, UUID itemId);
    byte[] pdf(UUID id);
}
