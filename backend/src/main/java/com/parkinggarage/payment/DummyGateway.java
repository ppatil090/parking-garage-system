package com.parkinggarage.payment;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Pretends to be a payment provider. No money moves, and the test card decides the answer (D-023). */
@Component
class DummyGateway implements PaymentGateway {

    static final String APPROVED = "test_approved";
    static final String DECLINED = "test_declined";
    static final String NO_ANSWER = "test_no_answer";

    private final Set<String> unanswered = ConcurrentHashMap.newKeySet();

    @Override
    public Answer charge(String key, long amountPaise, String method) {
        return switch (method) {
            case APPROVED -> Answer.APPROVED;
            case DECLINED -> Answer.DECLINED;
            case NO_ANSWER -> {
                // The charge goes through, but its first answer is lost on the way back.
                if (unanswered.add(key)) {
                    throw new NoAnswerException();
                }
                yield Answer.APPROVED;
            }
            default -> throw new IllegalArgumentException("Unknown test card");
        };
    }
}
