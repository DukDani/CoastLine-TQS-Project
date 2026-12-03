package pt.ua.coastline.trip;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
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
import pt.ua.coastline.identity.Role;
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
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = "TOURIST", mode = EnumSource.Mode.EXCLUDE)
    void anyOtherRoleIsForbidden(Role role) throws Exception {
        unlock(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()))).andExpect(status().isForbidden());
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
    void anActiveTripIsAConflictBR9() throws Exception {
        when(service.unlockNow("ana.viagem@example.com", "UB-001"))
                .thenThrow(new ActiveTripException("ana.viagem@example.com"));

        unlock(tourist()).andExpect(status().isConflict());
    }
}
