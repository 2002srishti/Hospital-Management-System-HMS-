package com.chikitsaspace.appointmentservice.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(AppointmentNotFoundException.class)
    ResponseEntity<ErrorResponse> notFound(RuntimeException e, HttpServletRequest req) { return reply(HttpStatus.NOT_FOUND, e.getMessage(), req); }
    @ExceptionHandler(AppointmentConflictException.class)
    ResponseEntity<ErrorResponse> conflict(RuntimeException e, HttpServletRequest req) { return reply(HttpStatus.CONFLICT, e.getMessage(), req); }
    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentNotValidException.class})
    ResponseEntity<ErrorResponse> badRequest(Exception e, HttpServletRequest req) { return reply(HttpStatus.BAD_REQUEST, e.getMessage(), req); }
    private ResponseEntity<ErrorResponse> reply(HttpStatus s, String m, HttpServletRequest r) {
        return ResponseEntity.status(s).body(new ErrorResponse(Instant.now(), s.value(), m, r.getRequestURI()));
    }
}
