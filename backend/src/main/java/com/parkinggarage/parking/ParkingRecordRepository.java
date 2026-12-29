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

    @EntityGraph(attributePaths = {"spot", "spot.bay", "spot.bay.floor"})
    @Query("""
            select r from ParkingRecord r
            where (:plate is null or r.licensePlate = :plate)
              and (:active is null
                   or (:active = true and r.checkedOutAt is null)
                   or (:active = false and r.checkedOutAt is not null))
            """)
    Page<ParkingRecord> search(String plate, Boolean active, Pageable pageable);

    boolean existsByActiveSpotId(Long spotId);

    boolean existsBySpotId(Long spotId);
}
