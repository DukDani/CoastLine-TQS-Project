package pt.ua.coastline.identity;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** US1.1: tourist sign-up. BR1 (minimum age) and one account per email, ignoring case. */
@Service
@RequiredArgsConstructor
public class SignUpService {

    /** BR1. */
    public static final int MINIMUM_AGE = 16;

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Transactional
    public AccountDto signUp(SignUpRequest request) {
        if (ageOn(request.birthDate(), LocalDate.now(clock)) < MINIMUM_AGE) {
            throw new UnderageException();
        }
        String email = AppUser.normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException(email);
        }
        AppUser user = new AppUser(email, passwordEncoder.encode(request.password()), request.birthDate(), Role.TOURIST);
        try {
            return AccountDto.from(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            // Two sign-ups with the same email at the same moment: the unique constraint decides.
            throw new EmailAlreadyRegisteredException(email);
        }
    }

    /** Age in whole years: someone born on 2010-12-02 turns 16 on 2026-12-02, not before. */
    static int ageOn(LocalDate birthDate, LocalDate today) {
        return Period.between(birthDate, today).getYears();
    }
}
