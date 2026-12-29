package com.parkinggarage.layout;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BayRepository extends JpaRepository<Bay, Long> {

    Page<Bay> findByFloorId(Long floorId, Pageable pageable);

    boolean existsByFloorId(Long floorId);

    boolean existsByFloorIdAndName(Long floorId, String name);
}
