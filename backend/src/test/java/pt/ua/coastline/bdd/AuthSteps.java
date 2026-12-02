package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.AppUserRepository;
import pt.ua.coastline.identity.Role;

/**
 * Steps for tourist_signup_login.feature (CL-39). Ages are turned into birth dates with the application's clock,
 * so "age 16" means "turns 16 today". Accounts touched by a scenario are removed after it.
 */
public class AuthSteps {

    @Autowired
    private AppUserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Clock clock;

    @Value("${local.server.port}")
    private int port;

    private final Set<String> usedEmails = new HashSet<>();
    private int httpStatus;
    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };

    private Map<String, Object> responseBody;

    @After
    public void removeAccounts() {
        usedEmails.forEach(email -> users.findByEmail(email).ifPresent(users::delete));
        usedEmails.clear();
    }

    @Given("a tourist account exists with email {string} and password {string}")
    public void aTouristAccountExists(String email, String password) {
        users.save(new AppUser(email, passwordEncoder.encode(password), today().minusYears(30), Role.TOURIST));
        usedEmails.add(AppUser.normalizeEmail(email));
    }

    @When("a tourist signs up with email {string}, password {string} and age {int}")
    public void aTouristSignsUp(String email, String password, int age) {
        signUp(email, password, today().minusYears(age));
    }

    @When("a tourist who turns 16 tomorrow signs up with email {string} and password {string}")
    public void aTouristWhoTurns16TomorrowSignsUp(String email, String password) {
        signUp(email, password, today().minusYears(16).plusDays(1));
    }

    @When("the tourist logs in with email {string} and password {string}")
    public void theTouristLogsIn(String email, String password) {
        post("/api/auth/login", Map.of("email", email, "password", password));
    }

    @Then("the sign-up is accepted")
    public void theSignUpIsAccepted() {
        assertThat(httpStatus).isEqualTo(201);
    }

    @Then("the sign-up is refused because the email is already registered")
    public void theSignUpIsRefusedBecauseTheEmailIsAlreadyRegistered() {
        assertThat(httpStatus).isEqualTo(409);
    }

    @Then("the sign-up is refused because the tourist is under 16")
    public void theSignUpIsRefusedBecauseTheTouristIsUnder16() {
        assertThat(httpStatus).isEqualTo(400);
        assertThat(users.findAll()).extracting(AppUser::getEmail).doesNotContainAnyElementsOf(usedEmails);
    }

    @Then("a tourist account exists for {string}")
    public void aTouristAccountExistsFor(String email) {
        assertThat(users.findByEmail(AppUser.normalizeEmail(email)))
                .hasValueSatisfying(user -> assertThat(user.getRole()).isEqualTo(Role.TOURIST));
    }

    @Then("the login is accepted and returns an access token")
    public void theLoginIsAcceptedAndReturnsAnAccessToken() {
        assertThat(httpStatus).isEqualTo(200);
        String token = (String) responseBody.get("accessToken");
        assertThat(token).isNotBlank();

        // The token works: the account endpoint, which needs one, recognises the tourist.
        Map<String, Object> account = client().get()
                .uri("/api/auth/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve()
                .body(JSON_OBJECT);
        assertThat(account).containsEntry("role", "TOURIST");
    }

    @Then("the login is refused")
    public void theLoginIsRefused() {
        assertThat(httpStatus).isEqualTo(401);
        assertThat(responseBody).containsEntry("detail", "Invalid email or password");
    }

    private void signUp(String email, String password, LocalDate birthDate) {
        usedEmails.add(AppUser.normalizeEmail(email));
        post("/api/auth/signup", Map.of("email", email, "password", password, "birthDate", birthDate.toString()));
    }

    private void post(String uri, Map<String, String> body) {
        client().post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange((request, response) -> {
                    httpStatus = response.getStatusCode().value();
                    responseBody = response.bodyTo(JSON_OBJECT);
                    return null;
                });
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }
}
