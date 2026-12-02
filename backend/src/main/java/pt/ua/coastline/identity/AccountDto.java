package pt.ua.coastline.identity;

/** What the API returns about an account: never the password hash or the birth date. */
public record AccountDto(String email, Role role) {

    public static AccountDto from(AppUser user) {
        return new AccountDto(user.getEmail(), user.getRole());
    }
}
