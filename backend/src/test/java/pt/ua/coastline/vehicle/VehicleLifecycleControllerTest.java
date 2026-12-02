package pt.ua.coastline.vehicle;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pt.ua.coastline.identity.Role;

@WebMvcTest(VehicleLifecycleController.class)
class VehicleLifecycleControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private VehicleLifecycleService service;

    @Test
    void changesTheStatus() throws Exception {
        when(service.changeStatus("EB-001", VehicleStatus.INACTIVE)).thenReturn(
                new VehicleDto("EB-001", VehicleType.E_BIKE, VehicleStatus.INACTIVE, 88, true, "HUB-CENTRO", null));

        mvc.perform(put("/api/vehicles/EB-001/status").with(tokenFor(Role.OPERATOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("EB-001"))
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void unknownVehicleIsNotFound() throws Exception {
        when(service.changeStatus("EB-404", VehicleStatus.INACTIVE)).thenThrow(new VehicleNotFoundException("EB-404"));

        mvc.perform(put("/api/vehicles/EB-404/status").with(tokenFor(Role.OPERATOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Vehicle EB-404 does not exist"));
    }

    @Test
    void invalidTransitionIsAConflict() throws Exception {
        when(service.changeStatus("EB-001", VehicleStatus.RETIRED))
                .thenThrow(new InvalidStatusTransitionException("EB-001", VehicleStatus.IN_USE, VehicleStatus.RETIRED));

        mvc.perform(put("/api/vehicles/EB-001/status").with(tokenFor(Role.OPERATOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RETIRED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void missingStatusIsABadRequest() throws Exception {
        mvc.perform(put("/api/vehicles/EB-001/status").with(tokenFor(Role.OPERATOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownStatusValueIsABadRequest() throws Exception {
        mvc.perform(put("/api/vehicles/EB-001/status").with(tokenFor(Role.OPERATOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FLYING\"}"))
                .andExpect(status().isBadRequest());
    }

    // US1.2 (CL-40): changing a vehicle's state is an operator action.

    @Test
    void withoutATokenTheRequestNeedsAuthentication() throws Exception {
        mvc.perform(put("/api/vehicles/EB-001/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void aTouristIsForbidden() throws Exception {
        mvc.perform(put("/api/vehicles/EB-001/status").with(tokenFor(Role.TOURIST))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void aTechnicianIsForbidden() throws Exception {
        mvc.perform(put("/api/vehicles/EB-001/status").with(tokenFor(Role.TECHNICIAN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void anAdminCanChangeTheStatus() throws Exception {
        when(service.changeStatus("EB-001", VehicleStatus.INACTIVE)).thenReturn(
                new VehicleDto("EB-001", VehicleType.E_BIKE, VehicleStatus.INACTIVE, 88, true, "HUB-CENTRO", null));

        mvc.perform(put("/api/vehicles/EB-001/status").with(tokenFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk());
    }

    /** A bearer token carrying one role, as {@code SecurityConfig} turns the "roles" claim into authorities. */
    private static RequestPostProcessor tokenFor(Role role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
