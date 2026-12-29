package com.parkinggarage.layout;

import static com.parkinggarage.common.ApiException.conflict;
import static com.parkinggarage.common.ApiException.notFound;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.audit.AuditNotice;
import com.parkinggarage.common.PageResponse;
import com.parkinggarage.layout.LayoutDtos.BayResponse;
import com.parkinggarage.layout.LayoutDtos.FloorResponse;
import com.parkinggarage.layout.LayoutDtos.SpotChangeRequest;
import com.parkinggarage.layout.LayoutDtos.SpotResponse;
import com.parkinggarage.parking.ParkingRecordRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Floors, bays and spots, and the rules for changing them. */
@Service
@Transactional
public class LayoutService {

    private static final Sort BY_ID = Sort.by("id");

    private final FloorRepository floors;
    private final BayRepository bays;
    private final SpotRepository spots;
    private final ParkingRecordRepository records;
    private final ApplicationEventPublisher events;

    public LayoutService(FloorRepository floors, BayRepository bays, SpotRepository spots,
            ParkingRecordRepository records, ApplicationEventPublisher events) {
        this.floors = floors;
        this.bays = bays;
        this.spots = spots;
        this.records = records;
        this.events = events;
    }

    // Floors

    @Transactional(readOnly = true)
    public PageResponse<FloorResponse> listFloors(int page, int size) {
        return PageResponse.of(floors.findAll(PageResponse.request(page, size, BY_ID)), FloorResponse::of);
    }

    public FloorResponse addFloor(String name) {
        requireFreeFloorName(name);
        Floor floor = floors.save(new Floor(name));
        record(AuditAction.LAYOUT_ADDED, name);
        return FloorResponse.of(floor);
    }

    public FloorResponse renameFloor(Long id, String name) {
        Floor floor = floor(id);
        if (!floor.getName().equals(name)) {
            requireFreeFloorName(name);
            record(AuditAction.LAYOUT_CHANGED, floor.getName() + " is now " + name);
            floor.rename(name);
        }
        return FloorResponse.of(floor);
    }

    public void deleteFloor(Long id) {
        Floor floor = floor(id);
        if (bays.existsByFloorId(id)) {
            throw conflict("floor_not_empty", floor.getName() + " still has bays. Delete them first.");
        }
        floors.delete(floor);
        record(AuditAction.LAYOUT_DELETED, floor.getName());
    }

    // Bays

    @Transactional(readOnly = true)
    public PageResponse<BayResponse> listBays(Long floorId, int page, int size) {
        floor(floorId);
        return PageResponse.of(bays.findByFloorId(floorId, PageResponse.request(page, size, BY_ID)), BayResponse::of);
    }

    public BayResponse addBay(Long floorId, String name) {
        Floor floor = floor(floorId);
        requireFreeBayName(floor, name);
        Bay bay = bays.save(new Bay(floor, name));
        record(AuditAction.LAYOUT_ADDED, bay.label());
        return BayResponse.of(bay);
    }

    public BayResponse renameBay(Long id, String name) {
        Bay bay = bay(id);
        if (!bay.getName().equals(name)) {
            requireFreeBayName(bay.getFloor(), name);
            record(AuditAction.LAYOUT_CHANGED, bay.label() + " is now " + name);
            bay.rename(name);
        }
        return BayResponse.of(bay);
    }

    public void deleteBay(Long id) {
        Bay bay = bay(id);
        if (spots.existsByBayId(id)) {
            throw conflict("bay_not_empty", bay.getName() + " still has spots. Delete them first.");
        }
        bays.delete(bay);
        record(AuditAction.LAYOUT_DELETED, bay.label());
    }

    // Spots

    @Transactional(readOnly = true)
    public PageResponse<SpotResponse> listSpots(SpotStatus status, Long floorId, Long bayId, int page, int size) {
        return PageResponse.of(spots.search(status, floorId, bayId, PageResponse.request(page, size, BY_ID)),
                SpotResponse::of);
    }

    @Transactional(readOnly = true)
    public SpotResponse getSpot(Long id) {
        return SpotResponse.of(spot(id));
    }

    public SpotResponse addSpot(Long bayId, String number) {
        Bay bay = bay(bayId);
        requireFreeSpotNumber(bay, number);
        Spot spot = spots.save(new Spot(bay, number));
        record(AuditAction.LAYOUT_ADDED, spot.label());
        return SpotResponse.of(spot);
    }

    public SpotResponse changeSpot(Long id, SpotChangeRequest change) {
        Spot spot = spot(id);
        if (change.number() != null && !change.number().equals(spot.getNumber())) {
            requireFreeSpotNumber(spot.getBay(), change.number());
            record(AuditAction.LAYOUT_CHANGED, spot.label() + " is now " + change.number());
            spot.renumber(change.number());
        }
        if (change.status() != null && change.status() != spot.getStatus()) {
            if (change.status() == SpotStatus.AVAILABLE && records.existsByActiveSpotId(id)) {
                throw conflict("car_parked_here", "A car is parked in " + spot.label() + ". Check it out instead.");
            }
            spot.setStatus(change.status());
            record(AuditAction.SPOT_STATUS_CHANGED, spot.label() + " is now " + change.status().json());
        }
        return SpotResponse.of(spot);
    }

    public void deleteSpot(Long id) {
        Spot spot = spot(id);
        if (spot.getStatus() == SpotStatus.OCCUPIED) {
            throw conflict("spot_occupied", spot.label() + " is occupied, so it cannot be deleted.");
        }
        if (records.existsBySpotId(id)) {
            throw conflict("spot_has_history", spot.label() + " has parking history, so it cannot be deleted.");
        }
        spots.delete(spot);
        record(AuditAction.LAYOUT_DELETED, spot.label());
    }

    private void record(AuditAction action, String subject) {
        events.publishEvent(new AuditNotice(action, subject));
    }

    // Shared checks. The database repeats the uniqueness rules in case two people act at once.

    private Floor floor(Long id) {
        return floors.findById(id).orElseThrow(() -> notFound("floor_not_found", "This floor does not exist."));
    }

    private Bay bay(Long id) {
        return bays.findById(id).orElseThrow(() -> notFound("bay_not_found", "This bay does not exist."));
    }

    private Spot spot(Long id) {
        return spots.findWithBayById(id)
                .orElseThrow(() -> notFound("spot_not_found", "This spot does not exist."));
    }

    private void requireFreeFloorName(String name) {
        if (floors.existsByName(name)) {
            throw conflict("floor_name_taken", "There is already a floor called " + name + ".");
        }
    }

    private void requireFreeBayName(Floor floor, String name) {
        if (bays.existsByFloorIdAndName(floor.getId(), name)) {
            throw conflict("bay_name_taken", floor.getName() + " already has a bay called " + name + ".");
        }
    }

    private void requireFreeSpotNumber(Bay bay, String number) {
        if (spots.existsByBayIdAndNumber(bay.getId(), number)) {
            throw conflict("spot_number_taken", bay.getName() + " already has a spot " + number + ".");
        }
    }
}
