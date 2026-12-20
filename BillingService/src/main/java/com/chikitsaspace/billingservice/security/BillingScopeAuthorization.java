package com.chikitsaspace.billingservice.security;

import com.chikitsaspace.billingservice.config.AuthorizationScope;
import com.chikitsaspace.billingservice.entity.Invoice;
import com.chikitsaspace.billingservice.entity.Payment;
import com.chikitsaspace.billingservice.repository.InvoiceRepository;
import com.chikitsaspace.billingservice.repository.PaymentRepository;
import com.chikitsaspace.billingservice.client.UserServiceClient;
import com.chikitsaspace.billingservice.config.RolePermissionConfig;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("billingScopeAuthorization")
public class BillingScopeAuthorization {
    private final RolePermissionConfig permissions;
    private final UserServiceClient users;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;

    public BillingScopeAuthorization(RolePermissionConfig permissions, UserServiceClient users,
            InvoiceRepository invoices, PaymentRepository payments) {
        this.permissions = permissions;
        this.users = users;
        this.invoices = invoices;
        this.payments = payments;
    }

    public boolean canListInvoices(Authentication auth, UUID patientId) {
        AuthorizationScope scope = scope(auth, "INVOICE_VIEW");
        return scope == AuthorizationScope.ALL || (scope == AuthorizationScope.SELF && selfId().equals(patientId));
    }
    public boolean canReadInvoice(Authentication auth, UUID id) {
        AuthorizationScope scope = scope(auth, "INVOICE_VIEW");
        if (scope == AuthorizationScope.ALL) return true;
        return scope == AuthorizationScope.SELF && invoices.findById(id).map(i -> selfId().equals(i.getPatientId())).orElse(false);
    }
    public boolean canReadInvoiceByAppointment(Authentication auth, UUID appointmentId) {
        AuthorizationScope scope = scope(auth, "INVOICE_VIEW");
        if (scope == AuthorizationScope.ALL) return true;
        return scope == AuthorizationScope.SELF && invoices.findByAppointmentId(appointmentId)
                .map(i -> selfId().equals(i.getPatientId())).orElse(false);
    }
    public boolean canManageInvoices(Authentication auth) { return scope(auth, "INVOICE_MANAGE") == AuthorizationScope.ALL; }
    public boolean canReadPayment(Authentication auth, UUID paymentId) {
        AuthorizationScope scope = scope(auth, "PAYMENT_VIEW");
        if (scope == AuthorizationScope.ALL) return true;
        return scope == AuthorizationScope.SELF && payments.findById(paymentId)
                .map(p -> selfId().equals(p.getPatientId())).orElse(false);
    }
    public boolean canReadPatientPayments(Authentication auth, UUID patientId) {
        AuthorizationScope scope = scope(auth, "PAYMENT_VIEW");
        return scope == AuthorizationScope.ALL || (scope == AuthorizationScope.SELF && selfId().equals(patientId));
    }
    public boolean canReadInvoicePayments(Authentication auth, UUID invoiceId) {
        AuthorizationScope scope = scope(auth, "PAYMENT_VIEW");
        if (scope == AuthorizationScope.ALL) return true;
        return scope == AuthorizationScope.SELF && invoices.findById(invoiceId)
                .map(i -> selfId().equals(i.getPatientId())).orElse(false);
    }
    public boolean canCreatePayment(Authentication auth, UUID invoiceId) {
        AuthorizationScope scope = scope(auth, "PAYMENT_CREATE");
        if (scope == AuthorizationScope.ALL) return true;
        return scope == AuthorizationScope.SELF && invoices.findById(invoiceId)
                .map(i -> selfId().equals(i.getPatientId())).orElse(false);
    }
    public boolean canRefund(Authentication auth) { return scope(auth, "PAYMENT_REFUND") == AuthorizationScope.ALL; }

    private UUID selfId() {
        Object id = users.getCurrentUser().get("id");
        if (id == null) throw new org.springframework.security.access.AccessDeniedException("Caller profile is unavailable");
        return UUID.fromString(id.toString());
    }
    private AuthorizationScope scope(Authentication auth, String permission) {
        if (auth == null || !auth.isAuthenticated()) return null;
        AuthorizationScope result = null;
        for (var authority : auth.getAuthorities()) {
            String name = authority.getAuthority();
            if (name != null && name.startsWith("ROLE_")) {
                AuthorizationScope candidate = permissions.getScopeForPermission(name.substring(5), permission);
                if (candidate == AuthorizationScope.ALL) return candidate;
                if (candidate == AuthorizationScope.SELF) result = candidate;
            }
        }
        return result;
    }
}
