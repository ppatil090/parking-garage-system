package com.parkinggarage.audit;

import com.parkinggarage.security.CurrentUser;
import com.parkinggarage.security.LoginSwitch;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes down who did what. It joins the transaction of the change it hears about, so the change
 * and its entry are saved together or not at all.
 */
@Component
public class AuditTrail {

    /** Recorded even at the moment when login is off. */
    private static final Set<AuditAction> ALWAYS =
            EnumSet.of(AuditAction.LOGIN_SWITCHED_ON, AuditAction.LOGIN_SWITCHED_OFF);

    private final AuditEventRepository events;
    private final LoginSwitch login;
    private final Clock clock;

    AuditTrail(AuditEventRepository events, LoginSwitch login, Clock clock) {
        this.events = events;
        this.login = login;
        this.clock = clock;
    }

    @EventListener
    @Transactional
    public void on(AuditNotice notice) {
        if (!ALWAYS.contains(notice.action()) && !login.isOn()) {
            return;
        }
        Optional<CurrentUser> user = CurrentUser.get();
        events.save(new AuditEvent(clock.instant().truncatedTo(ChronoUnit.MILLIS),
                user.map(CurrentUser::username).orElse("not signed in"),
                user.map(u -> u.role().name().toLowerCase(Locale.ROOT)).orElse(null),
                notice.action(), notice.subject()));
    }
}
