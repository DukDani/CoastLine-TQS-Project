package pt.ua.coastline.pass;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** What to buy and the payment provider's token for the card to pay with (never a card number). */
public record PurchaseRequest(@NotNull PassProduct product, @NotBlank @Size(max = 255) String paymentMethod) {
}
