package com.parkinggarage.parking;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.audit.AuditNotice;
import com.parkinggarage.common.PageResponse;
import com.parkinggarage.parking.ParkingDtos.CheckInRequest;
import com.parkinggarage.parking.ParkingDtos.CheckOutRequest;
import com.parkinggarage.parking.ParkingDtos.ParkingRecordResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Car tracking")
public class ParkingController {

    private final ParkingService parking;
    private final ApplicationEventPublisher events;

    public ParkingController(ParkingService parking, ApplicationEventPublisher events) {
        this.parking = parking;
        this.events = events;
    }

    @PostMapping("/check-ins")
    @ResponseStatus(HttpStatus.CREATED)
    ParkingRecordResponse checkIn(@Valid @RequestBody CheckInRequest body) {
        return parking.checkIn(body.licensePlate(), body.spotId());
    }

    @PostMapping("/check-outs")
    ParkingRecordResponse checkOut(@Valid @RequestBody CheckOutRequest body) {
        return parking.checkOut(body.licensePlate());
    }

    @GetMapping("/parking-records")
    PageResponse<ParkingRecordResponse> list(@RequestParam(required = false) String plate,
            @RequestParam(required = false) Boolean active, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        if (plate != null && !plate.isBlank()) {
            events.publishEvent(new AuditNotice(AuditAction.PLATE_SEARCHED));
        }
        return parking.list(plate, active, page, size);
    }
}
