package com.parkinggarage.layout;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The JSON that goes in and out of the layout endpoints. */
public final class LayoutDtos {

    private static final String SPOT_NUMBER = "[A-Za-z0-9-]{1,10}";
    private static final String SPOT_NUMBER_HELP = "Use 1 to 10 letters, digits or hyphens for the spot number.";

    private LayoutDtos() {}

    public record NameRequest(
            @NotBlank(message = "Enter a name.")
            @Size(max = 50, message = "Use at most 50 characters for the name.") String name) {

        public NameRequest {
            name = name == null ? null : name.strip();
        }
    }

    public record NewSpotRequest(
            @NotNull(message = SPOT_NUMBER_HELP)
            @Pattern(regexp = SPOT_NUMBER, message = SPOT_NUMBER_HELP) String number) {}

    /** Both fields are optional: only what is sent is changed. */
    public record SpotChangeRequest(
            @Pattern(regexp = SPOT_NUMBER, message = SPOT_NUMBER_HELP) String number, SpotStatus status) {}

    public record FloorResponse(Long id, String name) {
        static FloorResponse of(Floor f) {
            return new FloorResponse(f.getId(), f.getName());
        }
    }

    public record BayResponse(Long id, Long floorId, String name) {
        static BayResponse of(Bay b) {
            return new BayResponse(b.getId(), b.getFloor().getId(), b.getName());
        }
    }

    public record SpotResponse(Long id, Long floorId, String floor, Long bayId, String bay, String number,
            SpotStatus status) {
        static SpotResponse of(Spot s) {
            Bay bay = s.getBay();
            Floor floor = bay.getFloor();
            return new SpotResponse(s.getId(), floor.getId(), floor.getName(), bay.getId(), bay.getName(),
                    s.getNumber(), s.getStatus());
        }
    }
}
