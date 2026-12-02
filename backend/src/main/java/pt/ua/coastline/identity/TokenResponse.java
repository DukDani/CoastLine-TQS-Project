package pt.ua.coastline.identity;

/** Login result. The client sends {@code Authorization: Bearer <accessToken>} on later requests. */
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
