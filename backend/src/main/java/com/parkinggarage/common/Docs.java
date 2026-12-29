package com.parkinggarage.common;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The text at the top of the API page, and the errors that every call shares. */
@Configuration
public class Docs {

    public static final String PAGE = "Which page to show. The first is 0";
    public static final String SIZE = "Rows on a page, 1 to 500. A number outside this is moved to the nearest limit";

    private static final String GUIDE = """
            Manages a parking garage: its floors, bays and spots, and the cars that come and go. The website uses
            exactly these calls. Data goes in and out as JSON. Use made-up licence plates only.

            ## How to use it

            Open a call below, fill in the fields and choose **Execute**. The answer appears underneath. Try this:

            1. **Find a free spot:** `GET /api/v1/spots` with `status` set to `available`. Note an `id`.
            2. **Check a car in:** `POST /api/v1/check-ins` with `{"licensePlate": "TEST 12-AB", "spotId": 3}`, using
               the `id` you noted.
            3. **See it:** `GET /api/v1/parking-records` with `active` set to `true`.
            4. **Check it out:** `POST /api/v1/check-outs` with `{"licensePlate": "TEST 12-AB"}`. The spot is free
               again.

            To build a garage, add a floor, then a bay with the floor's `id`, then spots with the bay's `id`.

            ## Reading the parameters

            - **In the address** (`{id}`): which record. IDs come from the lists and never change. A spot's `id` is
              not its `number`, which repeats from bay to bay.
            - **After the `?`** (query): filters and pages. All are optional.
            - **In the body** (JSON): what to add or change. Choose **Schema** beside the example to read what each
              field means.
            - **Lists** come in pages: `items`, `page`, `size` and `total`. Times are in UTC.

            ## Payments

            Payments are off at first, and check-out is free. While they are on, checking out a stay that costs
            money answers 402 with the amount due in `amountPaise` (100 paise are 1 rupee). Send the call again
            with `"payment": {"method": "test_approved", "amountPaise": 15000}`. No money moves: the gateway is a
            dummy that accepts three test cards. Never send a real card number.

            ## Login

            Login is off at first, and every call works except the audit log. While it is on, sign in with
            `POST /api/v1/session` first. The browser then keeps you signed in.

            | Role | May do |
            | --- | --- |
            | attendant | Read, check in and out, take payments, change a spot's status |
            | admin | Also add, rename and delete floors, bays and spots, read the audit log, switch payments, and switch login off |

            Other programs must keep both cookies, and send the value of `XSRF-TOKEN` back in the header
            `X-XSRF-TOKEN` with every change.

            ## Errors

            Every error has the same shape. Show `detail` to people. Let programs decide by `code`.

            | Status | Meaning | What to do |
            | --- | --- | --- |
            | 400 | Something in the request is not valid | Correct the field it names |
            | 401 | Nobody is signed in | Sign in |
            | 402 | An amount is due, or the card was declined | Take the payment, then check out again |
            | 403 | The role does not allow it, or the page token is missing | Ask an admin, or refresh |
            | 404 | No such record | Check the ID or the plate |
            | 409 | It conflicts with the present state, such as a taken spot | Read `detail`, then choose again |
            | 429 | Too many requests: more than 300 a minute | Wait for the seconds in `Retry-After` |
            | 503 | Busy, or a payment has no answer yet | Try again after `Retry-After`. Nobody is charged twice |
            """;

    @Bean
    OpenAPI description() {
        return new OpenAPI().info(new Info().title("Parking Garage API").version("v1").description(GUIDE));
    }

    @Bean
    OpenApiCustomizer sharedErrors() {
        return api -> {
            ModelConverters.getInstance(true).readAll(Problem.class)
                    .forEach((name, schema) -> api.getComponents().addSchemas(name, schema));
            // Only Java can read this rule. Tools that build a client from the description would fail on it.
            Schema<?> name = (Schema<?>) api.getComponents().getSchemas().get("NameRequest").getProperties().get("name");
            name.setPattern(null);
            api.getPaths().forEach((path, calls) -> calls.readOperations().forEach(call -> describe(path, call)));
        };
    }

    private static void describe(String path, Operation call) {
        ApiResponses answers = call.getResponses();
        boolean takesInput = call.getRequestBody() != null || call.getParameters() != null;
        if (takesInput) {
            answers.putIfAbsent("400", error("A value is missing or not valid. `errors` names each field at fault"));
        }
        if (!path.endsWith("/session")) {
            answers.putIfAbsent("401", error("Login is on and nobody is signed in (`sign_in_required`)"));
            answers.putIfAbsent("403", error("The role does not allow this (`not_allowed`), or the page token is"
                    + " missing (`page_out_of_date`)"));
        }
        answers.putIfAbsent("429", error("Too many requests. `Retry-After` says how many seconds to wait"));
        answers.putIfAbsent("503", error("Busy. Nothing was saved, so it is safe to try again"));
        answers.forEach((status, answer) -> {
            if (status.compareTo("400") >= 0) {
                answer.setContent(problem());
            }
        });
    }

    private static ApiResponse error(String description) {
        return new ApiResponse().description(description).content(problem());
    }

    private static Content problem() {
        return new Content().addMediaType("application/problem+json",
                new MediaType().schema(new Schema<>().$ref("#/components/schemas/Problem")));
    }
}
