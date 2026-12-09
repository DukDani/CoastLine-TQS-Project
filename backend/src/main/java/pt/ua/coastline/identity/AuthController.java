package pt.ua.coastline.identity;

import static pt.ua.coastline.common.OpenApiConfig.TAG_AUTH;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = TAG_AUTH)
public class AuthController {

    private final SignUpService signUpService;
    private final LoginService loginService;

    /** 201 on success, 409 if the email is registered, 400 if under 16 (BR1) or the body is invalid. */
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Sign up as a tourist",
            description = "Creates a TOURIST account. Tourists must be at least 16 on the day they sign up (BR1).")
    @ApiResponse(responseCode = "201", description = "Account created")
    @ApiResponse(responseCode = "400", description = "Under 16 (BR1), or an invalid email, password or birth date")
    @ApiResponse(responseCode = "409", description = "The email is already registered")
    public AccountDto signUp(@Valid @RequestBody SignUpRequest request) {
        return signUpService.signUp(request);
    }

    /** 200 with an access token, 401 for an unknown email or a wrong password. */
    @PostMapping("/login")
    @Operation(summary = "Log in",
            description = "Returns an access token. Protected endpoints expect it as `Authorization: Bearer <accessToken>`.")
    @ApiResponse(responseCode = "200", description = "Logged in")
    @ApiResponse(responseCode = "400", description = "Email or password missing")
    @ApiResponse(responseCode = "401", description = "Unknown email or wrong password")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return loginService.login(request);
    }

    /** The logged-in account. Needs a valid bearer token (401 otherwise). */
    @GetMapping("/me")
    @Operation(summary = "Read the logged-in account", description = "Any logged-in role.")
    @ApiResponse(responseCode = "200", description = "The account the token belongs to")
    @ApiResponse(responseCode = "401", description = "No token, or an invalid or expired one")
    public AccountDto me(@AuthenticationPrincipal Jwt jwt) {
        return loginService.account(jwt.getSubject());
    }
}
