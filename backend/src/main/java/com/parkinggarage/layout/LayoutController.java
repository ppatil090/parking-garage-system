package com.parkinggarage.layout;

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
@Tag(name = "Layout and spots")
public class LayoutController {

    private final LayoutService layout;
    private final LoginSwitch login;

    public LayoutController(LayoutService layout, LoginSwitch login) {
        this.layout = layout;
        this.login = login;
    }

    @GetMapping("/floors")
    PageResponse<FloorResponse> listFloors(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return layout.listFloors(page, size);
    }

    @PostMapping("/floors")
    @ResponseStatus(HttpStatus.CREATED)
    FloorResponse addFloor(@Valid @RequestBody NameRequest body) {
        return layout.addFloor(body.name());
    }

    @PatchMapping("/floors/{id}")
    FloorResponse renameFloor(@PathVariable Long id, @Valid @RequestBody NameRequest body) {
        return layout.renameFloor(id, body.name());
    }

    @DeleteMapping("/floors/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteFloor(@PathVariable Long id) {
        layout.deleteFloor(id);
    }

    @GetMapping("/floors/{id}/bays")
    PageResponse<BayResponse> listBays(@PathVariable Long id, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return layout.listBays(id, page, size);
    }

    @PostMapping("/floors/{id}/bays")
    @ResponseStatus(HttpStatus.CREATED)
    BayResponse addBay(@PathVariable Long id, @Valid @RequestBody NameRequest body) {
        return layout.addBay(id, body.name());
    }

    @PatchMapping("/bays/{id}")
    BayResponse renameBay(@PathVariable Long id, @Valid @RequestBody NameRequest body) {
        return layout.renameBay(id, body.name());
    }

    @DeleteMapping("/bays/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteBay(@PathVariable Long id) {
        layout.deleteBay(id);
    }

    @GetMapping("/spots")
    PageResponse<SpotResponse> listSpots(@RequestParam(required = false) SpotStatus status,
            @RequestParam(required = false) Long floorId, @RequestParam(required = false) Long bayId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "100") int size) {
        return layout.listSpots(status, floorId, bayId, page, size);
    }

    @GetMapping("/spots/{id}")
    SpotResponse getSpot(@PathVariable Long id) {
        return layout.getSpot(id);
    }

    @PostMapping("/bays/{id}/spots")
    @ResponseStatus(HttpStatus.CREATED)
    SpotResponse addSpot(@PathVariable Long id, @Valid @RequestBody NewSpotRequest body) {
        return layout.addSpot(id, body.number());
    }

    @PatchMapping("/spots/{id}")
    SpotResponse changeSpot(@PathVariable Long id, @Valid @RequestBody SpotChangeRequest body) {
        // An attendant may change the status. The number is part of the layout, so it needs a manager.
        if (body.number() != null && login.isOn()
                && CurrentUser.get().filter(u -> u.role().compareTo(Role.MANAGER) >= 0).isEmpty()) {
            throw new AccessDeniedException("Changing a spot's number needs a manager");
        }
        return layout.changeSpot(id, body);
    }

    @DeleteMapping("/spots/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSpot(@PathVariable Long id) {
        layout.deleteSpot(id);
    }
}
