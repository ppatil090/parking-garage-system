package com.parkinggarage.layout;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
public class Spot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Bay bay;

    @Column(name = "spot_number")
    private String number;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private SpotStatus status = SpotStatus.AVAILABLE;

    /** Goes up with each change, so that a change based on old information is refused. */
    @Version
    private long version;

    protected Spot() {}

    public Spot(Bay bay, String number) {
        this.bay = bay;
        this.number = number;
    }

    public void renumber(String newNumber) {
        this.number = newNumber;
    }

    public void setStatus(SpotStatus status) {
        this.status = status;
    }

    /** How people refer to the spot, for example "Level 1, Bay A, spot 3". */
    public String label() {
        return "%s, %s, spot %s".formatted(bay.getFloor().getName(), bay.getName(), number);
    }

    public Long getId() {
        return id;
    }

    public Bay getBay() {
        return bay;
    }

    public String getNumber() {
        return number;
    }

    public SpotStatus getStatus() {
        return status;
    }
}
