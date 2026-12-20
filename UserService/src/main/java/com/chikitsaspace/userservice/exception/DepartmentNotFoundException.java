package com.chikitsaspace.userservice.exception;

public class DepartmentNotFoundException extends RuntimeException {
    public DepartmentNotFoundException(String message) {
        super(message);
    }

    public DepartmentNotFoundException(java.util.UUID id) {
        super("Department not found: " + id);
    }
}
