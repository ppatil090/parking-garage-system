package com.parkinggarage.parking;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.audit.AuditNotice;
import com.parkinggarage.common.Docs;
import com.parkinggarage.common.PageResponse;
import com.parkinggarage.parking.ParkingDtos.CheckInRequest;
import com.parkinggarage.parking.ParkingDtos.CheckOutRequest;
import com.parkinggarage.parking.ParkingDtos.ParkingRecordResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
@Tag(name = "2. Car tracking", description = "Check cars in and out, and look up where a car is or was.")
public class ParkingController {

    private final ParkingService parking;
    private final ApplicationEventPublisher events;

    public ParkingController(ParkingService parking, ApplicationEventPublisher events) {
        this.parking = parking;
        this.events = events;
    }

    @PostMapping("/check-ins")
    @Operation(summary = "Check a car in", description = """
            Parks a car in an available spot. The server records the time and marks the spot occupied in the same step.\nIf two callers want one spot at the same moment, exactly one succeeds.""")
    @ApiResponse(responseCode = "201", description = "The new parking record")
    @ApiResponse(responseCode = "404", description = "No spot has this ID (`spot_not_found`)")
    @ApiResponse(responseCode = "409", description = "The spot is taken (`spot_occupied`), the car is already parked (`car_already_parked`), or someone else was a moment faster (`changed_by_someone_else`)")
    @ResponseStatus(HttpStatus.CREATED)
    ParkingRecordResponse checkIn(@Valid @RequestBody CheckInRequest body) {
        return parking.checkIn(body.licensePlate(), body.spotId());
    }

    @PostMapping("/check-outs")
    @Operation(summary = "Check a car out", description = """
            Only the plate is needed, because a car can be in one spot at a time. The server records the time and frees the spot.""")
    @ApiResponse(responseCode = "200", description = "The parking record, now with its check-out time")
    @ApiResponse(responseCode = "404", description = "No car with this plate is parked here (`car_not_parked`)")
    ParkingRecordResponse checkOut(@Valid @RequestBody CheckOutRequest body) {
        return parking.checkOut(body.licensePlate());
    }

    @GetMapping("/parking-records")
    @Operation(summary = "List parked cars and history", description = """
            Newest first. Every check-in has one record, which stays after check-out.\nWhile login is on, a search by plate is written to the audit log, without the plate.""")
    @ApiResponse(responseCode = "200", description = "One page of records")
    PageResponse<ParkingRecordResponse> list(@Parameter(description = "Only this car. Capitals, spaces and hyphens do not matter. For example DEMO102")
            @RequestParam(required = false) String plate,
            @Parameter(description = "true for cars parked now, false for cars that have left. Leave out for both")
            @RequestParam(required = false) Boolean active, @Parameter(description = Docs.PAGE) @RequestParam(defaultValue = "0") int page,
            @Parameter(description = Docs.SIZE) @RequestParam(defaultValue = "50") int size) {
        if (plate != null && !plate.isBlank()) {
            events.publishEvent(new AuditNotice(AuditAction.PLATE_SEARCHED));
        }
        return parking.list(plate, active, page, size);
    }
}
