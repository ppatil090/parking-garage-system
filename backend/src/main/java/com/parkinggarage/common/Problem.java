package com.parkinggarage.common;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** Describes the error answer on the API page. The answers themselves come from ApiExceptionHandler. */
@Schema(description = "The one shape of every error (RFC 9457)")
record Problem(
        @Schema(description = "HTTP status", example = "409") int status,
        @Schema(description = "Name of the status", example = "Conflict") String title,
        @Schema(description = "What went wrong, in words you can show to a person",
                example = "Level 1, Bay A, spot 3 is occupied. Choose another spot.") String detail,
        @Schema(description = "Fixed name of the problem, for programs", example = "spot_occupied") String code,
        @Schema(description = "Only for wrong input: each field at fault") List<Field> errors,
        @Schema(description = "Only for payments: the amount due, in paise (100 paise = 1 rupee)") Long amountPaise) {

    record Field(
            @Schema(description = "Name of the field", example = "licensePlate") String field,
            @Schema(description = "What to change",
                    example = "Enter a licence plate of 2 to 12 letters and digits.") String message) {}
}
