package pt.ua.coastline.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapTest {

    private static final String PASSWORD = "Admin-Coastline-2026";

    @Mock
    private AppUserRepository users;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void createsTheAdminWhenItDoesNotExist() {
        when(users.existsByEmail("admin@example.com")).thenReturn(false);
        when(passwordEncoder.encode(PASSWORD)).thenReturn("hashed");

        bootstrap(" Admin@Example.com ", PASSWORD).run(null);

        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@example.com");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getValue().getBirthDate()).isNull();
    }

    @Test
    void leavesAnExistingAccountUnchanged() {
        when(users.existsByEmail("admin@example.com")).thenReturn(true);

        bootstrap("admin@example.com", PASSWORD).run(null);

        verify(users, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void doesNothingWithoutBothVariables() {
        bootstrap("", PASSWORD).run(null);
        bootstrap("admin@example.com", "").run(null);

        verifyNoInteractions(users, passwordEncoder);
    }

    @Test
    void refusesAShortPassword() {
        when(users.existsByEmail("admin@example.com")).thenReturn(false);

        assertThatThrownBy(() -> bootstrap("admin@example.com", "curta-123").run(null))
                .isInstanceOf(IllegalStateException.class);
        verify(users, never()).save(any());
    }

    private AdminBootstrap bootstrap(String email, String password) {
        return new AdminBootstrap(users, passwordEncoder, email, password);
    }
}
