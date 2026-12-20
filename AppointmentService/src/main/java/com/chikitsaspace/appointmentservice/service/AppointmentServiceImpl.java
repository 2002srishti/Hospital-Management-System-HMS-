package com.chikitsaspace.appointmentservice.service;

import com.chikitsaspace.appointmentservice.dto.request.*;
import com.chikitsaspace.appointmentservice.dto.response.AppointmentDetailsResponse;
import com.chikitsaspace.appointmentservice.dto.response.AppointmentResponse;
import com.chikitsaspace.appointmentservice.dto.response.AvailabilityResponse;
import com.chikitsaspace.appointmentservice.entity.Appointment;
import com.chikitsaspace.appointmentservice.entity.DoctorAvailability;
import com.chikitsaspace.appointmentservice.entity.OutboxEvent;
import com.chikitsaspace.appointmentservice.enums.AppointmentStatus;
import com.chikitsaspace.appointmentservice.exception.AppointmentConflictException;
import com.chikitsaspace.appointmentservice.exception.AppointmentNotFoundException;
import com.chikitsaspace.appointmentservice.mapper.AppointmentMapper;
import com.chikitsaspace.appointmentservice.repository.AppointmentRepository;
import com.chikitsaspace.appointmentservice.repository.DoctorAvailabilityRepository;
import com.chikitsaspace.appointmentservice.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class AppointmentServiceImpl implements AppointmentService {
    private final AppointmentRepository appointments;
    private final DoctorAvailabilityRepository availabilities;
    private final OutboxEventRepository outbox;
    private final AppointmentValidationService validation;
    private final AppointmentMapper mapper;
    private final ObjectMapper json;

    public AppointmentServiceImpl(AppointmentRepository appointments, DoctorAvailabilityRepository availabilities,
            OutboxEventRepository outbox, AppointmentValidationService validation,
            AppointmentMapper mapper, ObjectMapper json) {
        this.appointments = appointments; this.availabilities = availabilities; this.outbox = outbox;
        this.validation = validation; this.mapper = mapper; this.json = json;
    }

    @Override @Transactional
    public AppointmentDetailsResponse create(AppointmentRequest request) {
        validation.validatePeople(request.patientId(), request.doctorId(), request.departmentId());
        DoctorAvailability slot = requireAvailable(request.doctorId(), request.appointmentDate(), request.startTime(), null);
        LocalTime end = request.startTime().plusMinutes(slot.getSlotDurationMinutes());
        Appointment appointment = new Appointment();
        appointment.setPatientId(request.patientId()); appointment.setDoctorId(request.doctorId());
        appointment.setDepartmentId(request.departmentId()); appointment.setAppointmentDate(request.appointmentDate());
        appointment.setStartTime(request.startTime()); appointment.setEndTime(end);
        appointment.setAppointmentType(request.appointmentType()); appointment.setReason(request.reason());
        appointment.setStatus(AppointmentStatus.PENDING);
        appointment = appointments.save(appointment);
        enqueue(appointment);
        return mapper.toDetails(appointment);
    }

    @Override @Transactional(readOnly = true)
    public List<AppointmentResponse> search(UUID patientId, UUID doctorId, AppointmentStatus status, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) throw new IllegalArgumentException("fromDate must not be after toDate");
        return appointments.search(patientId, doctorId, status, from, to).stream().map(mapper::toResponse).toList();
    }

    @Override @Transactional(readOnly = true)
    public AppointmentDetailsResponse get(UUID id) { return mapper.toDetails(find(id)); }

    @Override @Transactional
    public AppointmentDetailsResponse update(UUID id, AppointmentUpdateRequest request) {
        Appointment appointment = find(id);
        ensureMutable(appointment);
        if (request.appointmentDate() != null || request.startTime() != null) {
            LocalDate date = request.appointmentDate() == null ? appointment.getAppointmentDate() : request.appointmentDate();
            LocalTime start = request.startTime() == null ? appointment.getStartTime() : request.startTime();
            DoctorAvailability window = requireAvailable(appointment.getDoctorId(), date, start, id);
            appointment.setAppointmentDate(date); appointment.setStartTime(start);
            appointment.setEndTime(start.plusMinutes(window.getSlotDurationMinutes()));
        }
        if (request.appointmentType() != null) appointment.setAppointmentType(request.appointmentType());
        if (request.reason() != null) appointment.setReason(request.reason());
        return mapper.toDetails(appointments.save(appointment));
    }

    @Override @Transactional
    public AppointmentDetailsResponse cancel(UUID id, AppointmentCancellationRequest request) {
        Appointment appointment = find(id);
        if (appointment.getStatus() == AppointmentStatus.COMPLETED || appointment.getStatus() == AppointmentStatus.CANCELLED)
            throw new AppointmentConflictException("Completed or cancelled appointments cannot be cancelled");
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setCancellationReason(request == null ? null : request.reason());
        return mapper.toDetails(appointments.save(appointment));
    }

    @Override @Transactional
    public AppointmentDetailsResponse reschedule(UUID id, RescheduleRequest request) {
        Appointment appointment = find(id); ensureMutable(appointment);
        DoctorAvailability window = requireAvailable(appointment.getDoctorId(), request.appointmentDate(), request.startTime(), id);
        appointment.setAppointmentDate(request.appointmentDate()); appointment.setStartTime(request.startTime());
        appointment.setEndTime(request.startTime().plusMinutes(window.getSlotDurationMinutes()));
        appointment.setStatus(AppointmentStatus.RESCHEDULED);
        enqueue(appointment);
        return mapper.toDetails(appointments.save(appointment));
    }

    @Override @Transactional
    public AppointmentDetailsResponse setStatus(UUID id, AppointmentStatusRequest request) {
        Appointment appointment = find(id); AppointmentStatus current = appointment.getStatus();
        if (current == AppointmentStatus.CANCELLED || current == AppointmentStatus.COMPLETED || current == AppointmentStatus.NO_SHOW)
            throw new AppointmentConflictException("The appointment is in a final state");
        AppointmentStatus next = request.status();
        boolean validTransition = switch (current) {
            case PENDING -> next == AppointmentStatus.CONFIRMED || next == AppointmentStatus.CANCELLED;
            case CONFIRMED -> next == AppointmentStatus.COMPLETED || next == AppointmentStatus.CANCELLED
                    || next == AppointmentStatus.NO_SHOW;
            case RESCHEDULED -> next == AppointmentStatus.CONFIRMED || next == AppointmentStatus.CANCELLED;
            case CANCELLED, COMPLETED, NO_SHOW -> false;
        };
        if (!validTransition)
            throw new AppointmentConflictException("Cannot change appointment status from " + current + " to " + next);
        appointment.setStatus(next);
        appointment = appointments.save(appointment);
        if (next == AppointmentStatus.CONFIRMED) enqueue(appointment);
        return mapper.toDetails(appointment);
    }

    @Override @Transactional(readOnly = true)
    public List<AppointmentResponse> today() {
        return appointments.findByAppointmentDateOrderByStartTime(LocalDate.now()).stream().map(mapper::toResponse).toList();
    }

    @Override @Transactional
    public AvailabilityResponse addAvailability(AvailabilityRequest request) {
        validateAvailability(request);
        validation.validateDoctor(request.doctorId());
        DoctorAvailability a = new DoctorAvailability(); apply(a, request);
        return mapper.toAvailability(availabilities.save(a));
    }

    @Override @Transactional(readOnly = true)
    public List<AvailabilityResponse> availability(UUID doctorId) {
        return availabilities.findByDoctorIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(doctorId)
                .stream().map(mapper::toAvailability).toList();
    }

    @Override @Transactional
    public AvailabilityResponse updateAvailability(UUID id, AvailabilityRequest request) {
        validateAvailability(request);
        validation.validateDoctor(request.doctorId());
        DoctorAvailability a = availabilities.findById(id).orElseThrow(() -> new AppointmentNotFoundException("Availability not found: " + id));
        apply(a, request); return mapper.toAvailability(availabilities.save(a));
    }

    @Override @Transactional
    public void removeAvailability(UUID id) {
        DoctorAvailability a = availabilities.findById(id).orElseThrow(() -> new AppointmentNotFoundException("Availability not found: " + id));
        a.setActive(false); availabilities.save(a);
    }

    @Override @Transactional(readOnly = true)
    public List<SlotResponse> slots(UUID doctorId, LocalDate date) {
        List<SlotResponse> result = new java.util.ArrayList<>();
        for (DoctorAvailability window : availabilities.findForDate(doctorId, date.getDayOfWeek(), date)) {
            for (LocalTime start = window.getStartTime(); !start.plusMinutes(window.getSlotDurationMinutes()).isAfter(window.getEndTime());
                 start = start.plusMinutes(window.getSlotDurationMinutes())) {
                LocalTime end = start.plusMinutes(window.getSlotDurationMinutes());
                if (date.equals(LocalDate.now()) && !start.isAfter(LocalTime.now())) continue;
                if (!appointments.existsByDoctorIdAndAppointmentDateAndStatusNotAndStartTimeLessThanAndEndTimeGreaterThan(
                        doctorId, date, AppointmentStatus.CANCELLED, end, start)) result.add(new SlotResponse(start, end));
            }
        }
        return result;
    }

    private Appointment find(UUID id) { return appointments.findById(id).orElseThrow(() -> new AppointmentNotFoundException(id)); }
    private void ensureMutable(Appointment a) {
        if (a.getStatus() == AppointmentStatus.CANCELLED || a.getStatus() == AppointmentStatus.COMPLETED || a.getStatus() == AppointmentStatus.NO_SHOW)
            throw new AppointmentConflictException("The appointment is in a final state");
    }
    private DoctorAvailability requireAvailable(UUID doctorId, LocalDate date, LocalTime start, UUID ignoreId) {
        if (date.isBefore(LocalDate.now())) throw new IllegalArgumentException("Appointment date must not be in the past");
        // Lock all active availability rows for this doctor/date before checking overlaps. Every
        // booking for the same schedule serializes on these rows, including reschedules.
        DoctorAvailability window = availabilities.findForDateForUpdate(doctorId, date.getDayOfWeek(), date).stream()
                .filter(a -> !start.isBefore(a.getStartTime()) && !start.plusMinutes(a.getSlotDurationMinutes()).isAfter(a.getEndTime()))
                .filter(a -> ChronoUnit.MINUTES.between(a.getStartTime(), start) % a.getSlotDurationMinutes() == 0)
                .findFirst().orElseThrow(() -> new AppointmentConflictException("Requested time is outside doctor availability"));
        LocalTime end = start.plusMinutes(window.getSlotDurationMinutes());
        boolean conflict = ignoreId == null
                ? appointments.existsByDoctorIdAndAppointmentDateAndStatusNotAndStartTimeLessThanAndEndTimeGreaterThan(
                    doctorId, date, AppointmentStatus.CANCELLED, end, start)
                : appointments.hasOverlap(doctorId, date, AppointmentStatus.CANCELLED, ignoreId, start, end);
        if (conflict) throw new AppointmentConflictException("Requested slot is already booked");
        return window;
    }
    private void enqueue(Appointment a) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "AppointmentCreatedEvent"); event.put("appointmentId", a.getId());
        event.put("patientId", a.getPatientId()); event.put("doctorId", a.getDoctorId());
        event.put("departmentId", a.getDepartmentId()); event.put("appointmentDate", a.getAppointmentDate());
        event.put("status", a.getStatus()); event.put("appointmentType", a.getAppointmentType());
        OutboxEvent outboxEvent = new OutboxEvent(); outboxEvent.setEventType("AppointmentCreatedEvent");
        try { outboxEvent.setPayload(json.writeValueAsString(event)); }
        catch (JsonProcessingException e) { throw new IllegalStateException("Could not serialize appointment event", e); }
        outbox.save(outboxEvent);
    }
    private void validateAvailability(AvailabilityRequest r) {
        if (!r.startTime().isBefore(r.endTime())) throw new IllegalArgumentException("startTime must be before endTime");
        if (r.effectiveTo() != null && r.effectiveTo().isBefore(r.effectiveFrom())) throw new IllegalArgumentException("effectiveTo must be on or after effectiveFrom");
        int duration = r.slotDurationMinutes() == null ? 30 : r.slotDurationMinutes();
        if (duration < 5 || duration > 240) throw new IllegalArgumentException("slotDurationMinutes must be between 5 and 240");
    }
    private void apply(DoctorAvailability a, AvailabilityRequest r) {
        a.setDoctorId(r.doctorId()); a.setDayOfWeek(r.dayOfWeek()); a.setStartTime(r.startTime()); a.setEndTime(r.endTime());
        a.setSlotDurationMinutes(r.slotDurationMinutes() == null ? 30 : r.slotDurationMinutes());
        a.setEffectiveFrom(r.effectiveFrom()); a.setEffectiveTo(r.effectiveTo()); a.setActive(true);
    }
}
