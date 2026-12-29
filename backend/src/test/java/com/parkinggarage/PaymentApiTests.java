package com.parkinggarage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.parkinggarage.parking.ParkingService;
import com.parkinggarage.payment.PaymentGateway;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

/** Paying at check-out: 15 minutes free, then 50 rupees for each started hour, at most 400 a day. */
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:payments;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class PaymentApiTests extends ApiTest {

    @Autowired
    JdbcClient db;

    @MockitoSpyBean
    PaymentGateway gateway;

    @MockitoSpyBean
    ParkingService parking;

    @BeforeEach
    void paymentsAreOn() throws Exception {
        switchPayments(true).andExpect(status().isOk());
        clearInvocations(gateway);
    }

    @Test
    void withPaymentsOffCheckOutIsFree() throws Exception {
        switchPayments(false).andExpect(jsonPath("$.required").value(false));
        checkOut(carParkedFor(150)).andExpect(status().isOk());
        verify(gateway, never()).charge(anyString(), anyLong(), anyString());
    }

    @Test
    void aShortStayIsFree() throws Exception {
        checkOut(carParkedFor(10)).andExpect(status().isOk());
        verify(gateway, never()).charge(anyString(), anyLong(), anyString());
    }

    @Test
    void checkOutSaysWhatIsDueAndKeepsTheCarCheckedIn() throws Exception {
        String plate = carParkedFor(150);
        checkOut(plate).andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.code").value("payment_due"))
                .andExpect(jsonPath("$.amountPaise").value(15_000))
                .andExpect(jsonPath("$.detail").value("₹150 is due for this stay. Take the payment to check the car out."));
        assertThat(isParked(plate)).isTrue();
    }

    @Test
    void anApprovedPaymentChecksTheCarOut() throws Exception {
        String plate = carParkedFor(150);
        pay(plate, "test_approved", 15_000).andExpect(status().isOk())
                .andExpect(jsonPath("$.checkedOutAt").isNotEmpty());
        assertThat(isParked(plate)).isFalse();
        get("/api/v1/payments").andExpect(jsonPath("$.items[0].licensePlate").value(plate))
                .andExpect(jsonPath("$.items[0].amountPaise").value(15_000))
                .andExpect(jsonPath("$.items[0].status").value("approved"));
    }

    @Test
    void aDeclinedPaymentChangesNothingAndAnotherCardWorks() throws Exception {
        String plate = carParkedFor(150);
        pay(plate, "test_declined", 15_000).andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.code").value("payment_declined"))
                .andExpect(jsonPath("$.amountPaise").value(15_000));
        assertThat(isParked(plate)).isTrue();
        pay(plate, "test_approved", 15_000).andExpect(status().isOk());
        assertThat(statuses(plate)).containsExactly("DECLINED", "APPROVED");
    }

    @Test
    void aPriceThatHasGoneUpIsShownBeforeAnythingIsCharged() throws Exception {
        String plate = carParkedFor(150);
        pay(plate, "test_approved", 10_000).andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.code").value("payment_due"))
                .andExpect(jsonPath("$.amountPaise").value(15_000));
        assertThat(statuses(plate)).isEmpty();
    }

    @Test
    void aLostAnswerIsAskedForAgainWithTheSameKey() throws Exception {
        String plate = carParkedFor(150);
        pay(plate, "test_no_answer", 15_000).andExpect(status().isServiceUnavailable())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("payment_unconfirmed"));
        assertThat(isParked(plate)).isTrue();
        assertThat(statuses(plate)).containsExactly("PENDING");

        checkOut(plate).andExpect(status().isOk());
        assertThat(statuses(plate)).containsExactly("APPROVED");
        assertThat(new HashSet<>(keysSent())).hasSize(1);
    }

    /** The driver has paid, but saving the result fails. Trying again must not charge twice. */
    @Test
    void aFailureAfterTheChargeIsRepairedByTheNextTry() throws Exception {
        String plate = carParkedFor(150);
        doThrow(new QueryTimeoutException("busy")).when(parking).checkOut(any());
        pay(plate, "test_approved", 15_000).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("payment_unconfirmed"));
        assertThat(statuses(plate)).containsExactly("PENDING");

        doCallRealMethod().when(parking).checkOut(any());
        pay(plate, "test_approved", 15_000).andExpect(status().isOk());
        assertThat(statuses(plate)).containsExactly("APPROVED");
        assertThat(new HashSet<>(keysSent())).hasSize(1);
    }

    @Test
    void payingManyTimesAtOnceChargesOnce() throws Exception {
        for (int round = 0; round < 10; round++) {
            clearInvocations(gateway);
            String plate = carParkedFor(150);
            List<Callable<Integer>> tries = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                tries.add(() -> pay(plate, "test_approved", 15_000).andReturn().getResponse().getStatus());
            }
            List<Integer> answers = new ArrayList<>();
            try (var threads = Executors.newFixedThreadPool(6)) {
                for (var answer : threads.invokeAll(tries)) {
                    answers.add(answer.get());
                }
            }
            assertThat(answers).contains(200).isSubsetOf(200, 404, 409);
            assertThat(statuses(plate)).containsExactly("APPROVED");
            assertThat(new HashSet<>(keysSent())).hasSize(1);
        }
    }

    /** If the payment service stays away, switching payments off lets the cars out. */
    @Test
    void withPaymentsOffAnUnconfirmedPaymentDoesNotHoldTheCar() throws Exception {
        String plate = carParkedFor(150);
        pay(plate, "test_no_answer", 15_000).andExpect(status().isServiceUnavailable());
        switchPayments(false);
        checkOut(plate).andExpect(status().isOk());
        assertThat(statuses(plate)).containsExactly("PENDING");
    }

    @ParameterizedTest
    @ValueSource(strings = {"4111111111111111", "4242 4242 4242 4242", "visa", ""})
    void onlyTestCardsAreAcceptedAndNothingElseIsKeptOrRepeated(String card) throws Exception {
        String plate = carParkedFor(150);
        String answer = pay(plate, card, 15_000).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("payment.method"))
                .andReturn().getResponse().getContentAsString();
        if (!card.isEmpty()) {
            assertThat(answer).doesNotContain(card);
        }
        assertThat(statuses(plate)).isEmpty();
    }

    @Test
    void theSettingShowsThePrices() throws Exception {
        get("/api/v1/payment-setting").andExpect(status().isOk())
                .andExpect(jsonPath("$.required").value(true))
                .andExpect(jsonPath("$.freeMinutes").value(15))
                .andExpect(jsonPath("$.pricePerHourPaise").value(5_000))
                .andExpect(jsonPath("$.maxPerDayPaise").value(40_000));
    }

    private ResultActions switchPayments(boolean on) throws Exception {
        return send(HttpMethod.PUT, "/api/v1/payment-setting", "{\"required\":%s}".formatted(on));
    }

    private ResultActions pay(String plate, String method, long amount) throws Exception {
        return post("/api/v1/check-outs", """
                {"licensePlate":"%s","payment":{"method":"%s","amountPaise":%d}}""".formatted(plate, method, amount));
    }

    /** Tests use times well inside an hour, so a slow computer cannot change the price. */
    private String carParkedFor(int minutes) throws Exception {
        String plate = newPlate();
        checkIn(plate, newSpot()).andExpect(status().isCreated());
        db.sql("UPDATE parking_record SET checked_in_at = ? WHERE active_plate = ?")
                .params(Instant.now().minusSeconds(minutes * 60L).atOffset(ZoneOffset.UTC), plate).update();
        return plate;
    }

    private boolean isParked(String plate) {
        return db.sql("SELECT COUNT(*) FROM parking_record r JOIN spot s ON s.id = r.active_spot_id"
                + " WHERE r.active_plate = ? AND s.status = 'OCCUPIED'").param(plate).query(Long.class).single() == 1;
    }

    private List<String> statuses(String plate) {
        return db.sql("SELECT p.status FROM payment p JOIN parking_record r ON r.id = p.parking_record_id"
                + " WHERE r.license_plate = ? ORDER BY p.id").param(plate).query(String.class).list();
    }

    private List<String> keysSent() {
        ArgumentCaptor<String> keys = ArgumentCaptor.forClass(String.class);
        verify(gateway, atLeastOnce()).charge(keys.capture(), anyLong(), anyString());
        return keys.getAllValues();
    }
}
