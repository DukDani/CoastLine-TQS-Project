package pt.ua.coastline.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import pt.ua.coastline.TestcontainersConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class AppUserRepositoryIT {

    // Placeholder: the repository only stores the string, hashing is tested with the sign-up service.
    private static final String HASH = "not-a-real-hash";
    private static final LocalDate BIRTH_DATE = LocalDate.of(1995, 6, 15);

    @Autowired
    private AppUserRepository repository;

    @Test
    void persistsATouristWithANormalizedEmail() {
        repository.saveAndFlush(new AppUser("  Ana@Example.COM ", HASH, BIRTH_DATE, Role.TOURIST));

        assertThat(repository.findByEmail("ana@example.com"))
                .hasValueSatisfying(user -> {
                    assertThat(user.getEmail()).isEqualTo("ana@example.com");
                    assertThat(user.getPasswordHash()).isEqualTo(HASH);
                    assertThat(user.getBirthDate()).isEqualTo(BIRTH_DATE);
                    assertThat(user.getRole()).isEqualTo(Role.TOURIST);
                    assertThat(user.getCreatedAt()).isNotNull();
                });
        assertThat(repository.existsByEmail("ana@example.com")).isTrue();
        assertThat(repository.existsByEmail("outra@example.com")).isFalse();
    }

    @Test
    void persistsAnAdminWithoutBirthDateAndARoleChange() {
        repository.saveAndFlush(new AppUser("admin@example.com", HASH, null, Role.ADMIN));
        AppUser rita = repository.saveAndFlush(new AppUser("rita@example.com", HASH, BIRTH_DATE, Role.TOURIST));

        rita.assignRole(Role.OPERATOR);
        repository.saveAndFlush(rita);

        assertThat(repository.findByEmail("admin@example.com"))
                .hasValueSatisfying(admin -> assertThat(admin.getBirthDate()).isNull());
        assertThat(repository.findByEmail("rita@example.com"))
                .hasValueSatisfying(user -> assertThat(user.getRole()).isEqualTo(Role.OPERATOR));
    }

    @Test
    void databaseRefusesTheSameEmailInAnotherCase() {
        repository.saveAndFlush(new AppUser("rui@example.com", HASH, BIRTH_DATE, Role.TOURIST));

        assertThatThrownBy(() -> repository.saveAndFlush(new AppUser("RUI@example.com", HASH, BIRTH_DATE, Role.TOURIST)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
