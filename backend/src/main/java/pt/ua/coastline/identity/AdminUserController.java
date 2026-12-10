package pt.ua.coastline.identity;

import static pt.ua.coastline.common.OpenApiConfig.TAG_ADMIN;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = TAG_ADMIN)
@ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
@ApiResponse(responseCode = "403", description = "The caller is not an ADMIN")
public class AdminUserController {

    private final RoleAssignmentService service;

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping
    @Operation(summary = "List accounts", description = "ADMIN only. Every account with its role (US1.2).")
    @ApiResponse(responseCode = "200", description = "All accounts")
    public List<AccountDto> list() {
        return service.listAccounts();
    }

    /** 404 for an unknown email, 400 for the ADMIN role or an invalid body, 409 if the account is an admin. */
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{email}/role")
    @Operation(summary = "Change an account's role",
            description = "ADMIN only (US1.2). The ADMIN role cannot be given, and an admin's role cannot be changed.")
    @ApiResponse(responseCode = "200", description = "The account with its new role")
    @ApiResponse(responseCode = "400", description = "The ADMIN role was requested, or the body is invalid")
    @ApiResponse(responseCode = "404", description = "No account has this email")
    @ApiResponse(responseCode = "409", description = "The account is an admin")
    public AccountDto assignRole(
            @Parameter(description = "Email of the account", example = "ana@example.com") @PathVariable("email") String email,
            @Valid @RequestBody RoleChangeRequest request) {
        return service.assignRole(email, request.role());
    }
}
