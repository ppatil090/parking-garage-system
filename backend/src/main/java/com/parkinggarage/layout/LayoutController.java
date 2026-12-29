package com.parkinggarage.layout;

import com.parkinggarage.common.Docs;
import com.parkinggarage.common.PageResponse;
import com.parkinggarage.layout.LayoutDtos.BayResponse;
import com.parkinggarage.layout.LayoutDtos.FloorResponse;
import com.parkinggarage.layout.LayoutDtos.NameRequest;
import com.parkinggarage.layout.LayoutDtos.NewSpotRequest;
import com.parkinggarage.layout.LayoutDtos.SpotChangeRequest;
import com.parkinggarage.layout.LayoutDtos.SpotResponse;
import com.parkinggarage.security.CurrentUser;
import com.parkinggarage.security.LoginSwitch;
import com.parkinggarage.security.Role;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "1. Layout and spots", description = "Floors hold bays, and bays hold spots. List what is free, change a status, and set up the garage.")
public class LayoutController {

    private final LayoutService layout;
    private final LoginSwitch login;

    public LayoutController(LayoutService layout, LoginSwitch login) {
        this.layout = layout;
        this.login = login;
    }

    @GetMapping("/floors")
    @Operation(summary = "List floors", description = """
            Every floor in the garage, in pages. Use a floor's `id` to list its bays or to filter spots.""")
    @ApiResponse(responseCode = "200", description = "One page of floors")
    PageResponse<FloorResponse> listFloors(@Parameter(description = Docs.PAGE) @RequestParam(defaultValue = "0") int page,
            @Parameter(description = Docs.SIZE) @RequestParam(defaultValue = "100") int size) {
        return layout.listFloors(page, size);
    }

    @PostMapping("/floors")
    @Operation(summary = "Add a floor", description = """
            The first step when setting up a garage. Needs a manager.""")
    @ApiResponse(responseCode = "201", description = "The new floor, with its ID")
    @ApiResponse(responseCode = "409", description = "Another floor has this name")
    @ResponseStatus(HttpStatus.CREATED)
    FloorResponse addFloor(@Valid @RequestBody NameRequest body) {
        return layout.addFloor(body.name());
    }

    @PatchMapping("/floors/{id}")
    @Operation(summary = "Rename a floor", description = """
            Its bays, spots and parking history stay with it. Needs a manager.""")
    @ApiResponse(responseCode = "200", description = "The floor with its new name")
    @ApiResponse(responseCode = "404", description = "No floor has this ID (`floor_not_found`)")
    @ApiResponse(responseCode = "409", description = "Another floor has this name")
    FloorResponse renameFloor(@Parameter(description = "The floor's ID, from GET /floors") @PathVariable Long id, @Valid @RequestBody NameRequest body) {
        return layout.renameFloor(id, body.name());
    }

    @DeleteMapping("/floors/{id}")
    @Operation(summary = "Delete an empty floor", description = """
            Delete its bays first. This cannot be undone. Needs a manager.""")
    @ApiResponse(responseCode = "204", description = "The floor is deleted. The answer is empty")
    @ApiResponse(responseCode = "404", description = "No floor has this ID (`floor_not_found`)")
    @ApiResponse(responseCode = "409", description = "The floor still has bays")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteFloor(@Parameter(description = "The floor's ID, from GET /floors") @PathVariable Long id) {
        layout.deleteFloor(id);
    }

    @GetMapping("/floors/{id}/bays")
    @Operation(summary = "List the bays on a floor", description = """
            The bays of one floor, in pages.""")
    @ApiResponse(responseCode = "200", description = "One page of bays")
    @ApiResponse(responseCode = "404", description = "No floor has this ID (`floor_not_found`)")
    PageResponse<BayResponse> listBays(@Parameter(description = "The floor's ID, from GET /floors") @PathVariable Long id, @Parameter(description = Docs.PAGE) @RequestParam(defaultValue = "0") int page,
            @Parameter(description = Docs.SIZE) @RequestParam(defaultValue = "100") int size) {
        return layout.listBays(id, page, size);
    }

    @PostMapping("/floors/{id}/bays")
    @Operation(summary = "Add a bay to a floor", description = """
            Two floors can each have a Bay A, but one floor cannot have two. Needs a manager.""")
    @ApiResponse(responseCode = "201", description = "The new bay, with its ID")
    @ApiResponse(responseCode = "404", description = "No floor has this ID (`floor_not_found`)")
    @ApiResponse(responseCode = "409", description = "This floor already has a bay with this name")
    @ResponseStatus(HttpStatus.CREATED)
    BayResponse addBay(@Parameter(description = "The floor's ID, from GET /floors") @PathVariable Long id, @Valid @RequestBody NameRequest body) {
        return layout.addBay(id, body.name());
    }

