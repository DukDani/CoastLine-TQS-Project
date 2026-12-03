package pt.ua.coastline.vehicle;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

@WebMvcTest(VehicleRegistrationController.class)
class VehicleRegistrationControllerTest {

    private static final String VALID_BODY = "{\"code\":\"RG-001\",\"type\":\"E_BIKE\",\"hubCode\":\"HUB-CENTRO\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private VehicleRegistrationService service;

    @Test
    void registersAVehicle() throws Exception {
        when(service.register(any(VehicleRegistrationRequest.class))).thenReturn(
                new VehicleDto("RG-001", VehicleType.E_BIKE, VehicleStatus.AVAILABLE, 100, true, "HUB-CENTRO", null));

        mvc.perform(post("/api/vehicles").with(tokenFor(Role.OPERATOR)).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("RG-001"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @Test
    void duplicateCodeIsAConflict() throws Exception {
        when(service.register(any(VehicleRegistrationRequest.class))).thenThrow(new DuplicateVehicleException("RG-001"));

        mvc.perform(post("/api/vehicles").with(tokenFor(Role.OPERATOR)).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Vehicle RG-001 already exists"));
    }

    @Test
    void unknownHubIsABadRequest() throws Exception {
        when(service.register(any(VehicleRegistrationRequest.class))).thenThrow(new UnknownHubException("HUB-CENTRO"));

        mvc.perform(post("/api/vehicles").with(tokenFor(Role.OPERATOR)).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Hub HUB-CENTRO does not exist"));
    }

    @Test
    void missingTypeIsABadRequest() throws Exception {
        mvc.perform(post("/api/vehicles").with(tokenFor(Role.OPERATOR)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"RG-001\",\"hubCode\":\"HUB-CENTRO\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownTypeIsABadRequest() throws Exception {
        mvc.perform(post("/api/vehicles").with(tokenFor(Role.OPERATOR)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"RG-001\",\"type\":\"HOVERBOARD\",\"hubCode\":\"HUB-CENTRO\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void withoutATokenIsUnauthorized() throws Exception {
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"TOURIST", "TECHNICIAN", "MUNICIPALITY_MANAGER"})
    void otherRolesAreForbidden(Role role) throws Exception {
        mvc.perform(post("/api/vehicles").with(tokenFor(role)).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void anAdminMayRegister() throws Exception {
        when(service.register(any(VehicleRegistrationRequest.class))).thenReturn(
                new VehicleDto("RG-001", VehicleType.E_BIKE, VehicleStatus.AVAILABLE, 100, true, "HUB-CENTRO", null));

        mvc.perform(post("/api/vehicles").with(tokenFor(Role.ADMIN)).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated());
    }

    /** A bearer token carrying one role, as {@code SecurityConfig} turns the "roles" claim into authorities. */
    private static RequestPostProcessor tokenFor(Role role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
