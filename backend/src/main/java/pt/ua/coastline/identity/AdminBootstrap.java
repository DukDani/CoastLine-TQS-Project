package pt.ua.coastline.identity;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * US1.2: creates the first admin at startup from ADMIN_EMAIL / ADMIN_PASSWORD, so no credential lives in the
 * repository or in a migration. It only creates the account when it does not exist yet: an existing account,
 * its password and its role are never changed here. Without both variables it does nothing.
 */
@Slf4j
@Component
class AdminBootstrap implements ApplicationRunner {

    static final int MIN_PASSWORD_LENGTH = 12;

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    AdminBootstrap(AppUserRepository users, PasswordEncoder passwordEncoder,
            @Value("${coastline.security.admin.email:}") String email,
            @Value("${coastline.security.admin.password:}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            log.info("ADMIN_EMAIL / ADMIN_PASSWORD not set: no admin account is created");
            return;
        }
        if (users.existsByEmail(AppUser.normalizeEmail(email))) {
            log.info("The admin account from ADMIN_EMAIL already exists: left unchanged");
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException("ADMIN_PASSWORD must be at least " + MIN_PASSWORD_LENGTH + " characters long");
        }
        users.save(new AppUser(email, passwordEncoder.encode(password), null, Role.ADMIN));
        log.info("Created the admin account from ADMIN_EMAIL");
    }
}
