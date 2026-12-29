package com.parkinggarage.audit;

/**
 * The event a service publishes when something worth recording has happened.
 *
 * @param subject which record it was about, in words. Never a licence plate or a password
 */
public record AuditNotice(AuditAction action, String subject) {

    public AuditNotice(AuditAction action) {
        this(action, null);
    }
}
