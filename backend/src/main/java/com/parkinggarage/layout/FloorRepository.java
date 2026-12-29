package com.parkinggarage.layout;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FloorRepository extends JpaRepository<Floor, Long> {

    boolean existsByName(String name);
}
