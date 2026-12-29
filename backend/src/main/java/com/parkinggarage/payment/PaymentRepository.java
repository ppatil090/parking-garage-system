package com.parkinggarage.payment;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /** The pending or approved payment of this stay. */
    Optional<Payment> findByActiveRecordId(Long parkingRecordId);

    /** Left joins, so that a long list stays fast: see ParkingRecordRepository.search. */
    @Query(value = """
            select p from Payment p
            left join fetch p.parkingRecord r left join fetch r.spot s left join fetch s.bay b left join fetch b.floor
            where :status is null or p.status = :status
            """, countQuery = "select count(p) from Payment p where :status is null or p.status = :status")
    Page<Payment> search(PaymentStatus status, Pageable pageable);
}
