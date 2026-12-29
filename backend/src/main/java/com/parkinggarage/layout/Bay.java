package com.parkinggarage.layout;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/** A section of a floor. */
@Entity
public class Bay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Floor floor;

    private String name;

    protected Bay() {}

    public Bay(Floor floor, String name) {
        this.floor = floor;
        this.name = name;
    }

    public void rename(String newName) {
        this.name = newName;
    }

    public String label() {
        return floor.getName() + ", " + name;
    }

    public Long getId() {
        return id;
    }

    public Floor getFloor() {
        return floor;
    }

    public String getName() {
        return name;
    }
}
