package com.parkinggarage.payment;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /** The pending or approved payment of this stay. */
    Optional<Payment> findByActiveRecordId(Long parkingRecordId);

    @EntityGraph(attributePaths = {"parkingRecord", "parkingRecord.spot", "parkingRecord.spot.bay",
        "parkingRecord.spot.bay.floor"})
    @Query("select p from Payment p where :status is null or p.status = :status")
    Page<Payment> search(PaymentStatus status, Pageable pageable);
}
