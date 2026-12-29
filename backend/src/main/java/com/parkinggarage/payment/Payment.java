package com.parkinggarage.payment;

import com.parkinggarage.parking.ParkingRecord;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** One attempt to pay for one stay. */
@Entity
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private ParkingRecord parkingRecord;

    // Filled unless the payment is declined. The database keeps it unique: see V4__add_payments.sql.
    private Long activeRecordId;

    private String idempotencyKey;
    private long amountPaise;
    private String method;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private Instant createdAt;
    private Instant settledAt;

    @Version
    private long version;

    protected Payment() {}

    Payment(ParkingRecord record, long amountPaise, String method, Instant at) {
        this.parkingRecord = record;
        this.activeRecordId = record.getId();
        this.idempotencyKey = UUID.randomUUID().toString();
        this.amountPaise = amountPaise;
        this.method = method;
        this.status = PaymentStatus.PENDING;
        this.createdAt = at;
    }

    void settle(PaymentGateway.Answer answer, Instant at) {
        boolean approved = answer == PaymentGateway.Answer.APPROVED;
        this.status = approved ? PaymentStatus.APPROVED : PaymentStatus.DECLINED;
        this.activeRecordId = approved ? parkingRecord.getId() : null;
        this.settledAt = at;
    }

    public Long getId() {
        return id;
    }

    public ParkingRecord getParkingRecord() {
        return parkingRecord;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public long getAmountPaise() {
        return amountPaise;
    }

    public String getMethod() {
        return method;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSettledAt() {
        return settledAt;
    }
}
