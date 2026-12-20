package com.chikitsaspace.prescriptionservice.controller;

import com.chikitsaspace.prescriptionservice.dto.request.PrescriptionItemRequest;
import com.chikitsaspace.prescriptionservice.dto.request.PrescriptionRequest;
import com.chikitsaspace.prescriptionservice.dto.response.PrescriptionItemResponse;
import com.chikitsaspace.prescriptionservice.dto.response.PrescriptionResponse;
import com.chikitsaspace.prescriptionservice.enums.PrescriptionStatus;
import com.chikitsaspace.prescriptionservice.service.PrescriptionService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
@RequestMapping("/api/v1/prescriptions")
public class PrescriptionController {
    private final PrescriptionService service;
    public PrescriptionController(PrescriptionService service) { this.service = service; }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@prescriptionScopeAuthorization.canCreate(authentication, 'PRESCRIPTION_CREATE', #request.doctorId())")
    public PrescriptionResponse create(@Valid @RequestBody PrescriptionRequest request) { return service.create(request); }

    @GetMapping
    @PreAuthorize("@prescriptionScopeAuthorization.canSearch(authentication, 'PRESCRIPTION_VIEW', #patientId, #doctorId)")
    public List<PrescriptionResponse> search(@RequestParam(required = false) UUID patientId,
            @RequestParam(required = false) UUID doctorId, @RequestParam(required = false) UUID appointmentId) {
        return service.search(patientId, doctorId, appointmentId);
    }
    @GetMapping("/patient/{patientId}") @PreAuthorize("@prescriptionScopeAuthorization.canSearch(authentication, 'PRESCRIPTION_VIEW', #patientId, null)")
    public List<PrescriptionResponse> patient(@PathVariable UUID patientId) { return service.search(patientId, null, null); }
    @GetMapping("/doctor/{doctorId}") @PreAuthorize("@prescriptionScopeAuthorization.canSearch(authentication, 'PRESCRIPTION_VIEW', null, #doctorId)")
    public List<PrescriptionResponse> doctor(@PathVariable UUID doctorId) { return service.search(null, doctorId, null); }
    @GetMapping("/appointment/{appointmentId}") @PreAuthorize("@prescriptionScopeAuthorization.canReadAppointment(authentication, 'PRESCRIPTION_VIEW', #appointmentId)")
    public List<PrescriptionResponse> appointment(@PathVariable UUID appointmentId) { return service.search(null, null, appointmentId); }
    @GetMapping("/{id}") @PreAuthorize("@prescriptionScopeAuthorization.canRead(authentication, 'PRESCRIPTION_VIEW', #id)")
    public PrescriptionResponse get(@PathVariable UUID id) { return service.get(id); }

    @PutMapping("/{id}")
    @PreAuthorize("@prescriptionScopeAuthorization.canEdit(authentication, 'PRESCRIPTION_EDIT', #id)")
    public PrescriptionResponse update(@PathVariable UUID id, @Valid @RequestBody PrescriptionRequest request) { return service.update(id, request); }

    @PatchMapping("/{id}/status")
    @PreAuthorize("@prescriptionScopeAuthorization.canEdit(authentication, 'PRESCRIPTION_EDIT', #id)")
    public PrescriptionResponse status(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) { return service.setStatus(id, request.status()); }

    @PostMapping("/{id}/items")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@prescriptionScopeAuthorization.canEdit(authentication, 'PRESCRIPTION_EDIT', #id)")
    public PrescriptionItemResponse addItem(@PathVariable UUID id, @Valid @RequestBody PrescriptionItemRequest request) { return service.addItem(id, request); }

    @PutMapping("/{id}/items/{itemId}")
    @PreAuthorize("@prescriptionScopeAuthorization.canEdit(authentication, 'PRESCRIPTION_EDIT', #id)")
    public PrescriptionItemResponse updateItem(@PathVariable UUID id, @PathVariable UUID itemId,
            @Valid @RequestBody PrescriptionItemRequest request) { return service.updateItem(id, itemId, request); }

    @DeleteMapping("/{id}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("@prescriptionScopeAuthorization.canEdit(authentication, 'PRESCRIPTION_EDIT', #id)")
    public void deleteItem(@PathVariable UUID id, @PathVariable UUID itemId) { service.removeItem(id, itemId); }

    @GetMapping("/{id}/items") @PreAuthorize("@prescriptionScopeAuthorization.canRead(authentication, 'PRESCRIPTION_VIEW', #id)")
    public List<PrescriptionItemResponse> items(@PathVariable UUID id) { return service.items(id); }

    @GetMapping(value = "/{id}/download", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("@prescriptionScopeAuthorization.canRead(authentication, 'PRESCRIPTION_VIEW', #id)")
    public ResponseEntity<byte[]> download(@PathVariable UUID id) {
        HttpHeaders headers = new HttpHeaders(); headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename("prescription-" + id + ".pdf").build());
        return new ResponseEntity<>(service.pdf(id), headers, HttpStatus.OK);
    }

    public record StatusRequest(@jakarta.validation.constraints.NotNull PrescriptionStatus status) { }
}
