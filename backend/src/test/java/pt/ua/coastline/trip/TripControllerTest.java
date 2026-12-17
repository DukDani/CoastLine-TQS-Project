package pt.ua.coastline.trip;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.ua.coastline.hub.HubFullException;
import pt.ua.coastline.hub.HubSuggestion;
import pt.ua.coastline.hub.OutsideHubException;
import pt.ua.coastline.hub.ZoneFullException;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.pass.PaymentDeclinedException;
import pt.ua.coastline.payment.PaymentUnavailableException;
import pt.ua.coastline.season.Season;
import pt.ua.coastline.vehicle.VehicleNotFoundException;

@WebMvcTest(TripController.class)
class TripControllerTest {

    private static final String BODY = "{\"vehicleCode\":\"UB-001\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TripService service;

    private static RequestPostProcessor tourist() {
        return jwt().jwt(token -> token.subject("ana.viagem@example.com"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + Role.TOURIST.name()));
    }

    private org.springframework.test.web.servlet.ResultActions unlock(RequestPostProcessor auth) throws Exception {
        return mvc.perform(post("/api/trips").with(auth).contentType(MediaType.APPLICATION_JSON).content(BODY));
    }

    @Test
    void aTouristGetsOneOfTheirTrips() throws Exception {
        when(service.get("ana.viagem@example.com", 5L))
                .thenReturn(new TripDto(5L, "UB-001", Instant.parse("2026-12-05T10:00:00Z"), null));

        mvc.perform(get("/api/trips/5").with(tourist()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleCode").value("UB-001"));
    }

    @Test
    void anotherTouristsTripIsForbidden() throws Exception {
        when(service.get("ana.viagem@example.com", 5L)).thenThrow(new NotYourTripException(5L));

        mvc.perform(get("/api/trips/5").with(tourist())).andExpect(status().isForbidden());
    }

    @Test
    void readingAnUnknownTripIsNotFound() throws Exception {
        when(service.get("ana.viagem@example.com", 5L)).thenThrow(new TripNotFoundException(5L));

        mvc.perform(get("/api/trips/5").with(tourist())).andExpect(status().isNotFound());
    }

    @Test
    void aTouristGetsTheirTripHistory() throws Exception {
        when(service.list("ana.viagem@example.com"))
                .thenReturn(List.of(new TripDto(5L, "UB-001", Instant.parse("2026-12-05T10:00:00Z"), null)));

        mvc.perform(get("/api/trips").with(tourist()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].endedAt").value(nullValue()));
    }

    @Test
    void aTouristCanFinishTheirTrip() throws Exception {
        when(service.finish("ana.viagem@example.com", 5L)).thenReturn(new TripDto(
                5L, "UB-001", Instant.parse("2026-12-05T10:00:00Z"), Instant.parse("2026-12-05T11:00:00Z")));

        mvc.perform(post("/api/trips/5/end").with(tourist()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.endedAt").value("2026-12-05T11:00:00Z"));
    }

    @Test
    void onlyTheOwnerCanFinishATrip() throws Exception {
        when(service.finish("ana.viagem@example.com", 5L)).thenThrow(new NotYourTripException(5L));

        mvc.perform(post("/api/trips/5/end").with(tourist())).andExpect(status().isForbidden());
    }

    @Test
    void aTripThatAlreadyEndedIsAConflict() throws Exception {
        when(service.finish("ana.viagem@example.com", 5L)).thenThrow(new TripAlreadyEndedException(5L));

        mvc.perform(post("/api/trips/5/end").with(tourist())).andExpect(status().isConflict());
    }

    @Test
    void anUnknownTripIsNotFound() throws Exception {
        when(service.finish("ana.viagem@example.com", 5L)).thenThrow(new TripNotFoundException(5L));

        mvc.perform(post("/api/trips/5/end").with(tourist())).andExpect(status().isNotFound());
    }

    @Test
    void aTouristUnlocksAVehicle() throws Exception {
        when(service.unlockNow("ana.viagem@example.com", "UB-001"))
                .thenReturn(new TripDto(5L, "UB-001", Instant.parse("2026-12-05T10:00:00Z")));

        unlock(tourist())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.vehicleCode").value("UB-001"));
    }

    @Test
    void withoutATokenTheRequestNeedsAuthentication() throws Exception {
        mvc.perform(post("/api/trips").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/trips")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/trips/5/end")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = "TOURIST", mode = EnumSource.Mode.EXCLUDE)
    void anyOtherRoleIsForbidden(Role role) throws Exception {
        unlock(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()))).andExpect(status().isForbidden());
        mvc.perform(get("/api/trips").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/trips/5/end").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void aBlankVehicleCodeIsABadRequest() throws Exception {
        mvc.perform(post("/api/trips").with(tourist()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vehicleCode\":\"\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void anUnknownVehicleIsNotFound() throws Exception {
        when(service.unlockNow("ana.viagem@example.com", "UB-001")).thenThrow(new VehicleNotFoundException("UB-001"));

        unlock(tourist()).andExpect(status().isNotFound());
    }

    @Test
    void aVehicleThatIsNotAvailableIsAConflict() throws Exception {
        when(service.unlockNow("ana.viagem@example.com", "UB-001")).thenThrow(new VehicleNotAvailableException("UB-001"));

        unlock(tourist()).andExpect(status().isConflict());
    }

    @Test
    void aDeclinedDepositRefusesTheUnlockAsPaymentRequiredBR7() throws Exception {
        when(service.unlockNow("ana.viagem@example.com", "UB-001"))
                .thenThrow(new PaymentDeclinedException("Your card was declined."));

        unlock(tourist())
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.detail").value(containsString("deposit")));
    }

    @Test
    void aDepositTheProviderCouldNotHoldIsABadGatewayBR7() throws Exception {
        when(service.unlockNow("ana.viagem@example.com", "UB-001"))
                .thenThrow(new PaymentUnavailableException("Stripe could not be reached", null));

        unlock(tourist()).andExpect(status().isBadGateway());
    }

    @Test
    void endingOutsideAnyHubIsAConflictBR4() throws Exception {
        when(service.finish("ana.viagem@example.com", 5L)).thenThrow(new OutsideHubException("UB-001", false));

        mvc.perform(post("/api/trips/5/end").with(tourist()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("30 m")));
    }

    @Test
    void endingAtAFullHubIsAConflictThatSuggestsTheNearestHubWithSpaceBR3() throws Exception {
        when(service.finish("ana.viagem@example.com", 5L))
                .thenThrow(new HubFullException("HUB-CENTRO", new HubSuggestion("HUB-PRAIA", "Praia", 500)));

        mvc.perform(post("/api/trips/5/end").with(tourist()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.suggestedHub.code").value("HUB-PRAIA"))
                .andExpect(jsonPath("$.suggestedHub.distanceMeters").value(500))
                .andExpect(jsonPath("$.fullZone").doesNotExist());
    }

    @Test
    void endingAtAFullHubWithNoOtherSpaceHasNoSuggestionBR3() throws Exception {
        when(service.finish("ana.viagem@example.com", 5L)).thenThrow(new HubFullException("HUB-CENTRO", null));

        mvc.perform(post("/api/trips/5/end").with(tourist()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.suggestedHub").doesNotExist());
    }

    @Test
    void endingInAZoneAtItsSeasonCapIsAConflictThatNamesTheZoneBR3() throws Exception {
        when(service.finish("ana.viagem@example.com", 5L)).thenThrow(new ZoneFullException(
                "HUB-PRAIA", "Beach", Season.HIGH, 60, new HubSuggestion("HUB-CENTRO", "Centro", 800)));

        mvc.perform(post("/api/trips/5/end").with(tourist()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fullZone").value("Beach"))
                .andExpect(jsonPath("$.suggestedHub.code").value("HUB-CENTRO"))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("HIGH season cap of 60")));
    }

    @Test
    void anActiveTripIsAConflictBR9() throws Exception {
        when(service.unlockNow("ana.viagem@example.com", "UB-001"))
                .thenThrow(new ActiveTripException("ana.viagem@example.com"));

        unlock(tourist()).andExpect(status().isConflict());
    }
}
