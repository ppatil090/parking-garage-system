package com.parkinggarage.payment;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.audit.AuditNotice;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Whether drivers pay at check-out. Read from the database each time, so a change counts at once. */
@Component
public class PaymentSwitch {

    private final JdbcClient db;
    private final ApplicationEventPublisher events;

    PaymentSwitch(JdbcClient db, ApplicationEventPublisher events) {
        this.db = db;
        this.events = events;
    }

    public boolean isOn() {
        return db.sql("SELECT payment_required FROM payment_setting WHERE id = 1").query(Boolean.class).single();
    }

    @Transactional
    public void set(boolean on) {
        int changed = db.sql("UPDATE payment_setting SET payment_required = :on WHERE id = 1 AND payment_required <> :on")
                .param("on", on).update();
        if (changed > 0) {
            events.publishEvent(new AuditNotice(on ? AuditAction.PAYMENTS_SWITCHED_ON : AuditAction.PAYMENTS_SWITCHED_OFF));
        }
    }
}
