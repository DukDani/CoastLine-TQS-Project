package pt.ua.coastline.hub;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import pt.ua.coastline.identity.Role;

@WebMvcTest(HubController.class)
class HubControllerTest {

    private static final String VALID_BODY =
            "{\"code\":\"HUB-NOVO\",\"name\":\"Hub Novo\",\"latitude\":40.64,\"longitude\":-8.65,\"capacity\":20}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private HubService service;

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"OPERATOR", "ADMIN", "MUNICIPALITY_MANAGER"})
    void staffWhoPlaceHubsListThemWithTheirZone(Role role) throws Exception {
        when(service.list()).thenReturn(List.of(new HubDto("HUB-PRAIA", "Praia", 40.62, -8.75, 30, "BEACH")));

        mvc.perform(get("/api/hubs").with(tokenFor(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("HUB-PRAIA"))
                .andExpect(jsonPath("$[0].zoneCode").value("BEACH"));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"TOURIST", "TECHNICIAN"})
    void otherRolesCannotListTheHubs(Role role) throws Exception {
        mvc.perform(get("/api/hubs").with(tokenFor(role))).andExpect(status().isForbidden());
        mvc.perform(get("/api/hubs")).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    void registersAHub() throws Exception {
        when(service.register(any(HubRequest.class)))
                .thenReturn(new HubDto("HUB-NOVO", "Hub Novo", 40.64, -8.65, 20, null));

        mvc.perform(post("/api/hubs").with(tokenFor(Role.OPERATOR)).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("HUB-NOVO"))
                .andExpect(jsonPath("$.capacity").value(20));
    }

    @Test
    void duplicateCodeIsAConflict() throws Exception {
        when(service.register(any(HubRequest.class))).thenThrow(new DuplicateHubException("HUB-NOVO"));

        mvc.perform(post("/api/hubs").with(tokenFor(Role.OPERATOR)).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Hub HUB-NOVO already exists"));
    }

    @Test
    void blankCodeIsABadRequest() throws Exception {
        mvc.perform(post("/api/hubs").with(tokenFor(Role.OPERATOR)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"\",\"name\":\"Hub\",\"latitude\":40.64,\"longitude\":-8.65,\"capacity\":20}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void zeroCapacityIsABadRequest() throws Exception {
        mvc.perform(post("/api/hubs").with(tokenFor(Role.OPERATOR)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"HUB-X\",\"name\":\"Hub\",\"latitude\":40.64,\"longitude\":-8.65,\"capacity\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void latitudeOutOfRangeIsABadRequest() throws Exception {
        mvc.perform(post("/api/hubs").with(tokenFor(Role.OPERATOR)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"HUB-X\",\"name\":\"Hub\",\"latitude\":91,\"longitude\":-8.65,\"capacity\":20}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void withoutATokenIsUnauthorized() throws Exception {
        mvc.perform(post("/api/hubs").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"TOURIST", "TECHNICIAN", "MUNICIPALITY_MANAGER"})
    void otherRolesAreForbidden(Role role) throws Exception {
        mvc.perform(post("/api/hubs").with(tokenFor(role)).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void anAdminMayRegister() throws Exception {
        when(service.register(any(HubRequest.class))).thenReturn(
                new HubDto("HUB-NOVO", "Hub Novo", 40.64, -8.65, 20, null));

        mvc.perform(post("/api/hubs").with(tokenFor(Role.ADMIN)).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated());
    }

    /** A bearer token carrying one role, as {@code SecurityConfig} turns the "roles" claim into authorities. */
    private static RequestPostProcessor tokenFor(Role role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
