package pt.ua.coastline.identity;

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
public class AuthController {

    private final SignUpService signUpService;
    private final LoginService loginService;

    /** 201 on success, 409 if the email is registered, 400 if under 16 (BR1) or the body is invalid. */
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountDto signUp(@Valid @RequestBody SignUpRequest request) {
        return signUpService.signUp(request);
    }

    /** 200 with an access token, 401 for an unknown email or a wrong password. */
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return loginService.login(request);
    }

    /** The logged-in account. Needs a valid bearer token (401 otherwise). */
    @GetMapping("/me")
    public AccountDto me(@AuthenticationPrincipal Jwt jwt) {
        return loginService.account(jwt.getSubject());
    }
}
