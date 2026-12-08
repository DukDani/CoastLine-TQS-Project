package pt.ua.coastline.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import pt.ua.coastline.identity.AppUser;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.identity.TokenService;
import pt.ua.coastline.pass.Pass;
import pt.ua.coastline.pass.PassProduct;
import pt.ua.coastline.pass.PassRepository;
import pt.ua.coastline.pass.PassStatus;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.season.SeasonPeriod;
import pt.ua.coastline.season.SeasonPeriodRepository;

/**
 * Steps for buy_pass.feature (CL-41). Tourists here start with nothing bought, unlike the ride scenarios (see
 * {@link RidingPass}). "Today is in ... season" replaces the calendar periods that cover today with one of that season
 * and puts them back afterwards. Vehicles come from {@link RideSteps}, which also removes them and their trips;
 * "vehicle ... should be in state ..." comes from {@link LifecycleSteps}.
 */
public class PassSteps {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };

    /** HTTP status and JSON body (empty when there is none) of one request. */
    private record Answer(int status, Map<String, Object> body) { }

    @Autowired
    private PassRepository passes;

    @Autowired
    private SeasonPeriodRepository periods;

    @Autowired
    private TokenService tokens;

    @Autowired
    private Clock clock;

    @Value("${local.server.port}")
    private int port;

    private final Set<String> tourists = new HashSet<>();
    private final List<SeasonPeriod> replacedPeriods = new ArrayList<>();
    private SeasonPeriod scenarioPeriod;
    private Answer answer;

    @After
    public void removeCreatedData() {
        tourists.forEach(email -> passes.deleteAll(passes.findByUserEmailOrderByPurchasedAtDesc(email)));
        tourists.clear();
        if (scenarioPeriod != null) {
            periods.delete(scenarioPeriod);
            scenarioPeriod = null;
        }
        replacedPeriods.forEach(period -> periods.save(
                new SeasonPeriod(period.getSeason(), period.getStartsOn(), period.getEndsOn(), period.getName())));
        replacedPeriods.clear();
    }

    @Given("today is in {word} season")
    public void todayIsInSeason(String season) {
        LocalDate today = LocalDate.now(clock);
        List<SeasonPeriod> covering = periods.findCovering(today);
        replacedPeriods.addAll(covering);
        periods.deleteAll(covering);
        scenarioPeriod = periods.save(new SeasonPeriod(Season.valueOf(season), today, today, "BDD " + season));
    }

    @Given("tourist {string} has bought a {word} pass")
    public void touristHasBoughtAPass(String email, String product) {
        answer = buy(email, product, "pm_card_visa");
        assertThat(answer.status()).isEqualTo(201);
    }

    @Given("tourist {string} has a {word} pass first unlocked yesterday")
    public void touristHasAPassFirstUnlockedYesterday(String email, String product) {
        tourists.add(email);
        Instant yesterdayNoon = LocalDate.now(clock).minusDays(1).atTime(LocalTime.NOON).atZone(clock.getZone()).toInstant();
        Pass pass = new Pass(email, PassProduct.valueOf(product), Season.LOW, 600, "bdd-old-pass",
                yesterdayNoon.minusSeconds(3600));
        pass.recordUnlock(yesterdayNoon, clock.getZone());
        passes.save(pass);
    }

    @When("a visitor compares the passes")
    public void aVisitorComparesThePasses() {
        answer = client().get().uri("/api/passes/offers").exchange((request, response) -> {
                    Map<String, Object> body = response.bodyTo(JSON_OBJECT);
                    return new Answer(response.getStatusCode().value(), body == null ? Map.of() : body);
                });
    }

    @When("tourist {string} buys a {word} pass with card {string}")
    public void touristBuysAPass(String email, String product, String card) {
        answer = buy(email, product, card);
    }

    @When("tourist {string} unlocks vehicle {string} with what they bought")
    public void touristUnlocksWithWhatTheyBought(String email, String code) {
        tourists.add(email);
        answer = client().post()
                .uri("/api/trips")
                .headers(headers -> headers.setBearerAuth(touristToken(email)))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"vehicleCode\":\"" + code + "\"}")
                .exchange((request, response) -> {
                    Map<String, Object> body = response.bodyTo(JSON_OBJECT);
                    return new Answer(response.getStatusCode().value(), body == null ? Map.of() : body);
                });
    }

    @Then("the offers follow {word} season")
    public void theOffersFollowSeason(String season) {
        assertThat(answer.status()).isEqualTo(200);
        assertThat(answer.body()).containsEntry("season", season).containsEntry("currency", "EUR");
    }

    @Then("a single trip costs {word} and a day pass costs {word}")
    public void aSingleTripAndADayPassCost(String single, String day) {
        assertThat(offeredPrice(PassProduct.SINGLE_TRIP)).isEqualTo(single);
        assertThat(offeredPrice(PassProduct.DAY)).isEqualTo(day);
    }

    @Then("the purchase is accepted")
    public void thePurchaseIsAccepted() {
        assertThat(answer.status()).isEqualTo(201);
    }

    @Then("the purchase is refused because the payment was declined")
    public void thePurchaseIsRefusedBecauseThePaymentWasDeclined() {
        assertThat(answer.status()).isEqualTo(402);
        assertThat(String.valueOf(answer.body().get("detail"))).contains("declined");
    }

    @Then("tourist {string} holds {int} pass(es)")
    public void touristHoldsPasses(String email, int count) {
        assertThat(passes.findByUserEmailOrderByPurchasedAtDesc(email)).hasSize(count);
    }

    @Then("the {word} pass of {string} cost {word} in {word} season and has not started")
    public void thePassCostInSeasonAndHasNotStarted(String product, String email, String price, String season) {
        Pass pass = onlyPass(email, product);
        assertThat(euros(pass.getPriceCents())).isEqualTo(price);
        assertThat(pass.getSeason()).isEqualTo(Season.valueOf(season));
        assertThat(pass.statusAt(clock.instant())).isEqualTo(PassStatus.NOT_STARTED);
    }

    @Then("the unlock is accepted")
    public void theUnlockIsAccepted() {
        assertThat(answer.status()).isEqualTo(201);
    }

    @Then("the unlock is refused because a pass is needed")
    public void theUnlockIsRefusedBecauseAPassIsNeeded() {
        assertThat(answer.status()).isEqualTo(402);
        assertThat(String.valueOf(answer.body().get("detail"))).contains("buy one");
    }

    @Then("the {word} pass of {string} is valid until 23:59 on the day {int} days after its first unlock")
    public void thePassIsValidUntil2359(String product, String email, int days) {
        Pass pass = onlyPass(email, product);
        ZoneId zone = clock.getZone();
        LocalDate lastDay = pass.getStartedAt().atZone(zone).toLocalDate().plusDays(days);
        assertThat(pass.getValidUntil()).isEqualTo(lastDay.atTime(23, 59, 59).atZone(zone).toInstant());
        assertThat(pass.statusAt(clock.instant())).isEqualTo(PassStatus.ACTIVE);
    }

    @Then("the {word} pass of {string} is {word}")
    public void thePassIs(String product, String email, String status) {
        assertThat(onlyPass(email, product).statusAt(clock.instant())).isEqualTo(PassStatus.valueOf(status));
    }

    private Answer buy(String email, String product, String card) {
        tourists.add(email);
        return client().post()
                .uri("/api/passes")
                .headers(headers -> headers.setBearerAuth(touristToken(email)))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"product\":\"" + product + "\",\"paymentMethod\":\"" + card + "\"}")
                .exchange((request, response) -> {
                    Map<String, Object> body = response.bodyTo(JSON_OBJECT);
                    return new Answer(response.getStatusCode().value(), body == null ? Map.of() : body);
                });
    }

    private String offeredPrice(PassProduct product) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> offers = (List<Map<String, Object>>) answer.body().get("offers");
        return offers.stream()
                .filter(offer -> product.name().equals(offer.get("product")))
                .map(offer -> euros(((Number) offer.get("priceCents")).intValue()))
                .findFirst()
                .orElseThrow();
    }

    private Pass onlyPass(String email, String product) {
        List<Pass> mine = passes.findByUserEmailOrderByPurchasedAtDesc(email).stream()
                .filter(pass -> pass.getProduct() == PassProduct.valueOf(product))
                .toList();
        assertThat(mine).hasSize(1);
        return mine.get(0);
    }

    private static String euros(int cents) {
        return String.format(Locale.ROOT, "%d.%02d", cents / 100, cents % 100);
    }

    private String touristToken(String email) {
        AppUser tourist = new AppUser(email, "not-used", LocalDate.of(1990, 1, 1), Role.TOURIST);
        return tokens.issue(tourist).accessToken();
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }
}
