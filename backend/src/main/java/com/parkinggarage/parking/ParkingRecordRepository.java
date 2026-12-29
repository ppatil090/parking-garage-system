package com.parkinggarage.parking;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ParkingRecordRepository extends JpaRepository<ParkingRecord, Long> {

    @EntityGraph(attributePaths = {"spot", "spot.bay", "spot.bay.floor"})
    Optional<ParkingRecord> findByActivePlate(String plate);

    String PARKED_OR_LEFT = """
             (:active is null
              or (:active = true and r.checkedOutAt is null)
              or (:active = false and r.checkedOutAt is not null))
            """;

    /**
     * The left joins keep a long history fast: the database then starts at the newest records and looks up their
     * spots. With ordinary joins it starts at the floors, collects every record and sorts them all.
     */
    @Query(value = """
            select r from ParkingRecord r
            left join fetch r.spot s left join fetch s.bay b left join fetch b.floor
            where""" + PARKED_OR_LEFT,
            countQuery = "select count(r) from ParkingRecord r where" + PARKED_OR_LEFT)
    Page<ParkingRecord> search(Boolean active, Pageable pageable);

    /**
     * Cars parked now, for the garage page. Only they have an active spot, so the database reads just those from
     * its index instead of the whole history. "is not null" would mean the same, but H2 does not use the index for it.
     */
    @Query(value = """
            select r from ParkingRecord r
            left join fetch r.spot s left join fetch s.bay b left join fetch b.floor
            where r.activeSpotId > 0
            """, countQuery = "select count(r) from ParkingRecord r where r.activeSpotId > 0")
    Page<ParkingRecord> findParkedNow(Pageable pageable);

    /** Separate from the search above, so that the database can go straight to this plate. */
    @Query(value = """
            select r from ParkingRecord r
            left join fetch r.spot s left join fetch s.bay b left join fetch b.floor
            where r.licensePlate = :plate and""" + PARKED_OR_LEFT,
            countQuery = "select count(r) from ParkingRecord r where r.licensePlate = :plate and" + PARKED_OR_LEFT)
    Page<ParkingRecord> searchPlate(String plate, Boolean active, Pageable pageable);

    boolean existsByActiveSpotId(Long spotId);

    boolean existsBySpotId(Long spotId);
}
