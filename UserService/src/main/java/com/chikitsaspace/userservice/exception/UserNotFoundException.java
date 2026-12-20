package com.chikitsaspace.userservice.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String message) {
        super(message);
    }

    public UserNotFoundException(java.util.UUID id) {
        super("User profile not found: " + id);
    }
}
