package com.chikitsaspace.appointmentservice.controller;

import com.chikitsaspace.appointmentservice.dto.request.*;
import com.chikitsaspace.appointmentservice.dto.response.AppointmentDetailsResponse;
import com.chikitsaspace.appointmentservice.dto.response.AppointmentResponse;
import com.chikitsaspace.appointmentservice.dto.response.AvailabilityResponse;
import com.chikitsaspace.appointmentservice.enums.AppointmentStatus;
import com.chikitsaspace.appointmentservice.service.AppointmentService;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
@RequestMapping("/api/v1")
public class AppointmentController {
    private final AppointmentService service;
    public AppointmentController(AppointmentService service) { this.service = service; }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canCreate(authentication, 'APPOINTMENT_CREATE', #request.patientId())")
    public AppointmentDetailsResponse create(@Valid @RequestBody AppointmentRequest request) { return service.create(request); }

    @GetMapping("/appointments")
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canSearch(authentication, 'APPOINTMENT_VIEW', #patientId, #doctorId)")
    public List<AppointmentResponse> search(@RequestParam(required = false) UUID patientId,
            @RequestParam(required = false) UUID doctorId, @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) LocalDate fromDate, @RequestParam(required = false) LocalDate toDate) {
        return service.search(patientId, doctorId, status, fromDate, toDate);
    }

    @GetMapping("/appointments/today")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('APPOINTMENT_VIEW') and @appointmentScopeAuthorization.canSearch(authentication, 'APPOINTMENT_VIEW', null, null)")
    public List<AppointmentResponse> today() { return service.today(); }

    @GetMapping("/appointments/patient/{patientId}")
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canAccessPatient(authentication, 'APPOINTMENT_VIEW', #patientId)")
    public List<AppointmentResponse> patient(@PathVariable UUID patientId) { return service.search(patientId, null, null, null, null); }

    @GetMapping("/appointments/doctor/{doctorId}")
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canAccessDoctor(authentication, 'APPOINTMENT_VIEW', #doctorId)")
    public List<AppointmentResponse> doctor(@PathVariable UUID doctorId) { return service.search(null, doctorId, null, null, null); }

    @GetMapping("/appointments/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canAccessAppointment(authentication, 'APPOINTMENT_VIEW', #id)")
    public AppointmentDetailsResponse get(@PathVariable UUID id) { return service.get(id); }

    @PutMapping("/appointments/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canAccessAppointment(authentication, 'APPOINTMENT_EDIT', #id)")
    public AppointmentDetailsResponse update(@PathVariable UUID id, @RequestBody AppointmentUpdateRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/appointments/{id}/cancel")
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canAccessAppointment(authentication, 'APPOINTMENT_CANCEL', #id)")
    public AppointmentDetailsResponse cancel(@PathVariable UUID id, @RequestBody(required = false) AppointmentCancellationRequest request) {
        return service.cancel(id, request);
    }

    @PatchMapping("/appointments/{id}/reschedule")
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canAccessAppointment(authentication, 'APPOINTMENT_EDIT', #id)")
    public AppointmentDetailsResponse reschedule(@PathVariable UUID id, @Valid @RequestBody RescheduleRequest request) {
        return service.reschedule(id, request);
    }

    @PatchMapping("/appointments/{id}/status")
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canAccessAppointment(authentication, 'APPOINTMENT_EDIT', #id)")
    public AppointmentDetailsResponse status(@PathVariable UUID id, @Valid @RequestBody AppointmentStatusRequest request) {
        return service.setStatus(id, request);
    }

    @PostMapping("/availability")
    @ResponseStatus(HttpStatus.CREATED)
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canManageAvailability(authentication, 'AVAILABILITY_MANAGE', #request.doctorId())")
    public AvailabilityResponse addAvailability(@Valid @RequestBody AvailabilityRequest request) { return service.addAvailability(request); }

    @GetMapping("/availability/doctor/{doctorId}")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('AVAILABILITY_VIEW') or hasAuthority('AVAILABILITY_MANAGE')")
    public List<AvailabilityResponse> availability(@PathVariable UUID doctorId) { return service.availability(doctorId); }

    @PutMapping("/availability/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canUpdateAvailability(authentication, 'AVAILABILITY_MANAGE', #id, #request.doctorId())")
    public AvailabilityResponse updateAvailability(@PathVariable UUID id, @Valid @RequestBody AvailabilityRequest request) {
        return service.updateAvailability(id, request);
    }

    @DeleteMapping("/availability/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @org.springframework.security.access.prepost.PreAuthorize("@appointmentScopeAuthorization.canManageAvailabilityById(authentication, 'AVAILABILITY_MANAGE', #id)")
    public void deleteAvailability(@PathVariable UUID id) { service.removeAvailability(id); }

    @GetMapping("/availability/slots")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('AVAILABILITY_VIEW') or hasAuthority('AVAILABILITY_MANAGE')")
    public List<AppointmentService.SlotResponse> slots(@RequestParam UUID doctorId, @RequestParam LocalDate date) {
        return service.slots(doctorId, date);
    }
}
