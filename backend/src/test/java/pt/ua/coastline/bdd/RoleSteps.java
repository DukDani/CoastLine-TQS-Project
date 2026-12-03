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
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.AppUserRepository;
import pt.ua.coastline.identity.Role;

/**
 * Steps for user_roles.feature (CL-40). Everyone logs in through the API, so the token, its role claim and the
 * security rules are exercised end to end. Vehicle steps come from {@link LifecycleSteps}; accounts created here
 * are removed after each scenario.
 */
public class RoleSteps {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };

    @Autowired
    private AppUserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Clock clock;

    @Autowired
    private LifecycleSteps lifecycle;

    @Value("${local.server.port}")
    private int port;

    private final Set<String> createdEmails = new HashSet<>();
    private int httpStatus;

    @After
    public void removeAccounts() {
        createdEmails.forEach(email -> users.findByEmail(email).ifPresent(users::delete));
        createdEmails.clear();
    }

    @Given("a {string} account exists with email {string} and password {string}")
    public void anAccountExists(String role, String email, String password) {
        LocalDate birthDate = LocalDate.now(clock).minusYears(30);
        users.save(new AppUser(email, passwordEncoder.encode(password), birthDate, Role.valueOf(role)));
        createdEmails.add(AppUser.normalizeEmail(email));
    }

    @When("{string} logs in with password {string} and changes vehicle {string} to state {word}")
    public void logsInAndChangesVehicle(String email, String password, String code, String state) {
        httpStatus = lifecycle.changeStatus(code, state, logIn(email, password));
    }

    @When("someone who is not logged in changes vehicle {string} to state {word}")
    public void someoneNotLoggedInChangesVehicle(String code, String state) {
        httpStatus = lifecycle.changeStatus(code, state, null);
    }

    @When("{string} with password {string} assigns role {string} to {string}")
    public void assignsRole(String email, String password, String role, String target) {
        String token = logIn(email, password);
        httpStatus = client().put()
                .uri("/api/admin/users/{email}/role", target)
                .headers(headers -> headers.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("role", role))
                .exchange((request, response) -> response.getStatusCode().value());
    }

    @Then("the request is forbidden")
    public void theRequestIsForbidden() {
        assertThat(httpStatus).isEqualTo(403);
    }

    @Then("the request needs authentication")
    public void theRequestNeedsAuthentication() {
        assertThat(httpStatus).isEqualTo(401);
    }

    @Then("the role is assigned")
    public void theRoleIsAssigned() {
        assertThat(httpStatus).isEqualTo(200);
    }

    @Then("the role assignment is refused as invalid")
    public void theRoleAssignmentIsRefusedAsInvalid() {
        assertThat(httpStatus).isEqualTo(400);
    }

    @Then("the role assignment is refused because the account does not exist")
    public void theRoleAssignmentIsRefusedBecauseTheAccountDoesNotExist() {
        assertThat(httpStatus).isEqualTo(404);
    }

    /** Logs in again on purpose: a new role only reaches the user through a new token. */
    @Then("{string} has role {string} after logging in with password {string}")
    public void hasRoleAfterLoggingIn(String email, String role, String password) {
        String token = logIn(email, password);
        Map<String, Object> account = client().get()
                .uri("/api/auth/me")
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve()
                .body(JSON_OBJECT);
        assertThat(account).containsEntry("role", role);
    }

    private String logIn(String email, String password) {
        Map<String, Object> response = client().post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("email", email, "password", password))
                .retrieve()
                .body(JSON_OBJECT);
        assertThat(response).containsKey("accessToken");
        return (String) response.get("accessToken");
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }
}
