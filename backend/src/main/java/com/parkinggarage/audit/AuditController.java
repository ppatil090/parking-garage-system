package com.parkinggarage.audit;

import com.parkinggarage.common.Docs;
import com.parkinggarage.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
@Tag(name = "4. Audit log", description = "What people did while login was on. For the admin.")
public class AuditController {

    public record AuditEventResponse(
            @Schema(description = "Unique ID of the entry", example = "42") Long id,
            @Schema(description = "When it happened, in UTC", example = "2026-12-29T09:30:00Z") Instant happenedAt,
            @Schema(description = "Who did it. 'not signed in' when nobody was", example = "attendant") String username,
            @Schema(description = "Their role at that moment. Empty (null) when nobody was signed in", example = "attendant") String role,
            @Schema(description = "What happened", example = "car_checked_in") String action,
            @Schema(description = "Which record it was about", example = "Level 1, Bay A, spot 3, parking record 12") String subject) {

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
    @Operation(summary = "List who did what", description = """
            Newest first. Needs an admin, and works only while login is on. Entries never hold a licence plate or a password.""")
    @ApiResponse(responseCode = "200", description = "One page of entries")
    PageResponse<AuditEventResponse> list(@Parameter(description = "Only what this user did. For example attendant")
            @RequestParam(required = false) String username,
            @Parameter(description = "Only this kind of action") @RequestParam(required = false) AuditAction action, @Parameter(description = Docs.PAGE) @RequestParam(defaultValue = "0") int page,
            @Parameter(description = Docs.SIZE) @RequestParam(defaultValue = "50") int size) {
        String wanted = username == null || username.isBlank() ? null : username.strip().toLowerCase(Locale.ROOT);
        return PageResponse.of(events.search(wanted, action,
                PageResponse.request(page, size, Sort.by(Sort.Direction.DESC, "id"))), AuditEventResponse::of);
    }
}
