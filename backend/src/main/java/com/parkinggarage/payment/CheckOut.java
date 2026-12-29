package com.parkinggarage.payment;

import static com.parkinggarage.common.ApiException.paymentRequired;
import static com.parkinggarage.common.ApiException.unavailable;

import com.parkinggarage.common.ApiException;
import com.parkinggarage.parking.ParkingDtos.ParkingRecordResponse;
import com.parkinggarage.parking.ParkingService;
import com.parkinggarage.payment.PaymentDtos.PaymentOffer;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

/**
 * Check-out, with a payment first when payments are on (D-022). Deliberately not one transaction:
 * the payment is saved before the gateway is called, so a lost answer or a crash leaves a trace, and
 * the next try asks the gateway again with the same key instead of charging twice.
 */
@Service
public class CheckOut {

    private static final Logger log = LoggerFactory.getLogger(CheckOut.class);

    private final PaymentSwitch required;
    private final Payments payments;
    private final PaymentGateway gateway;
    private final ParkingService parking;

    CheckOut(PaymentSwitch required, Payments payments, PaymentGateway gateway, ParkingService parking) {
        this.required = required;
        this.payments = payments;
        this.gateway = gateway;
        this.parking = parking;
    }

    ParkingRecordResponse checkOut(String plate, PaymentOffer offer) {
        if (!required.isOn()) {
            return parking.checkOut(plate);
        }
        Optional<Payment> open = payments.open(plate, offer);
        if (open.isEmpty()) {
            return parking.checkOut(plate);
        }
        Payment payment = open.get();
        return charge(payment).orElseThrow(() -> paymentRequired("payment_declined",
                "The payment was declined and nothing was charged. The car is still checked in. Try another card.",
                payment.getAmountPaise()));
    }

    /** From here on the driver may have been charged, so a failure must not claim that nothing happened. */
    private Optional<ParkingRecordResponse> charge(Payment payment) {
        try {
            return payments.settle(payment.getId(),
                    gateway.charge(payment.getIdempotencyKey(), payment.getAmountPaise(), payment.getMethod()));
        } catch (ApiException | OptimisticLockingFailureException | DataIntegrityViolationException e) {
            throw e; // Someone else finished the same check-out a moment earlier.
        } catch (RuntimeException e) {
            log.warn("Payment {} is not confirmed: {}", payment.getId(), e.getClass().getSimpleName());
            throw unavailable("payment_unconfirmed", "The payment is not confirmed yet, and the car is still"
                    + " checked in. Check the car out again: the driver is not charged twice.");
        }
    }
}
