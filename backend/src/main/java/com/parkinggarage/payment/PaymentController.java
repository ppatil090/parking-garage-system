package com.parkinggarage.payment;

import com.parkinggarage.common.Docs;
import com.parkinggarage.common.PageResponse;
import com.parkinggarage.payment.PaymentDtos.PaymentResponse;
import com.parkinggarage.payment.PaymentDtos.PaymentSettingRequest;
import com.parkinggarage.payment.PaymentDtos.PaymentSettingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "5. Payments", description = "Prices, the payment switch and the payments taken. Paying itself is part of check-out. The gateway is a dummy: no money moves.")
public class PaymentController {

    private final PaymentSwitch required;
    private final Prices prices;
    private final Payments payments;

    PaymentController(PaymentSwitch required, Prices prices, Payments payments) {
        this.required = required;
        this.prices = prices;
        this.payments = payments;
    }

    @GetMapping("/payment-setting")
    @Operation(summary = "Read the prices, and whether payments are on", description = """
            Amounts are in paise: 100 paise are 1 rupee.""")
    @ApiResponse(responseCode = "200", description = "The setting and the prices")
    PaymentSettingResponse setting() {
        return new PaymentSettingResponse(required.isOn(), prices.freeMinutes(), prices.perHour(), prices.perDay());
    }

    @PutMapping("/payment-setting")
    @Operation(summary = "Switch payments on or off", description = """
            While payments are off, every check-out is free. While login is on, only an admin can switch them.""")
    @ApiResponse(responseCode = "200", description = "The new setting, with the prices")
    PaymentSettingResponse change(@Valid @RequestBody PaymentSettingRequest body) {
        required.set(body.required());
        return setting();
    }

    @GetMapping("/payments")
    @Operation(summary = "List payments", description = """
            Newest first, with the declined ones. A pending payment has no answer yet: checking the car out again settles it.""")
    @ApiResponse(responseCode = "200", description = "One page of payments")
    PageResponse<PaymentResponse> list(
            @Parameter(description = "Only payments in this state: pending, approved or declined")
            @RequestParam(required = false) PaymentStatus status,
            @Parameter(description = Docs.PAGE) @RequestParam(defaultValue = "0") int page,
            @Parameter(description = Docs.SIZE) @RequestParam(defaultValue = "50") int size) {
        return payments.list(status, page, size);
    }
}
