package com.parkinggarage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.flywaydb.core.Flyway;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Upgrades a database that already has users and history, as an earlier version left it. */
class RemoveManagerRoleTests {

    private static final String ADD_USER = "INSERT INTO app_user (username, password_hash, role) VALUES (?, 'x', ?)";

    @Test
    void theRoleGoesAndTheHistoryStays() {
        var source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:remove-manager;DB_CLOSE_DELAY=-1");
        var db = JdbcClient.create(source);
        Flyway.configure().dataSource(source).target("2").load().migrate();
        db.sql(ADD_USER).params("attendant", "ATTENDANT").update();
        db.sql(ADD_USER).params("manager", "MANAGER").update();
        db.sql(ADD_USER).params("other", "MANAGER").update();
        db.sql(ADD_USER).params("admin", "ADMIN").update();
        db.sql("INSERT INTO audit_event (happened_at, username, role, action)"
                + " VALUES (CURRENT_TIMESTAMP, 'manager', 'manager', 'SIGNED_IN')").update();

        Flyway.configure().dataSource(source).load().migrate();

        assertThat(db.sql("SELECT username || ' ' || role FROM app_user ORDER BY id").query(String.class).list())
                .containsExactly("attendant ATTENDANT", "other ATTENDANT", "admin ADMIN");
        assertThat(db.sql("SELECT COUNT(*) FROM audit_event WHERE username = 'manager'").query(Long.class).single())
                .isEqualTo(1);
        assertThatThrownBy(() -> db.sql(ADD_USER).params("new", "MANAGER").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
