package pt.ua.coastline.vehicle;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(VehicleController.class)
class VehicleControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private VehicleService service;

    @Test
    @WithMockUser(roles = "OPERATOR")
    void listsVehicles() throws Exception {
        when(service.listVehicles()).thenReturn(List.of(
                new VehicleDto("EB-001", VehicleType.E_BIKE, VehicleStatus.AVAILABLE, 88, true, "HUB-CENTRO", null),
                new VehicleDto("ES-001", VehicleType.E_SCOOTER, VehicleStatus.MAINTENANCE, 9, true, "HUB-ESTACAO", null)));

        mvc.perform(get("/api/vehicles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].code").value("EB-001"))
                .andExpect(jsonPath("$[0].batteryLevel").value(88))
                .andExpect(jsonPath("$[1].status").value("MAINTENANCE"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void emptyFleetReturnsEmptyArray() throws Exception {
        when(service.listVehicles()).thenReturn(List.of());

        mvc.perform(get("/api/vehicles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(roles = "TOURIST")
    void touristCannotReadInternalFleetRecords() throws Exception {
        mvc.perform(get("/api/vehicles")).andExpect(status().isForbidden());
    }
}
