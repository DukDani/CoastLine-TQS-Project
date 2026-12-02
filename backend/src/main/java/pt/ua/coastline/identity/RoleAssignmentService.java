package pt.ua.coastline.identity;

import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * US1.2: an admin assigns roles. ADMIN itself is never handed out through the API (the first admin comes from
 * configuration, see {@link AdminBootstrap}), and an admin's own role cannot be changed, so the platform always
 * keeps its admin. A new role applies from the user's next login, because the role travels inside the token.
 */
@Service
@RequiredArgsConstructor
public class RoleAssignmentService {

    static final Set<Role> ASSIGNABLE = Set.of(Role.TOURIST, Role.OPERATOR, Role.TECHNICIAN, Role.MUNICIPALITY_MANAGER);

    private final AppUserRepository users;

    @Transactional(readOnly = true)
    public List<AccountDto> listAccounts() {
        return users.findAll(Sort.by("email")).stream().map(AccountDto::from).toList();
    }

    @Transactional
    public AccountDto assignRole(String email, Role role) {
        if (!ASSIGNABLE.contains(role)) {
            throw new RoleNotAssignableException(role);
        }
        AppUser user = users.findByEmail(AppUser.normalizeEmail(email))
                .orElseThrow(() -> new AccountNotFoundException(email));
        if (user.getRole() == Role.ADMIN) {
            throw new AdminRoleLockedException();
        }
        user.assignRole(role);
        return AccountDto.from(user);
    }
}
