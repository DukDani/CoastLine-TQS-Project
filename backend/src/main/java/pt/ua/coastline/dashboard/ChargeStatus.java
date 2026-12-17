package pt.ua.coastline.dashboard;

/**
 * Whether a charge is money spent (CHARGED) or overtime the card refused (UNPAID, BR5), or whether a deposit is held,
 * released whole or had part of it kept for unpaid overtime (CAPTURED, BR7).
 */
public enum ChargeStatus {
    CHARGED,
    UNPAID,
    HELD,
    RELEASED,
    CAPTURED
}
