package com.parkinggarage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.parkinggarage.security.Role;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/** Who may do what, with login on and off, and what the audit log remembers. */
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:login;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
class LoginApiTests extends ApiTest {

    private static final String SESSION = "/api/v1/session";

    /** The lowest role for each call. A new call without a line here fails the test below. */
    private static final Map<String, Role> LOWEST_ROLE = Map.ofEntries(
            Map.entry("GET /api/v1/floors", Role.ATTENDANT),
            Map.entry("GET /api/v1/payments", Role.ATTENDANT),
            Map.entry("GET /api/v1/payment-setting", Role.ATTENDANT),
            Map.entry("PUT /api/v1/payment-setting", Role.ADMIN),
            Map.entry("GET /api/v1/floors/{id}/bays", Role.ATTENDANT),
            Map.entry("GET /api/v1/spots", Role.ATTENDANT),
            Map.entry("GET /api/v1/spots/{id}", Role.ATTENDANT),
            Map.entry("PATCH /api/v1/spots/{id}", Role.ATTENDANT),
            Map.entry("GET /api/v1/parking-records", Role.ATTENDANT),
            Map.entry("POST /api/v1/check-ins", Role.ATTENDANT),
            Map.entry("POST /api/v1/check-outs", Role.ATTENDANT),
            Map.entry("POST /api/v1/floors", Role.ADMIN),
            Map.entry("PATCH /api/v1/floors/{id}", Role.ADMIN),
            Map.entry("DELETE /api/v1/floors/{id}", Role.ADMIN),
            Map.entry("POST /api/v1/floors/{id}/bays", Role.ADMIN),
            Map.entry("PATCH /api/v1/bays/{id}", Role.ADMIN),
            Map.entry("DELETE /api/v1/bays/{id}", Role.ADMIN),
            Map.entry("POST /api/v1/bays/{id}/spots", Role.ADMIN),
            Map.entry("DELETE /api/v1/spots/{id}", Role.ADMIN),
            Map.entry("GET /api/v1/audit-events", Role.ADMIN),
            Map.entry("PUT /api/v1/login-setting", Role.ADMIN));

    @Autowired
    JdbcClient db;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    RequestMappingHandlerMapping calls;

    @Value("${app.sample-users.password}")
    String password;

    @BeforeEach
    void loginIsOn() {
        switchLogin(true);
    }

