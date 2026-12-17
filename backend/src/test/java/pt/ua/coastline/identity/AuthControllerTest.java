package pt.ua.coastline.identity;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    private static final String SIGN_UP_BODY =
            "{\"email\":\"ana@example.com\",\"password\":\"Coastline-2026\",\"birthDate\":\"1996-03-10\"}";
    private static final String LOGIN_BODY = "{\"email\":\"ana@example.com\",\"password\":\"Coastline-2026\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SignUpService signUpService;

    @MockitoBean
    private LoginService loginService;

    @Test
    void signUpCreatesATourist() throws Exception {
        when(signUpService.signUp(any(SignUpRequest.class))).thenReturn(new AccountDto("ana@example.com", Role.TOURIST));

        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(SIGN_UP_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.role").value("TOURIST"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void aRegisteredEmailIsAConflict() throws Exception {
        when(signUpService.signUp(any(SignUpRequest.class)))
                .thenThrow(new EmailAlreadyRegisteredException("ana@example.com"));

        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(SIGN_UP_BODY))
                .andExpect(status().isConflict());
    }

    @Test
    void anUnderageTouristIsABadRequest() throws Exception {
        when(signUpService.signUp(any(SignUpRequest.class))).thenThrow(new UnderageException());

        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(SIGN_UP_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("You must be at least 16 to sign up"));
    }

    @Test
    void anInvalidEmailIsABadRequest() throws Exception {
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"Coastline-2026\",\"birthDate\":\"1996-03-10\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aShortPasswordIsABadRequest() throws Exception {
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@example.com\",\"password\":\"curta\",\"birthDate\":\"1996-03-10\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginReturnsABearerToken() throws Exception {
        when(loginService.login(any(LoginRequest.class))).thenReturn(new TokenResponse("token-value", "Bearer", 3600));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("token-value"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600));
    }

    @Test
    void wrongCredentialsAreUnauthorized() throws Exception {
        when(loginService.login(any(LoginRequest.class))).thenThrow(new InvalidCredentialsException());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));
    }

    @Test
    void theAccountNeedsAToken() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void anEndpointWithoutAnExplicitSecurityRuleIsDenied() throws Exception {
        mvc.perform(get("/api/not-configured")).andExpect(status().isUnauthorized());
    }

    @Test
    void theAccountIsReturnedForAValidToken() throws Exception {
        when(loginService.account("ana@example.com")).thenReturn(new AccountDto("ana@example.com", Role.TOURIST));

        mvc.perform(get("/api/auth/me").with(jwt().jwt(token -> token.subject("ana@example.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@example.com"));
    }
}
