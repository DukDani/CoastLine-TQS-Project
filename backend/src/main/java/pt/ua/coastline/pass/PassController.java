package pt.ua.coastline.pass;

import static pt.ua.coastline.common.OpenApiConfig.TAG_PASSES;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/passes")
@RequiredArgsConstructor
@Tag(name = TAG_PASSES)
public class PassController {

    private final PassService service;

    /** Public, so anyone can compare before signing up: every product at today's season price (BR8). */
    @GetMapping("/offers")
    @Operation(summary = "Compare today's prices",
            description = "Public (US2.1). Today's season (BR8) and the price of every product, in euro cents.")
    @ApiResponse(responseCode = "200", description = "The season and one offer per product")
    public PassOffersDto offers() {
        return service.offers();
    }

    /** Tourist buys a product with a card. 201 when paid, 402 when the card is declined (nothing is bought). */
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Buy a pass",
            description = "TOURIST (US2.1). Charges today's price for the product and records the pass. "
                    + "A pass starts at its first unlock and lasts until 23:59 on its last day, Lisbon time (BR6).")
    @ApiResponse(responseCode = "201", description = "Paid; the pass has not started yet")
    @ApiResponse(responseCode = "400", description = "Unknown product, or the payment method is missing")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "402", description = "The card was declined; nothing was bought")
    @ApiResponse(responseCode = "403", description = "The caller is not a TOURIST")
    @ApiResponse(responseCode = "502", description = "The payment provider is not available; nothing was charged")
    public PassDto buy(@AuthenticationPrincipal Jwt token, @Valid @RequestBody PurchaseRequest request) {
        return service.buy(token.getSubject(), request);
    }

    /** The authenticated tourist's passes, newest first, with their status (BR6). */
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping
    @Operation(summary = "List my passes", description = "TOURIST. The caller's passes, newest first, with their status (BR6).")
    @ApiResponse(responseCode = "200", description = "The caller's passes")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    @ApiResponse(responseCode = "403", description = "The caller is not a TOURIST")
    public List<PassDto> list(@AuthenticationPrincipal Jwt token) {
        return service.list(token.getSubject());
    }
}
