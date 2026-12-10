package pt.ua.coastline.dashboard;

import java.time.Instant;

/** One line of the tourist's charges, in euro cents. */
public record ChargeDto(ChargeType type, String description, long amountCents, Instant at, ChargeStatus status) {
}
