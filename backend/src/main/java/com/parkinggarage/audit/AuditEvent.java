package com.parkinggarage.audit;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Instant happenedAt;
    private String username;
    private String role;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private AuditAction action;

    private String subject;

    protected AuditEvent() {}

    AuditEvent(Instant happenedAt, String username, String role, AuditAction action, String subject) {
        this.happenedAt = happenedAt;
        this.username = username;
        this.role = role;
        this.action = action;
        this.subject = subject;
    }

    public Long getId() {
        return id;
    }

    public Instant getHappenedAt() {
        return happenedAt;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }

    public AuditAction getAction() {
        return action;
    }

    public String getSubject() {
        return subject;
    }
}
