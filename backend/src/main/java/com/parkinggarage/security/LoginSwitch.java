package com.parkinggarage.security;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.audit.AuditNotice;
import com.parkinggarage.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Whether the application asks people to sign in. The answer is read from the database for every
 * request, so a change counts at once, and a failure to read it refuses the request.
 */
@Component
public class LoginSwitch {

    private final JdbcClient db;
    private final ApplicationEventPublisher events;
    private final boolean alwaysOn;

    LoginSwitch(JdbcClient db, ApplicationEventPublisher events,
            @Value("${app.login.always-on}") boolean alwaysOn) {
        this.db = db;
        this.events = events;
        this.alwaysOn = alwaysOn;
    }

    public boolean isOn() {
        return alwaysOn || db.sql("SELECT login_required FROM login_setting WHERE id = 1")
                .query(Boolean.class).single();
    }

    public boolean canBeSwitched() {
        return !alwaysOn;
    }

    @Transactional
    public void set(boolean on) {
        if (alwaysOn) {
            throw ApiException.conflict("login_always_on", "Login is always on here and cannot be switched off.");
        }
        int changed = db.sql("UPDATE login_setting SET login_required = :on WHERE id = 1 AND login_required <> :on")
                .param("on", on).update();
        if (changed > 0) {
            events.publishEvent(new AuditNotice(on ? AuditAction.LOGIN_SWITCHED_ON : AuditAction.LOGIN_SWITCHED_OFF));
        }
    }
}
