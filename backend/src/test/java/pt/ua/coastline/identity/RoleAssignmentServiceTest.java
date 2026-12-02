package pt.ua.coastline.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class RoleAssignmentServiceTest {

    private static final LocalDate BIRTH_DATE = LocalDate.of(1995, 6, 15);

    @Mock
    private AppUserRepository users;

    @InjectMocks
    private RoleAssignmentService service;

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"OPERATOR", "TECHNICIAN", "MUNICIPALITY_MANAGER", "TOURIST"})
    void assignsAStaffRoleOrBackToTourist(Role role) {
        AppUser rita = account("rita@example.com", Role.TOURIST);
        when(users.findByEmail("rita@example.com")).thenReturn(Optional.of(rita));

        AccountDto result = service.assignRole("rita@example.com", role);

        assertThat(result).isEqualTo(new AccountDto("rita@example.com", role));
        assertThat(rita.getRole()).isEqualTo(role);
    }

    @Test
    void findsTheAccountIgnoringCaseAndSpaces() {
        AppUser rita = account("rita@example.com", Role.TOURIST);
        when(users.findByEmail("rita@example.com")).thenReturn(Optional.of(rita));

        service.assignRole("  RITA@Example.com ", Role.OPERATOR);

        assertThat(rita.getRole()).isEqualTo(Role.OPERATOR);
    }

    @Test
    void theAdminRoleIsNeverAssigned() {
        assertThatThrownBy(() -> service.assignRole("rita@example.com", Role.ADMIN))
                .isInstanceOf(RoleNotAssignableException.class);
        verifyNoInteractions(users);
    }

    @Test
    void anUnknownAccountIsNotFound() {
        when(users.findByEmail("ninguem@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignRole("ninguem@example.com", Role.OPERATOR))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void anAdminKeepsItsRole() {
        AppUser admin = account("admin@example.com", Role.ADMIN);
        when(users.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.assignRole("admin@example.com", Role.TOURIST))
                .isInstanceOf(AdminRoleLockedException.class);
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void listsAccountsByEmailWithoutHashesOrBirthDates() {
        when(users.findAll(Sort.by("email"))).thenReturn(List.of(
                account("ana@example.com", Role.TOURIST), account("rui@example.com", Role.OPERATOR)));

        assertThat(service.listAccounts()).containsExactly(
                new AccountDto("ana@example.com", Role.TOURIST), new AccountDto("rui@example.com", Role.OPERATOR));
    }

    private static AppUser account(String email, Role role) {
        return new AppUser(email, "not-a-real-hash", BIRTH_DATE, role);
    }
}
