package com.parkinggarage.layout;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SpotRepository extends JpaRepository<Spot, Long> {

    /** The bay and floor come in the same query, so a list of 500 spots is not 500 queries. */
    @EntityGraph(attributePaths = {"bay", "bay.floor"})
    @Query("""
            select s from Spot s
            where (:status is null or s.status = :status)
              and (:floorId is null or s.bay.floor.id = :floorId)
              and (:bayId is null or s.bay.id = :bayId)
            """)
    Page<Spot> search(SpotStatus status, Long floorId, Long bayId, Pageable pageable);

    @EntityGraph(attributePaths = {"bay", "bay.floor"})
    Optional<Spot> findWithBayById(Long id);

    boolean existsByBayId(Long bayId);

    boolean existsByBayIdAndNumber(Long bayId, String number);
}
