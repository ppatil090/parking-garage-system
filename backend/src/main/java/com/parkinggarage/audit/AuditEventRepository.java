package com.parkinggarage.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Offers adding and reading only, so no code can change or delete an entry. */
public interface AuditEventRepository extends Repository<AuditEvent, Long> {

    AuditEvent save(AuditEvent event);

    @Query("""
            select e from AuditEvent e
            where (:username is null or e.username = :username)
              and (:action is null or e.action = :action)
            """)
    Page<AuditEvent> search(String username, AuditAction action, Pageable pageable);
}
