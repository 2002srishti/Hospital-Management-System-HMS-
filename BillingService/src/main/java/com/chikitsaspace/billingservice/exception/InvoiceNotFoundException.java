package com.chikitsaspace.billingservice.exception;

public class InvoiceNotFoundException extends RuntimeException {
    public InvoiceNotFoundException(String message) {
        super(message);
    }
    public InvoiceNotFoundException(java.util.UUID id) { super("Invoice not found: " + id); }
}
