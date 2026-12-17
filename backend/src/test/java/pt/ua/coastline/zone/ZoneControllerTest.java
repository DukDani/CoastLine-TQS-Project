package pt.ua.coastline.zone;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import pt.ua.coastline.season.Season;

/** US4.1 through the real security rules: only municipality managers and admins edit zones and their caps. */
@WebMvcTest(ZoneController.class)
class ZoneControllerTest {

    private static final SeasonCaps S4_BEACH = new SeasonCaps(30, 40, 60, 60);
    private static final ZoneDto BEACH =
            new ZoneDto("BEACH", "Beach", S4_BEACH, Season.HIGH, 60, 45, List.of("HUB-PRAIA"));
    private static final String NEW_MARINA = """
            {"code":"MARINA","name":"Marina","caps":{"low":10,"mid":15,"high":20,"event":20}}""";
    private static final String BEACH_CHANGE = """
            {"name":"Beach","caps":{"low":30,"mid":40,"high":60,"event":60}}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ZoneService service;

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"MUNICIPALITY_MANAGER", "ADMIN"})
    void managersAndAdminsSeeEachZoneWithTodaysCapAndWhatIsParked(Role role) throws Exception {
        when(service.list()).thenReturn(List.of(BEACH));

        mvc.perform(get("/api/zones").with(tokenFor(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].caps.low").value(30))
                .andExpect(jsonPath("$[0].caps.high").value(60))
                .andExpect(jsonPath("$[0].seasonToday").value("HIGH"))
                .andExpect(jsonPath("$[0].capToday").value(60))
                .andExpect(jsonPath("$[0].parkedNow").value(45))
                .andExpect(jsonPath("$[0].hubCodes[0]").value("HUB-PRAIA"));
    }

    @Test
    void addingAZoneAnswersCreated() throws Exception {
        SeasonCaps marinaCaps = new SeasonCaps(10, 15, 20, 20);
        when(service.create(new ZoneRequest("MARINA", "Marina", marinaCaps)))
                .thenReturn(new ZoneDto("MARINA", "Marina", marinaCaps, Season.HIGH, 20, 0, List.of()));

        mvc.perform(post("/api/zones").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_MARINA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("MARINA"));
    }

    @Test
    void anExistingCodeIsAConflict() throws Exception {
        when(service.create(any())).thenThrow(new DuplicateZoneException("MARINA"));

        mvc.perform(post("/api/zones").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_MARINA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Zone MARINA already exists"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        """
        {"code":"MARINA","name":"Marina","caps":{"low":10,"mid":15,"high":20}}""",
        """
        {"code":"MARINA","name":"Marina","caps":{"low":0,"mid":15,"high":20,"event":20}}""",
        """
        {"code":"marina zone","name":"Marina","caps":{"low":10,"mid":15,"high":20,"event":20}}""",
        """
        {"code":"MARINA","name":"Marina"}"""
    })
    void aMissingOrNonPositiveCapOrABadCodeIsABadRequest(String body) throws Exception {
        mvc.perform(post("/api/zones").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void changingAZoneReturnsIt() throws Exception {
        when(service.change("BEACH", new ZoneChangeRequest("Beach", S4_BEACH))).thenReturn(BEACH);

        mvc.perform(put("/api/zones/BEACH").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(BEACH_CHANGE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capToday").value(60));
    }

    @Test
    void changingAMissingZoneIsNotFound() throws Exception {
        when(service.change(eq("NOWHERE"), any())).thenThrow(new ZoneNotFoundException("NOWHERE"));

        mvc.perform(put("/api/zones/NOWHERE").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(BEACH_CHANGE))
                .andExpect(status().isNotFound());
    }

    @Test
    void aManagerSetsAZoneSpeedLimitBR12() throws Exception {
        mvc.perform(put("/api/zones/BEACH/speed-limit").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"speedLimitKmh\":15}"))
                .andExpect(status().isNoContent());

        verify(service).changeSpeedLimit("BEACH", 15);
    }

    @Test
    void anEmptySpeedLimitMakesTheZoneFollowOtherRoadsBR12() throws Exception {
        mvc.perform(put("/api/zones/BEACH/speed-limit").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"speedLimitKmh\":null}"))
                .andExpect(status().isNoContent());

        verify(service).changeSpeedLimit("BEACH", null);
    }

    @ParameterizedTest
    @ValueSource(ints = {4, 26})
    void aSpeedLimitOutside5To25IsRefusedBR12(int kmh) throws Exception {
        mvc.perform(put("/api/zones/BEACH/speed-limit").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"speedLimitKmh\":" + kmh + "}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void theSpeedLimitOfAnUnknownZoneIsNotFound() throws Exception {
        doThrow(new ZoneNotFoundException("NOPE")).when(service).changeSpeedLimit("NOPE", 15);

        mvc.perform(put("/api/zones/NOPE/speed-limit").with(tokenFor(Role.MUNICIPALITY_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"speedLimitKmh\":15}"))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"TOURIST", "OPERATOR", "TECHNICIAN"})
    void otherRolesCannotSetSpeedLimits(Role role) throws Exception {
        mvc.perform(put("/api/zones/BEACH/speed-limit").with(tokenFor(role))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"speedLimitKmh\":15}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void withoutATokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/zones")).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"TOURIST", "OPERATOR", "TECHNICIAN"})
    void otherRolesAreForbidden(Role role) throws Exception {
        mvc.perform(get("/api/zones").with(tokenFor(role))).andExpect(status().isForbidden());
        mvc.perform(post("/api/zones").with(tokenFor(role))
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_MARINA))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/zones/BEACH").with(tokenFor(role))
                        .contentType(MediaType.APPLICATION_JSON).content(BEACH_CHANGE))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    /** A bearer token carrying one role, as {@code SecurityConfig} turns the "roles" claim into authorities. */
    private static RequestPostProcessor tokenFor(Role role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