    @PatchMapping("/bays/{id}")
    @Operation(summary = "Rename a bay", description = """
            Its spots and parking history stay with it. Needs a manager.""")
    @ApiResponse(responseCode = "200", description = "The bay with its new name")
    @ApiResponse(responseCode = "404", description = "No bay has this ID (`bay_not_found`)")
    @ApiResponse(responseCode = "409", description = "This floor already has a bay with this name")
    BayResponse renameBay(@Parameter(description = "The bay's ID, from GET /floors/{id}/bays") @PathVariable Long id, @Valid @RequestBody NameRequest body) {
        return layout.renameBay(id, body.name());
    }

    @DeleteMapping("/bays/{id}")
    @Operation(summary = "Delete an empty bay", description = """
            Delete its spots first. This cannot be undone. Needs a manager.""")
    @ApiResponse(responseCode = "204", description = "The bay is deleted. The answer is empty")
    @ApiResponse(responseCode = "404", description = "No bay has this ID (`bay_not_found`)")
    @ApiResponse(responseCode = "409", description = "The bay still has spots")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteBay(@Parameter(description = "The bay's ID, from GET /floors/{id}/bays") @PathVariable Long id) {
        layout.deleteBay(id);
    }

    @GetMapping("/spots")
    @Operation(summary = "List spots, or only the free ones", description = """
            Without filters, every spot with its status. Send `status=available` for free spots only.\nFilters can be combined.""")
    @ApiResponse(responseCode = "200", description = "One page of spots. `total` counts all matches, not only this page")
    PageResponse<SpotResponse> listSpots(@Parameter(description = "Only spots with this status. Leave out for all") @RequestParam(required = false) SpotStatus status,
            @Parameter(description = "Only spots on the floor with this ID") @RequestParam(required = false) Long floorId, @Parameter(description = "Only spots in the bay with this ID") @RequestParam(required = false) Long bayId,
            @Parameter(description = Docs.PAGE) @RequestParam(defaultValue = "0") int page, @Parameter(description = Docs.SIZE) @RequestParam(defaultValue = "100") int size) {
        return layout.listSpots(status, floorId, bayId, page, size);
    }

    @GetMapping("/spots/{id}")
    @Operation(summary = "Get one spot", description = """
            Its floor, bay, number and status.""")
    @ApiResponse(responseCode = "200", description = "The spot")
    @ApiResponse(responseCode = "404", description = "No spot has this ID (`spot_not_found`)")
    SpotResponse getSpot(@Parameter(description = "The spot's ID, from GET /spots. Not the number painted on the ground") @PathVariable Long id) {
        return layout.getSpot(id);
    }

    @PostMapping("/bays/{id}/spots")
    @Operation(summary = "Add a spot to a bay", description = """
            A new spot is available at once. Needs a manager.""")
    @ApiResponse(responseCode = "201", description = "The new spot, with its unique ID")
    @ApiResponse(responseCode = "404", description = "No bay has this ID (`bay_not_found`)")
    @ApiResponse(responseCode = "409", description = "This bay already has a spot with this number")
    @ResponseStatus(HttpStatus.CREATED)
    SpotResponse addSpot(@Parameter(description = "The bay's ID, from GET /floors/{id}/bays") @PathVariable Long id, @Valid @RequestBody NewSpotRequest body) {
        return layout.addSpot(id, body.number());
    }

    @PatchMapping("/spots/{id}")
    @Operation(summary = "Change a spot's status or number", description = """
            Send only what should change.\n\n- `status`: for a spot that is blocked, or used without a check-in. A spot with a checked-in car cannot be\n  marked available: check the car out instead.\n- `number`: renames the spot. It keeps its status and history. Needs a manager.""")
    @ApiResponse(responseCode = "200", description = "The spot as it now is")
    @ApiResponse(responseCode = "404", description = "No spot has this ID (`spot_not_found`)")
    @ApiResponse(responseCode = "409", description = "A car is parked there (`car_parked_here`), or the bay already has this number")
    SpotResponse changeSpot(@Parameter(description = "The spot's ID, from GET /spots. Not the number painted on the ground") @PathVariable Long id, @Valid @RequestBody SpotChangeRequest body) {
        // An attendant may change the status. The number is part of the layout, so it needs a manager.
        if (body.number() != null && login.isOn()
                && CurrentUser.get().filter(u -> u.role().compareTo(Role.MANAGER) >= 0).isEmpty()) {
            throw new AccessDeniedException("Changing a spot's number needs a manager");
        }
        return layout.changeSpot(id, body);
    }

    @DeleteMapping("/spots/{id}")
    @Operation(summary = "Delete a spot that was never used", description = """
            A spot that has held a car stays, so that its history does. Needs a manager.""")
    @ApiResponse(responseCode = "204", description = "The spot is deleted. The answer is empty")
    @ApiResponse(responseCode = "404", description = "No spot has this ID (`spot_not_found`)")
    @ApiResponse(responseCode = "409", description = "The spot is occupied (`spot_occupied`) or has held a car (`spot_has_history`)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSpot(@Parameter(description = "The spot's ID, from GET /spots. Not the number painted on the ground") @PathVariable Long id) {
        layout.deleteSpot(id);
    }
}
