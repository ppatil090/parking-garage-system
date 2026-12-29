package com.parkinggarage.payment;

/** The outside service that moves the money. A real provider takes the place of {@link DummyGateway}. */
public interface PaymentGateway {

    enum Answer {
        APPROVED,
        DECLINED
    }

    /** The gateway did not answer in time. The charge may or may not have happened. */
    class NoAnswerException extends RuntimeException {}

    /**
     * Charges once for each key: the same key again returns the first result and moves no more money.
     * Must answer or fail within 5 seconds, because the website gives up after 10.
     */
    Answer charge(String key, long amountPaise, String method);
}
