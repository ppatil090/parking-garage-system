package com.parkinggarage.payment;

import static com.parkinggarage.common.ApiException.notFound;
import static com.parkinggarage.common.ApiException.paymentRequired;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.audit.AuditNotice;
import com.parkinggarage.common.PageResponse;
import com.parkinggarage.parking.ParkingDtos.ParkingRecordResponse;
import com.parkinggarage.parking.ParkingRecord;
import com.parkinggarage.parking.ParkingRecordRepository;
import com.parkinggarage.parking.ParkingService;
import com.parkinggarage.payment.PaymentDtos.PaymentOffer;
import com.parkinggarage.payment.PaymentDtos.PaymentResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The database side of a payment. Each method is one transaction; none of them calls the gateway. */
@Service
@Transactional
class Payments {

    private final PaymentRepository payments;
    private final ParkingRecordRepository records;
    private final ParkingService parking;
    private final Prices prices;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    Payments(PaymentRepository payments, ParkingRecordRepository records, ParkingService parking, Prices prices,
            Clock clock, ApplicationEventPublisher events) {
        this.payments = payments;
        this.records = records;
        this.parking = parking;
        this.prices = prices;
        this.clock = clock;
        this.events = events;
    }

    /**
     * The payment to send to the gateway, or nothing when the stay is free. A payment that is still
     * waiting for its answer always comes first: it must be settled before anything else is charged.
     */
    Optional<Payment> open(String plate, PaymentOffer offer) {
        ParkingRecord record = records.findByActivePlate(plate)
                .orElseThrow(() -> notFound("car_not_parked", "No car with this plate is parked here."));
        Optional<Payment> waiting = payments.findByActiveRecordId(record.getId());
        if (waiting.isPresent()) {
            return waiting;
        }
        long due = prices.forStay(record.getCheckedInAt(), now());
        if (due == 0) {
            return Optional.empty();
        }
        // The driver agreed to an amount. If the price has moved on since, ask again before charging.
        if (offer == null || offer.amountPaise() != due) {
            throw paymentRequired("payment_due",
                    Prices.inWords(due) + " is due for this stay. Take the payment to check the car out.", due);
        }
        return Optional.of(payments.save(new Payment(record, due, offer.method(), now())));
    }

    /** Saves the gateway's answer. An approved payment and the check-out are saved together. */
    Optional<ParkingRecordResponse> settle(Long paymentId, PaymentGateway.Answer answer) {
        Payment payment = payments.findById(paymentId).orElseThrow();
        ParkingRecord record = payment.getParkingRecord();
        if (payment.getStatus() == PaymentStatus.PENDING) {
            payment.settle(answer, now());
            events.publishEvent(new AuditNotice(
                    payment.getStatus() == PaymentStatus.APPROVED ? AuditAction.PAYMENT_TAKEN : AuditAction.PAYMENT_DECLINED,
                    Prices.inWords(payment.getAmountPaise()) + ", parking record " + record.getId()));
        }
        if (payment.getStatus() == PaymentStatus.DECLINED) {
            return Optional.empty();
        }
        // The car may be out already, if payments were switched off while the gateway was busy.
        return Optional.of(record.getCheckedOutAt() == null
                ? parking.checkOut(record.getLicensePlate())
                : ParkingRecordResponse.of(record));
    }

    /** Newest first. */
    @Transactional(readOnly = true)
    PageResponse<PaymentResponse> list(PaymentStatus status, int page, int size) {
        return PageResponse.of(payments.search(status,
                PageResponse.request(page, size, Sort.by(Sort.Direction.DESC, "id"))), PaymentResponse::of);
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }
}
