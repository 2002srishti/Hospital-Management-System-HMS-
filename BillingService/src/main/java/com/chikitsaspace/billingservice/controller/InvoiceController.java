package com.chikitsaspace.billingservice.controller;

import com.chikitsaspace.billingservice.dto.request.InvoiceRequest;
import com.chikitsaspace.billingservice.dto.request.InvoiceStatusRequest;
import com.chikitsaspace.billingservice.dto.response.InvoiceResponse;
import com.chikitsaspace.billingservice.service.InvoiceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/v1/invoices")
public class InvoiceController {
    private final InvoiceService service;
    public InvoiceController(InvoiceService service) { this.service = service; }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@billingScopeAuthorization.canManageInvoices(authentication)")
    public InvoiceResponse create(@Valid @RequestBody InvoiceRequest request) { return service.create(request); }

    @GetMapping
    @PreAuthorize("@billingScopeAuthorization.canListInvoices(authentication, #patientId)")
    public List<InvoiceResponse> list(@RequestParam(required = false) UUID patientId) { return service.list(patientId); }

    @GetMapping("/{id}") @PreAuthorize("@billingScopeAuthorization.canReadInvoice(authentication, #id)")
    public InvoiceResponse get(@PathVariable UUID id) { return service.get(id); }
    @GetMapping("/patient/{patientId}") @PreAuthorize("@billingScopeAuthorization.canListInvoices(authentication, #patientId)")
    public List<InvoiceResponse> patient(@PathVariable UUID patientId) { return service.list(patientId); }
    @GetMapping("/appointment/{appointmentId}") @PreAuthorize("@billingScopeAuthorization.canReadInvoiceByAppointment(authentication, #appointmentId)")
    public InvoiceResponse appointment(@PathVariable UUID appointmentId) { return service.byAppointment(appointmentId); }

    @PatchMapping("/{id}/status")
    @PreAuthorize("@billingScopeAuthorization.canManageInvoices(authentication)")
    public InvoiceResponse status(@PathVariable UUID id, @Valid @RequestBody InvoiceStatusRequest request) {
        return service.setStatus(id, request.status());
    }

    @GetMapping(value = "/{id}/download", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("@billingScopeAuthorization.canReadInvoice(authentication, #id)")
    public ResponseEntity<byte[]> download(@PathVariable UUID id) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename("invoice-" + id + ".pdf").build());
        return new ResponseEntity<>(service.pdf(id), headers, HttpStatus.OK);
    }
}
