package pt.ua.coastline.identity;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** US1.2. Admin only (SecurityConfig): 401 without a token, 403 for any other role. */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final RoleAssignmentService service;

    @GetMapping
    public List<AccountDto> list() {
        return service.listAccounts();
    }

    /** 404 for an unknown email, 400 for the ADMIN role or an invalid body, 409 if the account is an admin. */
    @PutMapping("/{email}/role")
    public AccountDto assignRole(@PathVariable("email") String email, @Valid @RequestBody RoleChangeRequest request) {
        return service.assignRole(email, request.role());
    }
}
