package pt.ua.coastline.pass;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.payment.PaymentUnavailableException;
import pt.ua.coastline.season.Season;

@WebMvcTest(PassController.class)
class PassControllerTest {

    private static final String TOURIST = "lena.passe@example.com";
    private static final String BUY_DAY = "{\"product\":\"DAY\",\"paymentMethod\":\"pm_card_visa\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PassService service;

    private static RequestPostProcessor as(Role role) {
        return jwt().jwt(token -> token.subject(TOURIST))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    private static PassDto dayPass() {
        return new PassDto(3L, PassProduct.DAY, Season.HIGH, 900, Instant.parse("2026-07-10T09:00:00Z"), null, null,
                PassStatus.NOT_STARTED);
    }

    @Test
    void anyoneCanCompareTodaysOffersWithoutLoggingIn() throws Exception {
        when(service.offers()).thenReturn(new PassOffersDto(LocalDate.parse("2026-07-10"), Season.HIGH, "EUR",
                List.of(new PassOfferDto(PassProduct.SINGLE_TRIP, 0, 250), new PassOfferDto(PassProduct.DAY, 1, 900))));

        mvc.perform(get("/api/passes/offers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.season").value("HIGH"))
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.offers[1].product").value("DAY"))
                .andExpect(jsonPath("$.offers[1].priceCents").value(900));
    }

    @Test
    void aTouristBuysAPass() throws Exception {
        when(service.buy(eq(TOURIST), any())).thenReturn(dayPass());

        mvc.perform(post("/api/passes").with(as(Role.TOURIST)).contentType(MediaType.APPLICATION_JSON).content(BUY_DAY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.product").value("DAY"))
                .andExpect(jsonPath("$.status").value("NOT_STARTED"));
    }

    @Test
    void aDeclinedCardIsPaymentRequiredWithTheReason() throws Exception {
        when(service.buy(eq(TOURIST), any())).thenThrow(new PaymentDeclinedException("Your card was declined."));

        mvc.perform(post("/api/passes").with(as(Role.TOURIST)).contentType(MediaType.APPLICATION_JSON).content(BUY_DAY))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.detail").value("The payment was declined: Your card was declined."));
    }

    @Test
    void anUnreachableProviderIsABadGatewayAndNothingIsCharged() throws Exception {
        when(service.buy(eq(TOURIST), any())).thenThrow(new PaymentUnavailableException("Stripe could not be reached", null));

        mvc.perform(post("/api/passes").with(as(Role.TOURIST)).contentType(MediaType.APPLICATION_JSON).content(BUY_DAY))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value(
                        "The payment provider is not available right now. Nothing was charged; try again later."));
    }

    @Test
    void anUnknownProductOrAMissingPaymentMethodIsABadRequest() throws Exception {
        mvc.perform(post("/api/passes").with(as(Role.TOURIST)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"product\":\"YEAR\",\"paymentMethod\":\"pm_card_visa\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/passes").with(as(Role.TOURIST)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"product\":\"DAY\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void aTouristListsTheirPasses() throws Exception {
        when(service.list(TOURIST)).thenReturn(List.of(dayPass()));

        mvc.perform(get("/api/passes").with(as(Role.TOURIST)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3));
    }

    @Test
    void buyingNeedsATouristAccount() throws Exception {
        mvc.perform(post("/api/passes").contentType(MediaType.APPLICATION_JSON).content(BUY_DAY))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/passes").with(as(Role.OPERATOR)).contentType(MediaType.APPLICATION_JSON).content(BUY_DAY))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/passes").with(as(Role.OPERATOR))).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
}
