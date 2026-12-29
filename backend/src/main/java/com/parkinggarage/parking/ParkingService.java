package com.parkinggarage.parking;

import static com.parkinggarage.common.ApiException.conflict;
import static com.parkinggarage.common.ApiException.notFound;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.audit.AuditNotice;
import com.parkinggarage.common.PageResponse;
import com.parkinggarage.layout.Spot;
import com.parkinggarage.layout.SpotRepository;
import com.parkinggarage.layout.SpotStatus;
import com.parkinggarage.parking.ParkingDtos.ParkingRecordResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Check-in and check-out. Each method is one transaction: the spot and the record change together or
 * not at all.
 */
@Service
@Transactional
public class ParkingService {

    private final SpotRepository spots;
    private final ParkingRecordRepository records;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public ParkingService(SpotRepository spots, ParkingRecordRepository records, Clock clock,
            ApplicationEventPublisher events) {
        this.spots = spots;
        this.records = records;
        this.clock = clock;
        this.events = events;
    }

    /**
     * The checks here give a helpful message. If two people pass them at the same moment, the spot's
     * version and the unique rules in the database still let only one through.
     */
    public ParkingRecordResponse checkIn(String plate, Long spotId) {
        Spot spot = spots.findWithBayById(spotId)
                .orElseThrow(() -> notFound("spot_not_found", "This spot does not exist."));
        records.findByActivePlate(plate).ifPresent(r -> {
            throw conflict("car_already_parked", "This car is already parked in " + r.getSpot().label() + ".");
        });
        if (spot.getStatus() == SpotStatus.OCCUPIED) {
            throw conflict("spot_occupied", spot.label() + " is occupied. Choose another spot.");
        }
        spot.setStatus(SpotStatus.OCCUPIED);
        ParkingRecord record = records.save(new ParkingRecord(plate, spot, now()));
        announce(AuditAction.CAR_CHECKED_IN, record);
        return ParkingRecordResponse.of(record);
    }

    public ParkingRecordResponse checkOut(String plate) {
        ParkingRecord record = records.findByActivePlate(plate)
                .orElseThrow(() -> notFound("car_not_parked", "No car with this plate is parked here."));
        record.close(now());
        record.getSpot().setStatus(SpotStatus.AVAILABLE);
        announce(AuditAction.CAR_CHECKED_OUT, record);
        return ParkingRecordResponse.of(record);
    }

    /** Newest first. */
    @Transactional(readOnly = true)
    public PageResponse<ParkingRecordResponse> list(String plate, Boolean active, int page, int size) {
        PageRequest wanted = PageResponse.request(page, size, Sort.by(Sort.Direction.DESC, "checkedInAt", "id"));
        Page<ParkingRecord> found;
        if (plate != null && !plate.isBlank()) {
            found = records.searchPlate(LicensePlate.normalise(plate), active, wanted);
        } else if (Boolean.TRUE.equals(active)) {
            found = records.findParkedNow(wanted);
        } else {
            found = records.search(active, wanted);
        }
        return PageResponse.of(found, ParkingRecordResponse::of);
    }

    /** Names the record, not the plate: the audit log must not become a second store of plates. */
    private void announce(AuditAction action, ParkingRecord record) {
        events.publishEvent(new AuditNotice(action,
                record.getSpot().label() + ", parking record " + record.getId()));
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }
}
