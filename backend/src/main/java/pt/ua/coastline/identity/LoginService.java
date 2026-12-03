package pt.ua.coastline.identity;

import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US1.1: log in with email and password, get an access token. */
@Service
public class LoginService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    /** Compared against when the email is unknown, so both failures take about as long (no user enumeration). */
    private final String dummyHash;

    public LoginService(AppUserRepository users, PasswordEncoder passwordEncoder, TokenService tokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        Optional<AppUser> user = users.findByEmail(AppUser.normalizeEmail(request.email()));
        String hash = user.map(AppUser::getPasswordHash).orElse(dummyHash);
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);
        if (user.isEmpty() || !passwordMatches) {
            throw new InvalidCredentialsException();
        }
        return tokens.issue(user.get());
    }

    @Transactional(readOnly = true)
    public AccountDto account(String email) {
        return users.findByEmail(email).map(AccountDto::from).orElseThrow(InvalidCredentialsException::new);
    }
}
