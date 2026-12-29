package com.parkinggarage.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class ApiExceptionHandlerTests {

    @Test
    void aFailureIsLoggedWithItsPlaceButWithoutItsMessage(CapturedOutput output) {
        var handler = new ApiExceptionHandler(event -> {});
        handler.unexpected(new IllegalStateException("about ZZ92PCT", new NumberFormatException("in ZZ92PCT")));
        assertThat(output.getAll()).contains("IllegalStateException", "NumberFormatException",
                "ApiExceptionHandlerTests.java:").doesNotContain("ZZ92PCT");
    }
}
