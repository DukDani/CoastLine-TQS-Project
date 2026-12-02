package pt.ua.coastline.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class SignUpServiceTest {

    private static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");
    /** "Today" for every test: 2 December 2026. */
    private static final Clock CLOCK = Clock.fixed(ZonedDateTime.of(2026, 12, 2, 10, 0, 0, 0, LISBON).toInstant(), LISBON);
    private static final String PASSWORD = "Coastline-2026";

    @Mock
    private AppUserRepository users;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4); // low cost: fast tests

    private SignUpService service;

    @BeforeEach
    void setUp() {
        service = new SignUpService(users, passwordEncoder, CLOCK);
    }

    private static SignUpRequest request(String email, LocalDate birthDate) {
        return new SignUpRequest(email, PASSWORD, birthDate);
    }

    @Test
    void createsATouristWithAHashedPassword() {
        when(users.existsByEmail("ana@example.com")).thenReturn(false);
        when(users.saveAndFlush(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AccountDto account = service.signUp(request("Ana@Example.com", LocalDate.of(1996, 3, 10)));

        assertThat(account).isEqualTo(new AccountDto("ana@example.com", Role.TOURIST));
        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(users).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void refusesAnEmailThatIsAlreadyRegisteredIgnoringCase() {
        when(users.existsByEmail("rui@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.signUp(request(" RUI@example.com", LocalDate.of(1990, 1, 1))))
                .isInstanceOf(EmailAlreadyRegisteredException.class)
                .hasMessageContaining("rui@example.com");
        verify(users, never()).saveAndFlush(any(AppUser.class));
    }

    @Test
    void aConcurrentSignUpWithTheSameEmailIsStillADuplicate() {
        when(users.existsByEmail("eva@example.com")).thenReturn(false);
        when(users.saveAndFlush(any(AppUser.class))).thenThrow(new DataIntegrityViolationException("app_user_email_key"));

        assertThatThrownBy(() -> service.signUp(request("eva@example.com", LocalDate.of(1990, 1, 1))))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
    }

    /** BR1 boundary, with "today" = 2026-12-02. */
    @ParameterizedTest(name = "born {0}: accepted = {1}")
    @CsvSource({
        "2010-12-02, true",   // turns 16 today
        "2010-12-01, true",   // turned 16 yesterday
        "2010-12-03, false",  // turns 16 tomorrow
        "2011-06-15, false",  // 15
        "1950-01-01, true"
    })
    void onlyTouristsAged16OrOverCanSignUp(LocalDate birthDate, boolean accepted) {
        if (accepted) {
            when(users.existsByEmail("teste@example.com")).thenReturn(false);
            when(users.saveAndFlush(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

            assertThat(service.signUp(request("teste@example.com", birthDate)).role()).isEqualTo(Role.TOURIST);
        } else {
            assertThatThrownBy(() -> service.signUp(request("teste@example.com", birthDate)))
                    .isInstanceOf(UnderageException.class);
            verify(users, never()).saveAndFlush(any(AppUser.class));
        }
    }

    @Test
    void ageCountsWholeYearsIncludingLeapDayBirthdays() {
        LocalDate leapDay = LocalDate.of(2008, 2, 29);

        assertThat(SignUpService.ageOn(leapDay, LocalDate.of(2024, 2, 28))).isEqualTo(15);
        assertThat(SignUpService.ageOn(leapDay, LocalDate.of(2024, 2, 29))).isEqualTo(16);
        assertThat(SignUpService.ageOn(leapDay, LocalDate.of(2025, 3, 1))).isEqualTo(17);
    }
}
