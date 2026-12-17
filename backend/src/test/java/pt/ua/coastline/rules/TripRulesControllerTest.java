package pt.ua.coastline.rules;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.ua.coastline.identity.Role;

/** US4.2 through the real security rules: anyone reads the rules, managers and admins change them. */
@WebMvcTest(TripRulesController.class)
class TripRulesControllerTest {

    private static final TripRulesDto S4 = new TripRulesDto(120, 25, List.of(
            new ZoneSpeedLimitDto("BEACH", "Beach", 15, true), new ZoneSpeedLimitDto("OLD-TOWN", "Old town", 10, true)));

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TripRulesService service;

    private static RequestPostProcessor tokenFor(Role role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    private static String body(int minutes, int kmh) {
        return "{\"maxTripDurationMinutes\":" + minutes + ",\"defaultSpeedLimitKmh\":" + kmh + "}";
    }

    @Test
    void anyoneReadsTheRulesWithoutLoggingIn() throws Exception {
        when(service.rules()).thenReturn(S4);

        mvc.perform(get("/api/rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxTripDurationMinutes").value(120))
                .andExpect(jsonPath("$.defaultSpeedLimitKmh").value(25))
                .andExpect(jsonPath("$.zones[1].zoneCode").value("OLD-TOWN"))
                .andExpect(jsonPath("$.zones[1].speedLimitKmh").value(10));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"MUNICIPALITY_MANAGER", "ADMIN"})
    void managersAndAdminsChangeTheRules(Role role) throws Exception {
        when(service.change(new TripRulesRequest(90, 20))).thenReturn(new TripRulesDto(90, 20, List.of()));

        mvc.perform(put("/api/rules").with(tokenFor(role)).contentType(MediaType.APPLICATION_JSON).content(body(90, 20)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxTripDurationMinutes").value(90));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"maxTripDurationMinutes\":29,\"defaultSpeedLimitKmh\":25}",
            "{\"maxTripDurationMinutes\":481,\"defaultSpeedLimitKmh\":25}",
            "{\"maxTripDurationMinutes\":120,\"defaultSpeedLimitKmh\":4}",
            "{\"maxTripDurationMinutes\":120,\"defaultSpeedLimitKmh\":26}",
            "{\"defaultSpeedLimitKmh\":25}",
            "{\"maxTripDurationMinutes\":120}"
    })
    void valuesOutsideTheRangesAreRefusedBR5BR12(String invalid) throws Exception {
        mvc.perform(put("/api/rules").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"TOURIST", "OPERATOR", "TECHNICIAN"})
    void otherRolesCannotChangeTheRules(Role role) throws Exception {
        mvc.perform(put("/api/rules").with(tokenFor(role)).contentType(MediaType.APPLICATION_JSON).content(body(60, 25)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void changingTheRulesNeedsAToken() throws Exception {
        mvc.perform(put("/api/rules").contentType(MediaType.APPLICATION_JSON).content(body(60, 25)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }
}
