package pt.ua.coastline.hub;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.ua.coastline.identity.Role;
import pt.ua.coastline.zone.ZoneNotFoundException;

/** US4.1 through the real security rules: only municipality managers and admins move hubs between zones. */
@WebMvcTest(HubZoneController.class)
class HubZoneControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private HubZoneService service;

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"MUNICIPALITY_MANAGER", "ADMIN"})
    void managersAndAdminsPutAHubIntoAZone(Role role) throws Exception {
        when(service.putIntoZone("BEACH", "HUB-PORTO"))
                .thenReturn(new HubDto("HUB-PORTO", "Porto", 40.66, -8.72, 15, "BEACH"));

        mvc.perform(put("/api/zones/BEACH/hubs/HUB-PORTO").with(tokenFor(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zoneCode").value("BEACH"));
    }

    @Test
    void anUnknownZoneOrHubIsNotFound() throws Exception {
        when(service.putIntoZone("NOWHERE", "HUB-PORTO")).thenThrow(new ZoneNotFoundException("NOWHERE"));
        when(service.putIntoZone("BEACH", "HUB-NONE")).thenThrow(new HubNotFoundException("HUB-NONE"));

        mvc.perform(put("/api/zones/NOWHERE/hubs/HUB-PORTO").with(tokenFor(Role.MUNICIPALITY_MANAGER)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Zone NOWHERE does not exist"));
        mvc.perform(put("/api/zones/BEACH/hubs/HUB-NONE").with(tokenFor(Role.MUNICIPALITY_MANAGER)))
                .andExpect(status().isNotFound());
    }

    @Test
    void takingAHubOutAnswersNoContent() throws Exception {
        mvc.perform(delete("/api/zones/BEACH/hubs/HUB-PRAIA").with(tokenFor(Role.MUNICIPALITY_MANAGER)))
                .andExpect(status().isNoContent());

        verify(service).takeOutOfZone("BEACH", "HUB-PRAIA");
    }

    @Test
    void takingOutAHubThatIsNotInTheZoneIsNotFound() throws Exception {
        doThrow(new HubNotInZoneException("HUB-PRAIA", "OLD-TOWN"))
                .when(service).takeOutOfZone("OLD-TOWN", "HUB-PRAIA");

        mvc.perform(delete("/api/zones/OLD-TOWN/hubs/HUB-PRAIA").with(tokenFor(Role.MUNICIPALITY_MANAGER)))
                .andExpect(status().isNotFound());
    }

    @Test
    void withoutATokenIsUnauthorized() throws Exception {
        mvc.perform(put("/api/zones/BEACH/hubs/HUB-PORTO")).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"TOURIST", "OPERATOR", "TECHNICIAN"})
    void otherRolesAreForbidden(Role role) throws Exception {
        mvc.perform(put("/api/zones/BEACH/hubs/HUB-PORTO").with(tokenFor(role))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/zones/BEACH/hubs/HUB-PRAIA").with(tokenFor(role))).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    /** A bearer token carrying one role, as {@code SecurityConfig} turns the "roles" claim into authorities. */
    private static RequestPostProcessor tokenFor(Role role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
