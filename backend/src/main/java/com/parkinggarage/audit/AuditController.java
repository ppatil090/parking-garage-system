package com.parkinggarage.audit;

import com.parkinggarage.common.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-events")
@Tag(name = "Audit log")
public class AuditController {

    public record AuditEventResponse(Long id, Instant happenedAt, String username, String role, String action,
            String subject) {
        static AuditEventResponse of(AuditEvent e) {
            return new AuditEventResponse(e.getId(), e.getHappenedAt(), e.getUsername(), e.getRole(),
                    e.getAction().name().toLowerCase(Locale.ROOT), e.getSubject());
        }
    }

    private final AuditEventRepository events;

    AuditController(AuditEventRepository events) {
        this.events = events;
    }

    /** Newest first. */
    @GetMapping
    PageResponse<AuditEventResponse> list(@RequestParam(required = false) String username,
            @RequestParam(required = false) AuditAction action, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        String wanted = username == null || username.isBlank() ? null : username.strip().toLowerCase(Locale.ROOT);
        return PageResponse.of(events.search(wanted, action,
                PageResponse.request(page, size, Sort.by(Sort.Direction.DESC, "id"))), AuditEventResponse::of);
    }
}
