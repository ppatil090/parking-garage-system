package com.parkinggarage.layout;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The JSON that goes in and out of the layout endpoints. */
public final class LayoutDtos {

    private static final String SPOT_NUMBER = "[A-Za-z0-9-]{1,10}";
    private static final String SPOT_NUMBER_HELP = "Use 1 to 10 letters, digits or hyphens for the spot number.";

    /**
     * The invisible joiners U+200C and U+200D change how letters connect in Hindi, Persian and others, so they are
     * allowed between two such letters. Between Latin letters they show nothing.
     */
    private static final String JOINED_LETTER = "[\\p{L}\\p{M}&&\\P{IsLatin}]";
    private static final String STRAY_JOINER = "(?<!" + JOINED_LETTER + ")[\\u200C\\u200D]|[\\u200C\\u200D](?!"
            + JOINED_LETTER + ")";

    /**
     * Letters of any language, digits, signs and the ordinary space. Not allowed: control, invisible and broken
     * characters (C), other spaces and line breaks (Z), and the few letters and marks that show nothing. With
     * them, two names could look the same, or a name could look empty.
     */
    private static final String VISIBLE = "(?!.*(?:" + STRAY_JOINER + "))"
            + "[ \\u200C\\u200D[^\\p{C}\\p{Z}\\u034F\\u115F\\u1160\\u17B4\\u17B5\\u180B-\\u180F"
            + "\\u2800\\u3164\\uFE00-\\uFE0F\\uFFA0\\x{E0100}-\\x{E01EF}]]*";

    private LayoutDtos() {}

    public record NameRequest(
            @Schema(description = "The name to show. 1 to 50 characters. Spaces at the ends are removed, and invisible characters are refused", example = "Level 4")
            @NotBlank(message = "Enter a name.")
            @Pattern(regexp = VISIBLE, message = "The name holds a character that cannot be seen. Type it again.")
            @Size(max = 50, message = "Use at most 50 characters for the name.") String name) {

        public NameRequest {
            name = name == null ? null : name.strip();
        }
    }

    public record NewSpotRequest(
            @Schema(description = "The number painted on the ground. 1 to 10 letters, digits or hyphens", example = "12")
            @NotNull(message = SPOT_NUMBER_HELP)
            @Pattern(regexp = SPOT_NUMBER, message = SPOT_NUMBER_HELP) String number) {}

    /** Both fields are optional: only what is sent is changed. */
    @Schema(example = "{\"status\": \"occupied\"}")
    public record SpotChangeRequest(
            @Schema(description = "The new number, or leave it out to keep the old one. 1 to 10 letters, digits or hyphens")
            @Pattern(regexp = SPOT_NUMBER, message = SPOT_NUMBER_HELP) String number,
            @Schema(description = "The new status, or leave it out to keep the old one", example = "occupied") SpotStatus status) {}

    public record FloorResponse(
            @Schema(description = "Unique ID of the floor", example = "1") Long id,
            @Schema(description = "Name of the floor", example = "Level 1") String name) {

        static FloorResponse of(Floor f) {
            return new FloorResponse(f.getId(), f.getName());
        }
    }

    public record BayResponse(
            @Schema(description = "Unique ID of the bay", example = "1") Long id,
            @Schema(description = "ID of the floor it is on", example = "1") Long floorId,
            @Schema(description = "Name of the bay", example = "Bay A") String name) {

        static BayResponse of(Bay b) {
            return new BayResponse(b.getId(), b.getFloor().getId(), b.getName());
        }
    }

    public record SpotResponse(
            @Schema(description = "Unique ID of the spot. Use it to check a car in", example = "3") Long id,
            @Schema(description = "ID of its floor", example = "1") Long floorId,
            @Schema(description = "Name of its floor", example = "Level 1") String floor,
            @Schema(description = "ID of its bay", example = "1") Long bayId,
            @Schema(description = "Name of its bay", example = "Bay A") String bay,
            @Schema(description = "Number painted on the ground. Unique in its bay only", example = "3") String number,
            @Schema(description = "available: can take a car. occupied: holds a car, or was marked by hand", example = "available")
            SpotStatus status) {

        static SpotResponse of(Spot s) {
            Bay bay = s.getBay();
            Floor floor = bay.getFloor();
            return new SpotResponse(s.getId(), floor.getId(), floor.getName(), bay.getId(), bay.getName(),
                    s.getNumber(), s.getStatus());
        }
    }
}
