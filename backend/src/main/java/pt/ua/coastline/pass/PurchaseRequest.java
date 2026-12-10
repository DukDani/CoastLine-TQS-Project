package pt.ua.coastline.pass;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** What to buy and the payment provider's token for the card to pay with (never a card number). */
public record PurchaseRequest(
        @Schema(description = "What to buy", example = "DAY") @NotNull PassProduct product,
        @Schema(description = "Payment provider's card token; in test mode pm_card_visa is approved and "
                + "pm_card_chargeDeclined is declined", example = "pm_card_visa")
        @NotBlank @Size(max = 255) String paymentMethod) {
}
