package pt.ua.coastline.identity;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Pass emails through {@link AppUser#normalizeEmail(String)} before querying: they are stored in lower case. */
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    List<AppUser> findByRoleOrderByEmailAsc(Role role);

    boolean existsByEmail(String email);
}