    @Test
    void everyCallAsksForASignInAndTheRightRole() throws Exception {
        assertThat(allCalls()).containsExactlyInAnyOrderElementsOf(LOWEST_ROLE.keySet());
        for (var entry : new TreeMap<>(LOWEST_ROLE).entrySet()) {
            HttpMethod method = HttpMethod.valueOf(entry.getKey().split(" ")[0]);
            // No record has this number, so an allowed call changes nothing.
            String path = entry.getKey().split(" ")[1].replace("{id}", "999999");

            http.perform(MockMvcRequestBuilders.request(method, path).with(csrf()))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("sign_in_required"));

            for (Role role : Role.values()) {
                int answer = http.perform(MockMvcRequestBuilders.request(method, path).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("someone").roles(role.name()))).andReturn().getResponse().getStatus();
                if (role.compareTo(entry.getValue()) >= 0) {
                    assertThat(answer).as("%s as %s", entry.getKey(), role).isNotIn(401, 403, 500);
                } else {
                    assertThat(answer).as("%s as %s", entry.getKey(), role).isEqualTo(403);
                }
            }
        }
    }

    @Test
    void anAttendantChangesAStatusButNotANumber() throws Exception {
        long spot = asSetup(this::newSpot);
        as(Role.ATTENDANT, HttpMethod.PATCH, "/api/v1/spots/" + spot, "{\"status\":\"occupied\"}")
                .andExpect(status().isOk());
        as(Role.ATTENDANT, HttpMethod.PATCH, "/api/v1/spots/" + spot, "{\"number\":\"99\"}")
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("not_allowed"));
        as(Role.ADMIN, HttpMethod.PATCH, "/api/v1/spots/" + spot, "{\"number\":\"99\"}")
                .andExpect(status().isOk());
    }

    @Test
    void aWrongNameAndAWrongPasswordGetTheSameAnswer() throws Exception {
        String wrongPassword = signIn("admin", "not-it").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("wrong_sign_in")).andReturn().getResponse().getContentAsString();
        String wrongName = signIn("admin' OR '1'='1", password).andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        assertThat(wrongName).isEqualTo(wrongPassword);
        assertThat(lastAudit()).containsEntry("ACTION", "SIGN_IN_FAILED").containsEntry("SUBJECT", "Unknown user name");
    }

    /** Half of a two-part character cannot be stored or hashed. */
    @Test
    void halfACharacterInANameOrPasswordIsRefused() throws Exception {
        for (String half : new String[] {"\\ud800", "\\udc00", "\\udc00\\ud800"}) {
            signIn("admin", "x" + half).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("password"));
            signIn("admin" + half, "x").andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("username"));
        }
        signIn("admin", "\\ud83d\\ude97").andExpect(status().isUnauthorized());
    }

    @Test
    void signingInStartsASessionAndSigningOutEndsIt() throws Exception {
        MockHttpSession session = (MockHttpSession) http.perform(signInRequest("Attendant ", password).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.role").value("attendant"))
                .andReturn().getRequest().getSession();

        http.perform(MockMvcRequestBuilders.get("/api/v1/spots").session(session)).andExpect(status().isOk());
        http.perform(MockMvcRequestBuilders.delete(SESSION).session(session).with(csrf()))
                .andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
        assertThat(lastAudit()).containsEntry("ACTION", "SIGNED_OUT").containsEntry("USERNAME", "attendant");
    }

    /** Uses the real cookie, the way the website does. */
    @Test
    void aChangeWithoutThePageTokenIsRefused() throws Exception {
        signInRequestWithoutToken().andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("page_out_of_date"));

        Cookie token = get(SESSION).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(token).isNotNull();
        http.perform(signInRequest("admin", password).cookie(token).header("X-XSRF-TOKEN", token.getValue()))
                .andExpect(status().isOk());
    }

    @Test
    void withLoginOffEverythingWorksExceptTheAuditLog() throws Exception {
        switchLogin(false);
        long entries = auditCount();
        long spot = newSpot();
        String plate = newPlate();
        checkIn(plate, spot).andExpect(status().isCreated());
        checkOut(plate).andExpect(status().isOk());
        get("/api/v1/audit-events").andExpect(status().isUnauthorized());
        signIn("admin", password).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("login_is_off"));
        assertThat(auditCount()).isEqualTo(entries);
    }

    @Test
    void anyoneSwitchesLoginOnButOnlyAnAdminSwitchesItOff() throws Exception {
        String path = "/api/v1/login-setting";
        switchLogin(false);
        send(HttpMethod.PUT, path, "{\"required\":true}").andExpect(status().isOk())
                .andExpect(jsonPath("$.loginRequired").value(true));
        assertThat(lastAudit()).containsEntry("ACTION", "LOGIN_SWITCHED_ON").containsEntry("USERNAME", "not signed in");

        as(Role.ATTENDANT, HttpMethod.PUT, path, "{\"required\":false}").andExpect(status().isForbidden());
        get(SESSION).andExpect(jsonPath("$.loginRequired").value(true));

        as(Role.ADMIN, HttpMethod.PUT, path, "{\"required\":false}").andExpect(status().isOk())
                .andExpect(jsonPath("$.loginRequired").value(false));
        assertThat(lastAudit()).containsEntry("ACTION", "LOGIN_SWITCHED_OFF").containsEntry("USERNAME", "admin");
    }

    @Test
    void theAuditLogSaysWhoDidWhatButNeverThePlate() throws Exception {
        long spot = asSetup(this::newSpot);
        String plate = newPlate();
        as(Role.ATTENDANT, HttpMethod.POST, "/api/v1/check-ins",
                "{\"licensePlate\":\"%s\",\"spotId\":%d}".formatted(plate, spot)).andExpect(status().isCreated());
        assertThat(lastAudit()).containsEntry("ACTION", "CAR_CHECKED_IN").containsEntry("USERNAME", "attendant");
        as(Role.ATTENDANT, HttpMethod.GET, "/api/v1/parking-records?plate=" + plate, null);
        assertThat(lastAudit()).containsEntry("ACTION", "PLATE_SEARCHED");
        as(Role.ATTENDANT, HttpMethod.DELETE, "/api/v1/spots/" + spot, null).andExpect(status().isForbidden());
        assertThat(lastAudit()).containsEntry("ACTION", "ACCESS_REFUSED");

        String log = as(Role.ADMIN, HttpMethod.GET, "/api/v1/audit-events?size=500", null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(log).contains("car_checked_in").doesNotContain(plate);
        as(Role.ADMIN, HttpMethod.GET, "/api/v1/audit-events?action=car_checked_in&username=nobody", null)
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void theAuditLogRecordsPaymentsButNeverThePlateOrTheCard() throws Exception {
        long spot = asSetup(this::newSpot);
        String plate = newPlate();
        String car = "{\"licensePlate\":\"%s\",\"spotId\":%d}".formatted(plate, spot);
        as(Role.ATTENDANT, HttpMethod.POST, "/api/v1/check-ins", car).andExpect(status().isCreated());
        db.sql("UPDATE parking_record SET checked_in_at = DATEADD('MINUTE', -30, checked_in_at) WHERE active_plate = ?")
                .param(plate).update();
        as(Role.ADMIN, HttpMethod.PUT, "/api/v1/payment-setting", "{\"required\":true}").andExpect(status().isOk());
        assertThat(lastAudit()).containsEntry("ACTION", "PAYMENTS_SWITCHED_ON").containsEntry("USERNAME", "admin");
        try {
            as(Role.ATTENDANT, HttpMethod.POST, "/api/v1/check-outs", """
                    {"licensePlate":"%s","payment":{"method":"test_approved","amountPaise":5000}}""".formatted(plate))
                    .andExpect(status().isOk());
            var entry = db.sql("SELECT * FROM audit_event WHERE action = 'PAYMENT_TAKEN'").query().singleRow();
            assertThat(entry).containsEntry("USERNAME", "attendant");
            assertThat(entry.get("SUBJECT").toString()).startsWith("₹50, parking record ")
                    .doesNotContain(plate, "test_approved");
        } finally {
            db.sql("UPDATE payment_setting SET payment_required = FALSE").update();
        }
    }

    /** One transaction: a change whose audit entry cannot be written does not happen. */
    @Test
    void aFailingAuditEntryUndoesTheCheckIn() throws Exception {
        long spot = asSetup(this::newSpot);
        String plate = newPlate();
        String checkIn = "{\"licensePlate\":\"%s\",\"spotId\":%d}".formatted(plate, spot);
        db.sql("ALTER TABLE audit_event ADD CONSTRAINT broken CHECK (subject <> '' AND action <> 'CAR_CHECKED_IN') NOCHECK")
                .update();
        try {
            int answer = as(Role.ATTENDANT, HttpMethod.POST, "/api/v1/check-ins", checkIn)
                    .andReturn().getResponse().getStatus();
            assertThat(answer).isGreaterThanOrEqualTo(400);
        } finally {
            db.sql("ALTER TABLE audit_event DROP CONSTRAINT broken").update();
        }
        as(Role.ATTENDANT, HttpMethod.GET, "/api/v1/spots/" + spot, null)
                .andExpect(jsonPath("$.status").value("available"));
        as(Role.ATTENDANT, HttpMethod.POST, "/api/v1/check-ins", checkIn).andExpect(status().isCreated());
    }

    @Test
    void aDatabaseProblemDuringSignInIsNotBlamedOnThePerson() throws Exception {
        db.sql("ALTER TABLE app_user RENAME TO app_user_away").update();
        try {
            signIn("admin", password).andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.code").value("too_busy"));
        } finally {
            db.sql("ALTER TABLE app_user_away RENAME TO app_user").update();
        }
    }

    private interface Setup {
        long run() throws Exception;
    }

    private long asSetup(Setup setup) throws Exception {
        switchLogin(false);
        long id = setup.run();
        switchLogin(true);
        return id;
    }

    private ResultActions as(Role role, HttpMethod method, String path, String json) throws Exception {
        var request = MockMvcRequestBuilders.request(method, path).with(csrf())
                .with(user(role.name().toLowerCase()).roles(role.name()));
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return http.perform(request);
    }

    private ResultActions signIn(String username, String password) throws Exception {
        return http.perform(signInRequest(username, password).with(csrf()));
    }

    private ResultActions signInRequestWithoutToken() throws Exception {
        return http.perform(signInRequest("admin", password));
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder signInRequest(
            String username, String password) {
        return MockMvcRequestBuilders.post(SESSION).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password));
    }

    private List<String> allCalls() {
        return calls.getHandlerMethods().keySet().stream()
                .flatMap(info -> info.getPatternValues().stream().flatMap(path -> info.getMethodsCondition()
                        .getMethods().stream().map(method -> method + " " + path.replaceAll("\\{\\w+}", "{id}"))))
                .filter(call -> call.contains(" /api/v1/") && !call.endsWith(SESSION)).toList();
    }

    private void switchLogin(boolean on) {
        db.sql("UPDATE login_setting SET login_required = :on").param("on", on).update();
    }

    private long auditCount() {
        return db.sql("SELECT COUNT(*) FROM audit_event").query(Long.class).single();
    }

    private Map<String, Object> lastAudit() {
        return db.sql("SELECT * FROM audit_event ORDER BY id DESC LIMIT 1").query().singleRow();
    }
}
